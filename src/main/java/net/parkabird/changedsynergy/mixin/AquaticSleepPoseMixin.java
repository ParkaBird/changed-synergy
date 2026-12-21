package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.entity.beast.AbstractAquaticEntity;
import net.minecraft.world.entity.Pose;
import net.parkabird.changedsynergy.ai.CompanionOpenDoorGoal;
import net.parkabird.changedsynergy.ai.CreatureNavigationSafety;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * AbstractAquaticEntity#updateSwimming resets Pose to STANDING/SWIMMING every server tick,
 * which previously overrode Pose.SLEEPING, overrode auto-crouching through low doorways,
 * and forced STANDING under low docks/ceilings without checking headroom.
 */
@Mixin(AbstractAquaticEntity.class)
public abstract class AquaticSleepPoseMixin {
    @Inject(method = {"updateSwimming", "m_5844_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void changedSynergy$preserveSleepingPose(CallbackInfo ci) {
        AbstractAquaticEntity self = (AbstractAquaticEntity) (Object) this;
        if (self.getUnderlyingPlayer() == null && self.isSleeping()) {
            self.setSwimming(false);
            if (!self.hasPose(Pose.SLEEPING)) {
                self.setPose(Pose.SLEEPING);
            }
            ci.cancel();
        }
    }

    @Inject(method = {"updateSwimming", "m_5844_"}, at = @At("TAIL"), remap = false)
    private void changedSynergy$protectLowHeadroomPose(CallbackInfo ci) {
        AbstractAquaticEntity self = (AbstractAquaticEntity) (Object) this;
        if (self.getUnderlyingPlayer() != null || self.level().isClientSide || self.isSleeping()
                || !self.hasPose(Pose.STANDING)) {
            return;
        }
        // Keep swimming or crouching when standing would shove the head into a low dock/doorway/ceiling.
        if (!CreatureNavigationSafety.fitsStanding(self.level(), self, self.position())) {
            if (self.isInWater()) {
                var swimDims = self.getDimensions(Pose.SWIMMING);
                if (self.level().noCollision(self, swimDims.makeBoundingBox(self.position()).deflate(1.0E-4D, 0.0D, 1.0E-4D))) {
                    self.setSwimming(true);
                    self.setPose(Pose.SWIMMING);
                    return;
                }
            }
            if (CompanionOpenDoorGoal.isAutoCrouching(self)
                    || CreatureNavigationSafety.fitsCrouching(self.level(), self, self.position())) {
                self.setSwimming(false);
                CompanionOpenDoorGoal.crouchForClearance(self);
            }
        }
    }
}
