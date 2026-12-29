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
import net.parkabird.changedsynergy.ai.CampTemplateCatalog;
import org.junit.jupiter.api.Test;

class NetherHousesCampTest {
    private static final Path DATA = Path.of("src/main/resources/data/changed_synergy");

    @Test
    void netherCampRulesCatalogAndWorldgenFilesMatchContract() throws Exception {
        assertEquals(63, CampPlacementRules.netherAnchorY(64, 0));
        assertTrue(CampPlacementRules.isNetherCamp("inverted_crib"));
        assertTrue(CampPlacementRules.isNetherCamp("changed_synergy:inverted_crib_fd"));
        assertTrue(CampPlacementRules.isWarpedNetherCamp("changed_synergy:inverted_crib"));
        assertFalse(CampPlacementRules.isCrimsonNetherCamp("changed_synergy:inverted_crib"));
        assertTrue(CampPlacementRules.isNetherCamp("crimson_house"));
        assertTrue(CampPlacementRules.isCrimsonNetherCamp("changed_synergy:crimson_house_fd"));
        assertFalse(CampPlacementRules.isWarpedNetherCamp("changed_synergy:crimson_house"));

        assertTrue(CampTemplateCatalog.isSmallCamp("inverted_crib"));
        assertTrue(CampTemplateCatalog.isSmallCamp("inverted_crib_fd"));
        assertTrue(CampTemplateCatalog.isSmallCamp("crimson_house"));
        assertTrue(CampTemplateCatalog.isSmallCamp("crimson_house_fd"));
        assertTrue(CampTemplateCatalog.usesAuthoredStorageLayout("inverted_crib_fd"));
        assertTrue(CampTemplateCatalog.usesAuthoredStorageLayout("crimson_house_fd"));

        String invStruct = Files.readString(DATA.resolve("worldgen/structure/inverted_crib.json"));
        String crimStruct = Files.readString(DATA.resolve("worldgen/structure/crimson_house.json"));
        String setJson = Files.readString(DATA.resolve("worldgen/structure_set/nether_camps.json"));
        String invBiome = Files.readString(DATA.resolve("tags/worldgen/biome/has_structure/inverted_crib.json"));
        String crimBiome = Files.readString(DATA.resolve("tags/worldgen/biome/has_structure/crimson_house.json"));

        assertTrue(invStruct.contains("\"template\": \"changed_synergy:inverted_crib\""));
        assertTrue(invStruct.contains("\"farmersdelight_template\": \"changed_synergy:inverted_crib_fd\""));
        assertTrue(invStruct.contains("\"clearing_radius\": 0"));
        assertTrue(crimStruct.contains("\"template\": \"changed_synergy:crimson_house\""));
        assertTrue(crimStruct.contains("\"farmersdelight_template\": \"changed_synergy:crimson_house_fd\""));
        assertTrue(crimStruct.contains("\"clearing_radius\": 0"));
        assertTrue(setJson.contains("\"changed_synergy:inverted_crib\""));
        assertTrue(setJson.contains("\"changed_synergy:crimson_house\""));
        assertTrue(invBiome.contains("\"minecraft:warped_forest\""));
        assertTrue(crimBiome.contains("\"minecraft:crimson_forest\""));

        // Huge fungus exclusion margin keeps a small 5-block breathing halo clear outside footprintBox().
        assertEquals(5, CampPlacementRules.NETHER_HUGE_FUNGUS_MARGIN);
        assertTrue(CampPlacementRules.isWithinHorizontalMargin(
                105, 64, 100, 100, 60, 100, 116, 79, 116, 5, 4, 8));
        assertTrue(CampPlacementRules.isWithinHorizontalMargin(
                121, 64, 110, 100, 60, 100, 116, 79, 116, 5, 4, 8));
        assertFalse(CampPlacementRules.isWithinHorizontalMargin(
                122, 64, 110, 100, 60, 100, 116, 79, 116, 5, 4, 8));

        String mixinsJson = Files.readString(Path.of("src/main/resources/changed_synergy.mixins.json"));
        assertTrue(mixinsJson.contains("\"StructureHugeFungusExclusionMixin\""));
        String guardSrc = Files.readString(Path.of("src/main/java/net/parkabird/changedsynergy/world/AreaZeroFeatureGuard.java"));
        assertTrue(guardSrc.contains("nether && site.netherCamp()"));
        assertTrue(guardSrc.contains("protectedTemplateVolume()"));

        // Verify _fd templates classify identically to base templates across snowy/shoal/swamp/jungle/nether rules.
        assertTrue(CampPlacementRules.isSnowyCamp("changed_synergy:burrow_fd"));
        assertTrue(CampPlacementRules.isSnowyCamp("changed_synergy:point_prometheus_fd"));
        assertTrue(CampPlacementRules.isSnowyCamp("changed_synergy:area_zero_fd"));
        assertTrue(CampPlacementRules.isShoalCamp("changed_synergy:the_shoal_fd"));
        assertTrue(CampPlacementRules.isSwampCamp("changed_synergy:container_cabins_fd"));
        assertTrue(CampPlacementRules.isJungleCamp("changed_synergy:canopy_village_fd"));

        String spawnMixin = Files.readString(Path.of(
                "src/main/java/net/parkabird/changedsynergy/mixin/SpawnPlacementsDaylightContextMixin.java"));
        assertTrue(spawnMixin.contains("@WrapMethod") && spawnMixin.contains("finally"),
                "SpawnPlacementsDaylightContextMixin must pop ThreadLocal in a finally block");
    }

