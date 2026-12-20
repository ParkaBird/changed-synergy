package net.parkabird.changedsynergy.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.parkabird.changedsynergy.client.FireflyGlowStateClient;

public record FireflyGlowStatePacket(int entityId, int modeId, int phase) {
    public static void encode(FireflyGlowStatePacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityId);
        buf.writeVarInt(packet.modeId);
        buf.writeByte(packet.phase);
    }

    public static FireflyGlowStatePacket decode(FriendlyByteBuf buf) {
        return new FireflyGlowStatePacket(buf.readVarInt(), buf.readVarInt(), buf.readUnsignedByte());
    }

    public static void handle(FireflyGlowStatePacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(
                Dist.CLIENT, () -> () -> FireflyGlowStateClient.receive(packet)));
        context.get().setPacketHandled(true);
    }
}
