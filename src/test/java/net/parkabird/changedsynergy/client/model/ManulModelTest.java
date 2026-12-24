package net.parkabird.changedsynergy.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;
import org.junit.jupiter.api.Test;

class ManulModelTest {
    @Test
    void thighsCoverHipToKneeWithoutSamplingAdjacentTextureRows() {
        for (var layer : new net.minecraft.client.model.geom.builders.LayerDefinition[]{
                ManulModelLayers.male(), ManulModelLayers.female()}) {
            var root = layer.bakeRoot();
            for (String side : new String[]{"Left", "Right"}) {
                var leg = root.getChild(side + "Leg");
                var thigh = leg.getChild(side.equals("Left") ? "cube_5_r1" : "cube_1_r1");
                var bounds = new VertexConsumerWrapper(null) {
                    float top = Float.POSITIVE_INFINITY, bottom = Float.NEGATIVE_INFINITY;
                    float minV = 1, maxV = 0;

                    @Override
                    public void vertex(float x, float y, float z, float r, float g, float b, float a,
                                       float u, float v, int overlay, int light, float nx, float ny, float nz) {
                        top = Math.min(top, y * 16);
                        bottom = Math.max(bottom, y * 16);
                        minV = Math.min(minV, v);
                        maxV = Math.max(maxV, v);
                    }
                };
                thigh.xRot = 0; // Measure along the thigh axis before the knee bends.
                thigh.render(new PoseStack(), bounds, 0, 0);
                assertEquals(0, bounds.top, 1e-4F);
                assertEquals(7, bounds.bottom, 1e-4F);
                assertEquals(9, (bounds.maxV - bounds.minV) * 96, 1e-4F);
            }
        }
    }
}
