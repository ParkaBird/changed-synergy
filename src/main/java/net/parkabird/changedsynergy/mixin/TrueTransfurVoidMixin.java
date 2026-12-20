package net.parkabird.changedsynergy.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.parkabird.changedsynergy.ai.PlayerControlLocks;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.origin.NativeOriginPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps TrueTransfur 2.1+'s Void mindscape aligned with origin policy and Synergy locks. */
@Pseudo
@Mixin(targets = "com.lugert.true_transfur.voidworld.VoidService", remap = false)
public abstract class TrueTransfurVoidMixin {
    @Inject(method = {"enter", "enterNow"}, at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void changedSynergy$guardVoidEntry(
            ServerPlayer player, CallbackInfoReturnable<Boolean> callback) {
        if (!NativeOriginPolicy.allows(player)
                || PlayerControlLocks.isSynergyLocked(player)
                || TrueTransfurCompat.isRebirthing(player)
                || TrueTransfurCompat.isTemporarySuit(player)) {
            callback.setReturnValue(false);
        }
    }
}
