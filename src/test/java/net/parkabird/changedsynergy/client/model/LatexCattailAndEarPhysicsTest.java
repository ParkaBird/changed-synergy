package net.parkabird.changedsynergy.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

class LatexCattailAndEarPhysicsTest {
    @Test
    void bothCattailModelLayersBakeWithRequiredFelineAnimationParts() {
        for (var layer : List.of(CattailModelLayers.male(), CattailModelLayers.female())) {
            ModelPart root = layer.bakeRoot();
            ModelPart head = root.getChild("Head");
            assertNotNull(head.getChild("LeftEar"));
            assertNotNull(head.getChild("RightEar"));
            // Bottom pair of cheek whiskers removed on both variants; both Hair layers preserved.
            assertTrue(head.getChild("Hair").getAllParts().count() >= 3,
                    "Hair group must keep both InnerHairLayer and OuterHairLayer cubes");
            assertTrue(head.getChild("CheekWhiskersLeft").hasChild("CheekCattailUpperLeft"));
            assertTrue(head.getChild("CheekWhiskersLeft").hasChild("CheekCattailMidLeft"));
            assertTrue(!head.getChild("CheekWhiskersLeft").hasChild("CheekCattailLowLeft"));
            assertTrue(head.getChild("CheekWhiskersRight").hasChild("CheekCattailUpperRight"));
            assertTrue(head.getChild("CheekWhiskersRight").hasChild("CheekCattailMidRight"));
            assertTrue(!head.getChild("CheekWhiskersRight").hasChild("CheekCattailLowRight"));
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
    void lilyCatDroopBounceAllowsVerticalAndForwardBackWithoutYaw() {
        ModelPart root = LilyCatModelLayers.maleRevealed().bakeRoot();
        ModelPart head = root.getChild("Head");
        ModelPart left = head.getChild("LeftEar");
        ModelPart right = head.getChild("RightEar");

        MuntjacEarsAnimator.poseEars(left, right, 0.5F, 0.4F, 0.8F, MuntjacEarsAnimator.Mode.DROOP_BOUNCE);
        assertEquals(0.0F, left.yRot, 1e-6F);
        assertEquals(0.0F, right.yRot, 1e-6F);
        assertNotEquals(0.0F, left.xRot);
        assertEquals(left.xRot, right.xRot, 1e-6F);
        assertNotEquals(0.0F, left.zRot);
        assertEquals(-left.zRot, right.zRot, 1e-6F);
    }

    @Test
    void cattailSwampFactionSpawnsRecipeAndTexturesExist() throws Exception {
        Path resources = Path.of("src/main/resources");
        String swampRep = Files.readString(resources.resolve(
                "data/changed_synergy/tags/entity_types/light_reputation_swamp.json"));
        assertTrue(swampRep.contains("changed_synergy:latex_cattail_male"));
        assertTrue(swampRep.contains("changed_synergy:latex_cattail_female"));

        String spawns = Files.readString(resources.resolve(
                "data/changed_synergy/forge/biome_modifier/cattail_spawns.json"));
        assertTrue(spawns.contains("#changed_synergy:swamp_spawns"));
        assertTrue(spawns.contains("changed_synergy:latex_cattail_male"));
        assertTrue(spawns.contains("changed_synergy:latex_cattail_female"));

        String recipe = Files.readString(resources.resolve(
                "data/changed_synergy/recipes/form_latex_cattail.json"));
        assertTrue(recipe.contains("\"gendered\": true"));
        assertTrue(recipe.contains("changed_synergy:form_latex_cattail"));

        assertTrue(Files.exists(resources.resolve("assets/changed_synergy/textures/latex_cattail_male.png")));
        assertTrue(Files.exists(resources.resolve("assets/changed_synergy/textures/latex_cattail_female.png")));
    }
}
