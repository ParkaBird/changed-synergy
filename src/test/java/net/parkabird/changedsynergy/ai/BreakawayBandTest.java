package net.parkabird.changedsynergy.ai;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import net.parkabird.changedsynergy.ai.TakeoverSession.ReleaseReason;

class BreakawayBandTest {
    @Test
    void shockSeparatesWithoutOrdinaryEscapeRewards() {
        var session = TakeoverSession.ordinary(100, 600, true, true, TakeoverSession.SleepOutcome.TRANSFUR);
        assertTrue(session.breakAway(146));
        assertEquals(ReleaseReason.BREAKAWAY, session.getReleaseReason());
        assertFalse(session.breakAway(146));
        assertTrue(session.finish(146));
        assertFalse(session.claimAchievement());
        assertFalse(session.claimOranges(true));
        assertFalse(session.breakAway(147));
    }

    @Test
    void cannotOverrideNonHostileOrCommittedRelease() {
        assertFalse(TakeoverSession.ordinary(0, 600, false, false).breakAway(46));
        assertFalse(TakeoverSession.exoskeleton(0).breakAway(46));
        var session = TakeoverSession.ordinary(0, 600, false, true);
        session.emergencyRelease(45);
        assertFalse(session.breakAway(46));
        assertEquals(ReleaseReason.EMERGENCY, session.getReleaseReason());
    }
}
