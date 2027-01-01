package net.parkabird.changedsynergy.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.parkabird.changedsynergy.ai.BreakawayBandService;
import net.parkabird.changedsynergy.client.BreakawayBandClient;

/** A nonzero token belongs to a single uninterrupted hold. Only its wearer can trigger it. */
public record BreakawayBandPacket(int wearer, int token, boolean charging) {
    public static void encode(BreakawayBandPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.wearer).writeVarInt(packet.token).writeBoolean(packet.charging);
    }

    public static BreakawayBandPacket decode(FriendlyByteBuf buffer) {
        return new BreakawayBandPacket(buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean());
    }

    public static void handle(BreakawayBandPacket packet, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> BreakawayBandClient.receive(packet)));
        context.setPacketHandled(true);
    }

    public record Trigger(int token) {
        public static void encode(Trigger packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.token);
        }

        public static Trigger decode(FriendlyByteBuf buffer) {
            return new Trigger(buffer.readVarInt());
        }

        public static void handle(Trigger packet, Supplier<NetworkEvent.Context> supplier) {
            var context = supplier.get();
            var player = context.getSender();
            if (player != null) context.enqueueWork(() -> BreakawayBandService.trigger(player, packet.token));
            context.setPacketHandled(true);
        }
    }
}
