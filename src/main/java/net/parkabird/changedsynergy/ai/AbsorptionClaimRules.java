package net.parkabird.changedsynergy.ai;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Pure NBT predicates for stored absorption/fusion claims, safe to test without MC bootstrap. */
final class AbsorptionClaimRules {
    private AbsorptionClaimRules() {}

    static boolean hasReleasableClaim(@Nullable CompoundTag data) {
        return data != null
                && data.hasUUID("SourceUuid")
                && !data.getBoolean("CapturePending")
                && !data.getBoolean("FormRestorePending")
                && !data.getBoolean("ExternalFormRemoved")
                && "ABSORPTION".equals(data.getString("Mode"));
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
