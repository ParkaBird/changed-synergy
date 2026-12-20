package net.parkabird.changedsynergy.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CreatureNavigationSafetyTest {
    @Test
    void singleBlockDoorShrinkExcludesTaursAndAllowsStandardWalkers() {
        assertTrue(CreatureNavigationSafety.canShrinkPathWidthToSingleBlock(0.6F));
        assertTrue(CreatureNavigationSafety.canShrinkPathWidthToSingleBlock(0.7F));
        assertTrue(CreatureNavigationSafety.canShrinkPathWidthToSingleBlock(0.8F));
        assertFalse(CreatureNavigationSafety.canShrinkPathWidthToSingleBlock(0.95F));
        assertFalse(CreatureNavigationSafety.canShrinkPathWidthToSingleBlock(1.0F));
        assertFalse(CreatureNavigationSafety.canShrinkPathWidthToSingleBlock(1.1F));
        assertFalse(CreatureNavigationSafety.canShrinkPathWidthToSingleBlock(1.25F));
    }

    @Test
    void extendedNodeMultiplierStaysBoundedForLargeCamps() {
        assertEquals(1.0F, CreatureNavigationSafety.computeExtendedNodeMultiplier(16.0F), 1.0E-5F);
        assertEquals(1.0F, CreatureNavigationSafety.computeExtendedNodeMultiplier(40.0F), 1.0E-5F);
        float burrow80 = CreatureNavigationSafety.computeExtendedNodeMultiplier(80.0F);
        assertTrue(burrow80 > 1.5F && burrow80 < 2.2F);
        assertEquals(3.0F, CreatureNavigationSafety.computeExtendedNodeMultiplier(128.0F), 1.0E-5F);
        assertEquals(3.0F, CreatureNavigationSafety.computeExtendedNodeMultiplier(256.0F), 1.0E-5F);
    }

    @Test
    void sleepRetryBackoffEscalatesAndStaggersByEntityId() {
        assertEquals(100L, CreatureNavigationSafety.sleepRetryBackoffTicks(1, 0));
        assertEquals(107L, CreatureNavigationSafety.sleepRetryBackoffTicks(1, 7));
        assertEquals(203L, CreatureNavigationSafety.sleepRetryBackoffTicks(2, 23));
        assertEquals(315L, CreatureNavigationSafety.sleepRetryBackoffTicks(3, 15));
        assertEquals(315L, CreatureNavigationSafety.sleepRetryBackoffTicks(9, 15));
    }
}
