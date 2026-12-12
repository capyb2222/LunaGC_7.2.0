package emu.grasscutter.game.leyline;

import emu.grasscutter.game.world.Position;
import emu.grasscutter.net.proto.CustomGalleryScoreBoardTypeOuterClass.CustomGalleryScoreBoardType;
import java.util.List;
import java.util.Map;
import lombok.Getter;

@Getter
public class LeyLineChallengeConfig {

    @Getter
    public static class Prop {
        private int gadgetId;
        private int configId;
        private Position pos;
        private List<Integer> options;
    }

    @Getter
    public static class Board {
        private String name;
        private int progressId;
        private CustomGalleryScoreBoardType type;
    }

    private int groupId;
    private int defaultTimeLimit;
    private int defaultRoundCount;
    private int startBannerId;
    private Position rotation;
    private List<BattlefieldBoss> battlefieldBosses;
    private Position playerPos;
    private Position playerRot;
    private Position bossPos;
    private Position bossRot;
    private List<Prop> props;
    private Prop prepareProp;
    private Prop battleProp;
    @Getter
    public static class Context {
        private String title;
        private Map<String, String> values;
    }

    @Getter
    public static class Difficulty {
        private int difficulty;
        private int dungeonId;
        private int reviseLevel;
        private int timeLimit;
        private int roundCount;
    }

    @Getter
    public static class Rules {
        private int coopMaxDifficulty;
        private int uniqueAvatarMinDifficulty;
        private int unlockChainMinDifficulty;
    }

    @Getter
    public static class MonsterVariants {
        private String modeToken;
        private String highLevelToken;
        private String lowLevelToken;
        private int highDifficultyMinimum;
    }

    private int activityId;
    private int prepareGalleryId;
    private int battleGalleryId;
    private int defaultReviseLevel;
    private int defaultBossId;
    private MonsterVariants monsterVariants;
    private Rules rules;
    private List<Difficulty> difficulties;

    private List<Board> prepareBoards;
    private List<Board> battleBoards;
    private List<Context> prepareContext;
    private List<Context> prepareReadyContext;
    private List<Context> battleContext;
    private int prepareGalleryTime;

    @Getter
    public static class BattlefieldBoss {
        private int battlefield;
        private int monsterId;
    }

    public int bossFor(int battlefield) {
        if (this.battlefieldBosses == null) {
            return 0;
        }
        return this.battlefieldBosses.stream()
                .filter(entry -> entry.getBattlefield() == battlefield)
                .mapToInt(BattlefieldBoss::getMonsterId)
                .findFirst()
                .orElse(0);
    }

    public Difficulty difficultyOf(int difficulty) {
        if (this.difficulties == null) {
            return null;
        }
        return this.difficulties.stream()
                .filter(entry -> entry.getDifficulty() == difficulty)
                .findFirst()
                .orElse(null);
    }
}
