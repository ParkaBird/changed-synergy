package net.parkabird.changedsynergy.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.material.MapColor;
import org.junit.jupiter.api.Test;

class AreaZeroLogoMapArtTest {
    @Test
    void bakedResourceHasValidTransparentAndConcretePixels() {
        byte[] raw = AreaZeroLogoMapArt.loadRawIndices();
        assertNotNull(raw);
        assertEquals(AreaZeroLogoMapArt.FULL_SIZE * AreaZeroLogoMapArt.FULL_SIZE, raw.length);

        int transparent = 0;
        int opaque = 0;
        for (byte index : raw) {
            assertTrue(index >= 0 && index <= 4, "Unexpected palette index: " + index);
            if (index == 0) {
                transparent++;
            } else {
                opaque++;
            }
        }
        assertEquals(129872, transparent);
        assertEquals(132272, opaque);

        byte black = MapColor.COLOR_BLACK.getPackedId(MapColor.Brightness.NORMAL);
        byte gray = MapColor.COLOR_GRAY.getPackedId(MapColor.Brightness.NORMAL);
        byte lightGray = MapColor.COLOR_LIGHT_GRAY.getPackedId(MapColor.Brightness.NORMAL);
        byte white = MapColor.SNOW.getPackedId(MapColor.Brightness.NORMAL);

        int totalTileOpaque = 0;
        for (int tile = 0; tile < AreaZeroLogoMapArt.TILE_COUNT; tile++) {
            byte[] colors = AreaZeroLogoMapArt.buildTileColors(raw, tile);
            assertEquals(AreaZeroLogoMapArt.MAP_SIZE * AreaZeroLogoMapArt.MAP_SIZE, colors.length);
            for (byte color : colors) {
                if (color == 0) {
                    assertEquals(0, MapColor.getColorFromPackedId(color & 0xFF));
                } else {
                    assertTrue(color == black || color == gray || color == lightGray || color == white,
                            "Unexpected map color byte: " + (color & 0xFF));
                    totalTileOpaque++;
                }
            }
        }
        assertEquals(opaque, totalTileOpaque);
    }

    @Test
    void mapIdStorePersistsAllSixteenTilesAcrossSaveAndLoad() {
        AreaZeroLogoMapArt.MapIdStore original = new AreaZeroLogoMapArt.MapIdStore();
        for (int tile = 0; tile < AreaZeroLogoMapArt.TILE_COUNT; tile++) {
            original.setMapId(tile, 100 + tile);
        }

        CompoundTag saved = original.save(new CompoundTag());
        AreaZeroLogoMapArt.MapIdStore reloaded = AreaZeroLogoMapArt.MapIdStore.load(saved);
        for (int tile = 0; tile < AreaZeroLogoMapArt.TILE_COUNT; tile++) {
            assertEquals(100 + tile, reloaded.mapId(tile));
        }
    }

    @Test
    void areaZeroTemplatesReplaceLibraryPaintingWithSixteenLogoFrames() throws Exception {
        Map<Integer, int[]> expectedPositions = new HashMap<>();
        for (int row = 0; row < AreaZeroLogoMapArt.GRID_SIZE; row++) {
            for (int col = 0; col < AreaZeroLogoMapArt.GRID_SIZE; col++) {
                expectedPositions.put(row * AreaZeroLogoMapArt.GRID_SIZE + col,
                        new int[]{36 - col, 44 - row, 72});
            }
        }

        for (String name : new String[]{"area_zero.nbt", "area_zero_fd.nbt"}) {
            Path path = Path.of("src/main/resources/data/changed_synergy/structures", name);
            CompoundTag root;
            try (var in = Files.newInputStream(path)) {
                root = NbtIo.readCompressed(in);
            }
            ListTag entities = root.getList("entities", Tag.TAG_COMPOUND);
            Map<Integer, CompoundTag> found = new HashMap<>();
            boolean otherSharksGazePresent = false;
            for (int i = 0; i < entities.size(); i++) {
                CompoundTag entry = entities.getCompound(i);
                CompoundTag nbt = entry.getCompound("nbt");
                if ("minecraft:painting".equals(nbt.getString("id"))
                        && "changed:sharks_gaze".equals(nbt.getString("variant"))) {
                    assertFalse(nbt.getInt("TileX") == 35 && nbt.getInt("TileY") == 42 && nbt.getInt("TileZ") == 72,
                            "Library sharks_gaze painting should be removed in " + name);
                    if (nbt.getInt("TileX") == 12 && nbt.getInt("TileY") == 18 && nbt.getInt("TileZ") == 72) {
                        otherSharksGazePresent = true;
                    }
                }
                CompoundTag forgeData = nbt.getCompound("ForgeData");
                if (!forgeData.contains(AreaZeroLogoMapArt.PENDING_TILE_TAG, Tag.TAG_ANY_NUMERIC)) {
                    continue;
                }
                int tile = forgeData.getInt(AreaZeroLogoMapArt.PENDING_TILE_TAG);
                assertFalse(found.containsKey(tile), "Duplicate logo tile " + tile + " in " + name);
                found.put(tile, entry);

                assertEquals("minecraft:item_frame", nbt.getString("id"));
                assertEquals((byte) 2, nbt.getByte("Facing"));
                assertEquals((byte) 1, nbt.getByte("Invisible"));
                assertEquals((byte) 0, nbt.getByte("Fixed"));
                assertEquals((byte) 0, nbt.getByte("Invulnerable"));
                assertEquals((byte) 0, nbt.getByte("ItemRotation"));

                int[] expected = expectedPositions.get(tile);
                assertNotNull(expected);
                ListTag blockPos = entry.getList("blockPos", Tag.TAG_INT);
                assertEquals(expected[0], blockPos.getInt(0));
                assertEquals(expected[1], blockPos.getInt(1));
                assertEquals(expected[2], blockPos.getInt(2));
                assertEquals(expected[0], nbt.getInt("TileX"));
                assertEquals(expected[1], nbt.getInt("TileY"));
                assertEquals(expected[2], nbt.getInt("TileZ"));
            }
            assertEquals(16, found.size(), "Expected 16 library logo frames in " + name);
            assertTrue(otherSharksGazePresent, "Lower sharks_gaze painting should stay untouched in " + name);
        }
    }
}
