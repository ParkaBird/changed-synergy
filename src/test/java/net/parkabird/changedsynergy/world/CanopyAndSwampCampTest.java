package net.parkabird.changedsynergy.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    void canopyDecksStopBambooWithoutBlockingTheSpaceBelow() throws Exception {
        assertFalse(CampPlacementRules.protectCanopyBlock("minecraft:bamboo"));
        assertFalse(CampPlacementRules.protectCanopyBlock("minecraft:bamboo_sapling"));
        assertTrue(CampPlacementRules.protectCanopyBlock("minecraft:bamboo_block"));
        for (String name : List.of("canopy_village.nbt", "canopy_village_fd.nbt")) {
            var root = readNbt(DATA.resolve("structures/" + name));
            var palette = root.getList("palette", Tag.TAG_COMPOUND);
            var cells = new HashMap<List<Integer>, CompoundTag>();
            for (var entry : root.getList("blocks", Tag.TAG_COMPOUND)) {
                var block = (CompoundTag) entry;
                var p = block.getList("pos", Tag.TAG_INT);
                cells.put(List.of(p.getInt(0), p.getInt(1), p.getInt(2)), palette.getCompound(block.getInt("state")));
            }
            var floor = cells.get(List.of(9, 9, 10));
            assertEquals("minecraft:jungle_slab", floor.getString("Name"));
            assertTrue(CampPlacementRules.protectCanopyBlock(floor.getString("Name")));
            for (int y = 4; y < 9; y++) {
                var below = cells.get(List.of(9, y, 10));
                assertTrue(below == null || !CampPlacementRules.protectCanopyBlock(below.getString("Name")));
            }
            var bridge = cells.get(List.of(18, 22, 36));
            assertEquals("minecraft:bamboo_slab", bridge.getString("Name"));
            assertEquals("top", bridge.getCompound("Properties").getString("type"));
            assertTrue(CampPlacementRules.protectCanopyBlock(bridge.getString("Name")));
            for (int y = 23; y <= 24; y++) assertEquals("minecraft:air", cells.get(List.of(18, y, 36)).getString("Name"));
        }
    }

    @Test
    void canopyVillagePlacesOnlyTheRangerInUniformAndFiveUnclothedResidents() throws Exception {
        var homes = Map.of(
                "changed_synergy:latex_muntjac_male", List.of(12, 35, 21),
                "changed:latex_red_panda", List.of(31, 31, 22),
                "changed:latex_mimic_plant", List.of(33, 27, 30),
                "changed:latex_watermelon_cat", List.of(10, 10, 6),
                "changed_synergy:latex_dragonfly_male", List.of(18, 23, 36),
                "changed_synergy:latex_muntjac_female", List.of(25, 11, 25));
        for (String name : List.of("canopy_village.nbt", "canopy_village_fd.nbt")) {
            var root = readNbt(DATA.resolve("structures/" + name));
            var remaining = new HashMap<>(homes);
            for (var value : root.getList("entities", Tag.TAG_COMPOUND)) {
                var entity = (CompoundTag) value;
                var tag = entity.getCompound("nbt");
                String id = tag.getString("id");
                if (id.equals("minecraft:painting") || id.equals("changed:biped_armor_stand")) continue;
                var pos = entity.getList("blockPos", Tag.TAG_INT);
                assertEquals(List.of(pos.getInt(0), pos.getInt(1), pos.getInt(2)), remaining.remove(id), name + " " + id);
                var resident = tag.getCompound("ForgeData").getCompound("ChangedSynergyStructureResident");
                assertEquals("canopy_village", resident.getString("Template"));
                assertEquals(root.get("size"), resident.get("Size"));
                assertEquals(entity.get("pos"), resident.get("LocalPos"));
                assertEquals(entity.get("pos"), tag.get("Pos"));
                assertEquals(tag.getList("Rotation", Tag.TAG_FLOAT).getFloat(0), resident.getFloat("Yaw"));
                assertTrue(tag.getBoolean("PersistenceRequired") && resident.getBoolean("Camp"));
                boolean chief = id.equals("changed_synergy:latex_muntjac_male");
                assertEquals(chief, resident.getBoolean("Character"));
                assertEquals(!chief, tag.getCompound("ForgeData").getBoolean("ChangedSynergyRandomStructureEyes"));
                assertEquals(chief ? "changed_synergy:ranger_outfit" : "", resident.getString("Outfit"));
                assertFalse(resident.contains("OutfitChance"));
                assertFalse(tag.contains("ChangedAccessorySlots"));
            }
            assertTrue(remaining.isEmpty(), name + " missing " + remaining.keySet());
        }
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
            int logs = 0;
            int receipts = 0;
            for (int i = 0; i < blocks.size(); i++) {
                CompoundTag block = blocks.getCompound(i);
                String blockName = palette.getCompound(block.getInt("state")).getString("Name");
                if (name.equals("canopy_village.nbt")) {
                    assertFalse(blockName.startsWith("farmersdelight:"), "FD block leaked into base template: " + blockName);
                }
                ListTag pos = block.getList("pos", Tag.TAG_INT);
                String text = block.getCompound("nbt").getString("Text");
                if (text.startsWith("CANOPY PATROL LOG — ENTRY 412")) {
                    assertEquals("changed:clipboard", blockName);
                    assertTrue(text.endsWith("black coffee, though."));
                    logs++;
                }
                if (text.startsWith("CAVE TAILOR CUSTOM ORDER — PAID IN FULL")) {
                    assertEquals("changed:note", blockName);
                    assertEquals(List.of(18, 36, 20), List.of(pos.getInt(0), pos.getInt(1), pos.getInt(2)));
                    assertTrue(text.endsWith("DO NOT LET HIM UP THE BRIDGE."));
                    receipts++;
                }
                if (pos.getInt(1) <= 1) {
                    assertFalse("minecraft:grass".equals(blockName) || "minecraft:tall_grass".equals(blockName),
                            "Wild flat-ground grass must be stripped from " + name);
                }
                if ("minecraft:chest".equals(blockName) || "minecraft:barrel".equals(blockName)) {
                    int x = pos.getInt(0), y = pos.getInt(1), z = pos.getInt(2);
                    boolean reserve = (x == 33 || x == 34) && y == 31 && z == 25;
                    boolean lootChest = y == 10 && (x == 6 && (z == 6 || z == 7) || x == 13 && z == 9);
                    if (lootChest) {
                        assertEquals("minecraft:chest", blockName);
                        assertFalse(block.getCompound("nbt").contains("CustomName"));
                        assertFalse(block.getCompound("nbt").getCompound("ForgeData").contains("ChangedSynergyStructureStorage"));
                    }
                    if (x == 13 && y == 10 && z == 9) {
                        assertEquals("changed_synergy:chests/canopy_village_supplies",
                                block.getCompound("nbt").getString("LootTable"));
                    }
                    if (x == 6 && y == 10 && z == 6) {
                        assertEquals("changed_synergy:chests/canopy_village_pantry",
                                block.getCompound("nbt").getString("LootTable"));
                    }
                    CompoundTag flags = block.getCompound("nbt").getCompound("ForgeData");
                    assertEquals(reserve, flags.getBoolean("ChangedSynergyPublicStorage"), name + " " + pos);
                    assertEquals(!reserve && !lootChest, flags.getBoolean("ChangedSynergyPrivate"), name + " " + pos);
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
            assertEquals(2, publicStorage, name + " shares only the two halves of the campfire chest");
            assertEquals(10, lootContainers, name + " must have 10 curated loot containers");
            assertEquals(1, logs, name);
            assertEquals(1, receipts, name);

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
