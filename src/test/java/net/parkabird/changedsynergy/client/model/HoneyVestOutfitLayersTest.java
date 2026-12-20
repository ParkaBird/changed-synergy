package net.parkabird.changedsynergy.client.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

class HoneyVestOutfitLayersTest {

    private static void assertStandardOutfitParts(ModelPart root) {
        assertTrue(root.hasChild("Head"));
        assertTrue(root.getChild("Head").hasChild("FlowerCrown"));
        assertTrue(root.hasChild("Torso"));
        ModelPart torso = root.getChild("Torso");
        assertTrue(torso.hasChild("Outfit_HoneyVest"));
        assertTrue(torso.hasChild("Outfit_HexBelt"));
        assertTrue(root.hasChild("RightArm"));
        assertTrue(root.hasChild("LeftArm"));
    }

    private static void assertStandardRefParts(ModelPart root) {
        assertTrue(root.hasChild("Head"));
        assertTrue(root.hasChild("Torso"));
        assertTrue(root.hasChild("RightArm"));
        assertTrue(root.hasChild("LeftArm"));
    }

    @Test
    void allFourCutsAndReferenceLayersBakeWithExpectedBones() {
        ModelPart bee = HoneyVestOutfitLayers.latexBee().bakeRoot();
        assertStandardOutfitParts(bee);
        assertTrue(bee.hasChild("RightArm2"));
        assertTrue(bee.hasChild("LeftArm2"));

        assertStandardOutfitParts(HoneyVestOutfitLayers.bipedMale().bakeRoot());
        assertStandardOutfitParts(HoneyVestOutfitLayers.synergyFemale().bakeRoot());
        assertStandardOutfitParts(HoneyVestOutfitLayers.changedFemale().bakeRoot());

        ModelPart beeRef = HoneyVestOutfitLayers.latexBeeReference().bakeRoot();
        assertStandardRefParts(beeRef);
        assertTrue(beeRef.hasChild("RightArm2"));
        assertTrue(beeRef.hasChild("LeftArm2"));

        assertStandardRefParts(OutfitReferenceLayers.bipedal().bakeRoot());
        assertStandardRefParts(OutfitReferenceLayers.female().bakeRoot());
        assertStandardRefParts(HoneyVestOutfitLayers.synergyFemaleReference().bakeRoot());
        assertStandardRefParts(OutfitReferenceLayers.changedFemale().bakeRoot());
    }
}
