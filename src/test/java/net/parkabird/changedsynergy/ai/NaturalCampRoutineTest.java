package net.parkabird.changedsynergy.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NaturalCampRoutineTest {
    @Test
    void aFloorAboveOrBelowIsNotArrivalEvenAtIdenticalXZ() {
        assertFalse(CreatureTaskNavigation.atPlace(0, -3, 0, 2.25));
        assertFalse(CreatureTaskNavigation.atPlace(0, 2, 0, 2.25));
        assertFalse(CreatureTaskNavigation.atPlace(0, -1, 0, 2.25));
        assertFalse(CreatureTaskNavigation.atPlace(2, 0, 0, 2.25));
        assertTrue(CreatureTaskNavigation.atPlace(1, 0, 1, 2.25));
        assertTrue(CreatureTaskNavigation.atPlace(0, 0.5625, 0, 2.25));
    }

    @Test
    void stairLandingsCountAsProgressButCaveCeilingsDoNot() {
        assertFalse(NaturalCampService.advancesToFloor(24, 25, 28, 32, 9));
        assertFalse(NaturalCampService.advancesToFloor(32, 32, 28, 81, 16));
        assertTrue(NaturalCampService.advancesToFloor(6, 10, 15, 250, 25));
        assertTrue(NaturalCampService.advancesToFloor(15, 10, 6, 250, 16));
    }

    @Test
    void extendedRangeScalesLargeStructuresAndOutsideStragglersUpToCap() {
        // Small camps still get an 80-block floor over the vanilla 40-block follow range.
        assertEquals(80, NaturalCampService.computeExtendedRange(40, 52.0D, 0.0D));
        // Multi-floor spans grow proportionally and cap at 128 blocks.
        assertEquals(105, NaturalCampService.computeExtendedRange(40, 105.0D, 0.0D));
        assertEquals(128, NaturalCampService.computeExtendedRange(40, 145.0D, 0.0D));
        assertEquals(128, NaturalCampService.computeExtendedRange(40, 70.0D, 90.0D));
        assertFalse(NaturalCampService.MEAL_CALL_UNTIL.isEmpty());
        assertFalse(NaturalCampService.MEAL_CALL_LEADER.isEmpty());
    }
}
