package net.parkabird.changedsynergy.world;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.zip.GZIPInputStream;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Allocates and binds the 4x4 transparent-background Area Zero wall logo maps.
 * Each world allocates sixteen locked vanilla map IDs on demand so multiple Area Zero
 * instances share the same IDs without colliding with player-created maps.
 */
public final class AreaZeroLogoMapArt {
    private static final Logger LOGGER = LoggerFactory.getLogger(AreaZeroLogoMapArt.class);

    public static final String PENDING_TILE_TAG = "ChangedSynergyAreaZeroLogoTile";
    public static final String BOUND_TAG = "ChangedSynergyAreaZeroLogoBound";
    public static final int GRID_SIZE = 4;
    public static final int TILE_COUNT = GRID_SIZE * GRID_SIZE;
    public static final int MAP_SIZE = 128;
    public static final int FULL_SIZE = MAP_SIZE * GRID_SIZE;
    static final String RESOURCE_PATH = "/data/changed_synergy/map_art/area_zero_logo.bin.gz";
    private static final String DATA_NAME = "changed_synergy_area_zero_logo_4x4";

    @Nullable
    private static volatile byte[] cachedRawIndices;

    private AreaZeroLogoMapArt() {
    }

    /** Binds a freshly spawned Area Zero logo item frame to its world map tile once. */
    public static void bindIfPending(ItemFrame frame) {
        if (!(frame.level() instanceof ServerLevel level)) {
            return;
        }
        CompoundTag persistent = frame.getPersistentData();
        if (!persistent.contains(PENDING_TILE_TAG, Tag.TAG_ANY_NUMERIC)) {
            return;
        }
        int tile = persistent.getInt(PENDING_TILE_TAG);
        persistent.remove(PENDING_TILE_TAG);
        if (tile < 0 || tile >= TILE_COUNT) {
            return;
        }
        int mapId = ensureTileMapId(level, tile);
        if (mapId < 0) {
            return;
        }
        ItemStack mapStack = new ItemStack(Items.FILLED_MAP);
        mapStack.getOrCreateTag().putInt("map", mapId);
        frame.setInvisible(true);
        frame.setItem(mapStack, false);
        if (frame.getRotation() != 0) {
            frame.setRotation(0);
        }
        persistent.putBoolean(BOUND_TAG, true);
    }

    public static int ensureTileMapId(ServerLevel level, int tile) {
        if (tile < 0 || tile >= TILE_COUNT) {
            return -1;
        }
        byte[] colors = tileColors(tile);
        if (colors == null) {
            return -1;
        }
        ServerLevel overworld = level.getServer().overworld();
        MapIdStore store = MapIdStore.get(overworld);
        int id = store.mapId(tile);
        if (id < 0) {
            id = overworld.getFreeMapId();
            store.setMapId(tile, id);
        }
        String key = MapItem.makeKey(id);
        if (overworld.getMapData(key) == null) {
            MapItemSavedData fresh = MapItemSavedData.createFresh(
                    0.0D, 0.0D, (byte) 0, false, false, Level.OVERWORLD);
            System.arraycopy(colors, 0, fresh.colors, 0, colors.length);
            MapItemSavedData locked = fresh.locked();
            System.arraycopy(colors, 0, locked.colors, 0, colors.length);
            locked.setDirty();
            overworld.setMapData(key, locked);
        }
        return id;
    }

    @Nullable
    static byte[] tileColors(int tile) {
        byte[] raw = loadRawIndices();
        return raw == null ? null : buildTileColors(raw, tile);
    }

    @Nullable
    static byte[] loadRawIndices() {
        byte[] existing = cachedRawIndices;
        if (existing != null) {
            return existing;
        }
        synchronized (AreaZeroLogoMapArt.class) {
            if (cachedRawIndices != null) {
                return cachedRawIndices;
            }
            try (InputStream stream = AreaZeroLogoMapArt.class.getResourceAsStream(RESOURCE_PATH)) {
                if (stream == null) {
                    LOGGER.error("Missing Area Zero logo map art resource: {}", RESOURCE_PATH);
                    return null;
                }
                try (GZIPInputStream gzip = new GZIPInputStream(stream)) {
                    byte[] raw = gzip.readAllBytes();
                    if (raw.length != FULL_SIZE * FULL_SIZE) {
                        LOGGER.error("Invalid Area Zero logo map art byte count: {} (expected {})",
                                raw.length, FULL_SIZE * FULL_SIZE);
                        return null;
                    }
                    cachedRawIndices = raw;
                    return raw;
                }
            } catch (IOException exc) {
                LOGGER.error("Failed to read Area Zero logo map art resource {}", RESOURCE_PATH, exc);
                return null;
            }
        }
    }

    static byte[] buildTileColors(byte[] rawIndices, int tile) {
        if (rawIndices.length != FULL_SIZE * FULL_SIZE) {
            throw new IllegalArgumentException("Expected " + (FULL_SIZE * FULL_SIZE) + " palette indices");
        }
        if (tile < 0 || tile >= TILE_COUNT) {
            throw new IllegalArgumentException("Invalid tile index: " + tile);
        }
        int col = tile % GRID_SIZE;
        int row = tile / GRID_SIZE;
        byte[] colors = new byte[MAP_SIZE * MAP_SIZE];
        int xOffset = col * MAP_SIZE;
        int zOffset = row * MAP_SIZE;
        for (int z = 0; z < MAP_SIZE; z++) {
            int srcRow = (zOffset + z) * FULL_SIZE + xOffset;
            int dstRow = z * MAP_SIZE;
            for (int x = 0; x < MAP_SIZE; x++) {
                colors[dstRow + x] = paletteIndexToMapColor(rawIndices[srcRow + x]);
            }
        }
        return colors;
    }

    static byte paletteIndexToMapColor(byte paletteIndex) {
        return switch (paletteIndex) {
            case 1 -> MapColor.COLOR_BLACK.getPackedId(MapColor.Brightness.NORMAL);
            case 2 -> MapColor.COLOR_GRAY.getPackedId(MapColor.Brightness.NORMAL);
            case 3 -> MapColor.COLOR_LIGHT_GRAY.getPackedId(MapColor.Brightness.NORMAL);
            case 4 -> MapColor.SNOW.getPackedId(MapColor.Brightness.NORMAL);
            default -> 0;
        };
    }

    static final class MapIdStore extends SavedData {
        private static final String KEY_IDS = "TileMapIds";
        private final int[] ids = new int[TILE_COUNT];

        MapIdStore() {
            Arrays.fill(ids, -1);
        }

        static MapIdStore get(ServerLevel overworld) {
            return overworld.getDataStorage().computeIfAbsent(MapIdStore::load, MapIdStore::new, DATA_NAME);
        }

        static MapIdStore load(CompoundTag tag) {
            MapIdStore store = new MapIdStore();
            int[] loaded = tag.getIntArray(KEY_IDS);
            for (int i = 0; i < Math.min(store.ids.length, loaded.length); i++) {
                store.ids[i] = loaded[i];
            }
            return store;
        }

        int mapId(int tile) {
            return tile >= 0 && tile < ids.length ? ids[tile] : -1;
        }

        void setMapId(int tile, int mapId) {
            if (tile < 0 || tile >= ids.length || ids[tile] == mapId) {
                return;
            }
            ids[tile] = mapId;
            setDirty();
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putIntArray(KEY_IDS, Arrays.copyOf(ids, ids.length));
            return tag;
        }
    }
}
