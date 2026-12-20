package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.world.entity.player.Player;
import net.parkabird.changedsynergy.origin.NativeOriginPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Subjects TrueTransfur 2.1+'s Instinct autowalk waypoints to the Instinct control policy. */
@Pseudo
@Mixin(targets = "com.lugert.true_transfur.nav.NavService", remap = false)
public abstract class TrueTransfurNavMixin {
    @Redirect(
            method = "handle(Lnet/minecraft/server/level/ServerPlayer;IIIIILjava/lang/String;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/ltxprogrammer/changed/process/ProcessTransfur;isPlayerTransfurred(Lnet/minecraft/world/entity/player/Player;)Z"),
            require = 0,
            remap = false)
    private static boolean changedSynergy$gateNavByInstinctPolicy(Player player) {
        return NativeOriginPolicy.allowsInstinct(player) && ProcessTransfur.isPlayerTransfurred(player);
    }
}
