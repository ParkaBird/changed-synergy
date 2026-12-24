package net.parkabird.changedsynergy.entity;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.model.geom.ModelPart;
import net.parkabird.changedsynergy.client.model.LilyCatModelLayers;
import net.parkabird.changedsynergy.client.model.SynergyFemaleArmor;
import org.junit.jupiter.api.Test;

class LatexLilyCatRulesTest {
    @Test
    void allFourLilyCatModelLayersBakeWithRequiredAnimationParts() {
        for (var layer : List.of(
                LilyCatModelLayers.maleRevealed(),
                LilyCatModelLayers.maleCovered(),
                LilyCatModelLayers.femaleRevealed(),
                LilyCatModelLayers.femaleCovered())) {
            ModelPart root = layer.bakeRoot();
            ModelPart head = root.getChild("Head");
            assertNotNull(head.getChild("LeftEar"));
            assertNotNull(head.getChild("RightEar"));
            ModelPart torso = root.getChild("Torso");
            ModelPart tail = torso.getChild("Tail");
            ModelPart primary = tail.getChild("TailPrimary");
            ModelPart secondary = primary.getChild("TailPrimary_bind_r1").getChild("TailSecondary");
            ModelPart tertiary = secondary.getChild("TailSecondary_bind_r1").getChild("TailTertiary");
            ModelPart quaternary = tertiary.getChild("TailTertiary_bind_r1").getChild("TailQuaternary");
            assertNotNull(quaternary);
            assertNotNull(root.getChild("LeftArm"));
            assertNotNull(root.getChild("RightArm"));
            assertNotNull(root.getChild("LeftLeg").getChild("LeftLowerLeg").getChild("LeftFoot").getChild("LeftPad"));
            assertNotNull(root.getChild("RightLeg").getChild("RightLowerLeg").getChild("RightFoot").getChild("RightPad"));
        }
    }

    @Test
    void swampFactionAndOtterSwampSpawnDataExistAndMatchContract() throws Exception {
        Path resources = Path.of("src/main/resources");
        String swampRep = Files.readString(resources.resolve(
                "data/changed_synergy/tags/entity_types/light_reputation_swamp.json"));
        assertTrue(swampRep.contains("changed_synergy:latex_lily_cat_male"));
        assertTrue(swampRep.contains("changed_synergy:latex_lily_cat_female"));

        String lilySpawns = Files.readString(resources.resolve(
                "data/changed_synergy/forge/biome_modifier/lily_cat_spawns.json"));
        assertTrue(lilySpawns.contains("#changed_synergy:swamp_spawns"));
        assertTrue(lilySpawns.contains("changed_synergy:latex_lily_cat_male"));
        assertTrue(lilySpawns.contains("changed_synergy:latex_lily_cat_female"));

        String otterSpawns = Files.readString(resources.resolve(
                "data/changed_synergy/forge/biome_modifier/otter_swamp_spawns.json"));
        assertTrue(otterSpawns.contains("#changed_synergy:swamp_spawns"));
        assertTrue(otterSpawns.contains("changed:latex_otter"));

        String recipe = Files.readString(resources.resolve(
                "data/changed_synergy/recipes/form_latex_lily_cat.json"));
        assertTrue(recipe.contains("\"gendered\": true"));
        assertTrue(recipe.contains("changed_synergy:form_latex_lily_cat"));
        assertTrue(recipe.contains("minecraft:lily_pad"));

        for (String tex : List.of(
                "latex_lily_cat_male_revealed.png",
                "latex_lily_cat_male_revealed_emissive.png",
                "latex_lily_cat_male_covered.png",
                "latex_lily_cat_male_covered_emissive.png",
                "latex_lily_cat_female_revealed.png",
                "latex_lily_cat_female_revealed_emissive.png",
                "latex_lily_cat_female_covered.png",
                "latex_lily_cat_female_covered_emissive.png")) {
            assertTrue(Files.exists(resources.resolve("assets/changed_synergy/textures/" + tex)), tex);
        }
    }

    @Test
    void lilyCatUsesOrcaLikeArmorForSwimAnimationSync() throws Exception {
        AtomicInteger registered = new AtomicInteger();
        SynergyFemaleArmor.SLIM_ORCA.registerDefinitions((location, supplier) -> {
            assertNotNull(location);
            assertNotNull(supplier);
            registered.incrementAndGet();
        });
        assertTrue(registered.get() > 0, "SLIM_ORCA must register armor layer definitions");

        String armorSrc = Files.readString(Path.of(
                "src/main/java/net/parkabird/changedsynergy/client/model/SynergyFemaleArmor.java"));
        assertTrue(armorSrc.contains("SLIM_ORCA = orcaSet("));
        assertTrue(armorSrc.contains("new ArmorLatexOrcaModel<>(root, layer)"));
        assertTrue(armorSrc.contains("\"TailSecondary\""));

        String rendererSrc = Files.readString(Path.of(
                "src/main/java/net/parkabird/changedsynergy/client/LatexLilyCatRenderer.java"));
        assertTrue(rendererSrc.contains("SynergyFemaleArmor.SLIM_ORCA"));
        assertTrue(rendererSrc.contains("ArmorLatexOrcaModel.MODEL_SET"));

        String renderersReg = Files.readString(Path.of(
                "src/main/java/net/parkabird/changedsynergy/client/ChangedSynergyEntityRenderers.java"));
        assertTrue(renderersReg.contains("SynergyFemaleArmor.SLIM_ORCA.registerDefinitions"));
    }
}
