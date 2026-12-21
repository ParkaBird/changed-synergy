package net.parkabird.changedsynergy.client;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Color;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import net.parkabird.changedsynergy.client.model.DragonflyModelLayers;
import org.junit.jupiter.api.Test;

class DragonflyTest {
    @Test
    void bothBodiesHaveTwoArmsAndFourIndependentWingRoots() {
        for (var layer : List.of(DragonflyModelLayers.male(), DragonflyModelLayers.female())) {
            var root = layer.bakeRoot();
            var torso = root.getChild("Torso");
            for (String side : List.of("Left", "Right")) {
                assertTrue(root.hasChild(side + "Arm"));
                assertFalse(root.hasChild(side + "Arm2"));
                assertTrue(torso.getChild(side + "Wing").getChild(side + "WingPivot").hasChild(side + "WingFlap"));
                assertTrue(torso.getChild(side + "Wing2").getChild(side + "WingPivot2").hasChild(side + "Wing2Flap"));
            }
            assertTrue(torso.hasChild("Abdomen"));
        }
    }

    @Test
    void emissiveMaskExcludesAllSixClawUvsInEachTexture() throws Exception {
        var dir = Path.of("src/main/resources/assets/changed_synergy/textures");
        for (String base : List.of("latex_dragonfly_male", "latex_dragonfly_female")) {
            var image = ImageIO.read(dir.resolve(base + "_opaque.png").toFile());
            int[][] claws = {{124, 5}, {122, 7}, {122, 9}, {40, 11}, {68, 11}, {72, 11}};
            for (var uv : claws) {
                for (int v = 0; v < 2; v++) {
                    for (int u = 0; u < 4; u++) {
                        if (v == 0 && (u == 0 || u == 3)) continue;
                        int texel = image.getRGB(uv[0] + u, uv[1] + v);
                        assertEquals(255, texel >>> 24);
                        assertFalse(DragonflyTextures.reflective(texel & 0xFFFFFF));
                    }
                }
            }
            var film = ImageIO.read(dir.resolve(base + "_translucent.png").toFile());
            int membrane = 0;
            for (int y = 0; y < film.getHeight(); y++) {
                for (int x = 0; x < film.getWidth(); x++) {
                    int alpha = film.getRGB(x, y) >>> 24;
                    if (alpha == 0) continue;
                    assertEquals(160, alpha);
                    assertEquals(0, image.getRGB(x, y) >>> 24);
                    membrane++;
                }
            }
            assertTrue(membrane > 0);
        }
    }

    @Test
    void tintKeepsHairNeutralAndReflectionsBrighterThanFur() {
        float[] blue = Color.RGBtoHSB(57, 155, 227, null);
        assertEquals(0x19181E, DragonflyTextures.recolor(0x19181E, blue));
        assertEquals(0x399BE3, DragonflyTextures.recolor(0x88D53F, blue));
        assertTrue(DragonflyTextures.reflective(0x88D53F));
        assertTrue(DragonflyTextures.reflective(0x7AC037));
        assertTrue(DragonflyTextures.reflective(0x68A72E));
        assertFalse(DragonflyTextures.reflective(0x506F27));
        assertTrue((DragonflyTextures.recolor(0x5F7220, blue) & 255) < 227);
        assertTrue((DragonflyTextures.recolor(0xC9FF93, blue) & 255) > 227);
    }
}
