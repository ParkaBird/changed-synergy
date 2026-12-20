package net.parkabird.changedsynergy.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;
import org.junit.jupiter.api.Test;

class BearModelTest {
    @Test
    void sharedRigFitsBothBearTexturesAndIncludesHandClaws() throws Exception {
        ModelPart root = LatexGrizzlyModel.createBodyLayer().bakeRoot();
        assertEquals(39, root.getAllParts().filter(part -> !part.isEmpty()).count());
        for (String arm : new String[]{"LeftArm", "RightArm"}) {
            for (int i = 1; i <= 3; i++) assertFalse(root.getChild(arm).getChild("claw_" + i).isEmpty());
        }
        // The head occupies the same 32 x 16 pixel rectangle on both sheets.
        var head = new VertexConsumerWrapper(null) {
            float maxU, maxV;

            @Override
            public void vertex(float x, float y, float z, float r, float g, float b, float a,
                               float u, float v, int overlay, int light, float nx, float ny, float nz) {
                maxU = Math.max(maxU, u);
                maxV = Math.max(maxV, v);
            }
        };
        root.getChild("Head").getChild("cube_15_r1").render(new PoseStack(), head, 0, 0);
        for (String name : new String[]{"latex_brown_bear", "latex_grizzly"}) {
            var texture = ImageIO.read(Path.of("src/main/resources/assets/changed_synergy/textures", name + ".png").toFile());
            assertEquals(32, head.maxU * texture.getWidth(), 1e-4F);
            assertEquals(16, head.maxV * texture.getHeight(), 1e-4F);
        }
    }
}
