package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.entity.beast.LatexStiger;
import net.parkabird.changedsynergy.ai.CreatureNavigationSafety;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Prevents friendly/managed Stigers in camps, outposts, and companion roles from climbing
 * straight into indoor ceilings/rafters when brushing walls or doorways.
 */
@Mixin(value = LatexStiger.class, remap = false)
public abstract class StigerIndoorClimbMixin {
    @ModifyVariable(method = "setClimbing(Z)V", at = @At("HEAD"), argsOnly = true, remap = false)
    private boolean changedSynergy$suppressIndoorClimb(boolean climbing) {
        if (!climbing) return false;
        LatexStiger self = (LatexStiger) (Object) this;
        return !CreatureNavigationSafety.shouldSuppressIndoorClimb(self);
    }
}
