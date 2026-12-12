package emu.grasscutter.game.leyline;

import dev.morphia.annotations.Entity;
import java.util.HashMap;
import java.util.Map;
import lombok.Getter;

@Entity
@Getter
public class LeyLineChallengeData {

    private Map<Integer, LeyLineChallengeRecord> recordMap = new HashMap<>();

    public LeyLineChallengeRecord recordOf(int difficulty) {
        if (this.recordMap == null) {
            this.recordMap = new HashMap<>();
        }
        return this.recordMap.computeIfAbsent(difficulty, LeyLineChallengeRecord::new);
    }

    public boolean isCleared(int difficulty) {
        var record = this.recordMap == null ? null : this.recordMap.get(difficulty);
        return record != null && record.isCleared();
    }
}
