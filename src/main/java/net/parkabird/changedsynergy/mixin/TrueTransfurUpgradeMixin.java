package net.parkabird.changedsynergy.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.parkabird.changedsynergy.origin.NativeOriginPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Subjects TrueTransfur 2.1+'s Growth upgrades to the native origin policy. */
@Pseudo
@Mixin(targets = "com.lugert.true_transfur.upgrade.UpgradeService", remap = false)
public abstract class TrueTransfurUpgradeMixin {
    @Inject(method = "unlocked", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void changedSynergy$gateUpgradesByOrigin(
            ServerPlayer player, CallbackInfoReturnable<Boolean> callback) {
        if (!NativeOriginPolicy.allows(player)) {
            callback.setReturnValue(false);
        }
    }
}
