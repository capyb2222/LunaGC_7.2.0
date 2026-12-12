package emu.grasscutter.game.activity.leyline;

import emu.grasscutter.data.GameData;
import emu.grasscutter.data.GameDepot;
import emu.grasscutter.data.binout.ScenePointEntry;
import emu.grasscutter.data.common.PointData;
import emu.grasscutter.data.excels.leyline.*;
import emu.grasscutter.game.activity.*;
import emu.grasscutter.game.leyline.LeyLineChallengeConfig;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActivityType;
import emu.grasscutter.net.proto.ActivityInfoOuterClass.ActivityInfo;
import emu.grasscutter.net.proto.LeyLineChallengeResidentInfoOuterClass.LeyLineChallengeResidentInfo;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto._LeyLineChallengeDetailInfoOuterClass._LeyLineChallengeDetailInfo;
import emu.grasscutter.server.packet.send.PacketLeyLineChallengeStartRsp;
import emu.grasscutter.server.packet.send.PacketSceneAreaUnlockNotify;
import emu.grasscutter.server.packet.send.PacketScenePointUnlockNotify;
import emu.grasscutter.utils.helpers.DateHelper;
import java.time.*;
import java.util.*;

@GameActivity(ActivityType.NEW_ACTIVITY_LEY_LINE_CHALLENGE)
public class LeyLineChallengeActivityHandler extends ActivityHandler {
    private static final String ENTRANCE_TYPE = "LeyLineChallenge";

    private final ZoneId scheduleZone = DateHelper.getScheduleZone();
    private LeyLineChallengeScheduleData schedule;

    @Override
    public void onInitPlayerActivityData(PlayerActivityData playerActivityData) {}

    @Override
    public void onProtoBuild(
            PlayerActivityData playerActivityData, ActivityInfo.Builder activityInfo) {
        activityInfo.setLeyLineChallengeDetailInfo(
                _LeyLineChallengeDetailInfo.newBuilder()
                        .setIsDisturbanceOutbreak(this.isDisturbanceOutbreak(new Date()))
                        .setResidentInfo(LeyLineChallengeResidentInfo.getDefaultInstance()));
    }

    @Override
    public void onPlayerLogin(Player player) {
        var config = this.getActivityConfigItem();
        var now = new Date();
        if (config.getBeginTime() == null
                || config.getEndTime() == null
                || now.before(config.getBeginTime())
                || now.after(config.getEndTime())) {
            return;
        }

        GameData.getScenePointsPerScene()
                .forEach(
                        (sceneId, pointIds) -> {
                            var entrances =
                                    pointIds.stream()
                                            .filter(
                                                    pointId -> {
                                                        var entry =
                                                                GameData.getScenePointEntryById(sceneId, pointId);
                                                        return entry != null
                                                                && ENTRANCE_TYPE.equals(
                                                                        entry.getPointData().getDungeonEntryType());
                                                    })
                                            .toList();
                            if (entrances.isEmpty()) {
                                return;
                            }
                            player.getUnlockedScenePoints(sceneId).addAll(entrances);
                            entrances.stream()
                                    .map(pointId -> GameData.getScenePointEntryById(sceneId, pointId))
                                    .map(ScenePointEntry::getPointData)
                                    .map(PointData::getAreaId)
                                    .filter(areaId -> areaId > 0)
                                    .forEach(areaId -> player.getUnlockedSceneAreas(sceneId).add(areaId));
                        });

        int sceneId = player.getSceneId();
        player.save();
        player.sendPacket(
                new PacketScenePointUnlockNotify(sceneId, player.getUnlockedScenePoints(sceneId)));
        player.getUnlockedSceneAreas(sceneId)
                .forEach(areaId -> player.sendPacket(new PacketSceneAreaUnlockNotify(sceneId, areaId)));
    }

    @Override
    public void updateSchedule(Date now) {
        var current = this.scheduleAt(now);
        if (current == null) return;

        var openTime = current.getOpenTime(this.scheduleZone);
        var closeTime = current.getCloseTime(this.scheduleZone);
        var config = this.getActivityConfigItem();
        config.setScheduleId(current.getScheduleId());
        config.setBeginTime(openTime);
        config.setFirstDayStartTime(DateHelper.getGameDayStart(openTime, this.scheduleZone));
        config.setOpenTime(openTime);
        config.setEndTime(closeTime);
        config.setCloseTime(closeTime);
        this.schedule = current;
    }

    public void startChallenge(Player player, int difficulty, List<List<Integer>> teams) {
        int dungeonId = this.isStartable(player, difficulty, teams) ? this.dungeonFor(difficulty) : 0;
        if (dungeonId == 0) {
            player.sendPacket(new PacketLeyLineChallengeStartRsp(Retcode.RET_FAIL_VALUE));
            return;
        }

        var avatarIds = teams.stream().flatMap(List::stream).toList();
        var stygian = player.getStygianOnslaughtManager();
        if (stygian != null) {
            stygian.onStartChallenge(difficulty, dungeonId, avatarIds);
        }

        player.sendPacket(new PacketLeyLineChallengeStartRsp(Retcode.RET_SUCC_VALUE));
        player
                .getServer()
                .getDungeonSystem()
                .enterDungeon(player, this.entrancePointId(player), dungeonId, true);
    }

