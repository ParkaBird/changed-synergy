package net.parkabird.changedsynergy.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.parkabird.changedsynergy.ai.PlayerControlLocks;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.origin.NativeOriginPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents TrueTransfur 2.1+ sanity episodes or Void pulls during Synergy locks or temporary suits. */
@Pseudo
@Mixin(targets = "com.lugert.true_transfur.need.SanityService", remap = false)
public abstract class TrueTransfurSanityMixin {
    @Inject(method = {"voidCheck", "episodes"}, at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void changedSynergy$guardSanityTransitions(
            ServerPlayer player, @Coerce Object needs, CallbackInfo callback) {
        if (!NativeOriginPolicy.allows(player)
                || PlayerControlLocks.isSynergyLocked(player)
                || TrueTransfurCompat.isRebirthing(player)
                || TrueTransfurCompat.isTemporarySuit(player)) {
            callback.cancel();
        }
    }
}
