package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.world.entity.player.Player;
import net.parkabird.changedsynergy.origin.NativeOriginPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Subjects TrueTransfur 2.1+'s client Smell, Hearing, and Thought presentation to the native origin policy. */
@Pseudo
@Mixin(targets = {
        "com.lugert.true_transfur.client.smell.SmellClientState",
        "com.lugert.true_transfur.hearing.client.HearingClientState",
        "com.lugert.true_transfur.thought.client.ThoughtClient"
}, remap = false)
public abstract class TrueTransfurNativeClientPolicyMixin {
    @Redirect(
            method = {"tick", "say"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/ltxprogrammer/changed/process/ProcessTransfur;isPlayerTransfurred(Lnet/minecraft/world/entity/player/Player;)Z"),
            require = 0,
            remap = false)
    private static boolean changedSynergy$gateClientSensesAndThoughts(Player player) {
        return NativeOriginPolicy.allows(player) && ProcessTransfur.isPlayerTransfurred(player);
    }
}
