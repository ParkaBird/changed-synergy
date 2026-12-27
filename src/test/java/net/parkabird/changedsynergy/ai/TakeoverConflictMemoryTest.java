package net.parkabird.changedsynergy.ai;

import static net.parkabird.changedsynergy.ai.TakeoverConflictMemory.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class TakeoverConflictMemoryTest {
    @Test
    void hostileGrabProtectionIsPairSpecificAndCannotBeExtendedByHits() {
        var grabber = new CompoundTag();
        String player = UUID.randomUUID().toString();
        recordGrabRelease(grabber, player, 100);
        assertTrue(hasDefenseMemory(grabber, player, 100));
        assertFalse(hasDefenseMemory(grabber, UUID.randomUUID().toString(), 100));
        assertFalse(hasDefenseMemory(new CompoundTag(), player, 100));
        recordCounterattack(grabber, player, 699);
        assertTrue(hasDefenseMemory(grabber, player, 699));
        assertFalse(hasDefenseMemory(grabber, player, 700));
    }

    @Test
    void onlyAnotherReleaseRestartsGrabGraceAndOrdinaryDefenseStillRefreshes() {
        var mob = new CompoundTag();
        String player = UUID.randomUUID().toString();
        recordGrabRelease(mob, player, 100);
        recordGrabRelease(mob, player, 200);
        assertTrue(hasDefenseMemory(mob, player, 799));
        assertFalse(hasDefenseMemory(mob, player, 800));
        recordCounterattack(mob, player, 900);
        recordCounterattack(mob, player, 1400);
        assertTrue(hasDefenseMemory(mob, player, 1999));
        assertFalse(hasDefenseMemory(mob, player, 2000));
    }
}
