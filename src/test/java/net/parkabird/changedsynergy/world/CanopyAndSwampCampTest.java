package net.parkabird.changedsynergy.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

class CanopyAndSwampCampTest {
    private static final Path DATA = Path.of("src/main/resources/data/changed_synergy");

    @Test
    void swampElevationSitsFlushAndMarshCabinUsesSingleChunkPlacement() throws Exception {
        assertEquals(62, CampPlacementRules.swampAnchorY(63, 63, 0));
        assertEquals(63, CampPlacementRules.swampAnchorY(64, 63, 0));
        assertTrue(CampPlacementRules.usesSwampGridRetry("container_cabins"));
        assertTrue(CampPlacementRules.usesSwampGridRetry("container_cabins_fd"));
        assertFalse(CampPlacementRules.usesSwampGridRetry("marsh_cabin"));

        String containerJson = Files.readString(DATA.resolve("worldgen/structure/container_cabins.json"));
        String marshJson = Files.readString(DATA.resolve("worldgen/structure/marsh_cabin.json"));
        String swampSetJson = Files.readString(DATA.resolve("worldgen/structure_set/swamp_camps.json"));
        assertTrue(containerJson.contains("\"clearing_radius\": 0"));
        assertTrue(marshJson.contains("\"clearing_radius\": 0"));
        assertTrue(swampSetJson.contains("\"spacing\": 34"));
        assertTrue(swampSetJson.contains("\"separation\": 12"));
    }

    @Test
    void jungleAnchorSeatsCanopyVillageOnSurfaceAndWorldgenFilesExist() throws Exception {
        assertEquals(72, CampPlacementRules.jungleAnchorY(70, 72, 0));
        assertEquals(74, CampPlacementRules.jungleAnchorY(74, 71, 0));

        String structJson = Files.readString(DATA.resolve("worldgen/structure/canopy_village.json"));
        String setJson = Files.readString(DATA.resolve("worldgen/structure_set/canopy_village.json"));
        String biomeTag = Files.readString(DATA.resolve("tags/worldgen/biome/has_structure/canopy_village.json"));
        assertTrue(structJson.contains("\"template\": \"changed_synergy:canopy_village\""));
        assertTrue(structJson.contains("\"farmersdelight_template\": \"changed_synergy:canopy_village_fd\""));
        assertTrue(structJson.contains("\"clearing_radius\": 0"));
        assertTrue(setJson.contains("\"spacing\": 40"));
        assertTrue(biomeTag.contains("\"minecraft:jungle\""));
        assertTrue(biomeTag.contains("\"minecraft:bamboo_jungle\""));

        assertTrue(Files.exists(DATA.resolve("loot_tables/chests/canopy_village_pantry.json")));
        assertTrue(Files.exists(DATA.resolve("loot_tables/chests/canopy_village_supplies.json")));
        assertTrue(Files.exists(DATA.resolve("loot_tables/chests/canopy_village_cache.json")));
    }

    @Test
    void canopyVillageTemplatesHavePublicStorageCuratedLootAndNoExteriorAirBox() throws Exception {
        for (String name : new String[]{"canopy_village.nbt", "canopy_village_fd.nbt"}) {
            CompoundTag root = readNbt(DATA.resolve("structures/" + name));
            ListTag palette = root.getList("palette", Tag.TAG_COMPOUND);
            ListTag blocks = root.getList("blocks", Tag.TAG_COMPOUND);
            assertTrue(blocks.size() < 20_000, name + " must omit exterior air blocks");

            int publicStorage = 0;
            int lootContainers = 0;
            for (int i = 0; i < blocks.size(); i++) {
                CompoundTag block = blocks.getCompound(i);
                String blockName = palette.getCompound(block.getInt("state")).getString("Name");
                if (name.equals("canopy_village.nbt")) {
                    assertFalse(blockName.startsWith("farmersdelight:"), "FD block leaked into base template: " + blockName);
                }
                ListTag pos = block.getList("pos", Tag.TAG_INT);
                if (pos.getInt(1) <= 1) {
                    assertFalse("minecraft:grass".equals(blockName) || "minecraft:tall_grass".equals(blockName),
                            "Wild flat-ground grass must be stripped from " + name);
                }
                if ("minecraft:chest".equals(blockName) || "minecraft:barrel".equals(blockName)) {
                    boolean reserve = (pos.getInt(0) == 33 || pos.getInt(0) == 34)
                            && pos.getInt(1) == 31 && pos.getInt(2) == 25;
                    CompoundTag flags = block.getCompound("nbt").getCompound("ForgeData");
                    assertEquals(reserve, flags.getBoolean("ChangedSynergyPublicStorage"), name + " " + pos);
                    assertEquals(!reserve, flags.getBoolean("ChangedSynergyPrivate"), name + " " + pos);
                }
                if (block.contains("nbt", Tag.TAG_COMPOUND)) {
                    CompoundTag nbt = block.getCompound("nbt");
                    if (nbt.contains("ForgeData", Tag.TAG_COMPOUND)
                            && nbt.getCompound("ForgeData").getBoolean("ChangedSynergyPublicStorage")) {
                        publicStorage++;
                    }
                    if (nbt.contains("LootTable", Tag.TAG_STRING)) {
                        String loot = nbt.getString("LootTable");
                        assertTrue(loot.startsWith("changed_synergy:chests/canopy_village_"),
                                "Unexpected loot table in " + name + ": " + loot);
                        lootContainers++;
                    }
                }
            }
            assertEquals(2, publicStorage, name + " must have campfire-side Community Supplies double chest");
            assertEquals(9, lootContainers, name + " must have 9 curated loot containers");

            int displays = 0;
            ListTag entities = root.getList("entities", Tag.TAG_COMPOUND);
            for (int i = 0; i < entities.size(); i++) {
                String str = entities.getCompound(i).toString();
                assertFalse(str.contains("structure_gel"), "Foreign structure_gel tag in " + name);
                assertFalse(str.contains("BalmData"), "Foreign BalmData tag in " + name);
                assertFalse(str.contains("CitadelData"), "Foreign CitadelData tag in " + name);
                CompoundTag stand = entities.getCompound(i).getCompound("nbt");
                if (!"changed:biped_armor_stand".equals(stand.getString("id"))) continue;
                displays++;
                assertTrue(stand.getBoolean("Invulnerable"));
                assertEquals(4144959, stand.getInt("DisabledSlots"));
                assertTrue(stand.getCompound("ForgeData").getBoolean("ChangedSynergyDisplayOnly"));
                CompoundTag body = stand.getCompound("ChangedAccessorySlots").getCompound("changed:body");
                assertEquals("changed_synergy:ranger_outfit", body.getString("id"));
                assertEquals(1, body.getByte("Count"));
            }
            assertEquals(1, displays, name);
        }
    }

