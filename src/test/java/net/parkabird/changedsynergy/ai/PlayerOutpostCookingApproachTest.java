package net.parkabird.changedsynergy.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class PlayerOutpostCookingApproachTest {

    private static boolean clearsCampfireFootprint(double bbWidth, int dx, int dz, double margin) {
        double half = bbWidth * 0.5D + margin;
        double minX = dx + 0.5D - half;
        double maxX = dx + 0.5D + half;
        double minZ = dz + 0.5D - half;
        double maxZ = dz + 0.5D + half;
        return maxX <= 0.0D || minX >= 1.0D || maxZ <= 0.0D || minZ >= 1.0D;
    }

    @Test
    void standardAndWideLatexesClearLitCampfireOnPreferredRing2Approach() {
        assertFalse(clearsCampfireFootprint(0.7D, 1, 0, 0.20D));
        assertFalse(clearsCampfireFootprint(1.2D, 1, 0, 0.20D));

        List<int[]> primary = PlayerOutpostWorkGoal.approachOffsets(true, false);
        assertFalse(primary.isEmpty());
        for (int[] o : primary) {
            assertTrue(Math.max(Math.abs(o[0]), Math.abs(o[1])) == 2,
                    "Lit campfire primary spots should stay outside the 3x3 DANGER_FIRE ring");
            assertTrue(clearsCampfireFootprint(0.7D, o[0], o[1], 0.20D));
            assertTrue(clearsCampfireFootprint(1.2D, o[0], o[1], 0.20D));
        }

        List<int[]> fallback = PlayerOutpostWorkGoal.approachOffsets(true, true);
        assertFalse(fallback.isEmpty());
        for (int[] o : fallback) {
            assertTrue(clearsCampfireFootprint(0.7D, o[0], o[1], 0.05D));
            assertFalse(clearsCampfireFootprint(1.2D, o[0], o[1], 0.05D));
        }
    }

    @Test
    void workReachAndPassProbeBudgetPreventElevatedAndCrampedKitchenStalls() {
        // Ring-2 at same height or 2 blocks down fits inside the 4-block work reach (<= 14.0 sq).
        assertTrue(PlayerOutpostWorkGoal.withinWorkReachOffset(2, 0, 0));
        assertTrue(PlayerOutpostWorkGoal.withinWorkReachOffset(2, -2, 0));
        assertTrue(PlayerOutpostWorkGoal.withinWorkReachOffset(2, -2, 1));
        // Ring-2 at dy=-3 (2^2 + 3^2 = 13, diagonal 2^2+1^2+3^2=14, corner 2^2+2^2+3^2=17) rejects unreachable ledges.
        assertFalse(PlayerOutpostWorkGoal.withinWorkReachOffset(2, -3, 2));
        // Pass 0 reserves path probes so Pass 1 can still test cramped 3x3 kitchen Ring-1 spots on lit campfires.
        int pass0 = PlayerOutpostWorkGoal.passProbeLimit(true, 0);
        int pass1 = PlayerOutpostWorkGoal.passProbeLimit(true, 1);
        assertTrue(pass0 > 0 && pass0 < pass1, "Pass 0 must reserve probes for Pass 1 fallback");
    }

    @Test
    void nonCampfireTargetsKeepRing1PrimaryAndRing2FallbackForFireAdjacentDrops() {
        List<int[]> primary = PlayerOutpostWorkGoal.approachOffsets(false, false);
        assertTrue(primary.stream().anyMatch(o -> o[0] == 1 && o[1] == 0));
        assertTrue(primary.stream().anyMatch(o -> o[0] == 1 && o[1] == 1));

        List<int[]> fallback = PlayerOutpostWorkGoal.approachOffsets(false, true);
        assertTrue(fallback.stream().anyMatch(o -> o[0] == 2 && o[1] == 0));
    }
}
