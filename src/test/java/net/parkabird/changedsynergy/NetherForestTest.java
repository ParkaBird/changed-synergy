package net.parkabird.changedsynergy;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.parkabird.changedsynergy.ai.FactionDiplomacy;
import net.parkabird.changedsynergy.client.model.NetherForestModelLayers;
import net.parkabird.changedsynergy.entity.NetherForestTraits;
import org.junit.jupiter.api.Test;

class NetherForestTest {
    @Test
    void eachForestLimitsOnlyItsRivalAfterAlliance() {
        String cat = "faction:light:crimson_forest";
        String fox = "faction:light:warped_forest";
        for (var ally : List.of(cat, fox)) {
            String rival = ally.equals(cat) ? fox : cat;
            var scores = new HashMap<String, Integer>();
            scores.put("faction:light:forest", 90);
            scores.put(rival, 80);
            scores.put(ally, 69);
            FactionDiplomacy.applyGain(scores, ally);
            assertEquals(80, scores.get(rival));
            scores.put(ally, 70);
            FactionDiplomacy.applyGain(scores, ally);
            assertEquals(69, scores.get(rival));
            scores.put(ally, 100);
            FactionDiplomacy.applyGain(scores, ally);
            assertEquals(54, scores.get(rival));
            assertEquals(90, scores.get("faction:light:forest"));
        }
    }

    @Test
    void bothSexesKeepSeparateMirroredTailChains() {
        for (var layer : List.of(NetherForestModelLayers.crimsonCatMale(), NetherForestModelLayers.crimsonCatFemale(),
                NetherForestModelLayers.warpedFoxMale(), NetherForestModelLayers.warpedFoxFemale())) {
            var root = layer.bakeRoot();
            var tail = root.getChild("Torso").getChild("Tail");
            boolean cat = root.getChild("Head").hasChild("CrownFungus");
            for (var tier : cat ? List.of("") : List.of("Upper", "Middle", "Lower")) {
                var left = tail;
                var right = tail;
                for (var bone : List.of("Primary", "Secondary", "Tertiary", "Quaternary")) {
                    if (!cat && bone.equals("Quaternary")) break;
                    left = left.getChild("Left" + tier + "Tail" + bone);
                    right = right.getChild("Right" + tier + "Tail" + bone);
                    assertEquals(left.x, -right.x, 0.001F);
                    assertEquals(left.y, right.y, 0.001F);
                    assertEquals(left.z, right.z, 0.001F);
                }
            }
        }
    }

    @Test
    void goldArmorRollsAreOptionalDistinctAndReducedSpawnsConfigured() throws Exception {
        RandomSource rng = RandomSource.create(20261224L);
        int bare = 0;
        int armored = 0;
        for (int i = 0; i < 400; i++) {
            List<EquipmentSlot> slots = NetherForestTraits.rollGoldArmorSlots(rng);
            if (slots.isEmpty()) {
                bare++;
            } else {
                armored++;
                assertTrue(slots.size() >= 1 && slots.size() <= 4);
                assertEquals(slots.size(), new HashSet<>(slots).size(), "Armor slots must be distinct");
                for (EquipmentSlot s : slots) {
                    assertEquals(EquipmentSlot.Type.ARMOR, s.getType());
                }
            }
        }
        assertTrue(bare > 120 && armored > 120, "Expected roughly 50/50 bare vs gold-armored spawns, got bare=" + bare + ", armored=" + armored);

        String catSrc = Files.readString(Path.of("src/main/java/net/parkabird/changedsynergy/entity/LatexCrimsonCat.java"));
        String foxSrc = Files.readString(Path.of("src/main/java/net/parkabird/changedsynergy/entity/LatexWarpedFox.java"));
        for (String src : List.of(catSrc, foxSrc)) {
            assertTrue(src.contains("NetherForestTraits.isPiglinKin("));
            assertTrue(src.contains("NetherForestTraits.equipRandomGoldArmor("));
        }

        String catSpawns = Files.readString(Path.of("src/main/resources/data/changed_synergy/forge/biome_modifier/crimson_cat_spawns.json"));
        String foxSpawns = Files.readString(Path.of("src/main/resources/data/changed_synergy/forge/biome_modifier/warped_fox_spawns.json"));
        assertTrue(catSpawns.contains("\"weight\":4"));
        assertTrue(catSpawns.contains("\"maxCount\":2"));
        assertTrue(foxSpawns.contains("\"weight\":2"));
        assertTrue(foxSpawns.contains("\"maxCount\":2"));

        String rendererSrc = Files.readString(Path.of("src/main/java/net/parkabird/changedsynergy/client/NetherForestRenderer.java"));
        assertTrue(rendererSrc.contains("CustomEyesLayer.builder(this, context.getModelSet()).withSclera(Color3.fromInt(0x1B1B1B)).build()"),
                "NetherForestRenderer must match Silk Moth black sclera (0x1B1B1B)");

        String felineTag = Files.readString(Path.of("src/main/resources/data/changed_synergy/tags/entity_types/feline_hunters.json"));
        String canineTag = Files.readString(Path.of("src/main/resources/data/changed_synergy/tags/entity_types/canine_hunters.json"));
        for (String fox : List.of(
                "changed_synergy:latex_warped_fox_male", "changed_synergy:latex_warped_fox_female",
                "changed_synergy:latex_gray_fox_male", "changed_synergy:latex_gray_fox_female")) {
            assertFalse(felineTag.contains(fox), fox + " must not be tagged as feline");
            assertTrue(canineTag.contains(fox), fox + " must be tagged as canine");
        }
    }
}
