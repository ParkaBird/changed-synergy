package net.parkabird.changedsynergy.ai;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvoluntaryTransfurNegotiationTest {

    private static CompoundTag baseAbsorptionClaim() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("SourceUuid", UUID.randomUUID());
        tag.putString("Mode", "ABSORPTION");
        return tag;
    }

    @Test
    void hasReleasableClaimCoversNormalForgivenAndNegotiationDisabled() {
        assertFalse(AbsorptionClaimRules.hasReleasableClaim(null));
        assertFalse(AbsorptionClaimRules.hasReleasableClaim(new CompoundTag()));

        CompoundTag normal = baseAbsorptionClaim();
        assertTrue(AbsorptionClaimRules.hasReleasableClaim(normal));

        CompoundTag forgiven = baseAbsorptionClaim();
        forgiven.putBoolean("Forgiven", true);
        assertTrue(AbsorptionClaimRules.hasReleasableClaim(forgiven));

        CompoundTag negotiationDisabled = baseAbsorptionClaim();
        negotiationDisabled.putBoolean("NegotiationDisabled", true);
        assertTrue(AbsorptionClaimRules.hasReleasableClaim(negotiationDisabled));
    }

    @Test
    void hasReleasableClaimRejectsPendingRemovedAndNonAbsorptionClaims() {
        CompoundTag capturePending = baseAbsorptionClaim();
        capturePending.putBoolean("CapturePending", true);
        assertFalse(AbsorptionClaimRules.hasReleasableClaim(capturePending));

        CompoundTag formRestorePending = baseAbsorptionClaim();
        formRestorePending.putBoolean("FormRestorePending", true);
        assertFalse(AbsorptionClaimRules.hasReleasableClaim(formRestorePending));

        CompoundTag externalRemoved = baseAbsorptionClaim();
        externalRemoved.putBoolean("ExternalFormRemoved", true);
        assertFalse(AbsorptionClaimRules.hasReleasableClaim(externalRemoved));

        CompoundTag missingUuid = new CompoundTag();
        missingUuid.putString("Mode", "ABSORPTION");
        assertFalse(AbsorptionClaimRules.hasReleasableClaim(missingUuid));

        CompoundTag wrongMode = baseAbsorptionClaim();
        wrongMode.putString("Mode", "OTHER");
        assertFalse(AbsorptionClaimRules.hasReleasableClaim(wrongMode));
    }

    @Test
    void hasPriorFormRecognizesFusionSplitAndWhiteKnightSplit() {
        assertFalse(AbsorptionClaimRules.hasPriorForm(null));

        CompoundTag plain = baseAbsorptionClaim();
        assertFalse(AbsorptionClaimRules.hasPriorForm(plain));

        CompoundTag missingSplitFlag = baseAbsorptionClaim();
        missingSplitFlag.putString("OriginalPlayerForm", "changed:form_latex_blue_wolf");
        assertFalse(AbsorptionClaimRules.hasPriorForm(missingSplitFlag));

        CompoundTag invalidFormId = baseAbsorptionClaim();
        invalidFormId.putBoolean("FusionSplit", true);
        invalidFormId.putString("OriginalPlayerForm", "not valid id!!!");
        assertFalse(AbsorptionClaimRules.hasPriorForm(invalidFormId));

        CompoundTag fusionSplit = baseAbsorptionClaim();
        fusionSplit.putBoolean("FusionSplit", true);
        fusionSplit.putString("OriginalPlayerForm", "changed:form_latex_blue_wolf");
        assertTrue(AbsorptionClaimRules.hasPriorForm(fusionSplit));

        CompoundTag whiteKnightSplit = baseAbsorptionClaim();
        whiteKnightSplit.putBoolean("WhiteKnightSplit", true);
        whiteKnightSplit.putString("OriginalPlayerForm", "changed:form_white_latex_wolf_male");
        assertTrue(AbsorptionClaimRules.hasPriorForm(whiteKnightSplit));
    }

    @Test
    void queuedReleaseHidesNegotiationSlotAndAllowsFusionUnderReversalBlock() {
        CompoundTag active = baseAbsorptionClaim();
        assertTrue(AbsorptionClaimRules.hasNegotiationEntry(active, true, false));
        assertFalse(AbsorptionClaimRules.hasNegotiationEntry(active, false, false));
        assertFalse(AbsorptionClaimRules.hasNegotiationEntry(active, true, true));

        CompoundTag queued = baseAbsorptionClaim();
        queued.putBoolean("ReleaseWhenSafe", true);
        assertTrue(AbsorptionClaimRules.isReleaseQueued(queued));
        assertFalse(AbsorptionClaimRules.hasNegotiationEntry(queued, true, false));

        assertTrue(AbsorptionClaimRules.canCancelQueuedReleaseForReversalBlock(queued, true));
        assertFalse(AbsorptionClaimRules.canCancelQueuedReleaseForReversalBlock(queued, false));

        CompoundTag queuedFusion = baseAbsorptionClaim();
        queuedFusion.putBoolean("ReleaseWhenSafe", true);
        queuedFusion.putBoolean("FusionSplit", true);
        queuedFusion.putString("OriginalPlayerForm", "changed:form_latex_blue_wolf");
        assertFalse(AbsorptionClaimRules.canCancelQueuedReleaseForReversalBlock(queuedFusion, true));

        CompoundTag activeFusion = baseAbsorptionClaim();
        activeFusion.putBoolean("FusionSplit", true);
        activeFusion.putString("OriginalPlayerForm", "changed:form_latex_blue_wolf");
        assertTrue(AbsorptionClaimRules.hasNegotiationEntry(activeFusion, true, true));

        CompoundTag forgiven = baseAbsorptionClaim();
        forgiven.putBoolean("Forgiven", true);
        assertFalse(AbsorptionClaimRules.hasNegotiationEntry(forgiven, true, false));

        CompoundTag disabled = baseAbsorptionClaim();
        disabled.putBoolean("NegotiationDisabled", true);
        assertFalse(AbsorptionClaimRules.hasNegotiationEntry(disabled, true, false));

        CompoundTag instantRelease = baseAbsorptionClaim();
        instantRelease.putBoolean("InstantRelease", true);
        assertTrue(AbsorptionClaimRules.hasNegotiationEntry(instantRelease, false, false));
        assertTrue(AbsorptionClaimRules.hasNegotiationEntry(instantRelease, true, false));
        assertTrue(AbsorptionClaimRules.hasNegotiationEntry(instantRelease, false, true));
        assertFalse(AbsorptionClaimRules.canCancelQueuedReleaseForReversalBlock(instantRelease, true));
        assertFalse(AbsorptionClaimRules.hasPriorForm(instantRelease));

        CompoundTag instantWithPrior = instantRelease.copy();
        instantWithPrior.putString("OriginalPlayerForm", "changed:form_tiger_shark");
        assertTrue(AbsorptionClaimRules.hasPriorForm(instantWithPrior));
        assertTrue(AbsorptionClaimRules.hasNegotiationEntry(instantWithPrior, false, true));
    }

    @Test
    void storyNpcKeyResolvesExplicitAndLegacySnapshotKeys() {
        assertEquals("", AbsorptionClaimRules.storyNpcKey(null));

        CompoundTag plain = baseAbsorptionClaim();
        assertEquals("", AbsorptionClaimRules.storyNpcKey(plain));

        CompoundTag legacyResident = baseAbsorptionClaim();
        CompoundTag snapshot = new CompoundTag();
        CompoundTag forgeData = new CompoundTag();
        CompoundTag storyNpc = new CompoundTag();
        storyNpc.putString("Key", "resident:changed_synergy:latex_manul#123@overworld:456");
        forgeData.put("ChangedSynergyStoryNpc", storyNpc);
        snapshot.put("ForgeData", forgeData);
        legacyResident.put("SourceSnapshot", snapshot);
        assertEquals("resident:changed_synergy:latex_manul#123@overworld:456",
                AbsorptionClaimRules.storyNpcKey(legacyResident));

        legacyResident.putString("StoryNpcKey", "changed_synergy:manul_chief@overworld:789");
        assertEquals("changed_synergy:manul_chief@overworld:789",
                AbsorptionClaimRules.storyNpcKey(legacyResident));
    }

    @Test
    void sharedBodyAllowsPendingCaptureAndAssimilationButBlocksConfirmedAbsorption() throws Exception {
        assertTrue(AbsorptionClaimRules.canStartSharedBody(null));

        // Transient CapturePending (e.g. partial swipe or speculative probe) must NOT block shared-body suiting.
        CompoundTag pendingAbsorption = baseAbsorptionClaim();
        pendingAbsorption.putBoolean("CapturePending", true);
        assertTrue(AbsorptionClaimRules.canStartSharedBody(pendingAbsorption));

        // Confirmed assimilation claim (non-absorption) can still enter shared-body suiting.
        CompoundTag confirmedAssimilation = new CompoundTag();
        confirmedAssimilation.putUUID("SourceUuid", UUID.randomUUID());
        confirmedAssimilation.putString("Mode", "ASSIMILATION");
        confirmedAssimilation.putBoolean("CapturePending", false);
        assertTrue(AbsorptionClaimRules.canStartSharedBody(confirmedAssimilation));

        // Confirmed absorption claim (already holding an absorbed creature) blocks a second shared-body suit.
        CompoundTag confirmedAbsorption = baseAbsorptionClaim();
        confirmedAbsorption.putBoolean("CapturePending", false);
        assertFalse(AbsorptionClaimRules.canStartSharedBody(confirmedAbsorption));

        // Re-entrant speculative target-probe guard balances cleanly.
        assertFalse(AbsorptionClaimRules.isSpeculativeDecisionProbe());
        AbsorptionClaimRules.enterSpeculativeDecisionProbe();
        AbsorptionClaimRules.enterSpeculativeDecisionProbe();
        assertTrue(AbsorptionClaimRules.isSpeculativeDecisionProbe());
        AbsorptionClaimRules.exitSpeculativeDecisionProbe();
        assertTrue(AbsorptionClaimRules.isSpeculativeDecisionProbe());
        AbsorptionClaimRules.exitSpeculativeDecisionProbe();
        assertFalse(AbsorptionClaimRules.isSpeculativeDecisionProbe());

        String mixins = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources/changed_synergy.mixins.json"));
        assertTrue(mixins.contains("\"ChangedEntityTargetProbeMixin\""));
    }
}
