package net.parkabird.changedsynergy.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.parkabird.changedsynergy.ai.WhiteLatexPillarGrabService;

/** Sends a WASD struggle key press from a player pinned by a White Latex Pillar. */
public record WhiteLatexPillarGrabInputPacket(UUID sessionId, int keyIndex) {
    public static void encode(WhiteLatexPillarGrabInputPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.sessionId);
        buffer.writeVarInt(packet.keyIndex);
    }

    public static WhiteLatexPillarGrabInputPacket decode(FriendlyByteBuf buffer) {
        return new WhiteLatexPillarGrabInputPacket(buffer.readUUID(), buffer.readVarInt());
    }

    public static void handle(WhiteLatexPillarGrabInputPacket packet, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        var sender = context.getSender();
        if (sender != null) {
            context.enqueueWork(() -> WhiteLatexPillarGrabService.handleStruggleInput(
                    sender, packet.sessionId, packet.keyIndex));
        }
        context.setPacketHandled(true);
    }
}
