package net.parkabird.changedsynergy.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CampTemplateCatalogTest {
    @Test
    void trailclothRecognitionStaysWithinTheFourHyenaCamps() {
        for (String camp : java.util.List.of("hyena_hideout", "hyena_camp_open", "hyena_camp_snowy", "hyena_camp_tropical")) {
            assertTrue(CampTemplateCatalog.isHyenaCamp(camp));
            assertTrue(CampTemplateCatalog.isHyenaCamp("changed_synergy:" + camp + "_fd"));
        }
        assertFalse(CampTemplateCatalog.isHyenaCamp("oasis"));
        assertFalse(CampTemplateCatalog.isHyenaCamp("forest_treehouse"));
        assertFalse(CampTemplateCatalog.isHyenaCamp("hyena_camp_unknown"));
        assertFalse(CampTemplateCatalog.isHyenaCamp(null));
    }

    @Test
    void normalizesVariantsAndClassifiesCamps() {
        assertEquals("changed_synergy:the_shoal", CampTemplateCatalog.canonicalTemplate("changed_synergy:the_shoal_fd"));
        assertEquals("lush_cabin", CampTemplateCatalog.canonicalTemplate("lush_cabin_fd"));
        assertEquals("custom_mod:some_camp_fd", CampTemplateCatalog.canonicalTemplate("custom_mod:some_camp_fd"));

        assertTrue(CampTemplateCatalog.isMainCamp("the_shoal_fd"));
        assertTrue(CampTemplateCatalog.isMainCamp("forest_treehouse"));
        assertTrue(CampTemplateCatalog.isMainCamp("beehive"));
        assertTrue(CampTemplateCatalog.isMainCamp("container_cabins_fd"));
        assertTrue(CampTemplateCatalog.isMainCamp("canopy_village_fd"));
        assertFalse(CampTemplateCatalog.isMainCamp("stiger_hut"));
        assertFalse(CampTemplateCatalog.isMainCamp("marsh_cabin"));

        assertTrue(CampTemplateCatalog.isSmallCamp("stiger_hut"));
        assertTrue(CampTemplateCatalog.isSmallCamp("hyena_camp_open"));
        assertTrue(CampTemplateCatalog.isSmallCamp("marsh_cabin"));
        assertFalse(CampTemplateCatalog.isSmallCamp("desert_refuge"));
        assertFalse(CampTemplateCatalog.isSmallCamp("beehive"));
        assertFalse(CampTemplateCatalog.isSmallCamp("canopy_village"));

        assertTrue(CampTemplateCatalog.usesAuthoredStorageLayout("burrow_fd"));
        assertTrue(CampTemplateCatalog.usesAuthoredStorageLayout("stiger_hut"));
        assertTrue(CampTemplateCatalog.usesAuthoredStorageLayout("beehive"));
        assertTrue(CampTemplateCatalog.usesAuthoredStorageLayout("container_cabins_fd"));
        assertTrue(CampTemplateCatalog.usesAuthoredStorageLayout("canopy_village_fd"));
        assertTrue(CampTemplateCatalog.usesAuthoredStorageLayout("marsh_cabin"));
        assertFalse(CampTemplateCatalog.usesAuthoredStorageLayout("forest_treehouse"));

        assertTrue(CampTemplateCatalog.isLandmarkDestination("observatory"));
        assertFalse(CampTemplateCatalog.isLandmarkDestination("oasis"));
        assertEquals("shoal_resident", CampTemplateCatalog.residentVoice("changed_synergy:the_shoal_fd"));
        assertEquals("resident", CampTemplateCatalog.residentVoice("oasis"));
    }

    @Test
    void filtersProhibitedContainerPathsUniformly() {
        assertTrue(PlayerOutpostData.isProhibitedContainerPath("oak_crafting_table"));
        assertTrue(PlayerOutpostData.isProhibitedContainerPath("Catalyzer"));
        assertTrue(PlayerOutpostData.isProhibitedContainerPath("chiseled_bookshelf"));
        assertFalse(PlayerOutpostData.isProhibitedContainerPath("oak_chest"));
        assertFalse(PlayerOutpostData.isProhibitedContainerPath("spruce_barrel"));
        assertFalse(PlayerOutpostData.isProhibitedContainerPath(""));
        assertFalse(PlayerOutpostData.isProhibitedContainerPath(null));
    }
}
