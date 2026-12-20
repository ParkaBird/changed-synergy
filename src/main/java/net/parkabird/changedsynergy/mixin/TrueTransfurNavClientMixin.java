package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.parkabird.changedsynergy.origin.NativeOriginPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gates TrueTransfur 2.1+'s client Beast/Autowalk hotkeys and crosshair marking by Instinct policy. */
@Pseudo
@Mixin(targets = "com.lugert.true_transfur.nav.client.NavClientEvents", remap = false)
public abstract class TrueTransfurNavClientMixin {
    @Inject(method = "onClientTick", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void changedSynergy$gateNavClientKeys(
            TickEvent.ClientTickEvent event, CallbackInfo callback) {
        Player player = Minecraft.getInstance().player;
        if (player != null && !NativeOriginPolicy.allowsInstinct(player)) {
            callback.cancel();
        }
    }

    @Redirect(
            method = "markLookedAt",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/ltxprogrammer/changed/process/ProcessTransfur;isPlayerTransfurred(Lnet/minecraft/world/entity/player/Player;)Z"),
            require = 0,
            remap = false)
    private static boolean changedSynergy$gateNavCrosshairMark(Player player) {
        return NativeOriginPolicy.allowsInstinct(player) && ProcessTransfur.isPlayerTransfurred(player);
    }
}
