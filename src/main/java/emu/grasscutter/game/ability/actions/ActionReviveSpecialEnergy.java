package emu.grasscutter.game.ability.actions;

import com.google.protobuf.ByteString;
import emu.grasscutter.data.binout.AbilityModifier.AbilityModifierAction;
import emu.grasscutter.game.ability.Ability;
import emu.grasscutter.game.entity.EntityAvatar;
import emu.grasscutter.game.entity.GameEntity;

@AbilityAction(AbilityModifierAction.Type.ReviveSpecialEnergy)
public final class ActionReviveSpecialEnergy extends AbilityActionHandler {
    @Override
    public boolean execute(
            Ability ability, AbilityModifierAction action, ByteString abilityData, GameEntity target) {
        var resolved = this.resolveGaugeOwner(ability, target, action.target);
        if (resolved == null) return false;

        float amount = action.ratio.get(propertiesFor(ability), 0f);
        if (amount == 0f) return true;

        if (resolved instanceof EntityAvatar entityAvatar) {
            entityAvatar.getAvatar().addSpecialEnergy(amount);
            return true;
        }

        resolved.addSpecialEnergy(amount);
        return true;
    }

    private GameEntity resolveGaugeOwner(Ability ability, GameEntity target, String configuredTarget) {
        if (configuredTarget != null) return this.getTarget(ability, target, configuredTarget);

        var caster = ability.getCasterEntity();
        return caster != null ? caster : this.getTarget(ability, target, null);
    }
}