    @Test
    void netherTemplatesHaveOrganicFootprintsCleanEntitiesAndCuratedStorage() throws Exception {
        for (String name : new String[]{
                "inverted_crib.nbt", "inverted_crib_fd.nbt",
                "crimson_house.nbt", "crimson_house_fd.nbt"}) {
            CompoundTag root = readNbt(DATA.resolve("structures/" + name));
            ListTag palette = root.getList("palette", Tag.TAG_COMPOUND);
            ListTag blocks = root.getList("blocks", Tag.TAG_COMPOUND);
            assertTrue(blocks.size() < 2200, name + " must strip exterior air box, got " + blocks.size());

            int y0Solid = 0;
            int publicStorage = 0;
            int lootContainers = 0;
            boolean fdTemplate = name.endsWith("_fd.nbt");
            for (int i = 0; i < blocks.size(); i++) {
                CompoundTag b = blocks.getCompound(i);
                String blockName = palette.getCompound(b.getInt("state")).getString("Name");
                if (!fdTemplate) {
                    assertFalse(blockName.startsWith("farmersdelight:"), "FD block leaked into " + name + ": " + blockName);
                }
                ListTag pos = b.getList("pos", Tag.TAG_INT);
                if (pos.getInt(1) == 0 && !"minecraft:air".equals(blockName)) {
                    y0Solid++;
                }
                if (b.contains("nbt", Tag.TAG_COMPOUND)) {
                    CompoundTag nbt = b.getCompound("nbt");
                    if (!fdTemplate) {
                        assertFalse(nbt.toString().contains("farmersdelight"), "FD block entity leaked into " + name);
                    }
                    CompoundTag forgeData = nbt.getCompound("ForgeData");
                    if (forgeData.getBoolean("ChangedSynergyPublicStorage")) {
                        assertTrue(forgeData.getBoolean("ChangedSynergyPrivate"), name + " small camp store must be private");
                        assertFalse(nbt.contains("LootTable"), name + " public store must not carry a LootTable");
                        publicStorage++;
                    }
                    if (nbt.contains("LootTable", Tag.TAG_STRING)) {
                        lootContainers++;
                    }
                }
            }
            assertTrue(y0Solid > 90 && y0Solid < 150, name + " expected trimmed organic y=0 footprint, got " + y0Solid);
            assertEquals(1, publicStorage, name + " must have 1 Camp Supplies container");
            assertEquals(2, lootContainers, name + " must have 2 curated loot containers");

            ListTag entities = root.getList("entities", Tag.TAG_COMPOUND);
            assertEquals(2, entities.size(), name + " must contain its biped armor stand and authored Story NPC");
            boolean foundArmorStand = false;
            boolean foundStoryNpc = false;
            boolean crimson = name.startsWith("crimson_house");
            String expectedSpecies = crimson
                    ? "changed_synergy:latex_crimson_cat_female"
                    : "changed_synergy:latex_warped_fox_male";
            String expectedProfile = crimson
                    ? "changed_synergy:crimson_abode_resident"
                    : "changed_synergy:inverted_crib_resident";
            String expectedTemplate = crimson ? "crimson_house" : "inverted_crib";
            for (int i = 0; i < entities.size(); i++) {
                CompoundTag enbt = entities.getCompound(i).getCompound("nbt");
                String str = enbt.toString();
                assertFalse(str.contains("structure_gel"), "Foreign structure_gel tag in " + name);
                assertFalse(str.contains("BalmData"), "Foreign BalmData tag in " + name);
                assertFalse(str.contains("CitadelData"), "Foreign CitadelData tag in " + name);
                assertFalse(str.contains("caelus:"), "Foreign caelus attribute in " + name);
                assertFalse(enbt.contains("UUID"), "Hardcoded UUID must be stripped in " + name);
                assertFalse(enbt.contains("Pos"), "Stale world Pos must be stripped in " + name);
                String id = enbt.getString("id");
                if ("changed:biped_armor_stand".equals(id)) {
                    foundArmorStand = true;
                    if (crimson) {
                        ListTag standArmor = enbt.getList("ArmorItems", Tag.TAG_COMPOUND);
                        assertEquals(4, standArmor.size());
                        assertTrue(standArmor.getCompound(0).isEmpty(), name + " armor stand feet should be empty");
                        assertEquals("minecraft:golden_leggings", standArmor.getCompound(1).getString("id"),
                                name + " upstairs armor stand should hold golden leggings");
                        assertTrue(standArmor.getCompound(2).isEmpty(),
                                name + " upstairs armor stand should not hold golden chestplate (worn by Crimson Hostess)");
                        assertEquals("minecraft:golden_helmet", standArmor.getCompound(3).getString("id"),
                                name + " upstairs armor stand should keep golden helmet");
                    }
                } else if (expectedSpecies.equals(id)) {
                    foundStoryNpc = true;
                    assertTrue(enbt.getBoolean("PersistenceRequired"), name + " Story NPC must persist");
                    CompoundTag fdata = enbt.getCompound("ForgeData");
                    assertTrue(fdata.getBoolean("ChangedSynergyStructureEyesInitialized"),
                            name + " Story NPC must lock authored eyes");
                    assertEquals(expectedProfile, fdata.getCompound("ChangedSynergyStoryNpc").getString("Profile"));
                    CompoundTag resident = fdata.getCompound("ChangedSynergyStructureResident");
                    assertEquals(expectedTemplate, resident.getString("Template"));
                    assertTrue(resident.getBoolean("Character"));
                    assertFalse(resident.getBoolean("Camp"));
                    if (crimson) {
                        ListTag armor = enbt.getList("ArmorItems", Tag.TAG_COMPOUND);
                        assertEquals(4, armor.size());
                        assertEquals("minecraft:golden_chestplate", armor.getCompound(2).getString("id"));
                    }
                }
            }
            assertTrue(foundArmorStand, name + " missing biped armor stand");
            assertTrue(foundStoryNpc, name + " missing authored Story NPC " + expectedSpecies);

            // Verify zero omitted interior cells strictly between structural walls on any floor slice.
            ListTag sizeTag = root.getList("size", Tag.TAG_INT);
            int sx = sizeTag.getInt(0), sy = sizeTag.getInt(1), sz = sizeTag.getInt(2);
            boolean[][][] present = new boolean[sx][sy][sz];
            boolean[][][] solid = new boolean[sx][sy][sz];
            for (int i = 0; i < blocks.size(); i++) {
                CompoundTag b = blocks.getCompound(i);
                ListTag pos = b.getList("pos", Tag.TAG_INT);
                int x = pos.getInt(0), y = pos.getInt(1), z = pos.getInt(2);
                present[x][y][z] = true;
                String blockName = palette.getCompound(b.getInt("state")).getString("Name");
                if (!"minecraft:air".equals(blockName)) {
                    solid[x][y][z] = true;
                }
            }
            for (int y = 1; y < sy; y++) {
                int[] rowMin = new int[sz], rowMax = new int[sz];
                int[] colMin = new int[sx], colMax = new int[sx];
                java.util.Arrays.fill(rowMin, Integer.MAX_VALUE);
                java.util.Arrays.fill(rowMax, Integer.MIN_VALUE);
                java.util.Arrays.fill(colMin, Integer.MAX_VALUE);
                java.util.Arrays.fill(colMax, Integer.MIN_VALUE);
                for (int x = 0; x < sx; x++) {
                    for (int z = 0; z < sz; z++) {
                        if (!solid[x][y][z]) continue;
                        rowMin[z] = Math.min(rowMin[z], x);
                        rowMax[z] = Math.max(rowMax[z], x);
                        colMin[x] = Math.min(colMin[x], z);
                        colMax[x] = Math.max(colMax[x], z);
                    }
                }
                for (int x = 0; x < sx; x++) {
                    for (int z = 0; z < sz; z++) {
                        if (!present[x][y][z]
                                && rowMin[z] < x && x < rowMax[z]
                                && colMin[x] < z && z < colMax[x]) {
                            throw new AssertionError("Omitted interior air cell at (" + x + "," + y + "," + z + ") in " + name);
                        }
                    }
                }
            }
        }
    }

