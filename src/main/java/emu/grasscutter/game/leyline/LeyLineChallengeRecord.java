package emu.grasscutter.game.leyline;

import dev.morphia.annotations.Entity;
import lombok.Getter;

@Entity
@Getter
public class LeyLineChallengeRecord {

    private int difficulty;
    private int bestCostTime;
    private long clearedAt;

    public LeyLineChallengeRecord() {}

    public LeyLineChallengeRecord(int difficulty) {
        this.difficulty = difficulty;
    }

    public boolean isCleared() {
        return this.clearedAt > 0;
    }

    public boolean submit(int costTime) {
        this.clearedAt = System.currentTimeMillis();
        if (costTime <= 0) {
            return false;
        }
        if (this.bestCostTime > 0 && costTime >= this.bestCostTime) {
            return false;
        }
        this.bestCostTime = costTime;
        return true;
    }
}
