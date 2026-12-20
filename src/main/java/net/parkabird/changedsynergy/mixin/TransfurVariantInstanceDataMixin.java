package net.parkabird.changedsynergy.mixin;

import javax.annotation.Nullable;
import net.ltxprogrammer.changed.entity.variant.TransfurVariantInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.parkabird.changedsynergy.ai.ForcedFatalTransfurAccess;
import net.parkabird.changedsynergy.ai.InheritedEyeAppearance;
import net.parkabird.changedsynergy.ai.PureWhiteWolfAdaptation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Carries Synergy per-form state (forced fatal, pure-white adaptation, inherited eyes) through form NBT. */
@Mixin(value = TransfurVariantInstance.class, remap = false)
public abstract class TransfurVariantInstanceDataMixin
        implements ForcedFatalTransfurAccess,
                PureWhiteWolfAdaptation.PlayerState,
                InheritedEyeAppearance.Holder {
    @Shadow(remap = false)
    public boolean willSurviveTransfur;

    @Unique
    private boolean changedSynergy$forcedFatal;

    @Unique
    private CompoundTag changedSynergy$pureWhiteAdaptation = new CompoundTag();

    @Unique
    @Nullable
    private CompoundTag changedSynergy$inheritedEyes;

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

    @Override
    public CompoundTag changedSynergy$getPureWhiteAdaptation() {
        return changedSynergy$pureWhiteAdaptation.copy();
    }

    @Override
    public void changedSynergy$setPureWhiteAdaptation(CompoundTag data) {
        changedSynergy$pureWhiteAdaptation = data == null ? new CompoundTag() : data.copy();
    }

    @Override
    @Nullable
    public CompoundTag changedSynergy$getInheritedEyes() {
        return changedSynergy$inheritedEyes;
    }

    @Override
    public void changedSynergy$setInheritedEyes(@Nullable CompoundTag appearance) {
        changedSynergy$inheritedEyes = appearance == null ? null : appearance.copy();
    }

    @Inject(method = "save()Lnet/minecraft/nbt/CompoundTag;", at = @At("RETURN"), remap = false, require = 1)
    private void changedSynergy$saveSynergyData(CallbackInfoReturnable<CompoundTag> callback) {
        CompoundTag tag = callback.getReturnValue();
        if (tag == null) {
            return;
        }
        if (changedSynergy$forcedFatal) {
            tag.putBoolean("ChangedSynergyForcedFatal", true);
        }
        if (!changedSynergy$pureWhiteAdaptation.isEmpty()) {
            tag.put(PureWhiteWolfAdaptation.PLAYER_DATA_KEY, changedSynergy$pureWhiteAdaptation.copy());
        }
        if (InheritedEyeAppearance.isValid(changedSynergy$inheritedEyes)) {
            tag.put(InheritedEyeAppearance.NBT_KEY, changedSynergy$inheritedEyes.copy());
        }
    }

    @Inject(method = "load(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"), remap = false, require = 1)
    private void changedSynergy$loadSynergyData(CompoundTag tag, CallbackInfo callback) {
        this.changedSynergy$forcedFatal = tag != null && tag.getBoolean("ChangedSynergyForcedFatal");
        if (this.changedSynergy$forcedFatal) {
            this.willSurviveTransfur = false;
        }
        this.changedSynergy$pureWhiteAdaptation = tag != null
                && tag.contains(PureWhiteWolfAdaptation.PLAYER_DATA_KEY, Tag.TAG_COMPOUND)
                ? tag.getCompound(PureWhiteWolfAdaptation.PLAYER_DATA_KEY).copy()
                : new CompoundTag();
        this.changedSynergy$inheritedEyes = tag != null
                && tag.contains(InheritedEyeAppearance.NBT_KEY, Tag.TAG_COMPOUND)
                && InheritedEyeAppearance.isValid(tag.getCompound(InheritedEyeAppearance.NBT_KEY))
                ? tag.getCompound(InheritedEyeAppearance.NBT_KEY).copy()
                : null;
    }

    @Inject(method = "tickTransfurProgress()V", at = @At("TAIL"), remap = false, require = 1)
    private void changedSynergy$enforceForcedFatal(CallbackInfo callback) {
        if (this.changedSynergy$forcedFatal) {
            this.willSurviveTransfur = false;
        }
    }
}
