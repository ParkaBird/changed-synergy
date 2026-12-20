package net.parkabird.changedsynergy.mixin;

import java.util.Optional;
import net.ltxprogrammer.changed.block.WhiteLatexBlock;
import net.ltxprogrammer.changed.block.WhiteLatexPillar;
import net.ltxprogrammer.changed.block.WhiteLatexTransportInterface;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.event.TickEvent;
import net.parkabird.changedsynergy.ai.WhiteLatexPillarGrabService;
import net.parkabird.changedsynergy.event.FactionReputationEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Restores side contact for extended pillars, applies reputation first, and routes human pillar contact into restraint grabs. */
@Mixin(value = WhiteLatexTransportInterface.EventSubscriber.class, remap = false)
public abstract class WhiteLatexPillarContactMixin {
    private static final double CONTACT_MARGIN = 0.04D;

    @Inject(
            method = "onPlayerTick",
            at = @At("HEAD"),
            cancellable = true,
            remap = false)
    private static void changedSynergy$protectRespectedPlayers(
            TickEvent.PlayerTickEvent event,
            CallbackInfo callback) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player rawPlayer = event.player;
        if (WhiteLatexPillarGrabService.isEnabled()
                && !ProcessTransfur.isPlayerTransfurred(rawPlayer)
                && !rawPlayer.isCreative()
                && !rawPlayer.isSpectator()
                && !WhiteLatexTransportInterface.isEntityInWhiteLatex(rawPlayer)) {
            Optional<BlockPos> pillarOnly = overlappingExtendedPillarOnly(rawPlayer);
            if (pillarOnly.isPresent()) {
                if (rawPlayer instanceof ServerPlayer serverPlayer) {
                    BlockPos pillarPos = pillarOnly.get();
                    if (!FactionReputationEvents.shouldBlockWhiteLatexEntry(serverPlayer, pillarPos)) {
                        WhiteLatexPillarGrabService.onPillarContact(
                                serverPlayer, pillarPos, serverPlayer.level().getBlockState(pillarPos));
                    }
                }
                callback.cancel();
                return;
            }
        }
        if (!(rawPlayer instanceof ServerPlayer player)) {
            return;
        }
        contactPosition(player).ifPresent(position -> {
            if (FactionReputationEvents.shouldBlockWhiteLatexEntry(
                    player, position)) {
                callback.cancel();
            }
        });
    }

    @Inject(method = "onPlayerTick", at = @At("TAIL"), remap = false)
    private static void changedSynergy$handlePillarSideContact(
            TickEvent.PlayerTickEvent event,
            CallbackInfo callback) {
        if (event.phase != TickEvent.Phase.END
                || !(event.player instanceof ServerPlayer player)
                || WhiteLatexTransportInterface.isEntityInWhiteLatex(player)
                || WhiteLatexTransportInterface
                        .isBoundingBoxInWhiteLatex(player).isPresent()) {
            return;
        }
        touchingExtendedPillar(player).ifPresent(position -> {
            if (FactionReputationEvents.shouldBlockWhiteLatexEntry(
                    player, position)) {
                return;
            }
            if (WhiteLatexPillarGrabService.isEnabled()
                    && !ProcessTransfur.isPlayerTransfurred(player)) {
                WhiteLatexPillarGrabService.onPillarContact(
                        player, position, player.level().getBlockState(position));
                return;
            }
            WhiteLatexTransportInterface.entityEnterLatex(
                    player, position);
        });
    }

    private static Optional<BlockPos> overlappingExtendedPillarOnly(Player player) {
        AABB shrunk = player.getBoundingBox().inflate(-0.15D);
        BlockPos pillarHit = null;
        for (BlockPos candidate : BlockPos.betweenClosed(
                BlockPos.containing(shrunk.minX, shrunk.minY, shrunk.minZ),
                BlockPos.containing(shrunk.maxX, shrunk.maxY, shrunk.maxZ))) {
            var state = player.level().getBlockState(candidate);
            if (!(state.getBlock() instanceof WhiteLatexTransportInterface transport)
                    || !transport.allowTransport(state)) {
                continue;
            }
            if (state.getBlock() instanceof WhiteLatexPillar) {
                if (pillarHit == null) {
                    pillarHit = candidate.immutable();
                }
            } else if (state.getBlock() instanceof WhiteLatexBlock) {
                // Ignore addon cover carpets (e.g. WhiteLatexCoverBlock) so they
                // do not suppress pillar-grab handling when standing beside a pillar.
                return Optional.empty();
            }
        }
        return Optional.ofNullable(pillarHit);
    }

    private static Optional<BlockPos> contactPosition(ServerPlayer player) {
        Optional<BlockPos> inside = WhiteLatexTransportInterface
                .isBoundingBoxInWhiteLatex(player);
        return inside.isPresent() ? inside : touchingExtendedPillar(player);
    }

    private static Optional<BlockPos> touchingExtendedPillar(
            ServerPlayer player) {
        AABB contactBox = player.getBoundingBox().inflate(CONTACT_MARGIN);
        for (BlockPos candidate : BlockPos.betweenClosed(
                BlockPos.containing(
                        contactBox.minX, contactBox.minY, contactBox.minZ),
                BlockPos.containing(
                        contactBox.maxX, contactBox.maxY, contactBox.maxZ))) {
            var state = player.level().getBlockState(candidate);
            if (!(state.getBlock() instanceof WhiteLatexPillar)
                    || !state.getValue(WhiteLatexPillar.EXTENDED)) {
                continue;
            }
            boolean touching = state.getCollisionShape(
                            player.level(), candidate,
                            CollisionContext.of(player))
                    .toAabbs().stream()
                    .map(shape -> shape.move(
                            candidate.getX(),
                            candidate.getY(),
                            candidate.getZ()))
                    .anyMatch(contactBox::intersects);
            if (touching) {
                return Optional.of(candidate.immutable());
            }
        }
        return Optional.empty();
    }
}
