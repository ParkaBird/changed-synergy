package net.parkabird.changedsynergy.npc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StigerTailorRulesTest {
    @Test
    void firstVisitAlwaysOpensRoot() {
        assertEquals("root", StigerTailorService.Rules.resolveGreetingNode(
                false, false, false, 0L, 100000L));
    }

    @Test
    void recentReturnOpensNormalReturn() {
        assertEquals("return", StigerTailorService.Rules.resolveGreetingNode(
                true, false, false, 1000L, 1000L + StigerTailorService.LONG_TIME_NO_SEE_TICKS - 1L));
    }

    @Test
    void longTimeNoSeeWithoutFatalHistoryOpensLongTimeGreeting() {
        assertEquals("return_long", StigerTailorService.Rules.resolveGreetingNode(
                true, false, false, 1000L, 1000L + StigerTailorService.LONG_TIME_NO_SEE_TICKS));
    }

    @Test
    void longTimeNoSeeWithFatalHistoryOpensTeasingFatalGreeting() {
        assertEquals("return_long_fatal", StigerTailorService.Rules.resolveGreetingNode(
                true, true, false, 1000L, 1000L + StigerTailorService.LONG_TIME_NO_SEE_TICKS));
    }

    @Test
    void immediateReturnAfterFatalAbsorptionOpensTeasingFatalGreeting() {
        assertEquals("return_long_fatal", StigerTailorService.Rules.resolveGreetingNode(
                true, true, true, 1000L, 1200L));
    }

    @Test
    void handlesZeroOrRolledBackTimestampAndNonPendingFatalReturn() {
        assertEquals("return", StigerTailorService.Rules.resolveGreetingNode(
                true, false, false, 0L, 1_000_000L));
        assertEquals("return", StigerTailorService.Rules.resolveGreetingNode(
                true, false, false, 50_000L, 10_000L));
        assertEquals("return", StigerTailorService.Rules.resolveGreetingNode(
                true, true, false, 1000L, 2000L));
    }

    @Test
    void pendingPitfallRewardTakesPriorityOnReturn() {
        assertEquals("return_pitfall_reward", StigerTailorService.Rules.resolveGreetingNode(
                true, true, true, true, 1000L, 1200L));
        assertEquals("return_pitfall_reward", StigerTailorService.Rules.resolveGreetingNode(
                true, true, false, true, 1000L, 1000L + StigerTailorService.LONG_TIME_NO_SEE_TICKS));
    }

    @Test
    void familiarityThresholdMatchesFamiliarTier() {
        assertFalse(StigerTailorService.Rules.isHighFamiliarity(29));
        assertTrue(StigerTailorService.Rules.isHighFamiliarity(30));
    }

    @Test
    void sharedProfilePersistsAcrossSaveAndLoad() {
        StoryNpcData original = new StoryNpcData();
        var shared = original.sharedProfile(StigerTailorService.PROFILE_ID);
        var memories = new net.minecraft.nbt.CompoundTag();
        var playerMem = new net.minecraft.nbt.CompoundTag();
        playerMem.putInt("Affection", 42);
        playerMem.putBoolean("Relationship", true);
        memories.put("player-1", playerMem);
        shared.put("PlayerMemories", memories);

        net.minecraft.nbt.CompoundTag saved = original.save(new net.minecraft.nbt.CompoundTag());
        StoryNpcData loaded = StoryNpcData.load(saved);
        assertEquals(42, loaded.sharedProfile(StigerTailorService.PROFILE_ID)
                .getCompound("PlayerMemories").getCompound("player-1").getInt("Affection"));
        assertTrue(loaded.sharedProfile(StigerTailorService.PROFILE_ID)
                .getCompound("PlayerMemories").getCompound("player-1").getBoolean("Relationship"));
    }

    @Test
    void catalogContainsBothRoutes() {
        assertNotNull(StigerTailorService.order("lab_coat"));
        assertNotNull(StigerTailorService.order("forest_canopy_outfit"));
        assertEquals("A", StigerTailorService.order("lab_coat").route());
        assertEquals("B", StigerTailorService.order("forest_canopy_outfit").route());
    }
}
