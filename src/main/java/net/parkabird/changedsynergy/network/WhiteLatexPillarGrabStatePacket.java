package net.parkabird.changedsynergy.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.parkabird.changedsynergy.client.WhiteLatexPillarGrabClientState;

/** Synchronizes the active White Latex Pillar restraint QTE state to the pinned player. */
public record WhiteLatexPillarGrabStatePacket(
        boolean active,
        UUID sessionId,
        BlockPos pillarPos,
        int expectedKey,
        float grabStrength,
        int ticksGrabbed,
        boolean pursuerAlerted) {
    private static final UUID EMPTY_UUID = new UUID(0L, 0L);

    public static WhiteLatexPillarGrabStatePacket clear() {
        return new WhiteLatexPillarGrabStatePacket(false, EMPTY_UUID, BlockPos.ZERO, -1, 0.0F, 0, false);
    }

    public static void encode(WhiteLatexPillarGrabStatePacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.active);
        if (!packet.active) {
            return;
        }
        buffer.writeUUID(packet.sessionId);
        buffer.writeBlockPos(packet.pillarPos);
        buffer.writeVarInt(packet.expectedKey);
        buffer.writeFloat(packet.grabStrength);
        buffer.writeVarInt(packet.ticksGrabbed);
        buffer.writeBoolean(packet.pursuerAlerted);
    }

    public static WhiteLatexPillarGrabStatePacket decode(FriendlyByteBuf buffer) {
        if (!buffer.readBoolean()) {
            return clear();
        }
        return new WhiteLatexPillarGrabStatePacket(
                true,
                buffer.readUUID(),
                buffer.readBlockPos(),
                buffer.readVarInt(),
                buffer.readFloat(),
                buffer.readVarInt(),
                buffer.readBoolean());
    }

    public static void handle(WhiteLatexPillarGrabStatePacket packet, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> WhiteLatexPillarGrabClientState.receive(packet)));
        context.setPacketHandled(true);
    }
}
