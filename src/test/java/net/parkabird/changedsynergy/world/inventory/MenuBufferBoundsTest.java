package net.parkabird.changedsynergy.world.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class MenuBufferBoundsTest {
    @Test
    void clampsSyncedListCountsIntoSafeRange() {
        assertEquals(0, PlayerRelationshipMenu.clampSyncedCount(Integer.MIN_VALUE));
        assertEquals(0, PlayerRelationshipMenu.clampSyncedCount(-1));
        assertEquals(0, PlayerRelationshipMenu.clampSyncedCount(0));
        assertEquals(17, PlayerRelationshipMenu.clampSyncedCount(17));
        assertEquals(64, PlayerRelationshipMenu.clampSyncedCount(64));
        assertEquals(64, PlayerRelationshipMenu.clampSyncedCount(65));
        assertEquals(64, PlayerRelationshipMenu.clampSyncedCount(10_000));

        FriendlyByteBuf negative = new FriendlyByteBuf(Unpooled.buffer());
        negative.writeVarInt(-42);
        assertEquals(0, PlayerRelationshipMenu.clampSyncedCount(negative.readVarInt()));

        FriendlyByteBuf oversized = new FriendlyByteBuf(Unpooled.buffer());
        oversized.writeVarInt(999);
        assertEquals(64, PlayerRelationshipMenu.clampSyncedCount(oversized.readVarInt()));
    }

    @Test
    void contactHolderStatusRoundTripsThroughBuffer() {
        var id = java.util.UUID.randomUUID();
        var controlled = new net.parkabird.changedsynergy.ai.PlayerRelationshipSettings.Contact(
                id, -1, "Tailor", "changed:latex_stiger", "minecraft:overworld",
                true, 328, -36, 647, false, false, false, false, false,
                60, 0.0F, 0.0F, false, false, "Alex", true);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        PlayerRelationshipMenu.writeContact(buf, controlled);
        var decoded = PlayerRelationshipMenu.readContact(buf);
        assertEquals(controlled, decoded);
        assertEquals("Alex", decoded.holderName());
        assertEquals(true, decoded.holderControls());

        var compat = new net.parkabird.changedsynergy.ai.PlayerRelationshipSettings.Contact(
                id, 5, "Mica", "changed:dark_latex_wolf_male", "minecraft:overworld",
                true, 0, 64, 0, true, true, true, true, false,
                60, 24.0F, 24.0F, false, false);
        assertEquals("", compat.holderName());
        assertEquals(false, compat.holderControls());
    }
}
