package emu.grasscutter.data.excels.leyline;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.*;
import lombok.Getter;

@ResourceType(name = "LeyLineChallengeConstExcelConfigData.json")
@Getter
public class LeyLineChallengeConstData extends GameResource {

    @SerializedName(value = "activityId", alternate = "activityID")
    private int activityId;

    @SerializedName(value = "overworldGadgetId", alternate = "LAAJACLDMML")
    private int overworldGadgetId;

    @Override
    public int getId() {
        return this.activityId;
    }
}
