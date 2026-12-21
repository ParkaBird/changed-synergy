package net.parkabird.changedsynergy.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.client.model.geom.ModelPart;
import net.parkabird.changedsynergy.client.model.FireflyModelLayers;
import org.junit.jupiter.api.Test;

class LatexFireflyTest {

    @Test
    void bothFireflyModelsBakeWithFourArmsFourWingsAntennaeAndTail() {
        for (var layer : List.of(FireflyModelLayers.male(), FireflyModelLayers.female())) {
            ModelPart root = layer.bakeRoot();
            ModelPart head = root.getChild("Head");
            assertNotNull(head.getChild("Hair"));
            assertNotNull(head.getChild("LeftAntennaMotion").getChild("LeftAntenna").getChild("LeftAntennaTipMotion"));
            assertNotNull(head.getChild("RightAntennaMotion").getChild("RightAntenna").getChild("RightAntennaTipMotion"));

            ModelPart torso = root.getChild("Torso");
            assertNotNull(torso.getChild("LeftWing").getChild("LeftWingPivot").getChild("LeftWingFlap"));
            assertNotNull(torso.getChild("RightWing").getChild("RightWingPivot").getChild("RightWingFlap"));
            assertNotNull(torso.getChild("LeftWing2").getChild("LeftWingPivot2").getChild("LeftWing2Flap"));
            assertNotNull(torso.getChild("RightWing2").getChild("RightWingPivot2").getChild("RightWing2Flap"));
            assertNotNull(torso.getChild("Tail").getChild("TailPrimary").getChild("TailPrimary_bind_r1").getChild("TailSecondary"));

            assertNotNull(root.getChild("LeftArm"));
            assertNotNull(root.getChild("LeftArm2"));
            assertNotNull(root.getChild("RightArm"));
            assertNotNull(root.getChild("RightArm2"));
            assertNotNull(root.getChild("LeftLeg").getChild("LeftLowerLeg").getChild("LeftFoot").getChild("LeftPad"));
            assertNotNull(root.getChild("RightLeg").getChild("RightLowerLeg").getChild("RightFoot").getChild("RightPad"));
        }
    }

    @Test
    void glowModesCycleAndPulseDynamicLightCleanly() {
        assertEquals(FireflyGlowMode.STEADY, FireflyGlowMode.BLINK.next());
        assertEquals(FireflyGlowMode.OFF, FireflyGlowMode.STEADY.next());
        assertEquals(FireflyGlowMode.BLINK, FireflyGlowMode.OFF.next());

        assertEquals(0.0F, FireflyGlowMode.computeGlowIntensity(FireflyGlowMode.OFF, 12.0F, 0), 1e-6F);
        assertEquals(1.0F, FireflyGlowMode.computeGlowIntensity(FireflyGlowMode.STEADY, 40.0F, 0), 1e-6F);
        assertEquals(1.0F, FireflyGlowMode.computeGlowIntensity(FireflyGlowMode.BLINK, 12.0F, 0), 1e-4F);
        assertEquals(0.0F, FireflyGlowMode.computeGlowIntensity(FireflyGlowMode.BLINK, 30.0F, 0), 1e-6F);

        assertEquals(0, FireflyGlowMode.computeDynamicLightLevel(FireflyGlowMode.OFF, 12L, 0));
        assertEquals(12, FireflyGlowMode.computeDynamicLightLevel(FireflyGlowMode.STEADY, 35L, 0));
        assertEquals(12, FireflyGlowMode.computeDynamicLightLevel(FireflyGlowMode.BLINK, 12L, 0));
        assertEquals(0, FireflyGlowMode.computeDynamicLightLevel(FireflyGlowMode.BLINK, 35L, 0));
        int rising = FireflyGlowMode.computeDynamicLightLevel(FireflyGlowMode.BLINK, 6L, 0);
        assertTrue(rising == 4 || rising == 8, "Blink transition should step smoothly through intermediate levels, got " + rising);

        // Very large world gameTime must remain exact when reduced modulo BLINK_PERIOD_TICKS
        long hugeTick = 60L * 10_000_000L + 12L;
        assertEquals(12, FireflyGlowMode.computeDynamicLightLevel(FireflyGlowMode.BLINK, hugeTick, 0));
    }

    @Test
    void serverSamplesKeepTheMaskLitAcrossClockSkewAndDelayedUpdates() {
        for (int id : new int[]{0, 1, 700, Integer.MAX_VALUE}) {
            for (long tick = 600_000_000L; tick < 600_000_060L; tick++) {
                int phase = FireflyGlowMode.phase(tick, id);
                assertEquals(phase, FireflyGlowMode.phase(tick + 60, id));
                var mode = FireflyGlowMode.BLINK;
                assertEquals(FireflyGlowMode.computeGlowIntensity(mode, phase, 0),
                        mode.sampleIntensity(phase, 0), 1e-6F);
                int light = FireflyGlowMode.computeDynamicLightLevel(mode, phase, 0);
                for (float delay : new float[]{0.5F, 3.75F, 24, 60, 180}) {
                    float brightness = mode.sampleIntensity(phase, delay);
                    if (light > 0) assertTrue(brightness >= 0.10F);
                    if (light == 12) assertTrue(brightness >= 0.72F);
                    if (light == 0) assertTrue(brightness <= 0.10F);
                    assertEquals(0F, FireflyGlowMode.OFF.sampleIntensity(phase, delay));
                    assertEquals(1F, FireflyGlowMode.STEADY.sampleIntensity(phase, delay));
                }
            }
        }
    }