    @Test
    void soulDojoPreservesRoomsGateLootAndEmptySettlementInBothVariants() throws Exception {
        assertTrue(CampPlacementRules.isNetherCamp("changed_synergy:soul_dojo_fd"));
        assertTrue(CampPlacementRules.isSoulDojo("soul_dojo"));
        assertFalse(CampPlacementRules.isSoulDojo("inverted_crib_fd"));
        assertTrue(CampTemplateCatalog.isSmallCamp("soul_dojo_fd"));
        var biomes = Files.readString(DATA.resolve("tags/worldgen/biome/has_structure/soul_dojo.json"));
        var values = com.google.gson.JsonParser.parseString(biomes).getAsJsonObject().getAsJsonArray("values");
        assertEquals(1, values.size());
        assertEquals("minecraft:soul_sand_valley", values.get(0).getAsString());
        assertTrue(Files.readString(DATA.resolve("worldgen/structure_set/nether_camps.json")).contains("changed_synergy:soul_dojo"));
        for (boolean fd : new boolean[]{false, true}) {
            String name = fd ? "soul_dojo_fd" : "soul_dojo";
            CompoundTag root = readNbt(DATA.resolve("structures/" + name + ".nbt"));
            ListTag palette = root.getList("palette", Tag.TAG_COMPOUND);
            ListTag blocks = root.getList("blocks", Tag.TAG_COMPOUND);
            String[][][] cells = new String[18][15][17];
            var loot = new java.util.HashSet<String>();
            for (int i = 0; i < blocks.size(); i++) {
                CompoundTag block = blocks.getCompound(i);
                ListTag pos = block.getList("pos", Tag.TAG_INT);
                String id = palette.getCompound(block.getInt("state")).getString("Name");
                cells[pos.getInt(0)][pos.getInt(1)][pos.getInt(2)] = id;
                var tag = block.getCompound("nbt");
                if (tag.contains("LootTable")) loot.add(tag.getString("LootTable"));
            }
            assertEquals(java.util.Set.of("minecraft:chests/bastion_treasure", "minecraft:chests/bastion_hoglin_stable"), loot);
            assertEquals(fd, root.toString().contains("farmersdelight:"));
            assertTrue(cells[0][0][0] == null && cells[0][14][0] == null, "exterior padding");
            for (int x = 4; x <= 11; x++) for (int z = 3; z <= 13; z++) for (int y = 0; y < 15; y++)
                assertTrue(cells[x][y][z] != null, "missing protected interior cell");
            for (int x = 13; x <= 17; x++) for (int y = 2; y <= 4; y++)
                assertEquals("minecraft:air", cells[x][y][8]);
            for (int y = 3; y <= 6; y++)
                assertEquals(fd ? "farmersdelight:rope" : "minecraft:ladder", cells[5][y][6]);
            for (int x = 13; x <= 15; x++) for (int z : new int[]{3, 4, 5, 11, 12, 13}) {
                assertEquals("minecraft:soul_sand", cells[x][0][z]);
                assertEquals("minecraft:nether_wart", cells[x][1][z]);
            }
            ListTag entities = root.getList("entities", Tag.TAG_COMPOUND);
            assertEquals(2, entities.size());
            assertTrue(entities.toString().contains("minecraft:painting"));
            assertTrue(entities.toString().contains("minecraft:armor_stand"));
            assertTrue(entities.toString().contains("changed:tsc_baton"));
            assertFalse(entities.toString().contains("UUID"));
        }
    }

    private static CompoundTag readNbt(Path path) throws Exception {
        try (InputStream in = Files.newInputStream(path)) {
            return NbtIo.readCompressed(in);
        }
    }
}
