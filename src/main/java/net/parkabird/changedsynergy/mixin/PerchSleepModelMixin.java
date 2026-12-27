package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.client.renderer.model.AdvancedHumanoidModel;
import net.ltxprogrammer.changed.client.renderer.model.LatexCrowModel;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.parkabird.changedsynergy.ai.PerchSleepService;
import net.parkabird.changedsynergy.client.model.PerchSleepPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AdvancedHumanoidModel.class, remap = false)
public abstract class PerchSleepModelMixin {
    @Unique private boolean changedSynergy$restoreCrowPose;

    // Changed reuses one crow model. Its animator updates angles but leaves the
    // perch offsets on the calves, feet and other child bones for the next bird.
    @Inject(method = "setupAnim(Lnet/ltxprogrammer/changed/entity/ChangedEntity;FFFFF)V", at = @At("HEAD"))
    private void changedSynergy$restoreAfterPerch(ChangedEntity entity, float swing, float amount,
            float age, float yaw, float pitch, CallbackInfo ci) {
        if (!changedSynergy$restoreCrowPose) return;
        changedSynergy$restoreCrowPose = false;
        var crow = (LatexCrowModel)(Object)this;
        crow.getHead().resetPose();
        crow.getTorso().getAllParts().forEach(ModelPart::resetPose);
        for (var side : HumanoidArm.values()) {
            crow.getArm(side).getAllParts().forEach(ModelPart::resetPose);
            crow.getLeg(side).getAllParts().forEach(ModelPart::resetPose);
        }
    }

    @Inject(method = "setupAnim(Lnet/ltxprogrammer/changed/entity/ChangedEntity;FFFFF)V", at = @At("TAIL"))
    private void changedSynergy$foldForSleep(ChangedEntity entity, float swing, float amount,
            float age, float yaw, float pitch, CallbackInfo ci) {
        if (PerchSleepService.perch(entity) == null || !PerchSleepService.bird(entity)) return;
        var model = (AdvancedHumanoidModel)(Object)this;
        // Synergy's owl and duck models already reset their entire root before setupAnim.
        changedSynergy$restoreCrowPose = model instanceof LatexCrowModel;
        PerchSleepPose.apply(model);
        model.syncPropertyModel(entity);
    }
}