    @Test
    void emissiveMasksCoverExactlyThePixelsDimmedOnBothCoats() throws Exception {
        Path textures = Path.of("src/main/resources/assets/changed_synergy/textures");
        for (String base : List.of("latex_firefly_male", "latex_firefly_female")) {
            BufferedImage lit = ImageIO.read(textures.resolve(base + "_opaque.png").toFile());
            BufferedImage dim = ImageIO.read(textures.resolve(base + "_unlit.png").toFile());
            BufferedImage mask = ImageIO.read(textures.resolve(base + "_emissive.png").toFile());
            BufferedImage material = ImageIO.read(textures.resolve(base + "_emissive_s.png").toFile());
            assertEquals(mask.getWidth(), material.getWidth());
            assertEquals(mask.getHeight(), material.getHeight());
            int glowing = 0;
            for (int y = 0; y < lit.getHeight(); y++) for (int x = 0; x < lit.getWidth(); x++) {
                int pixel = mask.getRGB(x, y);
                int emission = material.getRGB(x, y) >>> 24;
                assertEquals((pixel >>> 24) != 0, emission > 0 && emission < 255,
                        "LabPBR emission must follow the dynamic glow mask");
                assertEquals(lit.getRGB(x, y) != dim.getRGB(x, y), (pixel >>> 24) != 0);
                if ((pixel >>> 24) != 0) {
                    assertEquals(lit.getRGB(x, y), pixel);
                    glowing++;
                } else {
                    assertEquals(0, pixel, "Additive masks need black outside the glowing organs");
                }
            }
            assertTrue(glowing > 0);
        }
    }

    @Test
    void fireflyAssetsTagsRecipeAndUpdatedAbilityIconsExist() throws Exception {
        Path res = Path.of("src/main/resources");
        for (String tex : List.of(
                "assets/changed_synergy/textures/latex_firefly_male_unlit.png",
                "assets/changed_synergy/textures/latex_firefly_male_opaque.png",
                "assets/changed_synergy/textures/latex_firefly_male_translucent.png",
                "assets/changed_synergy/textures/latex_firefly_male_emissive.png",
                "assets/changed_synergy/textures/latex_firefly_female_unlit.png",
                "assets/changed_synergy/textures/latex_firefly_female_opaque.png",
                "assets/changed_synergy/textures/latex_firefly_female_translucent.png",
                "assets/changed_synergy/textures/latex_firefly_female_emissive.png",
                "assets/changed_synergy/models/ability/firefly_bioluminescence.json",
                "assets/changed_synergy/models/ability/infuse_lily_pad.json",
                "assets/changed_synergy/models/item/latex_firefly_male_spawn_egg.json",
                "assets/changed_synergy/models/item/latex_firefly_female_spawn_egg.json")) {
            assertTrue(Files.exists(res.resolve(tex)), "Missing asset: " + tex);
        }

        BufferedImage fireflyIcon = ImageIO.read(res.resolve("assets/changed_synergy/textures/abilities/firefly_bioluminescence.png").toFile());
        assertEquals(16, fireflyIcon.getWidth());
        assertEquals(16, fireflyIcon.getHeight());

        BufferedImage lilyIcon = ImageIO.read(res.resolve("assets/changed_synergy/textures/abilities/infuse_lily_pad.png").toFile());
        assertEquals(32, lilyIcon.getWidth());
        assertEquals(32, lilyIcon.getHeight());

        String swampRep = Files.readString(res.resolve("data/changed_synergy/tags/entity_types/light_reputation_swamp.json"));
        assertTrue(swampRep.contains("changed_synergy:latex_firefly_male"));
        assertTrue(swampRep.contains("changed_synergy:latex_firefly_female"));

        String spawns = Files.readString(res.resolve("data/changed_synergy/forge/biome_modifier/firefly_spawns.json"));
        assertTrue(spawns.contains("#changed_synergy:swamp_spawns"));
        assertTrue(spawns.contains("changed_synergy:latex_firefly_male"));
        assertTrue(spawns.contains("changed_synergy:latex_firefly_female"));

        String recipe = Files.readString(res.resolve("data/changed_synergy/recipes/form_latex_firefly.json"));
        assertTrue(recipe.contains("\"gendered\": true"));
        assertTrue(recipe.contains("changed_synergy:form_latex_firefly"));
    }

    @Test
    void zeroDepthWingBladesKeepOnlySouthFaceToPreventZFighting() throws Exception {
        int[][] northRects = {
                {64, 45, 5, 9}, {64, 55, 4, 1},
                {75, 45, 5, 9}, {75, 55, 4, 1},
                {86, 45, 5, 7}, {86, 53, 4, 1},
                {97, 45, 5, 7}, {97, 53, 4, 1},
        };
        Path texDir = Path.of("src/main/resources/assets/changed_synergy/textures");
        for (String name : List.of(
                "latex_firefly_male_opaque.png",
                "latex_firefly_male_unlit.png",
                "latex_firefly_male_translucent.png",
                "latex_firefly_female_opaque.png",
                "latex_firefly_female_unlit.png",
                "latex_firefly_female_translucent.png")) {
            BufferedImage img = ImageIO.read(texDir.resolve(name).toFile());
            int northOpaque = 0;
            int southOpaque = 0;
            for (int[] r : northRects) {
                int u = r[0], v = r[1], w = r[2], h = r[3];
                for (int y = v; y < v + h; y++) {
                    for (int x = u; x < u + w; x++) {
                        if (((img.getRGB(x, y) >>> 24) & 0xFF) > 0) northOpaque++;
                    }
                    for (int x = u + w; x < u + 2 * w; x++) {
                        if (((img.getRGB(x, y) >>> 24) & 0xFF) > 0) southOpaque++;
                    }
                }
            }
            assertEquals(0, northOpaque, name + " must keep zero-depth wing North faces transparent to prevent Z-fighting");
            assertTrue(southOpaque > 0, name + " must retain South wing faces");
        }
    }
}
