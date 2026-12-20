package net.parkabird.changedsynergy.client.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class LatexDuckTest {
    @Test
    void bothDuckRigsBeatRelativeToTheirGlidePose() {
        for (var layer : List.of(DuckModelLayers.male(), DuckModelLayers.female())) {
            var root = layer.bakeRoot();
            assertTrue(root.getChild("Head").hasChild("Hair"));
            var left = root.getChild("LeftArm");
            var right = root.getChild("RightArm");
            var wing = left.getChild("LeftFlight");
            assertTrue(wing.hasChild("LeftSubFlight"));
            assertTrue(right.getChild("RightFlight").hasChild("RightSubFlight"));
            left.zRot = 1.4F;
            right.zRot = -1.4F;
            float yaw = wing.yRot;
            BirdWingBeat.apply(left, right, 8);
            assertEquals(1.4F, left.zRot);
            BirdWingBeat.apply(left, right, 4);
            assertEquals(0.3F, left.zRot, 0.001F);
            assertEquals(-left.zRot, right.zRot, 0.001F);
            assertEquals(yaw - 0.45F, wing.yRot, 0.001F);
        }
    }
}
