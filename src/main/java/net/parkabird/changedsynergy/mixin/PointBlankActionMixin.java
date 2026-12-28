package net.parkabird.changedsynergy.mixin;

import java.util.function.Supplier;
import net.minecraftforge.network.NetworkEvent;
import net.parkabird.changedsynergy.ai.HypnosisQteService;
import net.parkabird.changedsynergy.ai.TakeoverService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Guard requests on the server thread. Stop-fire and input release must still go through. */
@Pseudo
@Mixin(targets = {
        "com.vicmatskiv.pointblank.network.HitScanFireRequestPacket",
        "com.vicmatskiv.pointblank.network.ProjectileFireRequestPacket",
        "com.vicmatskiv.pointblank.network.ReloadRequestPacket",
        "com.vicmatskiv.pointblank.network.FireModeRequestPacket"
}, remap = false)
public abstract class PointBlankActionMixin {
    @Inject(method = "handleEnqueued", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void changedSynergy$guard(Supplier<NetworkEvent.Context> context, CallbackInfo ci) {
        var player = context.get().getSender();
        if (player != null && (HypnosisQteService.isPlayerControlLocked(player) || TakeoverService.blocksPlayerInput(player))) {
            ci.cancel();
        }
    }
}
