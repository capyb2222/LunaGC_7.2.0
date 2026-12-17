package emu.grasscutter.data.binout.config;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import lombok.Data;

@Data
public class ConfigGlobalCombat {
    private DefaultAbilities defaultAbilities;

    @Data
    public class DefaultAbilities {
        private String monterEliteAbilityName;
        @SerializedName(value = "nonHumanoidMoveAbilities", alternate = {"FHCCKOCDFMD"})
        private List<String> nonHumanoidMoveAbilities;
        private List<String> levelDefaultAbilities;
        private List<String> levelElementAbilities;
        private List<String> levelItemAbilities;
        private List<String> levelSBuffAbilities;
        private List<String> defaultMPLevelAbilities;
        private List<String> defaultAvatarAbilities;
        @SerializedName(value = "defaultTeamAbilities", alternate = {"CGKPKAIPEOO"})
        private List<String> defaultTeamAbilities;
    }
}
