package net.parkabird.changedsynergy.event;

import java.util.Optional;
import net.ltxprogrammer.changed.block.WhiteLatexPillar;
import net.ltxprogrammer.changed.block.WhiteLatexTransportInterface;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.event.TickEvent;

/**
 * Runtime hooks invoked by {@code ChangedSynergyMixinPlugin} around
 * {@link WhiteLatexTransportInterface#handlePlayerTick(TickEvent.PlayerTickEvent)}.
 * Kept outside {@code mixin/} so Mixin 0.8.5 permits target bytecode to call them.
 */
public final class WhiteLatexPillarContactHooks {
    private WhiteLatexPillarContactHooks() {}

    public static boolean shouldCancelWhiteLatexTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || !(event.player instanceof ServerPlayer player)) {
            return false;
        }
        Optional<BlockPos> contact = contactPosition(player);
        return contact.isPresent()
                && FactionReputationEvents.shouldBlockWhiteLatexEntry(player, contact.get());
    }

    public static void afterWhiteLatexTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || !(event.player instanceof ServerPlayer player)
                || WhiteLatexTransportInterface.isEntityInWhiteLatex(player)
                || WhiteLatexTransportInterface.isBoundingBoxInWhiteLatex(player).isPresent()) {
            return;
        }
        Optional<BlockPos> pillar = touchingExtendedPillar(player);
        if (pillar.isPresent()
                && !FactionReputationEvents.shouldBlockWhiteLatexEntry(player, pillar.get())) {
            WhiteLatexTransportInterface.entityEnterLatex(player, pillar.get());
        }
    }

    private static Optional<BlockPos> contactPosition(ServerPlayer player) {
        Optional<BlockPos> inside = WhiteLatexTransportInterface.isBoundingBoxInWhiteLatex(player);
        return inside.isPresent() ? inside : touchingExtendedPillar(player);
    }

    private static Optional<BlockPos> touchingExtendedPillar(ServerPlayer player) {
        AABB contactBox = player.getBoundingBox().inflate(0.04D);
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
            for (AABB shape : state.getCollisionShape(
                    player.level(), candidate, CollisionContext.of(player)).toAabbs()) {
                if (contactBox.intersects(shape.move(
                        candidate.getX(), candidate.getY(), candidate.getZ()))) {
                    return Optional.of(candidate.immutable());
                }
            }
        }
        return Optional.empty();
    }
}
