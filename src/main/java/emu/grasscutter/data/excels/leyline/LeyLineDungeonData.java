package emu.grasscutter.data.excels.leyline;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.*;
import lombok.Getter;

@ResourceType(name = "LeyLineDungeonExcelConfigData.json")
@Getter
public class LeyLineDungeonData extends GameResource {
    private int id;
    private int dungeonId;

    @SerializedName(value = "prepareGalleryId", alternate = "HLKOKPADLEH")
    private int prepareGalleryId;

    @SerializedName(value = "battleGalleryId", alternate = "LGGKCOFNJAK")
    private int battleGalleryId;

    @Override
    public int getId() {
        return this.id;
    }
}
