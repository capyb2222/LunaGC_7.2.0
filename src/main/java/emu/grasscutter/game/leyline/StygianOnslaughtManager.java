package emu.grasscutter.game.leyline;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.GameDepot;
import emu.grasscutter.data.excels.leyline.*;
import emu.grasscutter.game.entity.*;
import emu.grasscutter.game.entity.gadget.GadgetWorktop;
import emu.grasscutter.game.player.*;
import emu.grasscutter.game.props.LifeState;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.net.proto.GalleryStageTypeOuterClass.GalleryStageType;
import emu.grasscutter.net.proto.GalleryStopReasonOuterClass.GalleryStopReason;
import emu.grasscutter.net.proto.SceneGalleryInfoOuterClass.SceneGalleryInfo;
import emu.grasscutter.net.proto.VisionTypeOuterClass.VisionType;
import emu.grasscutter.net.proto.CustomGalleryCountdownScoreBoardOuterClass.CustomGalleryCountdownScoreBoard;
import emu.grasscutter.net.proto.CustomGalleryInfoOuterClass.CustomGalleryInfo;
import emu.grasscutter.net.proto.CustomGalleryNormalScoreBoardOuterClass.CustomGalleryNormalScoreBoard;
import emu.grasscutter.net.proto.CustomGalleryProgressInfoOuterClass.CustomGalleryProgressInfo;
import emu.grasscutter.net.proto.CustomGalleryScoreBoardInfoOuterClass.CustomGalleryScoreBoardInfo;
import emu.grasscutter.net.proto.CustomGalleryScoreBoardTypeOuterClass.CustomGalleryScoreBoardType;
import emu.grasscutter.net.proto.CustomGalleryTimerScoreBoardOuterClass.CustomGalleryTimerScoreBoard;
import emu.grasscutter.net.proto._LeyLineChallengeStageOuterClass._LeyLineChallengeStage;
import emu.grasscutter.server.packet.send.*;
import java.util.*;
import lombok.Getter;

public final class StygianOnslaughtManager extends BasePlayerManager {

    @Getter private int difficulty;
    @Getter private int dungeonId;
    private int prepareGalleryId;
    private int battleGalleryId;
    private StygianRounds rounds;
    private long stageBeganAt;
    private long runCostSeconds;
    private SceneGalleryInfo activeGallery;
    private final List<Integer> team = new ArrayList<>();

    public StygianOnslaughtManager(Player player) {
        super(player);
    }

    private static LeyLineChallengeConfig config() {
        return GameDepot.getLeyLineChallengeConfig();
    }

    public void onStartChallenge(int difficulty, int dungeonId, List<Integer> avatarIds) {
        if (config() == null) {
            Grasscutter.getLogger().warn("Stygian start refused, LeyLineChallengeConfig is missing");
            return;
        }
        this.difficulty = difficulty;
        this.dungeonId = dungeonId;
        this.runCostSeconds = 0;
        this.rounds = new StygianRounds(this.roundCount());
        this.setTeam(avatarIds);
        this.resolveGalleries(dungeonId);
    }

    public void onStartBattle(List<Integer> avatarIds) {
        this.setTeam(avatarIds);
        this.onBattleReady();
    }

    public void onSetTeam(int difficulty, List<Integer> avatarIds) {
        if (difficulty > 0) {
            this.difficulty = difficulty;
        }
        this.setTeam(avatarIds);
    }

    public void onArenaLoaded() {
        if (this.rounds == null || !this.isInArena()) {
            return;
        }
        this.placeArrivingParty();
        this.placeProps(true);
        this.enterPrepareStage();
    }

    private void placeArrivingParty() {
        var pos = config().getPlayerPos();
        var scene = this.player.getScene();
        if (pos == null || scene == null) {
            return;
        }
        var rot = config().getPlayerRot() != null ? config().getPlayerRot() : this.player.getRotation();

        this.player.getPosition().set(pos);
        this.player.getRotation().set(rot);

        var avatar = this.player.getTeamManager().getCurrentAvatarEntity();
        if (avatar != null) {
            avatar.getPosition().set(pos);
            avatar.getRotation().set(rot);
            scene.broadcastPacket(
                    new PacketSceneEntityDisappearNotify(avatar, VisionType.VisionType_VISION_REPLACE));
            scene.broadcastPacket(
                    new PacketSceneEntityAppearNotify(
                            avatar, VisionType.VisionType_VISION_REPLACE, avatar.getId()));
        }
        scene.broadcastPacket(new PacketScenePlayerLocationNotify(scene));
    }

