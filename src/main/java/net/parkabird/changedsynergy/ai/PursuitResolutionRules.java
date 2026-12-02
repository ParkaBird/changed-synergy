package net.parkabird.changedsynergy.ai;

/**
 * Pure state-transition rules for minimum-reputation pursuit confinement outcomes.
 */
public final class PursuitResolutionRules {
    private PursuitResolutionRules() {
    }

    /**
     * Resets faction reputation to Neutral and clears the pursuit warrant when the
     * player yields, completes confinement, or pays atonement tribute — never when
     * they actively resist and break out or disconnect.
     */
    public static boolean shouldResetToNeutral(
            boolean pursuitConfinement,
            TakeoverSession.ReleaseReason reason,
            boolean atoned) {
        if (!pursuitConfinement) {
            return false;
        }
        if (atoned) {
            return true;
        }
        return reason == TakeoverSession.ReleaseReason.SLEEP
                || reason == TakeoverSession.ReleaseReason.TRANSFUR;
    }

    /**
     * Applies TrueTransfur permanent transfur when a non-permanent player yields or
     * finishes a minimum-reputation confinement takeover without paying atonement.
     */
    public static boolean shouldApplyPermanentTransfur(
            boolean pursuitConfinement,
            boolean trueTransfurSupported,
            boolean alreadyPermanent,
            boolean atoned,
            TakeoverSession.ReleaseReason reason) {
        return pursuitConfinement
                && !atoned
                && trueTransfurSupported
                && !alreadyPermanent
                && (reason == TakeoverSession.ReleaseReason.SLEEP
                        || reason == TakeoverSession.ReleaseReason.TRANSFUR);
    }
}
