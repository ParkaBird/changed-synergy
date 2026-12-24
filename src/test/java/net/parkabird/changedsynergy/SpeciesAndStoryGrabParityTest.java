package net.parkabird.changedsynergy;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;
import net.parkabird.changedsynergy.network.FriendlySocialHugState;
import net.parkabird.changedsynergy.network.FriendlySocialHugSyncPacket;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class SpeciesAndStoryGrabParityTest {
    private static final Path DATA = Path.of("src/main/resources/data");

    @AfterEach
    void clearHugState() {
        FriendlySocialHugState.clear();
    }

    @Test
    void everySynergyLatexHasLootTableAccessoriesAndCuriosParity() throws Exception {
        Set<String> allLatexes = readStringSet(DATA.resolve("changed/tags/entity_types/latexes.json"), "values");
        assertEquals(33, allLatexes.size(), "Expected all 33 Synergy latex entity types");

        Set<String> nativeClothing = readStringSet(DATA.resolve("changed_synergy/curios/entities/native_clothing.json"), "entities");
        Set<String> socialCreatures = readStringSet(DATA.resolve("changed_synergy/curios/entities/social_creatures.json"), "entities");
        Set<String> socialSuperb = readStringSet(DATA.resolve("changed_synergy/curios/entities/social_creatures_superbwarfare.json"), "entities");

        for (String entityId : allLatexes) {
            assertTrue(entityId.startsWith("changed_synergy:"), entityId);
            String shortId = entityId.substring("changed_synergy:".length());

            Path lootPath = DATA.resolve("changed_synergy/loot_tables/entities/" + shortId + ".json");
            assertTrue(Files.isRegularFile(lootPath), "Missing entity loot table: " + lootPath);
            JsonObject loot = JsonParser.parseString(Files.readString(lootPath)).getAsJsonObject();
            assertEquals("minecraft:entity", loot.get("type").getAsString(), shortId);
            JsonArray pools = loot.getAsJsonArray("pools");
            assertNotNull(pools, shortId);
            assertTrue(pools.size() >= 2, shortId + " should have both species drops and latex base drops");

            Path accPath = DATA.resolve("changed_synergy/accessories/entities/" + shortId + ".json");
            assertTrue(Files.isRegularFile(accPath), "Missing accessories entity definition: " + accPath);

            assertTrue(nativeClothing.contains(entityId), "Missing from native_clothing.json: " + entityId);
            assertTrue(socialCreatures.contains(entityId), "Missing from social_creatures.json: " + entityId);
            assertTrue(socialSuperb.contains(entityId), "Missing from social_creatures_superbwarfare.json: " + entityId);
        }

        // Nether species must drop Nether materials, never inherited Overworld drops.
        for (String cat : List.of("latex_crimson_cat_male", "latex_crimson_cat_female")) {
            String json = Files.readString(DATA.resolve("changed_synergy/loot_tables/entities/" + cat + ".json"));
            assertTrue(json.contains("minecraft:crimson_fungus"), cat);
            assertTrue(json.contains("minecraft:weeping_vines"), cat);
            assertTrue(json.contains("minecraft:gold_nugget"), cat);
            assertFalse(json.contains("latex_snow_leopard"), cat);
        }
        for (String fox : List.of("latex_warped_fox_male", "latex_warped_fox_female")) {
            String json = Files.readString(DATA.resolve("changed_synergy/loot_tables/entities/" + fox + ".json"));
            assertTrue(json.contains("minecraft:warped_fungus"), fox);
            assertTrue(json.contains("minecraft:twisting_vines"), fox);
            assertTrue(json.contains("minecraft:nether_wart"), fox);
            assertFalse(json.contains("latex_purple_fox"), fox);
        }
        for (String grayFox : List.of("latex_gray_fox_male", "latex_gray_fox_female")) {
            String json = Files.readString(DATA.resolve("changed_synergy/loot_tables/entities/" + grayFox + ".json"));
            assertTrue(json.contains("minecraft:sweet_berries"), grayFox);
            assertTrue(json.contains("minecraft:gray_dye"), grayFox);
            assertFalse(json.contains("latex_purple_fox"), grayFox);
        }
    }

    @Test
    void exoskeletonTagIncludesOnlyNormalProportionedBipedsWithFullBodySlot() throws Exception {
        Set<String> exo = readStringSet(DATA.resolve("changed/tags/entity_types/can_wear_exoskeleton.json"), "values");
        Set<String> allLatexes = readStringSet(DATA.resolve("changed/tags/entity_types/latexes.json"), "values");
        Set<String> expectedExcluded = Set.of(
                "changed_synergy:latex_grizzly",
                "changed_synergy:latex_brown_bear",
                "changed_synergy:latex_jerboa",
                "changed_synergy:latex_cervine_fusion_taur_male",
                "changed_synergy:latex_cervine_fusion_taur_female",
                "changed_synergy:latex_spidtaur",
                "changed_synergy:latex_eagle_owl",
                "changed_synergy:latex_duck_male",
                "changed_synergy:latex_duck_female");

        Set<String> expectedIncluded = new HashSet<>(allLatexes);
        expectedIncluded.removeAll(expectedExcluded);
        assertEquals(expectedIncluded, exo, "Exoskeleton eligibility must cover exactly the 24 normal biped species");

        for (String entityId : exo) {
            String shortId = entityId.substring("changed_synergy:".length());
            Set<String> slots = readStringSet(
                    DATA.resolve("changed_synergy/accessories/entities/" + shortId + ".json"), "slots");
            assertTrue(slots.contains("changed:full_body"),
                    entityId + " is in can_wear_exoskeleton but missing changed:full_body accessory slot");
        }
    }

    @Test
    void hugStateSeparatesRestCarryFreeLookFromStoryNpcCameraLock() {
        // 1. Play hug: QTE allowed, upright hug pose, not free-look rest carry.
        FriendlySocialHugState.update(10, 20, true, 120);
        assertTrue(FriendlySocialHugState.isActive(10, 20));
        assertTrue(FriendlySocialHugState.isPlayHug(10, 20));
        assertFalse(FriendlySocialHugState.isLocked(10, 20));
        assertFalse(FriendlySocialHugState.allowsFreeLook(10, 20));
        assertFalse(FriendlySocialHugState.isCameraLockedGrab(10, 20));

        // 2. Story NPC forced grab: QTE disabled, camera strictly locked (like vanilla grab).
        FriendlySocialHugState.update(11, 20, true, -140, false);
        assertTrue(FriendlySocialHugState.isActive(11, 20));
        assertFalse(FriendlySocialHugState.isPlayHug(11, 20));
        assertTrue(FriendlySocialHugState.isLocked(11, 20));
        assertFalse(FriendlySocialHugState.allowsFreeLook(11, 20));
        assertTrue(FriendlySocialHugState.isCameraLockedGrab(11, 20));

        // 3. Companion SharedRestGoal bed-carry: QTE disabled, free look explicitly allowed.
        FriendlySocialHugState.update(12, 20, true, -72000, true);
        assertTrue(FriendlySocialHugState.isActive(12, 20));
        assertFalse(FriendlySocialHugState.isPlayHug(12, 20));
        assertTrue(FriendlySocialHugState.isLocked(12, 20));
        assertTrue(FriendlySocialHugState.allowsFreeLook(12, 20));
        assertFalse(FriendlySocialHugState.isCameraLockedGrab(12, 20));

        // Packet wire round-trip preserves allowFreeLook.
        for (boolean freeLook : new boolean[]{false, true}) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            FriendlySocialHugSyncPacket sent = new FriendlySocialHugSyncPacket(15, 25, true, -200, freeLook);
            FriendlySocialHugSyncPacket.encode(sent, buf);
            FriendlySocialHugSyncPacket decoded = FriendlySocialHugSyncPacket.decode(buf);
            assertEquals(sent, decoded);
            assertEquals(freeLook, decoded.allowFreeLook());
        }
    }

    @Test
    void storyNpcGrabMixinsAndServiceAlignWithVanillaGrabMechanics() throws Exception {
        String cameraMixin = Files.readString(Path.of("src/main/java/net/parkabird/changedsynergy/mixin/SharedRestCameraMixin.java"));
        assertTrue(cameraMixin.contains("FriendlySocialHugState.allowsFreeLook("));
        assertFalse(cameraMixin.contains("FriendlySocialHugState.isLocked("));

        String qteMixin = Files.readString(Path.of("src/main/java/net/parkabird/changedsynergy/mixin/GrabQteSyncMixin.java"));
        assertTrue(qteMixin.contains("FriendlySocialHugState.allowsFreeLook(creature.getId(), held.getId())"));
        assertFalse(qteMixin.contains("StigerTailorService.isLockedHold((GrabEntityAbilityInstance)(Object)this)"));

        String turnMixin = Files.readString(Path.of("src/main/java/net/parkabird/changedsynergy/mixin/TakeoverCameraTurnMixin.java"));
        assertTrue(turnMixin.contains("FriendlySocialHugState.isCameraLockedGrab("));

        String takeoverGrabMixin = Files.readString(Path.of("src/main/java/net/parkabird/changedsynergy/mixin/TakeoverGrabMixin.java"));
        assertTrue(takeoverGrabMixin.contains("grab.ticksGrabbed++;"));

        String escapeService = Files.readString(Path.of("src/main/java/net/parkabird/changedsynergy/ai/GrabEscapeService.java"));
        assertTrue(escapeService.contains("changedSynergy$tickHoldIfNeeded()"));

        String stigerService = Files.readString(Path.of("src/main/java/net/parkabird/changedsynergy/npc/StigerTailorService.java"));
        assertFalse(stigerService.contains("npc.getLookControl().setLookAt(player"),
                "Per-tick setLookAt(player) while co-located destabilizes the grabbed camera");
        assertTrue(stigerService.contains("CreatureGrabService.faceTargetHorizontally(npc, player)"));
        assertTrue(stigerService.contains("CreatureGrabService.stabilizeHoldLook(npc)"));
    }

    private static Set<String> readStringSet(Path path, String arrayKey) throws Exception {
        JsonObject obj = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        Set<String> result = new HashSet<>();
        for (JsonElement el : obj.getAsJsonArray(arrayKey)) {
            if (el.isJsonPrimitive()) {
                result.add(el.getAsString());
            } else if (el.isJsonObject() && el.getAsJsonObject().has("id")) {
                result.add(el.getAsJsonObject().get("id").getAsString());
            }
        }
        return result;
    }
}