    public void onBattleReady() {
        if (this.rounds == null
                || !this.isInArena()
                || this.rounds.getPhase() != StygianRounds.Phase.PREPARE) {
            return;
        }
        var boss = this.spawnBoss();
        if (boss == null) {
            return;
        }
        this.stageBeganAt = System.currentTimeMillis();
        if (!this.rounds.startBattle(boss.getId())) {
            return;
        }
        this.consumePrepareProp();
        this.placeProps(false);
        this.enterBattleStage();
        this.player.getScene().addEntity(boss);
    }

    public void onGiveUp() {
        this.failRound(GalleryStopReason.GalleryStopReason_GALLERY_STOP_CLIENT_INTERRUPT);
    }

    public void onTick() {
        if (this.rounds == null
                || this.rounds.getPhase() != StygianRounds.Phase.BATTLE
                || !this.isInArena()) {
            return;
        }
        if (this.isPartyDown()) {
            this.failRound(GalleryStopReason.GalleryStopReason_GALLERY_STOP_AVATAR_DIE);
            return;
        }
        int limit = this.timeLimitSeconds();
        if (limit > 0 && this.battleElapsedSeconds() >= limit) {
            this.failRound(GalleryStopReason.GalleryStopReason_GALLERY_STOP_TIMEUP);
        }
    }

    private void failRound(GalleryStopReason reason) {
        if (this.rounds == null) {
            return;
        }
        int round = this.rounds.getActiveRound();
        int bossEntityId = this.rounds.getBossEntityId();
        if (!this.rounds.abortBattle()) {
            return;
        }
        this.despawnBoss(bossEntityId);
        this.stopGallery(reason);
        this.player.sendPacket(
                new PacketLeyLineChallengeSettleNotify(this.difficulty, round, false, false));
        this.placeProps(true);
        this.enterPrepareStage();
    }

    private boolean isPartyDown() {
        var avatars = new ArrayList<>(this.player.getTeamManager().getActiveTeam());
        return !avatars.isEmpty() && avatars.stream().noneMatch(GameEntity::isAlive);
    }

    private long battleElapsedSeconds() {
        return (System.currentTimeMillis() - this.stageBeganAt) / 1000L;
    }

    public void onMonsterDeath(EntityMonster monster) {
        if (this.rounds == null || monster == null || !this.isInArena()) {
            return;
        }
        int round = this.rounds.getActiveRound();
        long elapsed = this.battleElapsedSeconds();
        if (!this.rounds.onBossDefeated(monster.getId())) {
            return;
        }
        this.runCostSeconds += elapsed;

        boolean complete = this.rounds.getPhase() == StygianRounds.Phase.COMPLETE;
        boolean newRecord = complete && this.submitRecord();

        this.stopGallery(GalleryStopReason.GalleryStopReason_GALLERY_STOP_FINISHED);
        this.player.sendPacket(
                new PacketLeyLineChallengeSettleNotify(this.difficulty, round, true, newRecord));

        if (complete) {
            this.pushState(_LeyLineChallengeStage._LeyLineChallengeStage_NONE, null);
            return;
        }
        this.placeProps(true);
        this.enterPrepareStage();
    }

    private boolean submitRecord() {
        boolean improved =
                this.player
                        .getLeyLineChallengeData()
                        .recordOf(this.difficulty)
                        .submit((int) this.runCostSeconds);
        this.player.save();
        return improved;
    }

    public void onExit() {
        if (this.rounds != null) {
            this.rounds.exit();
        }
        this.rounds = null;
        this.activeGallery = null;
        this.team.clear();
    }

    public List<Integer> getTeam() {
        return List.copyOf(this.team);
    }