    @Test
    void swampTemplatesHaveTrimmedOrganicFootprints() throws Exception {
        for (String name : new String[]{"container_cabins.nbt", "container_cabins_fd.nbt"}) {
            int y0 = countGroundCells(readNbt(DATA.resolve("structures/" + name)));
            assertTrue(y0 > 200 && y0 < 260, name + " expected trimmed y=0 footprint, got " + y0);
        }
        CompoundTag marsh = readNbt(DATA.resolve("structures/marsh_cabin.nbt"));
        int marshY0 = countGroundCells(marsh);
        assertTrue(marshY0 > 80 && marshY0 < 120, "marsh_cabin expected trimmed y=0 footprint, got " + marshY0);

        ListTag palette = marsh.getList("palette", Tag.TAG_COMPOUND);
        ListTag blocks = marsh.getList("blocks", Tag.TAG_COMPOUND);
        int publicStorage = 0;
        boolean indoorStorageFound = false;
        boolean waterTowerBarrelFound = false;
        boolean pantryLootFound = false;
        boolean suppliesLootFound = false;
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag b = blocks.getCompound(i);
            String blockName = palette.getCompound(b.getInt("state")).getString("Name");
            ListTag pos = b.getList("pos", Tag.TAG_INT);
            int x = pos.getInt(0), y = pos.getInt(1), z = pos.getInt(2);
            if (x == 4 && y == 1 && z == 15 && "minecraft:barrel".equals(blockName)) {
                waterTowerBarrelFound = true;
            }
            if (!b.contains("nbt", Tag.TAG_COMPOUND)) continue;
            CompoundTag nbt = b.getCompound("nbt");
            CompoundTag forgeData = nbt.getCompound("ForgeData");
            if (forgeData.getBoolean("ChangedSynergyPublicStorage")) {
                publicStorage++;
                if (x == 4 && y == 1 && z == 11 && "minecraft:barrel".equals(blockName)
                        && forgeData.getBoolean("ChangedSynergyPrivate")
                        && !nbt.contains("LootTable")) {
                    indoorStorageFound = true;
                }
            }
            String loot = nbt.getString("LootTable");
            if ("changed_synergy:chests/marsh_cabin_pantry".equals(loot)) pantryLootFound = true;
            if ("changed_synergy:chests/marsh_cabin_supplies".equals(loot)) suppliesLootFound = true;
        }
        assertEquals(1, publicStorage, "marsh_cabin must have exactly one small-camp public storage barrel");
        assertTrue(indoorStorageFound, "marsh_cabin indoor barrel (4,1,11) must be the Camp Supplies storage");
        assertFalse(waterTowerBarrelFound, "marsh_cabin water-tower-side barrel (4,1,15) must be removed");
        assertTrue(pantryLootFound && suppliesLootFound, "marsh_cabin must retain both pantry and supplies loot tables");
    }

    private static int countGroundCells(CompoundTag root) {
        ListTag palette = root.getList("palette", Tag.TAG_COMPOUND);
        ListTag blocks = root.getList("blocks", Tag.TAG_COMPOUND);
        int count = 0;
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag b = blocks.getCompound(i);
            if (b.getList("pos", Tag.TAG_INT).getInt(1) != 0) continue;
            String name = palette.getCompound(b.getInt("state")).getString("Name");
            if (!"minecraft:air".equals(name) && !"minecraft:structure_void".equals(name)) {
                count++;
            }
        }
        return count;
    }

    private static CompoundTag readNbt(Path path) throws Exception {
        try (InputStream in = Files.newInputStream(path)) {
            return NbtIo.readCompressed(in);
        }
    }
}
