package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.server.ServerTransfurVariantInstance;
import net.minecraft.server.level.ServerPlayer;
import net.parkabird.changedsynergy.ai.ForcedFatalTransfurAccess;
import net.parkabird.changedsynergy.npc.StigerTailorService;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Completes a scripted Stiger Tailor fatal absorption without spawning a duplicate latex mob:
 * detaches the absorbing Stiger Tailor NPC in place and commits Changed's absorption death.
 */
@Mixin(value = ServerTransfurVariantInstance.class, remap = false)
public abstract class ForcedFatalServerTransfurMixin {
    @Shadow(remap = false)
    @Final
    private ServerPlayer host;

    @Inject(
            method = "tickTransfurProgress()V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/ltxprogrammer/changed/entity/variant/TransfurVariant;replaceEntity(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/datafixers/util/Either;)Lnet/ltxprogrammer/changed/ability/IAbstractChangedEntity;"),
            cancellable = true,
            remap = false)
    private void changedSynergy$finishStigerFatalAbsorption(CallbackInfo callback) {
        if (((ForcedFatalTransfurAccess) this).changedSynergy$isForcedFatal()) {
            ((ForcedFatalTransfurAccess) this).changedSynergy$setForcedFatal(false);
            StigerTailorService.finishForcedFatalAbsorption(this.host);
            callback.cancel();
        }
    }
}