    public List<SceneGalleryInfo> getActiveGalleryInfos() {
        return this.activeGallery == null || !this.isInArena()
                ? List.of()
                : List.of(this.activeGallery);
    }

    private LeyLineLevelData levelData() {
        return GameData.getLeyLineLevelDataMap().values().stream()
                .filter(level -> level.getDifficulty() == this.difficulty)
                .findFirst()
                .orElse(null);
    }

    private LeyLineChallengeConfig.Difficulty difficultyConfig() {
        return config().difficultyOf(this.difficulty);
    }

    private int reviseLevel() {
        var level = this.levelData();
        if (level != null && level.getReviseLevel() > 0) {
            return level.getReviseLevel();
        }
        var fallback = this.difficultyConfig();
        if (fallback != null && fallback.getReviseLevel() > 0) {
            return fallback.getReviseLevel();
        }
        return config().getDefaultReviseLevel();
    }

    private int monsterLevel() {
        int revise = this.reviseLevel();
        return revise <= 0 ? 1 : revise + 1;
    }

    private int timeLimitSeconds() {
        var level = this.levelData();
        int limit = level == null ? 0 : level.getTimeLimitSeconds();
        if (limit > 0) {
            return limit;
        }
        var fallback = this.difficultyConfig();
        return fallback != null && fallback.getTimeLimit() > 0
                ? fallback.getTimeLimit()
                : config().getDefaultTimeLimit();
    }

    private int roundCount() {
        var level = this.levelData();
        int rounds = level == null ? 0 : level.getRoundCount();
        if (rounds > 0) {
            return rounds;
        }
        var fallback = this.difficultyConfig();
        return fallback != null && fallback.getRoundCount() > 0
                ? fallback.getRoundCount()
                : config().getDefaultRoundCount();
    }

    private int bossId() {
        return StygianBossRoster.resolve(this.baseBossId(), this.difficulty);
    }

    private int baseBossId() {
        var level = this.levelData();
        if (level != null) {
            var roundConfig =
                    GameData.getLeyLineLevelConfigDataMap()
                            .get(level.getLevelConfigId(this.rounds.getActiveRound()));
            if (roundConfig != null && roundConfig.getSpecialMonsterId() > 0) {
                return roundConfig.getSpecialMonsterId();
            }
        }
        int configured = config().bossFor(this.rounds.getActiveRound());
        return configured > 0 ? configured : config().getDefaultBossId();
    }

    private EntityMonster spawnBoss() {
        int monsterId = this.bossId();
        var monsterData = GameData.getMonsterDataMap().get(monsterId);
        var scene = this.player.getScene();
        if (monsterData == null || scene == null) {
            Grasscutter.getLogger()
                    .warn(
                            "Stygian difficulty {} round {} resolved no boss monster",
                            this.difficulty,
                            this.rounds.getActiveRound());
            return null;
        }

        var boss =
                new EntityMonster(
                        scene,
                        monsterData,
                        config().getBossPos().clone(),
                        config().getBossRot().clone(),
                        this.monsterLevel());
        boss.setForceElite(true);
        return boss;
    }

    private void enterPrepareStage() {
        this.stageBeganAt = System.currentTimeMillis();
        int time = config().getPrepareGalleryTime();

        this.player.sendPacket(new PacketGalleryInitNotify(this.prepareGalleryId));
        this.player.sendPacket(
                new PacketGalleryStartNotify(
                        this.prepareGalleryId, this.player.getUid(), time, time));

        var gallery = this.galleryInfo(this.prepareGalleryId, CustomGalleryInfo.getDefaultInstance());
        this.pushGallery(gallery);
        this.pushContext(config().getPrepareContext());

        var custom = CustomGalleryInfo.newBuilder().setIsNeedUpdate(true);
        for (var board : config().getPrepareBoards()) {
            custom.addScoreBoardList(this.scoreBoard(board, 0));
            custom.addProgressList(this.progressInfo(board));
            gallery = this.galleryInfo(this.prepareGalleryId, custom.build());
            this.pushGallery(gallery);
        }

        this.pushState(_LeyLineChallengeStage._LeyLineChallengeStage_PREPARE, gallery);
        this.pushContext(config().getPrepareReadyContext());
    }

