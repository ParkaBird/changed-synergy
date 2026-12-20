package net.parkabird.changedsynergy;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;
import net.ltxprogrammer.changed.entity.GenderedEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.parkabird.changedsynergy.ai.LatexSocialMemory;
import net.parkabird.changedsynergy.ai.PlayerControlLocks;
import net.parkabird.changedsynergy.client.AbilityHudMotion;
import net.parkabird.changedsynergy.client.TelepathyDanmakuState;
import net.parkabird.changedsynergy.client.model.DesertOutfitLayers;
import net.parkabird.changedsynergy.client.model.FieldCoatLayers;
import net.parkabird.changedsynergy.client.model.ForestCanopyLayers;
import net.parkabird.changedsynergy.client.model.HyenaTrailclothLayers;
import net.parkabird.changedsynergy.client.model.OutfitReferenceLayers;
import net.parkabird.changedsynergy.compat.curios.NativeClothingInventory;
import net.parkabird.changedsynergy.entity.LatexGrayFox;
import net.parkabird.changedsynergy.entity.LatexGrayFoxFemale;
import net.parkabird.changedsynergy.network.PlayerRelationshipOpenPacket;
import org.junit.jupiter.api.Test;

class AuditRegressionFixesTest {
    @Test
    void nativeClothingInventoryRejectsInvalidResourceLocationWithoutThrowing() {
        assertNull(NativeClothingInventory.type("not_a_clothing_slot"));
        assertNull(assertDoesNotThrow(() -> NativeClothingInventory.type("changed_clothing_INVALID!!UPPER")));
        assertNull(assertDoesNotThrow(() -> NativeClothingInventory.type("changed_clothing_bad:namespace/char?")));
    }

    @Test
    void grayFoxEntitiesImplementGenderedEntity() {
        assertTrue(GenderedEntity.class.isAssignableFrom(LatexGrayFox.class));
        assertTrue(GenderedEntity.class.isAssignableFrom(LatexGrayFoxFemale.class));
    }

    @Test
    void consolidatedOutfitReferenceAndGarmentLayersBakeCleanly() {
        ModelPart bipedalRef = OutfitReferenceLayers.bipedal().bakeRoot();
        assertTrue(bipedalRef.hasChild("Head"));
        assertTrue(bipedalRef.hasChild("Torso"));
        assertTrue(bipedalRef.hasChild("LeftLeg"));
        assertTrue(bipedalRef.hasChild("RightLeg"));

        ModelPart femaleRef = OutfitReferenceLayers.female().bakeRoot();
        assertTrue(femaleRef.hasChild("Head"));
        assertTrue(femaleRef.hasChild("Torso"));

        ModelPart changedFemaleRef = OutfitReferenceLayers.changedFemale().bakeRoot();
        ModelPart head = changedFemaleRef.getChild("Head");
        assertTrue(head.hasChild("Head_r1"));
        assertTrue(head.hasChild("Snout_r1"));
        assertTrue(head.hasChild("Snout_r2"));
        assertTrue(head.hasChild("Snout_r3"));

        assertTrue(DesertOutfitLayers.bipedalUpper().bakeRoot().hasChild("Torso"));
        assertTrue(DesertOutfitLayers.bipedalLower().bakeRoot().hasChild("Torso"));
        assertTrue(ForestCanopyLayers.bipedalUpper().bakeRoot().hasChild("Torso"));
        assertTrue(ForestCanopyLayers.bipedalLower().bakeRoot().hasChild("Torso"));
        assertTrue(ForestCanopyLayers.femaleUpper().bakeRoot().hasChild("Torso"));
        assertTrue(ForestCanopyLayers.femaleLower().bakeRoot().hasChild("Torso"));
        assertTrue(HyenaTrailclothLayers.femaleUpper().bakeRoot().hasChild("Torso"));
        assertTrue(HyenaTrailclothLayers.femaleLower().bakeRoot().hasChild("Torso"));
        assertTrue(FieldCoatLayers.bipedal().bakeRoot().hasChild("Torso"));
        assertTrue(FieldCoatLayers.female().bakeRoot().hasChild("Torso"));
    }

    @Test
    void serverAndClientCacheClearHooksAndControlLocksWorkCleanly() throws ReflectiveOperationException {
        assertFalse(PlayerControlLocks.canInteract(null));
        assertDoesNotThrow(LatexSocialMemory::clearServerCaches);
        assertDoesNotThrow(PlayerRelationshipOpenPacket::clearServerCaches);
        assertDoesNotThrow(AbilityHudMotion::clear);
        assertDoesNotThrow(TelepathyDanmakuState::clear);
        ClassLoader cl = getClass().getClassLoader();
        Class<?> dialogue = Class.forName("net.parkabird.changedsynergy.dialogue.NpcDialogue", false, cl);
        Class<?> negotiation = Class.forName("net.parkabird.changedsynergy.ai.InvoluntaryTransfurNegotiation", false, cl);
        assertTrue(dialogue.getDeclaredMethod("clearServerCaches") != null);
        assertTrue(negotiation.getDeclaredMethod("clearServerCaches") != null);
    }

    @Test
    void mixinsJsonMatchesMixinSourceFilesOneToOne() throws IOException {
        Path configPath = Path.of("src/main/resources/changed_synergy.mixins.json");
        JsonObject config = JsonParser.parseString(Files.readString(configPath)).getAsJsonObject();
        Set<String> registered = new HashSet<>();
        int rawCount = 0;
        for (String section : new String[]{"mixins", "client"}) {
            if (!config.has(section)) continue;
            for (JsonElement element : config.getAsJsonArray(section)) {
                rawCount++;
                registered.add(element.getAsString());
            }
        }
        assertEquals(rawCount, registered.size(), "Duplicate mixin registration in changed_synergy.mixins.json");

        Set<String> sourceFiles = new HashSet<>();
        Path mixinDir = Path.of("src/main/java/net/parkabird/changedsynergy/mixin");
        try (Stream<Path> paths = Files.list(mixinDir)) {
            paths.filter(path -> path.getFileName().toString().endsWith(".java"))
                    .map(path -> path.getFileName().toString().replace(".java", ""))
                    .filter(name -> !"ChangedSynergyMixinPlugin".equals(name))
                    .forEach(sourceFiles::add);
        }
        assertEquals(sourceFiles, registered, "Mixin source files and changed_synergy.mixins.json must match 1-to-1");
    }

    @Test
    void retiredMigrationMarkerAndTrueTransfurDependencyRangeAreUpdated() throws IOException {
        assertFalse(ChangedSynergyConfig.options().containsKey("BEHAVIOUR.BehaviourConfigRevision"));
        assertTrue(ChangedSynergyConfig.options().containsKey("RELATIONSHIPS.NpcAwarenessRange"));
        assertTrue(ChangedSynergyConfig.options().containsKey("BEHAVIOUR.CreatureTransfurMethod"));
        String modsToml = Files.readString(Path.of("src/main/resources/META-INF/mods.toml"));
        assertTrue(modsToml.contains("modId=\"true_transfur\"\nmandatory=false\nversionRange=\"[2.0.0,3.0)\"")
                || modsToml.replace("\r\n", "\n").contains("modId=\"true_transfur\"\nmandatory=false\nversionRange=\"[2.0.0,3.0)\""));
    }
}
