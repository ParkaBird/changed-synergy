package net.parkabird.changedsynergy.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PursuitResolutionRulesTest {
    @Test
    void breakoutKeepsPursuitActive() {
        assertFalse(PursuitResolutionRules.shouldResetToNeutral(
                true, TakeoverSession.ReleaseReason.BREAKOUT, false));
        assertFalse(PursuitResolutionRules.shouldApplyPermanentTransfur(
                true, true, false, false, TakeoverSession.ReleaseReason.BREAKOUT));
    }

    @Test
    void atonementResetsToNeutralWithoutPermanentTransfur() {
        assertTrue(PursuitResolutionRules.shouldResetToNeutral(
                true, TakeoverSession.ReleaseReason.NEGOTIATED, true));
        assertTrue(PursuitResolutionRules.shouldResetToNeutral(
                true, TakeoverSession.ReleaseReason.INTERRUPTED, true));
        assertFalse(PursuitResolutionRules.shouldResetToNeutral(
                true, TakeoverSession.ReleaseReason.NEGOTIATED, false));
        assertFalse(PursuitResolutionRules.shouldResetToNeutral(
                true, TakeoverSession.ReleaseReason.INTERRUPTED, false));
        assertFalse(PursuitResolutionRules.shouldApplyPermanentTransfur(
                true, true, false, true, TakeoverSession.ReleaseReason.NEGOTIATED));
    }

    @Test
    void surrenderOrConfinementSleepResetsToNeutralAndAppliesPermanentWhenTtPresent() {
        assertTrue(PursuitResolutionRules.shouldResetToNeutral(
                true, TakeoverSession.ReleaseReason.SLEEP, false));
        assertTrue(PursuitResolutionRules.shouldResetToNeutral(
                true, TakeoverSession.ReleaseReason.TRANSFUR, false));
        assertTrue(PursuitResolutionRules.shouldApplyPermanentTransfur(
                true, true, false, false, TakeoverSession.ReleaseReason.SLEEP));
        assertTrue(PursuitResolutionRules.shouldApplyPermanentTransfur(
                true, true, false, false, TakeoverSession.ReleaseReason.TRANSFUR));
        assertFalse(PursuitResolutionRules.shouldApplyPermanentTransfur(
                true, false, false, false, TakeoverSession.ReleaseReason.TRANSFUR));
        assertFalse(PursuitResolutionRules.shouldApplyPermanentTransfur(
                true, true, true, false, TakeoverSession.ReleaseReason.TRANSFUR));
    }

    @Test
    void nonPursuitTakeoverNeverResetsFactionStanding() {
        assertFalse(PursuitResolutionRules.shouldResetToNeutral(
                false, TakeoverSession.ReleaseReason.TRANSFUR, false));
        assertFalse(PursuitResolutionRules.shouldResetToNeutral(
                false, TakeoverSession.ReleaseReason.NEGOTIATED, true));
    }
}