    private void enterBattleStage() {
        int limit = this.timeLimitSeconds();

        this.player.sendPacket(
                new PacketGalleryStopNotify(
                        this.prepareGalleryId,
                        GalleryStopReason.GalleryStopReason_GALLERY_STOP_LUA_INTERRUPT_SUCCESS));

        var custom = CustomGalleryInfo.newBuilder().setIsNeedUpdate(true);
        for (var board : config().getBattleBoards()) {
            custom.addScoreBoardList(this.scoreBoard(board, limit));
        }
        var gallery = this.galleryInfo(this.battleGalleryId, custom.build());

        this.player.sendPacket(
                new PacketGalleryStartNotify(this.battleGalleryId, this.player.getUid(), 0, limit));
        this.pushGallery(gallery);
        this.player.sendPacket(
                new PacketCustomGalleryTargetNotify(
                        this.battleGalleryId, config().getStartBannerId()));
        this.pushState(_LeyLineChallengeStage._LeyLineChallengeStage_BATTLE, gallery);
        this.pushContext(config().getBattleContext());
    }

    private void pushGallery(SceneGalleryInfo gallery) {
        this.activeGallery = gallery;
        this.player.sendPacket(new PacketSceneGalleryInfoNotify(gallery));
    }

    private void pushState(_LeyLineChallengeStage stage, SceneGalleryInfo gallery) {
        this.player.sendPacket(
                new PacketLeyLineChallengeInfoNotify(
                        this.player.getUid(),
                        this.difficulty,
                        this.rounds == null ? 0 : this.rounds.getActiveRound(),
                        stage,
                        this.stageBeganAt,
                        gallery));
    }

    private void pushContext(List<LeyLineChallengeConfig.Context> contexts) {
        if (contexts == null) {
            return;
        }
        contexts.forEach(
                context -> this.player.sendPacket(new PacketGalleryContextUpdateNotify(context)));
    }

    private void stopGallery(GalleryStopReason reason) {
        this.player.sendPacket(new PacketGalleryStopNotify(this.battleGalleryId, reason));
    }

    private SceneGalleryInfo galleryInfo(int galleryId, CustomGalleryInfo custom) {
        return SceneGalleryInfo.newBuilder()
                .setGalleryId(galleryId)
                .setStage(GalleryStageType.GalleryStageType_GALLERY_START)
                .setOwnerUid(this.player.getUid())
                .setPlayerCount(1)
                .setCustomGalleryInfo(custom)
                .build();
    }

    private CustomGalleryProgressInfo progressInfo(LeyLineChallengeConfig.Board board) {
        return CustomGalleryProgressInfo.newBuilder()
                .addScoreBoardList(board.getName())
                .setPOHMPCFECBK(board.getProgressId())
                .build();
    }

    private CustomGalleryScoreBoardInfo scoreBoard(
            LeyLineChallengeConfig.Board board, int timeLimit) {
        var proto =
                CustomGalleryScoreBoardInfo.newBuilder()
                        .setName(board.getName())
                        .setType(board.getType())
                        .addProgressIdList(board.getProgressId());
        if (timeLimit <= 0) {
            return proto.build();
        }
        proto.setTargetScore(timeLimit);
        switch (board.getType()) {
            case CustomGalleryScoreBoardType_CUSTOM_GALLERY_SCORE_BOARD_TIMER -> proto.setTimer(
                    CustomGalleryTimerScoreBoard.newBuilder().setPassedTime(-1));
            case CustomGalleryScoreBoardType_CUSTOM_GALLERY_SCORE_BOARD_COUNTDOWN -> proto
                    .setCurrentScore(timeLimit)
                    .setCountdown(CustomGalleryCountdownScoreBoard.newBuilder().setPassedTime(-1));
            default -> proto.setTargetScore(0)
                    .setNormal(CustomGalleryNormalScoreBoard.getDefaultInstance());
        }
        return proto.build();
    }

    private boolean isInArena() {
        var scene = this.player.getScene();
        if (scene == null || this.dungeonId == 0) {
            return false;
        }
        var dungeon = scene.getDungeonManager();
        return dungeon != null
                && dungeon.getDungeonData() != null
                && dungeon.getDungeonData().getId() == this.dungeonId;
    }