    private boolean isStartable(Player player, int difficulty, List<List<Integer>> teams) {
        var config = this.getActivityConfigItem();
        var now = new Date();
        if (this.schedule != null
                && (now.before(config.getBeginTime()) || now.after(config.getEndTime()))) {
            return false;
        }
        if (!this.coopAllows(player, difficulty) || !this.avatarsAreUnique(difficulty, teams)) {
            return false;
        }

        var unlock = GameData.getLeyLineDifficultyDataMap().get(difficulty);
        if (unlock != null) {
            int required = unlock.getRequiredClearedDifficulty();
            return (required == 0 || player.getLeyLineChallengeData().isCleared(required))
                    && this.levelOf(difficulty) != null;
        }
        return GameDepot.getLeyLineChallengeConfig() != null
                && GameDepot.getLeyLineChallengeConfig().difficultyOf(difficulty) != null
                && this.unlockChainAllows(player, difficulty);
    }

    private static LeyLineChallengeConfig.Rules rules() {
        var config = GameDepot.getLeyLineChallengeConfig();
        return config == null ? null : config.getRules();
    }

    private boolean coopAllows(Player player, int difficulty) {
        var rules = rules();
        int max = rules == null ? 0 : rules.getCoopMaxDifficulty();
        return max <= 0 || !player.getWorld().isMultiplayer() || difficulty <= max;
    }

    private boolean avatarsAreUnique(int difficulty, List<List<Integer>> teams) {
        var rules = rules();
        int from = rules == null ? 0 : rules.getUniqueAvatarMinDifficulty();
        if (from <= 0 || difficulty < from) {
            return true;
        }
        var seen = new HashSet<Integer>();
        return teams.stream().flatMap(List::stream).allMatch(seen::add);
    }

    private boolean unlockChainAllows(Player player, int difficulty) {
        var rules = rules();
        int from = rules == null ? 0 : rules.getUnlockChainMinDifficulty();
        return from <= 0
                || difficulty <= 1
                || difficulty < from
                || player.getLeyLineChallengeData().isCleared(difficulty - 1);
    }

    private int dungeonFor(int difficulty) {
        int scheduled = this.battlefieldDungeonId(0);
        if (scheduled > 0) {
            return scheduled;
        }
        var config = GameDepot.getLeyLineChallengeConfig();
        if (config == null) {
            return 0;
        }
        var entry = config.difficultyOf(difficulty);
        return entry == null ? 0 : entry.getDungeonId();
    }

    private LeyLineLevelData levelOf(int difficulty) {
        if (this.schedule == null || this.schedule.getLevelIds() == null) return null;

        return this.schedule.getLevelIds().stream()
                .map(levelId -> GameData.getLeyLineLevelDataMap().get((int) levelId))
                .filter(level -> level != null && level.getDifficulty() == difficulty)
                .findFirst()
                .orElse(null);
    }

    private int battlefieldDungeonId(int index) {
        if (this.schedule == null || this.schedule.getBattlefieldIds() == null) return 0;
        if (index >= this.schedule.getBattlefieldIds().size()) return 0;

        var battlefield =
                GameData.getLeyLineDungeonDataMap().get((int) this.schedule.getBattlefieldIds().get(index));
        return battlefield != null ? battlefield.getDungeonId() : 0;
    }

    private int entrancePointId(Player player) {
        int sceneId = player.getSceneId();
        var pointIds = GameData.getScenePointsPerScene().getOrDefault(sceneId, List.of());

        return pointIds.stream()
                .map(pointId -> GameData.getScenePointEntryById(sceneId, pointId))
                .filter(Objects::nonNull)
                .map(ScenePointEntry::getPointData)
                .filter(point -> ENTRANCE_TYPE.equals(point.getDungeonEntryType()) && point.getPos() != null)
                .min(Comparator.comparingDouble(point -> point.getPos().computeDistance(player.getPosition())))
                .map(PointData::getId)
                .orElse(0);
    }

    private boolean isDisturbanceOutbreak(Date now) {
        if (this.schedule == null) return false;

        var outbreakEnd =
                this.getActivityConfigItem()
                        .getFirstDayStartTime()
                        .toInstant()
                        .plus(Duration.ofDays(this.schedule.getDisturbanceOutbreakDays()));
        return now.toInstant().isBefore(outbreakEnd);
    }

    private LeyLineChallengeScheduleData scheduleAt(Date now) {
        var schedules =
                GameData.getLeyLineChallengeScheduleDataMap().values().stream()
                        .filter(LeyLineChallengeScheduleData::hasTimes)
                        .sorted(Comparator.comparing(candidate -> candidate.getOpenTime(this.scheduleZone)))
                        .toList();
        if (schedules.isEmpty()) return null;

        return schedules.stream()
                .filter(candidate -> !candidate.getOpenTime(this.scheduleZone).after(now))
                .reduce((earlier, later) -> later)
                .orElse(schedules.get(0));
    }
}
