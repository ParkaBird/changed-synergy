package net.parkabird.changedsynergy.origin;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class OriginAuditTest {

    @Test
    void netherScanBandCoversLowerNetherForestsAndStaysBelowBedrockRoof() {
        // Nether generator sea level is 32, minY=0, logicalHeight=128 -> scans y=122 down to y=33.
        int[] band = OriginSpawnSearch.netherScanBand(0, 128, 32);
        assertArrayEquals(new int[]{122, 33}, band);
        assertTrue(band[0] < 127, "Must stay below Nether bedrock roof");
        assertEquals(33, band[1], "Must scan down to y=33 above the y=31 lava sea");
    }

    @Test
    void nativeOriginDataSerializesIdentityMetadataAndNetherHome() {
        UUID id = UUID.randomUUID();
        NativeOriginData data = new NativeOriginData();
        NativeOriginData.Identity original = new NativeOriginData.Identity();
        original.state = "native";
        original.form = "changed_synergy:form_latex_crimson_cat/male";
        original.current = "changed_synergy:form_latex_warped_fox/male";
        original.faction = "light";
        original.region = "crimson_forest";
        original.home = new BlockPos(128, 42, -96);
        original.homeInNether = true;
        original.roleName = "Ember";
        original.globalChat = true;
        data.players.put(id, original);

        CompoundTag saved = data.save(new CompoundTag());
        var list = saved.getList("Players", net.minecraft.nbt.Tag.TAG_COMPOUND);
        assertEquals(1, list.size());
        CompoundTag entry = list.getCompound(0);
        assertEquals(id, entry.getUUID("Id"));
        assertEquals("native", entry.getString("State"));
        assertEquals(original.form, entry.getString("Form"));
        assertEquals(original.current, entry.getString("Current"));
        assertEquals("light", entry.getString("Faction"));
        assertEquals("crimson_forest", entry.getString("Region"));
        assertEquals(original.home, BlockPos.of(entry.getLong("Home")));
        assertTrue(entry.getBoolean("HomeInNether"));
        assertEquals("Ember", entry.getString("RoleName"));
        assertTrue(entry.getBoolean("GlobalChat"));
    }

    @Test
    void originServiceGuardsDisconnectReopenAndOverworldRespawn() throws Exception {
        String searchSrc = Files.readString(Path.of("src/main/java/net/parkabird/changedsynergy/origin/OriginSpawnSearch.java"));
        assertTrue(searchSrc.contains("dimensionSeaLevel(level)"), "Must use ChunkGenerator sea level, not Level.getSeaLevel()");
        assertFalse(searchSrc.contains("level.getSeaLevel()"), "Must not use hardcoded Level.getSeaLevel() (63)");

        String serviceSrc = Files.readString(Path.of("src/main/java/net/parkabird/changedsynergy/origin/NativeOriginService.java"));
        assertTrue(serviceSrc.contains("player.hasDisconnected()"), "continueLogin must reject disconnected players");
        assertTrue(serviceSrc.contains("membership.remove(\"ReversibleForm\")"), "Committing origin must clear ReversibleForm");
        assertTrue(serviceSrc.contains("scheduleReturnHome(player, identity, overworld)"), "Overworld bedless respawn must async-load unloaded homes");
        assertTrue(serviceSrc.contains("identity.homeInNether = player.level().dimension() == Level.NETHER"),
                "adoptNativeBody must preserve Nether home coordinates");
    }
}
