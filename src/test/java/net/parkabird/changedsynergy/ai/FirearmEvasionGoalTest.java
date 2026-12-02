package net.parkabird.changedsynergy.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class FirearmEvasionGoalTest {
    @Test
    void returnsTrueWhenLookingDirectlyOrWithinConeAtCreature() {
        Vec3 eyes = new Vec3(0.0D, 1.62D, 0.0D);
        AABB creature = new AABB(9.7D, 0.0D, -0.3D, 10.3D, 1.9D, 0.3D);

        assertTrue(FirearmEvasionGoal.isAimedAt(eyes, new Vec3(1.0D, 0.0D, 0.0D), creature));
        // 15 degrees off horizontally at 10 blocks stays inside the threat cone.
        double rad15 = Math.toRadians(15.0D);
        assertTrue(FirearmEvasionGoal.isAimedAt(eyes, new Vec3(Math.cos(rad15), 0.0D, Math.sin(rad15)), creature));
    }

    @Test
    void returnsFalseWhenTurnedAwayOrLookingHighAboveCreature() {
        Vec3 eyes = new Vec3(0.0D, 1.62D, 0.0D);
        AABB creature = new AABB(9.7D, 0.0D, -0.3D, 10.3D, 1.9D, 0.3D);

        assertFalse(FirearmEvasionGoal.isAimedAt(eyes, new Vec3(-1.0D, 0.0D, 0.0D), creature));
        assertFalse(FirearmEvasionGoal.isAimedAt(eyes, new Vec3(0.0D, 0.0D, 1.0D), creature));
        double rad45 = Math.toRadians(45.0D);
        assertFalse(FirearmEvasionGoal.isAimedAt(eyes, new Vec3(Math.cos(rad45), 0.0D, Math.sin(rad45)), creature));
        assertFalse(FirearmEvasionGoal.isAimedAt(eyes, new Vec3(0.2D, 1.0D, 0.0D), creature));
    }

    @Test
    void accountsForCloseRangeCreatureSizeAndGuardsInvalidInputs() {
        Vec3 eyes = new Vec3(0.0D, 1.62D, 0.0D);
        AABB closeWideCreature = new AABB(3.5D, 0.0D, -0.6D, 4.7D, 1.8D, 0.6D);

        double rad28 = Math.toRadians(28.0D);
        assertTrue(FirearmEvasionGoal.isAimedAt(eyes, new Vec3(Math.cos(rad28), 0.0D, Math.sin(rad28)), closeWideCreature));
        assertFalse(FirearmEvasionGoal.isAimedAt(null, new Vec3(1.0D, 0.0D, 0.0D), closeWideCreature));
        assertFalse(FirearmEvasionGoal.isAimedAt(eyes, Vec3.ZERO, closeWideCreature));
        assertFalse(FirearmEvasionGoal.isAimedAt(eyes, new Vec3(1.0D, 0.0D, 0.0D), null));
    }
}
