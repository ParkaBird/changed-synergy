package net.parkabird.changedsynergy.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class CampBedDesignationTest {
    @Test
    void canopyVillageSuiteIsNeverAFallbackForResidents() {
        for (String template : List.of("canopy_village", "changed_synergy:canopy_village_fd")) {
            assertEquals(List.of(new BlockPos(8, 35, 23), new BlockPos(8, 35, 24)),
                    CampBedDesignation.localBedsForTemplate(template));
            assertFalse(CampBedDesignation.allowsResidentFallback(template));
        }
        assertTrue(CampBedDesignation.allowsResidentFallback("forest_treehouse_fd"));
    }

    @Test
    void bindsChiefBedsAcrossCanonicalAndFdTemplates() {
        assertEquals(
                List.of(new BlockPos(23, 1, 33), new BlockPos(24, 1, 33)),
                CampBedDesignation.localBedsForTemplate("changed_synergy:burrow"));
        assertEquals(
                CampBedDesignation.localBedsForTemplate("changed_synergy:burrow"),
                CampBedDesignation.localBedsForTemplate("changed_synergy:burrow_fd"));
        assertEquals(
                List.of(new BlockPos(34, 2, 30)),
                CampBedDesignation.localBedsForTemplate("point_prometheus_fd"));
        assertEquals(
                List.of(new BlockPos(6, 3, 17), new BlockPos(6, 3, 18)),
                CampBedDesignation.localBedsForTemplate("observatory"));
        assertEquals(
                List.of(new BlockPos(21, 4, 22)),
                CampBedDesignation.localBedsForTemplate("hyena_hideout"));
        assertEquals(
                List.of(new BlockPos(34, 13, 24)),
                CampBedDesignation.localBedsForTemplate("green_lab"));
        assertEquals(
                List.of(new BlockPos(9, 29, 14)),
                CampBedDesignation.localBedsForTemplate("forest_treehouse"));
        assertEquals(
                List.of(new BlockPos(1, 7, 20), new BlockPos(1, 7, 21)),
                CampBedDesignation.localBedsForTemplate("desert_refuge"));
        assertEquals(
                List.of(new BlockPos(7, 5, 30)),
                CampBedDesignation.localBedsForTemplate("the_shoal_fd"));
        assertEquals(
                List.of(new BlockPos(15, 15, 23)),
                CampBedDesignation.localBedsForTemplate("lush_cabin_fd"));
        assertTrue(CampBedDesignation.localBedsForTemplate("oasis").isEmpty());
    }
}
