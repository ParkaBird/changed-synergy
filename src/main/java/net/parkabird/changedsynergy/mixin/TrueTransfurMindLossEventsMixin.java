package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.process.TransfurEvents;
import net.minecraft.server.level.ServerPlayer;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.origin.NativeOriginPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents TrueTransfur 2.1+'s MindLoss interception on human-origin or scripted fatal absorptions. */
@Pseudo
@Mixin(targets = "com.lugert.true_transfur.mindloss.MindLossEvents", remap = false)
public abstract class TrueTransfurMindLossEventsMixin {
    @Inject(method = "onReplace", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void changedSynergy$guardMindLossReplace(
            TransfurEvents.ReplaceEntityEvent event, CallbackInfo callback) {
        if (event.getEntityToReplace() instanceof ServerPlayer player
                && (!NativeOriginPolicy.allows(player)
                        || TrueTransfurCompat.isForcedFatalTransfur(player))) {
            callback.cancel();
        }
    }
}
