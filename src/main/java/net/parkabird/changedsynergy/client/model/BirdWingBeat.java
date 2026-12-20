package net.parkabird.changedsynergy.client.model;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** One eight-tick downstroke on top of the current flight or glide pose. */
final class BirdWingBeat {
    private BirdWingBeat() {}

    static void apply(ModelPart leftArm, ModelPart rightArm, float elapsed) {
        if (elapsed <= 0 || elapsed >= 8) return;
        float pulse = Mth.sin(elapsed * Mth.PI / 8);
        pulse *= pulse;
        leftArm.zRot -= 1.1F * pulse;
        rightArm.zRot += 1.1F * pulse;
        leftArm.getChild("LeftFlight").yRot -= 0.45F * pulse;
        rightArm.getChild("RightFlight").yRot += 0.45F * pulse;
    }
}
