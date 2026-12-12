package emu.grasscutter.data.excels.leyline;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.*;
import java.util.List;
import lombok.Getter;

@ResourceType(name = "LeyLineLevelExcelConfigData.json")
@Getter
public class LeyLineLevelData extends GameResource {
    private int id;

    @SerializedName(value = "difficulty", alternate = "AOGHKCFKBBC")
    private int difficulty;

    @SerializedName(value = "reviseLevel", alternate = "monsterLevel")
    private int reviseLevel;

    @SerializedName(value = "timeLimitList", alternate = "PFCPNCCOAPB")
    private List<Integer> timeLimitList;

    private List<Integer> levelConfigList;

    private List<Integer> watcherList;

    @Override
    public int getId() {
        return this.id;
    }

    public int getTimeLimitSeconds() {
        return this.timeLimitList == null || this.timeLimitList.isEmpty()
                ? 0
                : this.timeLimitList.get(0);
    }

    public int getRoundCount() {
        return this.levelConfigList == null ? 0 : this.levelConfigList.size();
    }

    public int getLevelConfigId(int round) {
        if (this.levelConfigList == null || round < 1 || round > this.levelConfigList.size()) {
            return 0;
        }
        return this.levelConfigList.get(round - 1);
    }
}
