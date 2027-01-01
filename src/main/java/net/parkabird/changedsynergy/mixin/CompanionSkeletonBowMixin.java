package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.parkabird.changedsynergy.ai.CompanionBow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Changed Vanilla's skeleton uses this goal to draw and fire free arrows. Only one goal may own a supplied bow. */
@Mixin(value = RangedBowAttackGoal.class, remap = false)
public abstract class CompanionSkeletonBowMixin {
    @Shadow(aliases = "f_25782_") @Final private Mob mob;

    @Inject(method = {"isHoldingBow", "m_25803_"}, at = @At("HEAD"), cancellable = true, require = 1)
    private void changedSynergy$deferToCompanionBow(CallbackInfoReturnable<Boolean> cir) {
        if (mob instanceof ChangedEntity creature && CompanionBow.managed(creature)) cir.setReturnValue(false);
    }
}
