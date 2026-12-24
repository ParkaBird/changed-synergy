package net.parkabird.changedsynergy.ai;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Pure NBT predicates and probe-depth guards for absorption claims, safe without MC bootstrap. */
public final class AbsorptionClaimRules {
    private static final ThreadLocal<Integer> SPECULATIVE_PROBE_DEPTH = ThreadLocal.withInitial(() -> 0);

    private AbsorptionClaimRules() {}

    public static void enterSpeculativeDecisionProbe() {
        SPECULATIVE_PROBE_DEPTH.set(SPECULATIVE_PROBE_DEPTH.get() + 1);
    }

    public static void exitSpeculativeDecisionProbe() {
        int next = SPECULATIVE_PROBE_DEPTH.get() - 1;
        if (next <= 0) SPECULATIVE_PROBE_DEPTH.remove();
        else SPECULATIVE_PROBE_DEPTH.set(next);
    }

    public static boolean isSpeculativeDecisionProbe() {
        return SPECULATIVE_PROBE_DEPTH.get() > 0;
    }

    static boolean hasReleasableClaim(@Nullable CompoundTag data) {
        return data != null
                && data.hasUUID("SourceUuid")
                && !data.getBoolean("CapturePending")
                && !data.getBoolean("FormRestorePending")
                && !data.getBoolean("ExternalFormRemoved")
                && "ABSORPTION".equals(data.getString("Mode"));
    }

    /** Only a confirmed absorption claim blocks starting a shared-body suit (not a transient CapturePending probe). */
    static boolean canStartSharedBody(@Nullable CompoundTag prior) {
        return prior == null
                || prior.getBoolean("CapturePending")
                || !"ABSORPTION".equals(prior.getString("Mode"));
    }

    static boolean isReleaseQueued(@Nullable CompoundTag data) {
        return hasReleasableClaim(data)
                && data.getBoolean("ReleaseWhenSafe");
    }

    static boolean hasNegotiationEntry(
            @Nullable CompoundTag data,
            boolean ordinaryReversalEnabled,
            boolean blocksHumanReversal) {
        boolean instant = data != null && data.getBoolean("InstantRelease");
        return (ordinaryReversalEnabled || instant)
                && hasReleasableClaim(data)
                && !data.getBoolean("Forgiven")
                && !data.getBoolean("NegotiationDisabled")
                && !data.getBoolean("ReleaseWhenSafe")
                && (!blocksHumanReversal || hasPriorForm(data) || instant);
    }

    static boolean canCancelQueuedReleaseForReversalBlock(
            @Nullable CompoundTag data,
            boolean blocksHumanReversal) {
        return blocksHumanReversal
                && !(data != null && data.getBoolean("InstantRelease"))
                && !hasPriorForm(data);
    }

    static boolean hasPriorForm(@Nullable CompoundTag claim) {
        return claim != null
                && (claim.getBoolean("FusionSplit")
                        || claim.getBoolean("WhiteKnightSplit")
                        || claim.getBoolean("InstantRelease"))
                && claim.contains("OriginalPlayerForm", Tag.TAG_STRING)
                && ResourceLocation.tryParse(claim.getString("OriginalPlayerForm")) != null;
    }

    static String storyNpcKey(@Nullable CompoundTag claim) {
        if (claim == null) return "";
        String explicit = claim.getString("StoryNpcKey");
        if (!explicit.isEmpty()) return explicit;
        return claim.getCompound("SourceSnapshot")
                .getCompound("ForgeData")
                .getCompound("ChangedSynergyStoryNpc")
                .getString("Key");
    }
}
