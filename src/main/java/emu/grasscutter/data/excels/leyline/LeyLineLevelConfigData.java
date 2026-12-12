package emu.grasscutter.data.excels.leyline;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.*;
import lombok.Getter;

@ResourceType(name = "LeyLineLevelConfigExcelConfigData.json")
@Getter
public class LeyLineLevelConfigData extends GameResource {
    private int id;

    @SerializedName(value = "specialMonsterId", alternate = "monsterId")
    private int specialMonsterId;

    @SerializedName(value = "specialMonsterIcon", alternate = "specialMonsterIconPath")
    private String specialMonsterIcon;

    @Override
    public int getId() {
        return this.id;
    }
}
