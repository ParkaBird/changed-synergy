package net.parkabird.changedsynergy.mixin;

import net.minecraft.client.Minecraft;
import net.parkabird.changedsynergy.client.HypnosisQteClientState;
import net.parkabird.changedsynergy.client.TakeoverClientState;
import net.parkabird.changedsynergy.client.WhiteLatexPillarGrabClientState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stops attack, mining, and item-use actions while hypnosis, takeover, or White Latex Pillar locks local controls. */
@Mixin(Minecraft.class)
public abstract class ClientActionControlMixin {
    @Inject(
            method = {"startAttack", "m_202354_"},
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false)
    private void changedSynergy$blockLockedAttack(CallbackInfoReturnable<Boolean> callback) {
        if (HypnosisQteClientState.isControlLocked()
                || TakeoverClientState.active()
                || WhiteLatexPillarGrabClientState.active()) {
            callback.setReturnValue(false);
        }
    }

    @Inject(
            method = {"continueAttack", "m_91386_"},
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false)
    private void changedSynergy$blockLockedMining(boolean leftClick, CallbackInfo callback) {
        if (HypnosisQteClientState.isControlLocked()
                || TakeoverClientState.active()
                || WhiteLatexPillarGrabClientState.active()) {
            callback.cancel();
        }
    }

    @Inject(
            method = {"startUseItem", "m_91277_"},
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false)
    private void changedSynergy$blockLockedUseItem(CallbackInfo callback) {
        if (HypnosisQteClientState.isControlLocked()
                || WhiteLatexPillarGrabClientState.active()
                || (TakeoverClientState.active() && !TakeoverClientState.allowsCurrentBedUse())) {
            callback.cancel();
        }
    }
}
