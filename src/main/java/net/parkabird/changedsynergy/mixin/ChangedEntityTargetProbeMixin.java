package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.world.entity.LivingEntity;
import net.parkabird.changedsynergy.ai.AbsorptionClaimRules;
import org.spongepowered.asm.mixin.Mixin;

/** Marks ChangedEntity.targetSelectorTest so speculative AI target scans never stage capture claims. */
@Mixin(value = ChangedEntity.class, remap = false)
public abstract class ChangedEntityTargetProbeMixin {
    @WrapMethod(method = "targetSelectorTest", remap = false)
    private boolean changedSynergy$wrapTargetSelectorTest(LivingEntity target, Operation<Boolean> original) {
        AbsorptionClaimRules.enterSpeculativeDecisionProbe();
        try {
            return original.call(target);
        } finally {
            AbsorptionClaimRules.exitSpeculativeDecisionProbe();
        }
    }
}