    private void resolveGalleries(int dungeonId) {
        var arena =
                GameData.getLeyLineDungeonDataMap().values().stream()
                        .filter(entry -> entry.getDungeonId() == dungeonId)
                        .findFirst()
                        .orElse(null);
        int prepare = arena == null ? 0 : arena.getPrepareGalleryId();
        int battle = arena == null ? 0 : arena.getBattleGalleryId();
        this.prepareGalleryId = prepare > 0 ? prepare : config().getPrepareGalleryId();
        this.battleGalleryId = battle > 0 ? battle : config().getBattleGalleryId();
    }

    private void placeProps(boolean prepare) {
        var scene = this.player.getScene();
        if (scene == null) {
            return;
        }
        config().getProps().forEach(prop -> this.placeProp(scene, prop));
        var stale = prepare ? config().getBattleProp() : config().getPrepareProp();
        if (stale != null) {
            this.removeProp(scene, stale.getGadgetId());
        }
        this.placeProp(scene, prepare ? config().getPrepareProp() : config().getBattleProp());
    }

    private void removeProp(Scene scene, int gadgetId) {
        var prop = this.findProp(scene, gadgetId);
        if (prop != null) {
            scene.removeEntity(prop, VisionType.VisionType_VISION_REMOVE);
        }
    }

    private void placeProp(Scene scene, LeyLineChallengeConfig.Prop prop) {
        if (prop == null || this.findProp(scene, prop.getGadgetId()) != null) {
            return;
        }
        var gadget =
                new EntityGadget(
                        scene,
                        prop.getGadgetId(),
                        prop.getPos().clone(),
                        config().getRotation().clone());
        gadget.setGroupId(config().getGroupId());
        gadget.setConfigId(prop.getConfigId());
        gadget.buildContent();
        scene.addEntity(gadget);

        if (prop.getOptions() == null
                || prop.getOptions().isEmpty()
                || !(gadget.getContent() instanceof GadgetWorktop worktop)) {
            return;
        }
        worktop.addWorktopOptions(prop.getOptions().stream().mapToInt(Integer::intValue).toArray());
        scene.broadcastPacket(new PacketWorktopOptionNotify(gadget));
    }

    public void onSelectWorktopOption(EntityGadget gadget, int optionId) {
        if (!this.isInArena() || this.rounds == null) {
            return;
        }
        var prepare = config().getPrepareProp();
        if (prepare == null
                || gadget.getGadgetId() != prepare.getGadgetId()
                || prepare.getOptions() == null
                || !prepare.getOptions().contains(optionId)) {
            return;
        }
        this.onBattleReady();
    }

    private EntityGadget findProp(Scene scene, int gadgetId) {
        return scene.getEntities().values().stream()
                .filter(EntityGadget.class::isInstance)
                .map(EntityGadget.class::cast)
                .filter(
                        gadget ->
                                gadget.getGadgetId() == gadgetId
                                        && gadget.getGroupId() == config().getGroupId())
                .findFirst()
                .orElse(null);
    }

    private void consumePrepareProp() {
        var scene = this.player.getScene();
        var prepare = config().getPrepareProp();
        if (scene == null || prepare == null) {
            return;
        }
        var worktop = this.findProp(scene, prepare.getGadgetId());
        if (worktop == null) {
            return;
        }
        this.player.sendPacket(new PacketLifeStateChangeNotify(worktop, LifeState.LIFE_DEAD));
        scene.removeEntity(worktop, VisionType.VisionType_VISION_DIE);
    }

    private void despawnBoss(int bossEntityId) {
        var scene = this.player.getScene();
        if (scene == null || bossEntityId == 0) {
            return;
        }
        var boss = scene.getEntityById(bossEntityId);
        if (boss != null) {
            scene.removeEntity(boss, VisionType.VisionType_VISION_REMOVE);
        }
    }

    private void setTeam(List<Integer> avatarIds) {
        this.team.clear();
        if (avatarIds != null) {
            this.team.addAll(avatarIds);
        }
    }
}
