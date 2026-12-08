package net.parkabird.changedsynergy.mixin;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.ltxprogrammer.changed.network.packet.AbilitySelectMenuRequestPacket;
import net.parkabird.changedsynergy.ai.BondedSuitService;
import net.parkabird.changedsynergy.event.LatexSocialEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.network.NetworkEvent.Context;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Generic bonded creatures have no native tamedInteract implementation for
 * Synergy's bonded suit flow. Preserve Changed's temporary-suit behavior by
 * routing the ability-radial open request to the bonded creature menu; form
 * abilities remain disabled exactly as they are for a native Changed suit.
 */
@Mixin(value = AbilitySelectMenuRequestPacket.class, remap = false)
public abstract class VariantAbilityActivateMixin {
    @Inject(method = "handle", at = @At("HEAD"), cancellable = true, remap = false)
    private void changedSynergy$openBondedSuitMenu(
            Context context,
            CompletableFuture<Level> levelFuture,
            Executor sidedExecutor,
            CallbackInfoReturnable<CompletableFuture<Void>> callback) {
        if (context.getDirection().getReceptionSide() != LogicalSide.SERVER) {
            return;
        }

        ServerPlayer sender = context.getSender();
        if (sender == null) {
            return;
        }
        var pet = BondedSuitService.getFriendlySuitPet(sender);
        if (pet == null) {
            return;
        }

        context.setPacketHandled(true);
        callback.setReturnValue(levelFuture.thenAccept(
                level -> LatexSocialEvents.openBondedPetMenu(sender, pet)));
    }
}
