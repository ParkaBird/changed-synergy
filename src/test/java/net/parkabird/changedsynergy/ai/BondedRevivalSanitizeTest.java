package net.parkabird.changedsynergy.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

class BondedRevivalSanitizeTest {
    @Test
    void stripsTransientFieldsCargoAndStaleFriendlySuitWhileKeepingEmptyInventories() {
        CompoundTag snapshot = new CompoundTag();
        snapshot.putFloat("Health", 0.0F);
        snapshot.putInt("DeathTime", 20);
        ListTag inventory = new ListTag();
        CompoundTag item = new CompoundTag();
        item.putString("id", "minecraft:diamond");
        inventory.add(item);
        snapshot.put("Inventory", inventory);

        CompoundTag forgeData = new CompoundTag();
        forgeData.putString("ChangedSynergyCarriedResource", "minecraft:oak_log");
        forgeData.putString("ChangedSynergyPlayerOutpostCargo", "old");
        CompoundTag social = new CompoundTag();
        social.putBoolean("FriendlySuit", true);
        social.putBoolean("CustomFlag", true);
        forgeData.put("ChangedSynergySocial", social);
        snapshot.put("ForgeData", forgeData);

        BondedRevivalService.sanitizeSnapshot(snapshot);

        assertFalse(snapshot.contains("Health"));
        assertFalse(snapshot.contains("DeathTime"));
        assertTrue(snapshot.contains("Inventory", Tag.TAG_LIST));
        assertEquals(0, snapshot.getList("Inventory", Tag.TAG_COMPOUND).size());
        assertFalse(snapshot.contains("Items"));

        CompoundTag cleanedForge = snapshot.getCompound("ForgeData");
        assertFalse(cleanedForge.contains("ChangedSynergyCarriedResource"));
        assertFalse(cleanedForge.contains("ChangedSynergyPlayerOutpostCargo"));
        CompoundTag cleanedSocial = cleanedForge.getCompound("ChangedSynergySocial");
        assertFalse(cleanedSocial.contains("FriendlySuit"));
        assertTrue(cleanedSocial.getBoolean("CustomFlag"));
    }

    @Test
    void revivalKeepsCuriosStillWornAndDropsTheRest() {
        CompoundTag snapshot = new CompoundTag();
        CompoundTag caps = new CompoundTag();
        CompoundTag worn = new CompoundTag();
        worn.putString("Curios", "ring");
        caps.put("curios:inventory", worn);
        CompoundTag accessories = new CompoundTag();
        accessories.putString("Items", "coat");
        caps.put("changed:accessory_slots", accessories);
        caps.putString("other:memory", "keep");
        snapshot.put("ForgeCaps", caps);
        CompoundTag nativeSlots = new CompoundTag();
        nativeSlots.putString("changed:body", "coat");
        snapshot.put("ChangedAccessorySlots", nativeSlots);

        CompoundTag fresh = new CompoundTag();
        CompoundTag freshCaps = new CompoundTag();
        CompoundTag emptyCurios = new CompoundTag();
        emptyCurios.putString("Curios", "empty");
        freshCaps.put("curios:inventory", emptyCurios);
        fresh.put("ForgeCaps", freshCaps);

        BondedRevivalService.copyWornEquipment(snapshot, fresh);

        CompoundTag result = snapshot.getCompound("ForgeCaps");
        assertEquals("empty", result.getCompound("curios:inventory").getString("Curios"));
        assertFalse(result.contains("changed:accessory_slots"));
        assertEquals("keep", result.getString("other:memory"));
        assertFalse(snapshot.contains("ChangedAccessorySlots"));
    }
}
