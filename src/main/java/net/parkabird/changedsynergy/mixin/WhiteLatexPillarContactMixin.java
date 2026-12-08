package net.parkabird.changedsynergy.mixin;

import java.util.Optional;
import net.ltxprogrammer.changed.block.WhiteLatexPillar;
import net.ltxprogrammer.changed.block.WhiteLatexTransportInterface;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.event.TickEvent;
import net.parkabird.changedsynergy.event.FactionReputationEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Restores side contact for extended pillars and applies reputation first.
 * Changed 0.16 moved handlePlayerTick directly onto the WhiteLatexTransportInterface
 * interface; Mixin 0.8.5 disallows @Inject on interface mixins, so these static
 * helpers are merged onto the interface and wired by ChangedSynergyMixinPlugin.
 */
@Mixin(value = WhiteLatexTransportInterface.class, remap = false)
public interface WhiteLatexPillarContactMixin {
    @Unique
    static boolean changedSynergy$shouldCancelWhiteLatexTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || !(event.player instanceof ServerPlayer player)) {
            return false;
        }
        Optional<BlockPos> contact = changedSynergy$contactPosition(player);
        return contact.isPresent()
                && FactionReputationEvents.shouldBlockWhiteLatexEntry(player, contact.get());
    }

    @Unique
    static void changedSynergy$afterWhiteLatexTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || !(event.player instanceof ServerPlayer player)
                || WhiteLatexTransportInterface.isEntityInWhiteLatex(player)
                || WhiteLatexTransportInterface.isBoundingBoxInWhiteLatex(player).isPresent()) {
            return;
        }
        Optional<BlockPos> pillar = changedSynergy$touchingExtendedPillar(player);
        if (pillar.isPresent()
                && !FactionReputationEvents.shouldBlockWhiteLatexEntry(player, pillar.get())) {
            WhiteLatexTransportInterface.entityEnterLatex(player, pillar.get());
        }
    }

    @Unique
    static Optional<BlockPos> changedSynergy$contactPosition(ServerPlayer player) {
        Optional<BlockPos> inside = WhiteLatexTransportInterface.isBoundingBoxInWhiteLatex(player);
        return inside.isPresent() ? inside : changedSynergy$touchingExtendedPillar(player);
    }

    @Unique
    static Optional<BlockPos> changedSynergy$touchingExtendedPillar(ServerPlayer player) {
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
