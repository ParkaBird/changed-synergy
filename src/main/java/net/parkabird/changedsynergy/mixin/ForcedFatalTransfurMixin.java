package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.entity.variant.TransfurVariantInstance;
import net.minecraft.nbt.CompoundTag;
import net.parkabird.changedsynergy.ai.ForcedFatalTransfurAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Preserves forced fatal absorption state across KeepConsciousness ticks and client sync packets. */
@Mixin(value = TransfurVariantInstance.class, remap = false)
public abstract class ForcedFatalTransfurMixin implements ForcedFatalTransfurAccess {
    @Shadow(remap = false)
    public boolean willSurviveTransfur;

    @Unique
    private boolean changedSynergy$forcedFatal;

    @Override
    public boolean changedSynergy$isForcedFatal() {
        return changedSynergy$forcedFatal;
    }

    @Override
    public void changedSynergy$setForcedFatal(boolean forcedFatal) {
        this.changedSynergy$forcedFatal = forcedFatal;
        if (forcedFatal) {
            this.willSurviveTransfur = false;
        }
    }

    @Inject(method = "saveGeneral()Lnet/minecraft/nbt/CompoundTag;", at = @At("RETURN"), remap = false)
    private void changedSynergy$saveForcedFatal(CallbackInfoReturnable<CompoundTag> callback) {
        if (changedSynergy$forcedFatal && callback.getReturnValue() != null) {
            callback.getReturnValue().putBoolean("ChangedSynergyForcedFatal", true);
        }
    }

    @Inject(method = "load(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"), remap = false)
    private void changedSynergy$loadForcedFatal(CompoundTag tag, CallbackInfo callback) {
        this.changedSynergy$forcedFatal = tag != null && tag.getBoolean("ChangedSynergyForcedFatal");
        if (this.changedSynergy$forcedFatal) {
            this.willSurviveTransfur = false;
        }
    }

    @Inject(method = "tickTransfurProgress()V", at = @At("TAIL"), remap = false)
    private void changedSynergy$enforceForcedFatal(CallbackInfo callback) {
        if (this.changedSynergy$forcedFatal) {
            this.willSurviveTransfur = false;
        }
    }
}
