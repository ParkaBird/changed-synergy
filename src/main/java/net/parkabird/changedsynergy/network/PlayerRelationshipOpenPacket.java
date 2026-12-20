package net.parkabird.changedsynergy.network;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.parkabird.changedsynergy.ai.PlayerControlLocks;
import net.parkabird.changedsynergy.world.inventory.PlayerRelationshipMenu;

/** Opens the player relationship hub from Changed's existing ability key. */
public record PlayerRelationshipOpenPacket() {
    private static final Map<UUID, Long> LAST_OPEN_TICK = new HashMap<>();

    public static void clearServerCaches() {
        LAST_OPEN_TICK.clear();
    }

    public static void encode(
            PlayerRelationshipOpenPacket packet,
            FriendlyByteBuf buffer) {
    }

    public static PlayerRelationshipOpenPacket decode(FriendlyByteBuf buffer) {
        return new PlayerRelationshipOpenPacket();
    }

    public static void handle(
            PlayerRelationshipOpenPacket packet,
            Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer sender = context.getSender();
        if (sender != null) {
            context.enqueueWork(() -> {
                if (PlayerControlLocks.canInteract(sender)
                        && !(sender.containerMenu instanceof PlayerRelationshipMenu)) {
                    long now = sender.level().getGameTime();
                    Long previous = LAST_OPEN_TICK.get(sender.getUUID());
                    if (previous != null && now >= previous && now - previous < 5L) {
                        return;
                    }
                    LAST_OPEN_TICK.put(sender.getUUID(), now);
                    PlayerRelationshipMenu.open(sender);
                }
            });
        }
        context.setPacketHandled(true);
    }
}
