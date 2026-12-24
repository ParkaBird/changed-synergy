package net.parkabird.changedsynergy.ai;

import static net.parkabird.changedsynergy.init.ChangedSynergyTransfurVariants.canonicalFormId;

import java.util.Locale;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.TamableLatexEntity;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.entity.ai.LatexAssimilationDecision;
import net.ltxprogrammer.changed.entity.variant.TransfurVariant;
import net.ltxprogrammer.changed.init.ChangedParticles;
import net.ltxprogrammer.changed.init.ChangedSounds;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.ltxprogrammer.changed.process.TransfurEvents;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.network.PacketDistributor;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.npc.AreaZeroSubject;
import net.parkabird.changedsynergy.ai.CreaturePersonality.Trait;
import net.parkabird.changedsynergy.compat.ChangedAddonCompat;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.dialogue.NpcDialogue;
import net.parkabird.changedsynergy.dialogue.NpcDialogue.Cue;
import net.parkabird.changedsynergy.event.LatexSocialEvents;
import net.parkabird.changedsynergy.network.AbsorptionNegotiationStatePacket;
import net.parkabird.changedsynergy.network.ChangedSynergyNetwork;

/**
 * Remembers the individual responsible for an involuntary latex transfur and
 * lets the player negotiate a release with that same individual later.
 * Organic assimilation and voluntary companion interactions are rejected at
 * capture time, rather than being special-cased during release.
 */
public final class InvoluntaryTransfurNegotiation {
    public static final String SOURCE_ROOT = "ChangedSynergyNegotiationSource";
    public static final String RELEASE_ROOT = "ChangedSynergyNegotiatedRelease";
    private static final String PLAYER_ROOT = "ChangedSynergyTransfurNegotiation";
    private static final String CSP_EXPOSURE = "ChangedSynergyCspExposure";
    private static final String SOURCE_UUID = "SourceUuid";
    private static final String SOURCE_DIMENSION = "SourceDimension";
    private static final String SOURCE_TYPE = "SourceType";
    private static final String SOURCE_X = "SourceX";
    private static final String SOURCE_Y = "SourceY";
    private static final String SOURCE_Z = "SourceZ";
    private static final String SOURCE_WAS_RELATED = "SourceWasRelated";
    private static final String ORIGINAL_SOURCE_TYPE = "OriginalSourceType";
    private static final String ORIGINAL_PLAYER_FORM = "OriginalPlayerForm";
    private static final String RESULT_PLAYER_FORM = "ResultPlayerForm";
    private static final String MODE = "Mode";
    private static final String REASON = "Reason";
    private static final String PROGRESS = "Progress";
    private static final String REQUIRED = "Required";
    private static final String ATTEMPTS = "Attempts";
    private static final String USED_APPROACHES = "UsedApproaches";
    private static final String NEGOTIATION_FAILED = "NegotiationFailed";
    private static final String NEGOTIATION_RETRY_AT = "NegotiationRetryAt";
    private static final String NEXT_ATTEMPT = "NextAttempt";
    private static final String OPENED = "Opened";
    private static final String FORGIVEN = "Forgiven";
    private static final String NEGOTIATION_DISABLED = "NegotiationDisabled";
    private static final String RESPAWN_NOTICE = "RespawnNotice";
    private static final String CAPTURE_PENDING = "CapturePending";
    private static final String CAPTURE_ID = "CaptureId";
    private static final String CAPTURE_PENDING_AT = "CapturePendingAt";
    private static final String EXPECTED_PLAYER_FORM = "ExpectedPlayerForm";
    private static final long CAPTURE_TIMEOUT_TICKS = 200L;
    private static final String SPECIAL_COMPLETION = "SpecialCompletion";
    private static final String FUSION_SPLIT = "FusionSplit";
    private static final String WHITE_KNIGHT_SPLIT = "WhiteKnightSplit";
    private static final String DARK_YUFENG_SPLIT = "DarkYufengSplit";
    private static final String SOURCE_SNAPSHOT = "SourceSnapshot";
    private static final String SOURCE_APPEARANCE = "SourceAppearance";
    private static final String SOURCE_NAME = "SourceName";
    private static final String SOURCE_TRAIT = "SourceTrait";
    private static final String ABSORPTION_RELEASING = "AbsorptionReleasing";
    private static final String EXTERNAL_RELEASE_PENDING =
            "ExternalReleasePending";
    private static final String EXTERNAL_FORM_REMOVED = "ExternalFormRemoved";
    private static final String EXTERNAL_RELEASE_CHECK_AT =
            "ExternalReleaseCheckAt";
    private static final String FORM_RESTORE_PENDING = "FormRestorePending";
    private static final String RELEASE_WHEN_SAFE = "ReleaseWhenSafe";
    private static final String INSTANT_RELEASE = "InstantRelease";
    private static final String STORY_NPC_KEY = "StoryNpcKey";
    private static final String CLAIMED_PLAYER = "ClaimedPlayer";
    private static final String RELEASE_PLAYER = "Player";
    private static final String RELEASE_REVERSE_AT = "ReverseAt";
    private static final String RELEASE_END_AT = "EndAt";
    private static final String RELEASE_REVERSED = "Reversed";
    private static final String RELEASE_BONDED = "BondedReversal";
    private static final String RELEASE_RITE = "ReleaseRite";
    private static final String RELEASE_PREVIOUS_PROGRESS = "PreviousProgress";
    private static final String RELEASE_PREVIOUS_USED = "PreviousUsedApproaches";
    private static final String RELEASE_PREVIOUS_ATTEMPTS = "PreviousAttempts";
    private static final int RELEASE_REVERSE_DELAY = 18;
    public static final int RELEASE_DURATION = 46;
    private static final long NEGOTIATION_FAILURE_COOLDOWN_TICKS = 1200L;
    private static final List<Approach> CORE_APPROACHES = List.of(
            Approach.REASON,
            Approach.EMPATHY,
            Approach.APOLOGY,
            Approach.BARGAIN,
            Approach.INSIST);
    private static final int CORE_APPROACHES_MASK = CORE_APPROACHES.stream()
            .mapToInt(InvoluntaryTransfurNegotiation::approachBit)
            .reduce(0, (left, right) -> left | right);
    private static final ResourceLocation ADDON_UNTRANSFUR_SOUND =
            ResourceLocation.fromNamespaceAndPath(
                    ChangedAddonCompat.MOD_ID, "untransfur.sound");
    private static final ResourceKey<Registry<TransfurVariant<?>>>
            TRANSFUR_VARIANT_REGISTRY = ResourceKey.createRegistryKey(
                    ResourceLocation.fromNamespaceAndPath(
                            "changed", "latex_variant"));

    private static final java.util.Map<UUID, Long> ACTIVE_RELEASE_PLAYERS = new java.util.HashMap<>();

    private InvoluntaryTransfurNegotiation() {
    }

    public static void clearServerCaches() {
        ACTIVE_RELEASE_PLAYERS.clear();
    }

    private static void trackReleaseHold(UUID playerId, long endAt) {
        ACTIVE_RELEASE_PLAYERS.merge(playerId, endAt, Math::max);
    }

    private static void clearReleaseHoldTrack(@Nullable UUID playerId) {
        if (playerId != null) {
            ACTIVE_RELEASE_PLAYERS.remove(playerId);
        }
    }

    public enum Mode {
        ASSIMILATION,
        ABSORPTION;

        public String translationKey() {
            return "menu.changed_synergy.negotiation.mode."
                    + name().toLowerCase(Locale.ROOT);
        }

        /**
         * Fusion is stored as an absorption internally because it shares the
         * same capture and release pipeline, but it is a distinct event in
         * the negotiation UI.
         */
        public String displayTranslationKey(Reason reason) {
            return switch (reason) {
                case FUSION_STRENGTH, FUSION_CURIOSITY,
                        FUSION_PLAY, FUSION_COMPLETION ->
                        "menu.changed_synergy.negotiation.mode.fusion";
                default -> translationKey();
            };
        }
    }

    public enum Reason {
        COMPANION_SEEKING,
        HOST_SEEKING,
        SELF_DEFENSE,
        FACTION_RETALIATION,
        CACHE_DEFENSE,
        SPECIAL_COMPLETION,
        FUSION_STRENGTH,
        FUSION_CURIOSITY,
        FUSION_PLAY,
        FUSION_COMPLETION;

        public String translationKey() {
            return "menu.changed_synergy.negotiation.reason."
                    + name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Approach {
        REASON,
        EMPATHY,
        APOLOGY,
        BARGAIN,
        INSIST,
        FOOD_BRIBE;

        public static Optional<Approach> fromCommand(String command) {
            if (command == null || !command.startsWith("negotiation_")) {
                return Optional.empty();
            }
            try {
                return Optional.of(valueOf(command.substring(12)
                        .toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
                return Optional.empty();
            }
        }
    }

    public enum ReleaseHoldStep {
        HOLDING,
        REVERSED,
        COMPLETE,
        ABORT
    }

    public record View(
            Mode mode,
            Reason reason,
            int progress,
            int required,
            int attempts,
            int usedApproaches,
            boolean failed,
            boolean specialCompletion,
            boolean whiteKnightSplit) {
        public int percent() {
            return Mth.clamp(Math.round(progress * 100.0F
                    / Math.max(1, required)), 0, 100);
        }

        public String difficultyKey() {
            int remaining = Math.max(0, required - progress);
            String level = remaining <= 24 ? "close"
                    : required <= 78 ? "easy"
                    : required <= 102 ? "normal"
                    : required <= 124 ? "hard"
                    : "severe";
            return "menu.changed_synergy.negotiation.difficulty." + level;
        }

        public boolean used(Approach approach) {
            return (usedApproaches & approachBit(approach)) != 0;
        }

        public int remainingApproaches() {
            return CORE_APPROACHES.size()
                    - Integer.bitCount(
                            usedApproaches & CORE_APPROACHES_MASK);
        }

        public Optional<Approach> suggestedApproach() {
            int step = Integer.bitCount(
                    usedApproaches & CORE_APPROACHES_MASK);
            if (failed || step >= CORE_APPROACHES.size()) {
                return Optional.empty();
            }
            List<Approach> sequence = preferredSequence(reason);
            Approach preferred = sequence.stream()
                    .filter(candidate -> !used(candidate))
                    .findFirst().orElse(null);
            if (preferred == null) {
                return Optional.empty();
            }
            // Advice is an interpretation, not an oracle. Food lets the player
            // read the creature's response much more accurately.
            int seed = reason.ordinal() * 37 + progress * 13
                    + required * 7 + usedApproaches * 19 + attempts * 23;
            int accuracy = used(Approach.FOOD_BRIBE) ? 92 : 72;
            if (Math.floorMod(seed, 100) >= accuracy) {
                return sequence.stream().filter(candidate -> !used(candidate)
                        && candidate != preferred).findFirst().or(() -> Optional.of(preferred));
            }
            for (int index = step; index < sequence.size(); index++) {
                Approach candidate = sequence.get(index);
                if (!used(candidate)) {
                    return Optional.of(candidate);
                }
            }
            return sequence.stream().filter(candidate -> !used(candidate)).findFirst();
        }
    }

    /** Called after every other decision modifier has selected the final method. */
    public static void observeDecision(
            TransfurEvents.LatexAssimilationDecisionEvent event) {
        net.parkabird.changedsynergy.npc.StoryNpcSafety.assimilation(event);
        if (AbsorptionClaimRules.isSpeculativeDecisionProbe()) {
            return;
        }
        if (event.isCanceled()
                || !(event.getEntity() instanceof ServerPlayer player)
                || !(event.getSourceEntity() instanceof ChangedEntity source)) {
            return;
        }

        if (!TakeoverService.allowsOrdinaryWithCurrentRule(source, player)) {
            TakeoverService.revokeOrdinaryAuthorization(source, player);
            return;
        }

        LatexAssimilationDecision<?> decision = event.getDecision();
        if (TakeoverService.active(player) || TakeoverService.carrying(source)) return;
        if (decision == null) {
            return;
        }
        if (LatexFusionIntent.nativeFusionAvailable(source, player)) {
            TakeoverService.revokeOrdinaryAuthorization(source, player);
            return;
        }
        if (VoluntaryBondTransfurService.isCompleting(source, player)) {
            TakeoverService.revokeOrdinaryAuthorization(source, player);
            return;
        }
        ResourceLocation originalType = ForgeRegistries.ENTITY_TYPES
                .getKey(source.getType());
        Mode originalMode = decision.method() == LatexAssimilationDecision.Method.ABSORPTION
                ? Mode.ABSORPTION : Mode.ASSIMILATION;
        boolean specialCompletion = isIncompleteSpecial(originalType);
        Reason reason = classifyReason(source, player, originalMode, specialCompletion);

        // "What happened" remains the source of truth for the reason, but the
        // final native method is authoritative. Takeover may consume only a real
        // absorption; it must never rewrite assimilation or fusion into one.
        boolean takeover = decision.method() == LatexAssimilationDecision.Method.ABSORPTION
                && eligibleSource(source, player)
                && TakeoverService.canAuthorizeOrdinary(source, player, reason);
        ChangedSynergyMod.LOGGER.debug(
                "Final absorption route for {} -> {}: method={}, reason={}, eligible={}, takeover={}",
                source.getUUID(), player.getGameProfile().getName(), decision.method(), reason,
                eligibleSource(source, player), takeover);
        Mode mode = decision.method() == LatexAssimilationDecision.Method.ABSORPTION
                ? Mode.ABSORPTION : Mode.ASSIMILATION;
        boolean punitiveCapture = !isVoluntaryCompanion(source, player)
                && (reason == Reason.SELF_DEFENSE
                        || reason == Reason.FACTION_RETALIATION
                        || reason == Reason.CACHE_DEFENSE);
        event.appendTransfurListener(ignored -> {
            if (punitiveCapture) FactionHostilityGrace.beginSecondary(source, currentPlayerEntity(player));
            FactionHostilityGrace.beginGlobal(currentPlayerEntity(player));
        });
        // Keep negotiation staged until native absorption actually becomes a
        // takeover. beginOrdinary() abandons it only after suitEntity() succeeds,
        // leaving a reliable negotiation fallback on interruption.
        if (takeover) TakeoverService.authorizeOrdinary(source, player, reason);
        else TakeoverService.revokeOrdinaryAuthorization(source, player);

        boolean whiteKnightSplit = mode == Mode.ABSORPTION
                && isChangedType(originalType, "white_latex_knight")
                && isOrdinaryWhiteLatexWolf(player);
        if (ProcessTransfur.isPlayerTransfurred(player) && !whiteKnightSplit) {
            if (!isVoluntaryCompanion(source, player)) {
                event.appendTransfurListener(ignored -> FactionHostilityGrace.beginSecondary(
                        source, currentPlayerEntity(player)));
            }
            appendClaimRetirement(event, player);
            return;
        }
        boolean canNegotiate = eligibleSource(source, player);
        if (!canNegotiate
                && (mode != Mode.ABSORPTION
                        || !source.isAlive()
                        || net.parkabird.changedsynergy.npc.StoryNpcService.keepsIdentityOnDeath(source)
                        || VoluntaryBondTransfurService.isCompleting(source, player)
                        || isVoluntaryCompanion(source, player))) {
            if (existingPlayerData(player) != null) {
                appendClaimRetirement(event, player);
            }
            return;
        }
        ResourceLocation originalPlayerForm = currentForm(player);
        boolean darkYufengSplit = mode == Mode.ABSORPTION
                && isChangedType(originalType, "dark_latex_yufeng");
        boolean sourceWasRelated = hasPriorRelationship(source, player);
        UUID captureId = beginCapture(player, mode, decision.transfurVariant().getFormId());
        if (net.minecraftforge.fml.ModList.get().isLoaded("changed_survive_protocol")
                && !ProcessTransfur.isPlayerTransfurred(player)
                && decision.transfurVariant() != null) {
            CompoundTag exposure = new CompoundTag();
            exposure.putUUID(SOURCE_UUID, source.getUUID());
            exposure.putString(RESULT_PLAYER_FORM,
                    decision.transfurVariant().getFormId().toString());
            exposure.putString(REASON, reason.name());
            player.getPersistentData().put(CSP_EXPOSURE, exposure);
        }

        // Changed kills an absorbed player before invoking postTransfurListener.
        // Stage the claim now so PlayerEvent.Clone can carry it to the respawned
        // player; the listener below confirms it only after absorption succeeds.
        if (mode == Mode.ABSORPTION) {
            stageAbsorptionCapture(
                    player,
                    source,
                    reason,
                    originalType,
                    originalPlayerForm,
                    specialCompletion,
                    whiteKnightSplit,
                    darkYufengSplit,
                    sourceWasRelated,
                    !canNegotiate);
        }

        event.appendTransfurListener(result -> completeCapture(
                player,
                captureId,
                source,
                result,
                mode,
                reason,
                originalType,
                originalPlayerForm,
                specialCompletion,
                false,
                whiteKnightSplit,
                darkYufengSplit,
                sourceWasRelated,
                !canNegotiate));
    }

    public static boolean eligibleSource(
            ChangedEntity source,
            ServerPlayer player) {
        ResourceLocation sourceType = ForgeRegistries.ENTITY_TYPES
                .getKey(source.getType());
        boolean incompleteCompletion = isIncompleteSpecial(sourceType);
        return TakeoverService.allowsOrdinaryWithCurrentRule(source, player) && source.isAlive()
                && !LatexSocialMemory.isOrganic(source)
                && (LatexSocialMemory.isSocialLatex(source)
                        || incompleteCompletion)
                && (!CreatureSocialProfile.isPermanentlyExcluded(source)
                        || incompleteCompletion)
                && !VoluntaryBondTransfurService.isCompleting(source, player)
                && !isVoluntaryCompanion(source, player);
    }

    /**
     * Changed resolves the native white-knight/white-wolf and other fusion recipes
     * through its fusion event. Record every real creature fusion so /untf can
     * cleanly separate both sides even when negotiation rules are disabled.
     */
    public static void completeFusionCapture(
            ChangedEntity source,
            ServerPlayer player,
            IAbstractChangedEntity result,
            @Nullable TransfurVariant<?> targetVariant) {
        ResourceLocation originalPlayerForm = targetVariant == null
                ? null : targetVariant.getFormId();
        if (!source.isAlive()
                || net.parkabird.changedsynergy.npc.StoryNpcService.keepsIdentityOnDeath(source)
                || VoluntaryBondTransfurService.isCompleting(source, player)
                || !LatexFusionIntent.hasNativeRecipe(source.getSelfVariant(), targetVariant)) {
            return;
        }
        boolean negotiationDisabled = !TransfurConsciousness.isKept(player)
                || !LatexFusionIntent.mayCapture(source, targetVariant)
                || LatexSocialMemory.isOrganic(source)
                || isVoluntaryCompanion(source, player);
        ResourceLocation originalType = ForgeRegistries.ENTITY_TYPES
                .getKey(source.getType());
        boolean specialCompletion = isIncompleteSpecial(originalType);
        boolean whiteKnightSplit = LatexFusionIntent.isWhiteKnight(source)
                && LatexFusionIntent.isOrdinaryWhiteLatexWolf(targetVariant);
        Reason reason = LatexFusionIntent.reasonFor(source);
        boolean sourceWasRelated = hasPriorRelationship(source, player);
        // Fusion can arrive while an older absorption claim is still stored on
        // the player. Always retire that snapshot before recording this exact
        // knight, otherwise its name and appearance leak into the new claim.
        UUID captureId = beginCapture(currentPlayerEntity(player), Mode.ABSORPTION,
                result.getSelfVariant() == null ? null : result.getSelfVariant().getFormId());
        completeCapture(
                player,
                captureId,
                source,
                result,
                Mode.ABSORPTION,
                reason,
                originalType,
                originalPlayerForm,
                specialCompletion,
                true,
                whiteKnightSplit,
                isChangedType(originalType, "dark_latex_yufeng"),
                sourceWasRelated,
                negotiationDisabled);
        FactionHostilityGrace.beginGlobal(currentPlayerEntity(player));
    }

    public static boolean canNegotiate(
            ServerPlayer player,
            ChangedEntity source) {
        if (!ordinaryReversalEnabled() || TakeoverService.active(player)
                || TrueTransfurCompat.blocksReversal(player)) return false;
        CompoundTag data = existingPlayerData(player);
        refreshFailureCooldown(player, data);
        if (data == null
                || data.getBoolean(CAPTURE_PENDING)
                || data.getBoolean(NEGOTIATION_FAILED)
                || data.getBoolean(FORGIVEN)
                || Mode.ABSORPTION.name().equals(data.getString(MODE))
                || !data.hasUUID(SOURCE_UUID)
                || !source.isAlive()
                || source.isRemoved()
                || !player.getUUID().equals(sourceClaimant(source))) {
            return false;
        }

        ChangedEntity resolved = resolveSource(player, data);
        return resolved == source;
    }

    /** CSP completes infection later, outside Changed's assimilation callback. */
    public static void completeSurviveProtocolExposure(
            ServerPlayer player, ChangedEntity source) {
        CompoundTag previous = existingPlayerData(player);
        if (!net.minecraftforge.fml.ModList.get().isLoaded("changed_survive_protocol")
                || !player.getPersistentData().contains(CSP_EXPOSURE, Tag.TAG_COMPOUND)
                || previous != null && !previous.getBoolean(CAPTURE_PENDING)
                || !ProcessTransfur.isPlayerTransfurred(player)
                || !eligibleSource(source, player)) {
            return;
        }
        CompoundTag exposure = player.getPersistentData().getCompound(CSP_EXPOSURE);
        TransfurVariant<?> form = ProcessTransfur.getPlayerTransfurVariantSafe(player)
                .filter(instance -> !instance.isTemporaryFromSuit())
                .map(instance -> instance.getParent()).orElse(null);
        if (form == null || !exposure.hasUUID(SOURCE_UUID)
                || !source.getUUID().equals(exposure.getUUID(SOURCE_UUID))
                || !form.getFormId().toString().equals(
                        canonicalFormId(exposure.getString(RESULT_PLAYER_FORM)))) {
            return;
        }
        Reason reason;
        try {
            reason = Reason.valueOf(exposure.getString(REASON));
        } catch (IllegalArgumentException ignored) {
            return;
        }
        player.getPersistentData().remove(CSP_EXPOSURE);
        UUID captureId = beginCapture(player, Mode.ASSIMILATION, form.getFormId());
        completeCapture(player, captureId, source, null,
                Mode.ASSIMILATION, reason,
                ForgeRegistries.ENTITY_TYPES.getKey(source.getType()),
                null, false, false, false, false,
                hasPriorRelationship(source, player), false);
    }

    public static boolean canNegotiateAbsorption(ServerPlayer player) {
        if (!ordinaryReversalEnabled() || TakeoverService.active(player)) return false;
        CompoundTag data = existingPlayerData(player);
        refreshFailureCooldown(player, data);
        if (data == null
                || data.getBoolean(NEGOTIATION_FAILED)
                || data.getBoolean(FORGIVEN)
                || data.getBoolean(NEGOTIATION_DISABLED)
                || data.getBoolean(RELEASE_WHEN_SAFE)
                || !isAbsorptionClaim(data)) {
            return false;
        }
        if (!AbsorptionClaimRules.hasPriorForm(data) && TrueTransfurCompat.blocksReversal(player)) {
            return false;
        }
        return player.isAlive()
                && !player.isSpectator()
                && ProcessTransfur.isPlayerTransfurred(player);
    }

    public static boolean isReleaseQueued(ServerPlayer player) {
        return !TakeoverService.active(player)
                && AbsorptionClaimRules.isReleaseQueued(existingPlayerData(player));
    }

    public static boolean hasNegotiationWheelEntry(ServerPlayer player) {
        if (TakeoverService.active(player)) return false;
        CompoundTag data = existingPlayerData(player);
        return AbsorptionClaimRules.hasNegotiationEntry(
                data,
                ordinaryReversalEnabled(),
                TrueTransfurCompat.blocksReversal(player));
    }

    /** Remaining failed-negotiation lockout, in ticks. */
    public static long negotiationCooldownTicks(ServerPlayer player) {
        CompoundTag data = existingPlayerData(player);
        refreshFailureCooldown(player, data);
        if (data == null || !data.getBoolean(NEGOTIATION_FAILED)) {
            return 0L;
        }
        return Math.max(0L, data.getLong(NEGOTIATION_RETRY_AT)
                - player.level().getGameTime());
    }

    /** True for the exact assimilator even while its retry cooldown is active. */
    public static boolean isNegotiationSourceFor(
            ServerPlayer player,
            ChangedEntity source) {
        CompoundTag data = existingPlayerData(player);
        if (data == null
                || data.getBoolean(CAPTURE_PENDING)
                || Mode.ABSORPTION.name().equals(data.getString(MODE))
                || !data.hasUUID(SOURCE_UUID)
                || !player.getUUID().equals(sourceClaimant(source))) {
            return false;
        }
        ChangedEntity resolved = resolveSource(player, data);
        return resolved == source;
    }

    public static Optional<View> view(ServerPlayer player) {
        if (TakeoverService.active(player)) return Optional.empty();
        CompoundTag data = existingPlayerData(player);
        if (data == null || data.getBoolean(FORGIVEN)
                || data.getBoolean(NEGOTIATION_DISABLED)
                || data.getBoolean(CAPTURE_PENDING)
                || !data.hasUUID(SOURCE_UUID)) {
            return Optional.empty();
        }
        return Optional.of(readView(data));
    }

    /** One forgiveness reward per claim; the player keeps their present body. */
    public static boolean forgive(ServerPlayer player, @Nullable ChangedEntity source) {
        boolean absorption = source == null;
        if (absorption ? !canNegotiateAbsorption(player) : !canNegotiate(player, source)) return false;
        CompoundTag data = existingPlayerData(player);
        ChangedEntity recipient = source;
        if (absorption) {
            var typeId = readLocation(data, ORIGINAL_SOURCE_TYPE);
            if (typeId == null) typeId = readLocation(data, SOURCE_TYPE);
            var type = data.getBoolean(SPECIAL_COMPLETION)
                    ? entityTypeForForm(player.server, readLocation(data, RESULT_PLAYER_FORM))
                    : typeId == null ? null : ForgeRegistries.ENTITY_TYPES.getValue(typeId);
            var created = type == null ? null : type.create(player.serverLevel());
            if (!(created instanceof ChangedEntity original) || !data.contains(SOURCE_SNAPSHOT, Tag.TAG_COMPOUND)) return false;
            var snapshot = data.getCompound(SOURCE_SNAPSHOT).copy();
            if (data.getBoolean(SPECIAL_COMPLETION)) snapshot.remove("Attributes");
            loadSourceSnapshot(original, snapshot, data.getUUID(SOURCE_UUID));
            original.setPos(player.position());
            recipient = original;
        }
        CreaturePersonality.establishRelationship(recipient, player);
        CreaturePersonality.adjustFamiliarity(recipient, player, 8);
        player.closeContainer();
        NpcDialogue.trigger(recipient, player, Cue.NEGOTIATION_FORGIVEN);
        if (absorption) {
            // Keep the swallowed individual's snapshot for medicine/commands that later separate them.
            captureSourceState(data, recipient, data.getBoolean(SPECIAL_COMPLETION));
            data.putBoolean(SOURCE_WAS_RELATED, true);
            data.putBoolean(FORGIVEN, true);
            syncAbsorptionState(player, false);
            recipient.discard();
        } else abandonClaim(player);
        return true;
    }

    public static boolean claimOpeningLine(
            ServerPlayer player,
            ChangedEntity source) {
        if (!canNegotiate(player, source)) {
            return false;
        }
        CompoundTag data = playerData(player);
        if (data.getBoolean(OPENED)) {
            return false;
        }
        data.putBoolean(OPENED, true);
        View view = readView(data);
        NpcDialogue.trigger(source, player,
                view.specialCompletion()
                        ? Cue.NEGOTIATION_OPEN_COMPLETION
                        : view.mode() == Mode.ABSORPTION
                                ? Cue.NEGOTIATION_OPEN_ABSORPTION
                                : Cue.NEGOTIATION_OPEN_ASSIMILATION);
        return true;
    }

    /** Opens the voice of the latex creature currently surrounding the player. */
    public static boolean claimAbsorptionOpeningLine(ServerPlayer player) {
        if (!canNegotiateAbsorption(player)) {
            return false;
        }
        CompoundTag data = playerData(player);
        if (data.getBoolean(OPENED)) {
            return false;
        }
        data.putBoolean(OPENED, true);
        sendAbsorptionLine(player, data, "open");
        return true;
    }

    public static void attempt(
            ServerPlayer player,
            ChangedEntity source,
            Approach approach) {
        if (!canNegotiate(player, source)) {
            return;
        }
        CompoundTag data = playerData(player);
        long now = source.level().getGameTime();
        if (data.getLong(NEXT_ATTEMPT) > now) {
            return;
        }
        data.putLong(NEXT_ATTEMPT, now + 8L);

        View before = readView(data);
        if (before.used(approach)) {
            return;
        }
        int foodBribeSlot = approach == Approach.FOOD_BRIBE
                ? findFoodBribeSlot(player, source) : -1;
        if (approach == Approach.FOOD_BRIBE && foodBribeSlot < 0) {
            player.displayClientMessage(Component.translatable(
                    "message.changed_synergy.negotiation.no_bribe_food"),
                    true);
            return;
        }
        boolean goldenFoodBribe = approach == Approach.FOOD_BRIBE
                && RelationshipFavorService.isGoldenOrange(
                        player.getInventory().getItem(foodBribeSlot));
        if (goldenFoodBribe) {
            RelationshipFavorService.applyGoldenOrangeBenefits(
                    source, player.getInventory().getItem(foodBribeSlot));
        }
        if (approach == Approach.FOOD_BRIBE) {
            consumeFoodBribeSlot(player, foodBribeSlot);
        }
        Trait trait = CreaturePersonality.dominantTrait(source);
        int usedApproaches = before.usedApproaches()
                | approachBit(approach);
        int gain = approach == Approach.FOOD_BRIBE
                ? foodBribeGain(before.reason(), trait)
                        + (goldenFoodBribe ? 6 : 0)
                : Math.max(2, approachGain(
                        approach, before.reason(), trait,
                        before.specialCompletion())
                        + sequenceModifier(
                                before.reason(), approach,
                                Integer.bitCount(before.usedApproaches()
                                        & CORE_APPROACHES_MASK)));
        int progress = Math.min(before.required(), before.progress() + gain);
        data.putInt(USED_APPROACHES, usedApproaches);
        data.putInt(PROGRESS, progress);
        data.putInt(ATTEMPTS, before.attempts() + 1);

        if (progress >= before.required()) {
            beginRelease(player, source, readView(data), before);
            return;
        }

        if ((usedApproaches & CORE_APPROACHES_MASK)
                == CORE_APPROACHES_MASK) {
            beginFailureCooldown(data, now);
            NpcDialogue.trigger(
                    source, player, Cue.NEGOTIATION_FAILED);
            return;
        }

        boolean poorFit = gain <= 7;
        NpcDialogue.trigger(
                source,
                player,
                poorFit ? Cue.NEGOTIATION_RESIST : switch (approach) {
                    case REASON -> Cue.NEGOTIATION_REASON;
                    case EMPATHY -> Cue.NEGOTIATION_EMPATHY;
                    case APOLOGY -> Cue.NEGOTIATION_APOLOGY;
                    case BARGAIN -> Cue.NEGOTIATION_BARGAIN;
                    case INSIST -> Cue.NEGOTIATION_INSIST;
                    case FOOD_BRIBE -> Cue.NEGOTIATION_FOOD_BRIBE;
                });
    }

    /**
     * Advances an absorption negotiation without materialising a duplicate
     * creature beside the player.  The original individual's snapshot stays
     * on the player until a successful separation restores the correct body.
     */
    public static void attemptAbsorption(
            ServerPlayer player,
            Approach approach) {
        if (!canNegotiateAbsorption(player)) {
            return;
        }
        CompoundTag data = playerData(player);
        long now = player.level().getGameTime();
        if (data.getLong(NEXT_ATTEMPT) > now) {
            return;
        }
        data.putLong(NEXT_ATTEMPT, now + 8L);

        View before = readView(data);
        if (before.used(approach)) {
            return;
        }
        int foodBribeSlot = approach == Approach.FOOD_BRIBE
                ? findAbsorptionFoodBribeSlot(player, data) : -1;
        if (approach == Approach.FOOD_BRIBE && foodBribeSlot < 0) {
            player.displayClientMessage(Component.translatable(
                    "message.changed_synergy.negotiation.no_bribe_food"),
                    true);
            return;
        }
        boolean goldenFoodBribe = approach == Approach.FOOD_BRIBE
                && RelationshipFavorService.isGoldenOrange(
                        player.getInventory().getItem(foodBribeSlot));
        Trait trait = sourceTrait(data);
        int usedApproaches = before.usedApproaches()
                | approachBit(approach);
        int gain = approach == Approach.FOOD_BRIBE
                ? foodBribeGain(before.reason(), trait)
                        + (goldenFoodBribe ? 6 : 0)
                : Math.max(2, approachGain(
                        approach, before.reason(), trait,
                        before.specialCompletion())
                        + sequenceModifier(
                                before.reason(), approach,
                                Integer.bitCount(before.usedApproaches()
                                        & CORE_APPROACHES_MASK)));
        data.putInt(USED_APPROACHES, usedApproaches);
        data.putInt(PROGRESS,
                Math.min(before.required(), before.progress() + gain));
        data.putInt(ATTEMPTS, before.attempts() + 1);

        if (data.getInt(PROGRESS) >= before.required()) {
            boolean released = completeAbsorptionRelease(player, data.copy(), true, false);
            if (released && approach == Approach.FOOD_BRIBE) {
                consumeFoodBribeSlot(player, foodBribeSlot);
            }
            return;
        }

        if (approach == Approach.FOOD_BRIBE) {
            consumeFoodBribeSlot(player, foodBribeSlot);
        }

        if ((usedApproaches & CORE_APPROACHES_MASK)
                == CORE_APPROACHES_MASK) {
            beginFailureCooldown(data, now);
            sendAbsorptionLine(player, data, "failed");
            syncAbsorptionState(player, true);
            return;
        }

        sendAbsorptionLine(
                player,
                data,
                gain <= 7 ? "resist" : switch (approach) {
                    case REASON -> "reason";
                    case EMPATHY -> "empathy";
                    case APOLOGY -> "apology";
                    case BARGAIN -> "bargain";
                    case INSIST -> "insist";
                    case FOOD_BRIBE -> "food_bribe";
                });
    }

    public static Trait absorptionSourceTrait(ServerPlayer player) {
        CompoundTag data = existingPlayerData(player);
        return data == null ? Trait.CURIOUS : sourceTrait(data);
    }

    public static boolean canOfferFoodBribe(
            ServerPlayer player,
            @Nullable ChangedEntity source) {
        CompoundTag data = existingPlayerData(player);
        if (data == null) {
            return false;
        }
        ChangedEntity target = source;
        boolean temporary = false;
        if (target == null) {
            target = createFoodProfile(player, data);
            temporary = target != null;
        }
        if (target == null) {
            return false;
        }
        boolean available = findFoodBribeSlot(player, target) >= 0;
        if (temporary) {
            target.discard();
        }
        return available;
    }

    /** Whether this negotiation uses cooked fish instead of an orange offer. */
    public static boolean usesFelineFoodBribe(
            ServerPlayer player,
            @Nullable ChangedEntity source) {
        CompoundTag data = existingPlayerData(player);
        if (data == null) {
            return false;
        }
        ChangedEntity target = source;
        boolean temporary = false;
        if (target == null) {
            target = createFoodProfile(player, data);
            temporary = target != null;
        }
        boolean feline = target != null
                && RelationshipFavorService.isFeline(target);
        if (temporary) {
            target.discard();
        }
        return feline;
    }

    public static Component absorptionSourceName(ServerPlayer player) {
        CompoundTag data = existingPlayerData(player);
        if (data == null || data.getString(SOURCE_NAME).isBlank()) {
            return Component.translatable(
                    "menu.changed_synergy.negotiation.surrounding_creature");
        }
        return Component.literal(data.getString(SOURCE_NAME));
    }

    public static CompoundTag absorptionSourceAppearance(ServerPlayer player) {
        CompoundTag data = existingPlayerData(player);
        return data != null && data.contains(SOURCE_APPEARANCE, Tag.TAG_COMPOUND)
                ? data.getCompound(SOURCE_APPEARANCE).copy()
                : new CompoundTag();
    }

    public static boolean isNegotiationSource(ChangedEntity source) {
        if (!source.getPersistentData().contains(
                SOURCE_ROOT, Tag.TAG_COMPOUND)) {
            return false;
        }
        CompoundTag marker = source.getPersistentData().getCompound(SOURCE_ROOT);
        return marker.hasUUID(CLAIMED_PLAYER)
                && !marker.getBoolean(CAPTURE_PENDING);
    }

    public static boolean hasReleaseHold(ChangedEntity source) {
        return source.getPersistentData().contains(RELEASE_ROOT, Tag.TAG_COMPOUND)
                && source.getPersistentData().getCompound(RELEASE_ROOT)
                        .hasUUID(RELEASE_PLAYER);
    }

    public static boolean isReleaseHoldTarget(
            ChangedEntity source,
            LivingEntity target) {
        CompoundTag release = source.getPersistentData()
                .getCompound(RELEASE_ROOT);
        return release.hasUUID(RELEASE_PLAYER)
                && target.getUUID().equals(release.getUUID(RELEASE_PLAYER))
                && (release.getBoolean(RELEASE_BONDED)
                    || release.getBoolean(RELEASE_RITE)
                    || target instanceof ServerPlayer player
                        && releaseMatchesClaim(source, player, release));
    }

    public static boolean beginRiteReleaseHold(
            ChangedEntity npc,
            ServerPlayer player) {
        if (npc == null || player == null
                || !npc.isAlive() || npc.isRemoved()
                || !player.isAlive() || player.isSpectator()
                || npc.level() != player.level()
                || player.distanceToSqr(npc) > 64.0D
                || hasReleaseHold(npc)
                || isReleaseParticipant(player)) {
            return false;
        }
        long now = npc.level().getGameTime();
        CompoundTag release = new CompoundTag();
        release.putUUID(RELEASE_PLAYER, player.getUUID());
        release.putLong(RELEASE_REVERSE_AT, now + 40L);
        release.putLong(RELEASE_END_AT, now + 80L);
        release.putBoolean(RELEASE_REVERSED, false);
        release.putBoolean(RELEASE_RITE, true);
        npc.getPersistentData().put(RELEASE_ROOT, release);
        trackReleaseHold(player.getUUID(), now + 80L);
        player.closeContainer();

        if (CreatureGrabService.tryStartNegotiatedRelease(npc, player, 80)) {
            NpcDialogue.trigger(npc, player, Cue.BOND_REVERSE_HOLD);
            return true;
        }

        applyPlayerReversal(player, false);
        release.putBoolean(RELEASE_REVERSED, true);
        npc.getPersistentData().put(RELEASE_ROOT, release);
        finishReleaseHold(npc, player);
        return true;
    }

    private static boolean releaseMatchesClaim(ChangedEntity source, ServerPlayer player,
            CompoundTag release) {
        CompoundTag data = existingPlayerData(player);
        return data != null && !data.getBoolean(CAPTURE_PENDING)
                && data.hasUUID(SOURCE_UUID) && source.getUUID().equals(data.getUUID(SOURCE_UUID))
                && (release.hasUUID(CAPTURE_ID)
                    ? matchesCapture(data, release.getUUID(CAPTURE_ID)) : !data.hasUUID(CAPTURE_ID));
    }

    public static boolean isReleaseHoldActive(
            ChangedEntity source,
            LivingEntity target) {
        return isReleaseHoldTarget(source, target)
                && source.getPersistentData().getCompound(RELEASE_ROOT)
                        .getLong(RELEASE_END_AT) >= source.level().getGameTime();
    }

    @Nullable
    public static ServerPlayer releaseHoldPlayer(ChangedEntity source) {
        if (!(source.level() instanceof ServerLevel level)
                || !hasReleaseHold(source)) {
            return null;
        }
        return level.getServer().getPlayerList().getPlayer(
                source.getPersistentData().getCompound(RELEASE_ROOT)
                        .getUUID(RELEASE_PLAYER));
    }

    public static boolean isReleaseParticipant(LivingEntity entity) {
        if (entity instanceof ChangedEntity source) {
            return hasReleaseHold(source)
                    && source.getPersistentData().getCompound(RELEASE_ROOT)
                            .getLong(RELEASE_END_AT) >= source.level().getGameTime();
        }
        if (!(entity instanceof ServerPlayer player)) {
            return false;
        }
        Long trackedUntil = ACTIVE_RELEASE_PLAYERS.get(player.getUUID());
        if (trackedUntil == null) {
            return false;
        }
        if (trackedUntil < player.level().getGameTime()) {
            ACTIVE_RELEASE_PLAYERS.remove(player.getUUID(), trackedUntil);
            return false;
        }
        CompoundTag data = existingPlayerData(player);
        if (data != null && data.hasUUID(SOURCE_UUID)) {
            ChangedEntity source = resolveSource(player, data);
            if (source != null && isReleaseHoldTarget(source, player)) {
                return true;
            }
        }
        for (ChangedEntity candidate : player.level().getEntitiesOfClass(
                ChangedEntity.class,
                player.getBoundingBox().inflate(32.0D),
                source -> isReleaseHoldActive(source, player))) {
            return true;
        }
        return false;
    }

    /** Familiarity that lets a latex beast retract a coating without a bond. */
    public static final int REVERSE_FAMILIARITY = 50;

    /** A bond still qualifies. Otherwise the beast needs {@link #REVERSE_FAMILIARITY}. */
    public static boolean hasReversalRelationship(ChangedEntity source, ServerPlayer player) {
        return LatexSocialMemory.isPetOwner(source, player)
                || CreaturePersonality.familiarity(source, player) >= REVERSE_FAMILIARITY;
    }

    /** Whether this latex beast may retract a non-organic coating from the player. */
    public static boolean canBondedReversal(
            ChangedEntity source,
            ServerPlayer player) {
        return ordinaryReversalEnabled()
                && source.isAlive()
                && !source.isRemoved()
                && player.isAlive()
                && !player.isSpectator()
                && source.level() == player.level()
                && player.distanceToSqr(source) <= 64.0D
                && hasReversalRelationship(source, player)
                && !LatexSocialMemory.isOrganic(source)
                && !hasAbsorptionClaim(player)
                && !isReleaseParticipant(player)
                && ProcessTransfur.isPlayerTransfurred(player)
                && !isOrganicPlayerForm(player)
                && ProcessTransfur.getPlayerTransfurVariantSafe(player)
                        .map(instance -> !instance.isTemporaryFromSuit()
                                && HunterFaction.of(source) == HunterFaction.of(instance.getChangedEntity()))
                        .orElse(false);
    }

    private static boolean canContinueBondedReversal(
            ChangedEntity source,
            ServerPlayer player,
            CompoundTag release) {
        if (!source.isAlive()
                || source.isRemoved()
                || !player.isAlive()
                || source.level() != player.level()
                || !hasReversalRelationship(source, player)
                || LatexSocialMemory.isOrganic(source)) {
            return false;
        }
        if (release.getBoolean(RELEASE_REVERSED)) {
            return true;
        }
        return ordinaryReversalEnabled()
                && !TrueTransfurCompat.blocksReversal(player)
                && !player.isSpectator()
                && player.distanceToSqr(source) <= 64.0D
                && !hasAbsorptionClaim(player)
                && ProcessTransfur.isPlayerTransfurred(player)
                && !isOrganicPlayerForm(player)
                && ProcessTransfur.getPlayerTransfurVariantSafe(player)
                        .map(instance -> !instance.isTemporaryFromSuit()
                                && HunterFaction.of(source) == HunterFaction.of(instance.getChangedEntity()))
                        .orElse(false);
    }

    private static boolean canContinueRiteReversal(
            ChangedEntity source,
            ServerPlayer player,
            CompoundTag release) {
        if (!source.isAlive()
                || source.isRemoved()
                || !player.isAlive()
                || source.level() != player.level()) {
            return false;
        }
        if (release.getBoolean(RELEASE_REVERSED)) {
            return true;
        }
        return !TrueTransfurCompat.blocksReversal(player)
                && !player.isSpectator()
                && player.distanceToSqr(source) <= 64.0D
                && ProcessTransfur.isPlayerTransfurred(player)
                && net.parkabird.changedsynergy.npc.NpcRites.reversible(player);
    }

    /** Starts the same secure, QTE-free hold used after a successful negotiation. */
    public static boolean beginBondedReversal(
            ChangedEntity source,
            ServerPlayer player) {
        if (hasReleaseHold(source)
                || !canBondedReversal(source, player)) {
            return false;
        }
        if (TrueTransfurCompat.blocksReversal(player)) {
            NpcDialogue.trigger(source, player, Cue.BOND_REVERSE_UNSAFE);
            return false;
        }
        long now = source.level().getGameTime();
        CompoundTag release = new CompoundTag();
        release.putUUID(RELEASE_PLAYER, player.getUUID());
        release.putLong(RELEASE_REVERSE_AT, now + RELEASE_REVERSE_DELAY);
        release.putLong(RELEASE_END_AT, now + RELEASE_DURATION);
        release.putBoolean(RELEASE_REVERSED, false);
        release.putBoolean(RELEASE_BONDED, true);
        source.getPersistentData().put(RELEASE_ROOT, release);
        trackReleaseHold(player.getUUID(), now + RELEASE_DURATION);
        player.closeContainer();

        if (CreatureGrabService.tryStartNegotiatedRelease(
                source, player, RELEASE_DURATION)) {
            NpcDialogue.trigger(source, player, Cue.BOND_REVERSE_HOLD);
            return true;
        }

        applyPlayerReversal(player, false);
        release.putBoolean(RELEASE_REVERSED, true);
        source.getPersistentData().put(RELEASE_ROOT, release);
        finishReleaseHold(source, player);
        return true;
    }

    public static ReleaseHoldStep advanceReleaseHold(
            ChangedEntity source,
            ServerPlayer player) {
        CompoundTag release = source.getPersistentData()
                .getCompound(RELEASE_ROOT);
        boolean bondedReversal = release.getBoolean(RELEASE_BONDED);
        boolean riteReversal = release.getBoolean(RELEASE_RITE);
        if (!source.isAlive()
                || !player.isAlive()
                || source.level() != player.level()
                || (riteReversal
                        ? !canContinueRiteReversal(source, player, release)
                        : (bondedReversal
                                ? !canContinueBondedReversal(source, player, release)
                                : !canNegotiate(player, source)))
                || !isReleaseHoldTarget(source, player)) {
            return ReleaseHoldStep.ABORT;
        }
        long now = source.level().getGameTime();
        boolean reversedNow = false;
        if (!release.getBoolean(RELEASE_REVERSED)
                && now >= release.getLong(RELEASE_REVERSE_AT)) {
            applyPlayerReversal(
                    player,
                    !bondedReversal
                            && !riteReversal
                            && readView(playerData(player)).whiteKnightSplit());
            release.putBoolean(RELEASE_REVERSED, true);
            reversedNow = true;
        }
        if (now >= release.getLong(RELEASE_END_AT)) {
            return ReleaseHoldStep.COMPLETE;
        }
        return reversedNow ? ReleaseHoldStep.REVERSED
                : ReleaseHoldStep.HOLDING;
    }

    public static void finishReleaseHold(
            ChangedEntity source,
            ServerPlayer player) {
        CompoundTag release = source.getPersistentData()
                .getCompound(RELEASE_ROOT);
        boolean bondedReversal = release.getBoolean(RELEASE_BONDED);
        boolean riteReversal = release.getBoolean(RELEASE_RITE);
        if (!isReleaseHoldTarget(source, player)
                || (riteReversal
                        ? !canContinueRiteReversal(source, player, release)
                        : (bondedReversal
                                ? !canContinueBondedReversal(source, player, release)
                                : !canNegotiate(player, source)))) {
            abortReleaseHold(source, player);
            return;
        }
        completeReleaseHold(source, player, release, true);
    }

    private static void completeReleaseHold(
            ChangedEntity source,
            ServerPlayer player,
            CompoundTag release,
            boolean playDialogue) {
        boolean bondedReversal = release.getBoolean(RELEASE_BONDED);
        boolean riteReversal = release.getBoolean(RELEASE_RITE);
        if (riteReversal || bondedReversal) {
            if (!release.getBoolean(RELEASE_REVERSED)) {
                applyPlayerReversal(player, false);
            }
            source.getPersistentData().remove(RELEASE_ROOT);
            clearReleaseHoldTrack(player.getUUID());
            if (riteReversal) {
                net.parkabird.changedsynergy.npc.NpcRites.clearReversibleForm(player);
            }
            LatexSocialMemory.clearHostilityToward(source, player);
            abandonClaim(player);
            if (playDialogue && source.level() == player.level()) {
                NpcDialogue.trigger(source, player, Cue.BOND_REVERSE_COMPLETE);
            }
            return;
        }

        CompoundTag data = existingPlayerData(player);
        if (data == null || !releaseMatchesClaim(source, player, release)) {
            source.getPersistentData().remove(RELEASE_ROOT);
            clearReleaseHoldTrack(player.getUUID());
            return;
        }
        View view = readView(data);
        boolean fusionSplit = data.getBoolean(FUSION_SPLIT);
        if (!release.getBoolean(RELEASE_REVERSED)) {
            applyPlayerReversal(player, view.whiteKnightSplit());
        }
        source.getPersistentData().remove(RELEASE_ROOT);
        clearReleaseHoldTrack(player.getUUID());
        source.getPersistentData().remove(SOURCE_ROOT);

        LatexSocialMemory.settleAfterNegotiatedRelease(source, player);
        FactionHostilityGrace.begin(source, player);
        LatexSocialEvents.clearPendingCombatReactions(source, player);
        CreaturePersonality.establishRelationship(source, player);
        source.setPersistenceRequired();
        if (fusionSplit) {
            LatexFusionIntent.beginReleaseCooldown(source, player);
        }
        if (playDialogue && source.level() == player.level()) {
            NpcDialogue.trigger(source, player, releaseCue(view));
        }
        net.parkabird.changedsynergy.advancement.SynergyAdvancements.grant(
                player,
                net.parkabird.changedsynergy.advancement.SynergyAdvancements
                        .NEGOTIATED_RELEASE);
        if (fusionSplit) {
            net.parkabird.changedsynergy.advancement.SynergyAdvancements.grant(
                    player,
                    net.parkabird.changedsynergy.advancement.SynergyAdvancements
                            .FUSION_SEPARATION);
        }
        clearPlayerData(player);
    }

    private static void completeInterruptedRelease(
            ChangedEntity source,
            ServerPlayer player,
            CompoundTag release) {
        release.putBoolean(RELEASE_REVERSED, true);
        completeReleaseHold(source, player, release, false);
    }

    public static void abortReleaseHold(
            ChangedEntity source,
            @Nullable ServerPlayer player) {
        CompoundTag release = source.getPersistentData()
                .getCompound(RELEASE_ROOT).copy();
        boolean bondedReversal = release.getBoolean(RELEASE_BONDED);
        boolean riteReversal = release.getBoolean(RELEASE_RITE);
        source.getPersistentData().remove(RELEASE_ROOT);
        if (release.hasUUID(RELEASE_PLAYER)) {
            clearReleaseHoldTrack(release.getUUID(RELEASE_PLAYER));
        } else if (player != null) {
            clearReleaseHoldTrack(player.getUUID());
        }
        if (player != null && release.getBoolean(RELEASE_REVERSED)) {
            completeInterruptedRelease(source, player, release);
            return;
        }
        if (player != null && !bondedReversal && !riteReversal && releaseMatchesClaim(source, player, release)) {
            CompoundTag data = existingPlayerData(player);
            if (data != null) {
                data.putInt(PROGRESS, release.getInt(RELEASE_PREVIOUS_PROGRESS));
                data.putInt(USED_APPROACHES, release.getInt(RELEASE_PREVIOUS_USED));
                data.putInt(ATTEMPTS, release.getInt(RELEASE_PREVIOUS_ATTEMPTS));
                data.putLong(NEXT_ATTEMPT, source.level().getGameTime() + 10L);
            }
        }
    }

    /** Recovers an expired hold after reload or when the optional Addon bridge is absent. */
    public static void tickReleaseHoldRecovery(ChangedEntity source) {
        if (!hasReleaseHold(source)) {
            return;
        }
        CompoundTag release = source.getPersistentData().getCompound(RELEASE_ROOT);
        if (release.getLong(RELEASE_END_AT) >= source.level().getGameTime()) {
            if (release.hasUUID(RELEASE_PLAYER)) {
                trackReleaseHold(release.getUUID(RELEASE_PLAYER), release.getLong(RELEASE_END_AT));
            }
            return;
        }
        ServerPlayer player = releaseHoldPlayer(source);
        if (player == null) {
            // Keep the expired marker as inert recovery data. It no longer grants
            // damage immunity and can be resolved when the player returns.
            return;
        }
        // A completed negotiation remains committed across a skipped tick,
        // chunk unload or server restart. finishReleaseHold applies a pending
        // reversal, while its validation still rejects a genuinely stale or
        // mismatched player/source pair.
        finishReleaseHold(source, player);
    }

    public static void copySourceMarker(
            ChangedEntity previous,
            ChangedEntity replacement) {
        CompoundTag from = previous.getPersistentData();
        if (from.contains(SOURCE_ROOT, Tag.TAG_COMPOUND)) {
            replacement.getPersistentData().put(
                    SOURCE_ROOT,
                    from.getCompound(SOURCE_ROOT).copy());
        }
        if (from.contains(RELEASE_ROOT, Tag.TAG_COMPOUND)) {
            CompoundTag release = from.getCompound(RELEASE_ROOT).copy();
            replacement.getPersistentData().put(RELEASE_ROOT, release);
            if (release.hasUUID(RELEASE_PLAYER)) {
                trackReleaseHold(release.getUUID(RELEASE_PLAYER), release.getLong(RELEASE_END_AT));
            }
        }
    }

    public static void replaceSourceReference(
            ServerPlayer player,
            UUID previous,
            UUID replacement) {
        CompoundTag data = existingPlayerData(player);
        if (data != null && data.hasUUID(SOURCE_UUID)
                && previous.equals(data.getUUID(SOURCE_UUID))) {
            data.putUUID(SOURCE_UUID, replacement);
        }
    }

    public static void copyPlayerData(
            ServerPlayer original,
            ServerPlayer clone) {
        CompoundTag originalPersisted = PlayerPersistentData.get(original);
        if (originalPersisted.contains(PLAYER_ROOT, Tag.TAG_COMPOUND)
                && !expiredCapture(original, originalPersisted.getCompound(PLAYER_ROOT))) {
            PlayerPersistentData.get(clone).put(
                    PLAYER_ROOT,
                    originalPersisted.getCompound(PLAYER_ROOT).copy());
        } else {
            PlayerPersistentData.get(clone).remove(PLAYER_ROOT);
        }
    }

    private static UUID beginCapture(ServerPlayer player, Mode mode,
            @Nullable ResourceLocation expectedForm) {
        clearPreviousClaim(player);
        releaseAbsorbedStoryNpcRecord(player, existingPlayerData(player));
        player.getPersistentData().remove(CSP_EXPOSURE);
        CompoundTag data = new CompoundTag();
        PlayerPersistentData.get(player).put(PLAYER_ROOT, data);
        UUID id = captureId(data);
        data.putString(MODE, mode.name());
        data.putBoolean(CAPTURE_PENDING, true);
        data.putLong(CAPTURE_PENDING_AT, player.server.overworld().getGameTime());
        putLocation(data, EXPECTED_PLAYER_FORM, expectedForm);
        syncAbsorptionState(player, false);
        return id;
    }

    private static UUID captureId(CompoundTag data) {
        if (!data.hasUUID(CAPTURE_ID)) data.putUUID(CAPTURE_ID, UUID.randomUUID());
        return data.getUUID(CAPTURE_ID);
    }

    private static boolean matchesCapture(@Nullable CompoundTag data, UUID id) {
        return data != null && data.hasUUID(CAPTURE_ID) && id.equals(data.getUUID(CAPTURE_ID));
    }

    private static boolean expiredCapture(ServerPlayer player, CompoundTag data) {
        if (!data.getBoolean(CAPTURE_PENDING)) return false;
        long age = player.server.overworld().getGameTime() - data.getLong(CAPTURE_PENDING_AT);
        return !data.hasUUID(CAPTURE_ID) || !data.contains(CAPTURE_PENDING_AT, Tag.TAG_LONG)
                || age < 0L || age >= CAPTURE_TIMEOUT_TICKS;
    }

    private static void appendClaimRetirement(
            TransfurEvents.LatexAssimilationDecisionEvent event, ServerPlayer player) {
        CompoundTag previous = existingPlayerData(player);
        if (previous == null) return;
        UUID id = captureId(previous);
        event.appendTransfurListener(ignored -> {
            ServerPlayer current = currentPlayerEntity(player);
            if (matchesCapture(existingPlayerData(current), id)) abandonClaim(current);
        });
    }

    private record GenderChange(UUID player, ResourceLocation from, ResourceLocation to) {}
    private static final ThreadLocal<GenderChange> GENDER_CHANGE = new ThreadLocal<>();

    /** Restrict continuity to a real native gender switch, including a setter cancelled by another mod. */
    public static void switchGender(IAbstractChangedEntity entity, TransfurVariant<?> opposite) {
        if (!(entity.getEntity() instanceof ServerPlayer player)
                || !net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.getOpposite(entity.getSelfVariant())
                    .filter(form -> form == opposite).isPresent()) {
            entity.replaceVariant(opposite);
            return;
        }
        GenderChange previous = GENDER_CHANGE.get();
        GENDER_CHANGE.set(new GenderChange(player.getUUID(), entity.getSelfVariant().getFormId(), opposite.getFormId()));
        try { entity.replaceVariant(opposite); }
        finally {
            if (previous == null) GENDER_CHANGE.remove(); else GENDER_CHANGE.set(previous);
        }
    }

    private static boolean matchesResultForm(ServerPlayer player, CompoundTag data) {
        ResourceLocation actual = currentForm(player);
        ResourceLocation expected = readLocation(data, RESULT_PLAYER_FORM);
        return actual == null || !data.getBoolean(EXTERNAL_FORM_REMOVED)
                && (expected == null || actual.equals(expected));
    }

    /** Called after the common Changed setter, including direct command/mod reversals. */
    public static void onFormAssigned(ServerPlayer player) {
        // Saved forms load before the connection and full variant data exist.
        // The existing login/respawn callback validates them in onPlayerReady.
        if (player.connection == null) return;
        CompoundTag data = existingPlayerData(player);
        if (data == null) {
            if (currentForm(player) == null) player.getPersistentData().remove(CSP_EXPOSURE);
            return;
        }
        ResourceLocation actual = currentForm(player);
        if (data.getBoolean(CAPTURE_PENDING)) {
            // Native absorption kills before confirming the capture. A death-time
            // reset must not consume the clone-safe pending snapshot.
            if (actual == null && !player.isAlive()
                    && Mode.ABSORPTION.name().equals(data.getString(MODE))) return;
            if (expiredCapture(player, data) || actual == null
                    || !actual.equals(readLocation(data, EXPECTED_PLAYER_FORM))) {
                player.getPersistentData().remove(CSP_EXPOSURE);
                abandonClaim(player);
            }
            return;
        }
        if (data.getBoolean(ABSORPTION_RELEASING)) return;
        GenderChange gender = GENDER_CHANGE.get();
        if (gender != null && gender.player().equals(player.getUUID()) && gender.to().equals(actual)
                && gender.from().equals(readLocation(data, RESULT_PLAYER_FORM))
                && !data.getBoolean(EXTERNAL_FORM_REMOVED)) {
            putLocation(data, RESULT_PLAYER_FORM, actual);
        }
        // Same-form/no-op setters need no lookup through loaded creature claims.
        if (actual != null && matchesResultForm(player, data)) return;
        if (isReleaseParticipant(player)) return;
        if (!matchesResultForm(player, data)) {
            player.getPersistentData().remove(CSP_EXPOSURE);
            abandonClaim(player);
        } else if (actual == null && !data.getBoolean(FORM_RESTORE_PENDING)) {
            onExternalUntransfur(player);
            if (existingPlayerData(player) == data) data.putBoolean(EXTERNAL_FORM_REMOVED, true);
        }
    }

    public static void onPlayerReady(ServerPlayer player) {
        if (TakeoverService.active(player)) return;
        CompoundTag data = existingPlayerData(player);
        if (data != null && data.getBoolean(CAPTURE_PENDING)) {
            // Only the Changed post-transfur listener may confirm a staged
            // absorption. A pending record on login/respawn means the attempt
            // never reached its successful completion callback.
            abandonClaim(player);
            return;
        }
        if (data != null && !matchesResultForm(player, data) && !isReleaseParticipant(player)) {
            abandonClaim(player);
            return;
        }
        if (data != null && data.getBoolean(FORM_RESTORE_PENDING)) {
            if (!ProcessTransfur.isPlayerTransfurred(player)) {
                if (!restoreCapturedResultForm(player, data)) {
                    abandonClaim(player);
                    return;
                }
            }
            data.putBoolean(FORM_RESTORE_PENDING, false);
        }
        // Death, commands and third-party reversal paths do not all emit the
        // same Changed event. Never expose a stale release claim to a human,
        // and retire saves from the removed secondary-transfur negotiation.
        if (data != null && !ProcessTransfur.isPlayerTransfurred(player)) {
            if (Mode.ABSORPTION.name().equals(data.getString(MODE))) {
                tickPlayer(player);
            } else {
                abandonClaim(player);
            }
            return;
        }
        syncAbsorptionState(player,
                isAbsorptionClaim(data)
                        && !data.getBoolean(RELEASE_WHEN_SAFE));
        if (data == null
                || Mode.ABSORPTION.name().equals(data.getString(MODE))
                || !data.hasUUID(SOURCE_UUID)
                || data.getBoolean(RESPAWN_NOTICE)) {
            return;
        }
        ChangedEntity source = resolveSource(player, data);
        if (source == null) {
            return;
        }
        data.putBoolean(RESPAWN_NOTICE, true);
        player.sendSystemMessage(Component.translatable(
                "message.changed_synergy.negotiation.source_waiting",
                source.getDisplayName()));
    }

    public static void sourceDied(ChangedEntity source) {
        if (!(source.level() instanceof ServerLevel level)) {
            return;
        }
        UUID sourceId = source.getUUID();
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            CompoundTag data = existingPlayerData(player);
            if (data != null && data.hasUUID(SOURCE_UUID)
                    && sourceId.equals(data.getUUID(SOURCE_UUID))) {
                // Absorption deliberately discards the external source.  Its
                // complete state lives in the player claim until separation.
                if (Mode.ABSORPTION.name().equals(data.getString(MODE))) {
                    continue;
                }
                clearPlayerData(player);
                player.sendSystemMessage(Component.translatable(
                        "message.changed_synergy.negotiation.source_lost"));
            }
        }
    }

    /** A deliberate friend transfur replaces any older involuntary claim. */
    public static void abandonForVoluntaryBond(ServerPlayer player) {
        abandonClaim(player);
    }

    /** A secondary transfur supersedes, rather than creates, a release claim. */
    public static void abandonForSecondaryTransfur(ServerPlayer player) {
        abandonClaim(player);
    }

    /**
     * Reversal items, commands and Addon medicine restore the player first;
     * the swallowed individual is materialised on the following server tick.
     */
    public static void onExternalUntransfur(ServerPlayer player) {
        player.getPersistentData().remove(CSP_EXPOSURE);
        CompoundTag data = existingPlayerData(player);
        if (isReleaseParticipant(player)
                || data != null && data.getBoolean(ABSORPTION_RELEASING)) {
            return;
        }
        if (data != null && data.getBoolean(EXTERNAL_RELEASE_PENDING)) return;
        if (isAbsorptionClaim(data)) {
            data.putBoolean(EXTERNAL_RELEASE_PENDING, true);
            data.putLong(EXTERNAL_RELEASE_CHECK_AT,
                    player.level().getGameTime() + 1L);
            syncAbsorptionState(player, false);
        } else {
            abandonClaim(player);
        }
    }

    /** Completes a non-negotiated separation after Changed has removed the form. */
    public static void tickPlayer(ServerPlayer player) {
        if (TakeoverService.active(player)) return;
        CompoundTag data = existingPlayerData(player);
        if (data == null) {
            return;
        }
        if (data.getBoolean(CAPTURE_PENDING)) {
            if (expiredCapture(player, data)) abandonClaim(player);
            return;
        }
        if (!player.isAlive()) {
            return;
        }
        if (!matchesResultForm(player, data) && !isReleaseParticipant(player)) {
            abandonClaim(player);
            return;
        }
        if (data.getBoolean(FORM_RESTORE_PENDING)) {
            if (ProcessTransfur.isPlayerTransfurred(player)) {
                data.putBoolean(FORM_RESTORE_PENDING, false);
            } else {
                if (restoreCapturedResultForm(player, data)) {
                    data.putBoolean(FORM_RESTORE_PENDING, false);
                }
                return;
            }
        }
        if (data.getBoolean(RELEASE_WHEN_SAFE)
                && ProcessTransfur.isPlayerTransfurred(player)) {
            tickQueuedRelease(player, data);
            return;
        }
        if (!data.getBoolean(EXTERNAL_RELEASE_PENDING)) {
            if (isAbsorptionClaim(data)
                    && !ProcessTransfur.isPlayerTransfurred(player)) {
                data.putBoolean(EXTERNAL_RELEASE_PENDING, true);
                data.putLong(EXTERNAL_RELEASE_CHECK_AT,
                        player.level().getGameTime());
                syncAbsorptionState(player, false);
            } else {
                return;
            }
        }
        if (ProcessTransfur.isPlayerTransfurred(player)) {
            if (player.level().getGameTime()
                    >= data.getLong(EXTERNAL_RELEASE_CHECK_AT)) {
                data.putBoolean(EXTERNAL_RELEASE_PENDING, false);
                data.remove(EXTERNAL_RELEASE_CHECK_AT);
                syncAbsorptionState(player,
                        !data.getBoolean(RELEASE_WHEN_SAFE));
            }
            return;
        }
        CompoundTag claim = data.copy();
        ChangedEntity released = createReleasedAbsorber(player, claim);
        if (released != null) {
            LatexSocialMemory.settleAfterNegotiatedRelease(released, player);
            FactionHostilityGrace.begin(released, player);
            LatexSocialEvents.clearPendingCombatReactions(released, player);
            LatexSocialEvents.calmTowards(released, player);
            if (claim.getBoolean(FUSION_SPLIT)) {
                LatexFusionIntent.beginReleaseCooldown(released, player);
            }
            released.setPersistenceRequired();
        }
        if (AbsorptionClaimRules.hasPriorForm(claim)) {
            restoreOriginalPlayerForm(player, claim);
        }
        clearPlayerData(player);
    }

    public static boolean hasAbsorptionClaim(ServerPlayer player) {
        CompoundTag data = existingPlayerData(player);
        return !TakeoverService.active(player) && AbsorptionClaimRules.hasReleasableClaim(data);
    }

    @Nullable
    public static UUID absorbedSourceUuid(ServerPlayer player) {
        CompoundTag data = existingPlayerData(player);
        return hasAbsorptionClaim(player) && data != null && data.hasUUID(SOURCE_UUID)
                && ProcessTransfur.isPlayerTransfurred(player)
                ? data.getUUID(SOURCE_UUID) : null;
    }

    public static String absorbedStoryNpcKey(ServerPlayer player) {
        CompoundTag data = existingPlayerData(player);
        return hasAbsorptionClaim(player) && data != null && ProcessTransfur.isPlayerTransfurred(player)
                ? AbsorptionClaimRules.storyNpcKey(data) : "";
    }

    /** An external separator restores the swallowed individual without negotiation rewards. */
    public static boolean separateAbsorption(ServerPlayer player) {
        if (!hasAbsorptionClaim(player) || !ProcessTransfur.isPlayerTransfurred(player)) return false;
        return completeAbsorptionRelease(player, existingPlayerData(player).copy(), false, false);
    }

    public static boolean sharingSubjectBody(ServerPlayer player) {
        return sharedBodyClaim(existingPlayerData(player));
    }

    public static boolean humanSharingSubjectBody(ServerPlayer player) {
        var claim = existingPlayerData(player);
        return sharedBodyClaim(claim) && !AbsorptionClaimRules.hasPriorForm(claim);
    }

    private static boolean subjectClaim(@Nullable CompoundTag claim) {
        return claim != null && claim.getBoolean("SharingX112");
    }

    private static boolean warpedClaim(@Nullable CompoundTag claim) {
        return claim != null && claim.getBoolean("SharingWarpedHermit");
    }

    private static boolean sharedBodyClaim(@Nullable CompoundTag claim) {
        return subjectClaim(claim) || warpedClaim(claim);
    }

    private static String instantReleaseMessageKey(@Nullable CompoundTag claim) {
        if (subjectClaim(claim)) return "npc.changed_synergy.area_zero_x112.release";
        if (warpedClaim(claim)) return "npc.changed_synergy.inverted_crib_resident.release";
        return "message.changed_synergy.stiger.instant_release";
    }

    public static boolean canStartSharedBody(ServerPlayer player) {
        return AbsorptionClaimRules.canStartSharedBody(existingPlayerData(player));
    }

    /** Starts a player-controlled absorption whose negotiation entry releases immediately. */
    public static boolean beginInstantReleaseAbsorption(ChangedEntity source, ServerPlayer player) {
        if (source == null || !source.isAlive() || source.getSelfVariant() == null
                || player == null || !player.isAlive() || TakeoverService.active(player)) {
            if (source != null && player != null && (AreaZeroSubject.isSubject(source)
                    || net.parkabird.changedsynergy.npc.NetherEncounterService.isWarpedResident(source))) {
                ChangedSynergyMod.LOGGER.warn(
                        "beginInstantReleaseAbsorption rejected early for {} -> {} (alive={}, variant={}, takeover={})",
                        source.getType().getDescriptionId(), player.getGameProfile().getName(),
                        source.isAlive(), source.getSelfVariant() != null, TakeoverService.active(player));
            }
            return false;
        }
        boolean subject = AreaZeroSubject.isSubject(source);
        boolean warped = net.parkabird.changedsynergy.npc.NetherEncounterService.isWarpedResident(source);
        boolean sharedBody = subject || warped;
        if (subject && !AreaZeroSubject.canShare(source, player)) {
            ChangedSynergyMod.LOGGER.warn("beginInstantReleaseAbsorption rejected by AreaZeroSubject.canShare for {}",
                    player.getGameProfile().getName());
            return false;
        }
        if (warped && !net.parkabird.changedsynergy.npc.NetherEncounterService.canStartForcedSuit(source, player)) {
            ChangedSynergyMod.LOGGER.warn("beginInstantReleaseAbsorption rejected by canStartForcedSuit for {}",
                    player.getGameProfile().getName());
            return false;
        }
        ResourceLocation originalPlayerForm = currentForm(player);
        boolean keepPermanentBackend = isPermanentOriginPlayer(player)
                || TrueTransfurCompat.isPermanentPlayer(player);
        ResourceLocation originalType = ForgeRegistries.ENTITY_TYPES.getKey(source.getType());
        var variant = source.getSelfVariant();

        CompoundTag data = new CompoundTag();
        captureSourceState(data, source, false);
        String npcKey = recordStoryNpcKey(data, source);
        data.putUUID(SOURCE_UUID, source.getUUID());
        data.putString(SOURCE_DIMENSION, source.level().dimension().location().toString());
        rememberSource(data, source);
        putLocation(data, ORIGINAL_SOURCE_TYPE, originalType);
        putLocation(data, ORIGINAL_PLAYER_FORM, originalPlayerForm);
        putLocation(data, RESULT_PLAYER_FORM, variant.getFormId());
        data.putString(MODE, Mode.ABSORPTION.name());
        data.putString(REASON, Reason.COMPANION_SEEKING.name());
        data.putInt(REQUIRED, 1);
        data.putInt(PROGRESS, 1);
        data.putInt(ATTEMPTS, 0);
        data.putInt(USED_APPROACHES, 0);
        data.putBoolean(NEGOTIATION_FAILED, false);
        data.putBoolean(NEGOTIATION_DISABLED, false);
        data.putBoolean(EXTERNAL_RELEASE_PENDING, false);
        data.putBoolean(RELEASE_WHEN_SAFE, false);
        data.putBoolean(OPENED, false);
        data.putBoolean(CAPTURE_PENDING, false);
        data.putBoolean(INSTANT_RELEASE, true);
        CompoundTag prior = existingPlayerData(player);
        if (prior != null && prior.getBoolean(CAPTURE_PENDING)) {
            prior = null;
        }
        if (sharedBody) {
            data.putBoolean(subject ? "SharingX112" : "SharingWarpedHermit", true);
            var previous = ProcessTransfur.getPlayerTransfurVariant(player);
            if (previous != null) {
                var extra = previous.getChangedEntity().savePlayerVariantData();
                if (extra != null) data.put("PriorVariantData", extra.copy());
            }
            if (prior != null) data.put("PriorNegotiation", prior.copy());
        } else {
            clearPreviousClaim(player);
        }
        player.getPersistentData().remove(CSP_EXPOSURE);
        PlayerPersistentData.get(player).put(PLAYER_ROOT, data);

        var ctx = net.ltxprogrammer.changed.entity.TransfurContext.npcLatexHazard(source, TransfurCause.GRAB_ABSORB);
        var instance = ProcessTransfur.setPlayerTransfurVariant(player, variant, ctx, 1.0F);
        if (instance == null || instance.getParent() != variant) {
            if (sharedBody) {
                ChangedSynergyMod.LOGGER.warn(
                        "beginInstantReleaseAbsorption setPlayerTransfurVariant failed for {} -> {} (expected={}, got={})",
                        source.getType().getDescriptionId(), player.getGameProfile().getName(),
                        variant.getFormId(), instance == null ? "null" : instance.getParent().getFormId());
            }
            if (sharedBody && !java.util.Objects.equals(originalPlayerForm, currentForm(player))) {
                data.putBoolean(ABSORPTION_RELEASING, true);
                restoreOriginalPlayerForm(player, data);
            }
            clearPlayerData(player);
            if (sharedBody && prior != null && java.util.Objects.equals(originalPlayerForm, currentForm(player))) {
                PlayerPersistentData.get(player).put(PLAYER_ROOT, prior);
            }
            return false;
        }
        if (subject && instance.getChangedEntity() instanceof net.ltxprogrammer.changed.entity.beast.CustomLatexEntity body
                && source instanceof net.ltxprogrammer.changed.entity.beast.CustomLatexEntity custom) {
            body.setRawFormFlags(custom.getRawFormFlags());
        }
        instance.willSurviveTransfur = true;
        instance.setTemporaryForSuit(false);
        if (!keepPermanentBackend) {
            net.parkabird.changedsynergy.compat.PermanentTransfurService.setTrueTransfurBackend(player, false);
        }
        net.ltxprogrammer.changed.Changed.PACKET_HANDLER.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                net.ltxprogrammer.changed.network.packet.SyncTransfurPacket.Builder.of(player));
        ChangedSounds.broadcastSound(player, variant.sound, 1.0F, 1.0F);
        if (!npcKey.isEmpty() && player.server != null) {
            var npcStore = net.parkabird.changedsynergy.npc.StoryNpcData.get(player.server);
            var npcRecord = npcStore.records.get(npcKey);
            if (npcRecord != null) {
                npcRecord.putUUID("AbsorbedBy", player.getUUID());
                npcStore.setDirty();
            }
        }
        source.discard();
        if (sharedBody) TrueTransfurCompat.ensurePlayerControl(player);
        syncAbsorptionState(player, true);
        return true;
    }

    public static boolean isInstantRelease(ServerPlayer player) {
        CompoundTag data = existingPlayerData(player);
        return hasAbsorptionClaim(player) && data != null && data.getBoolean(INSTANT_RELEASE);
    }

    public static boolean triggerInstantRelease(ServerPlayer player) {
        if (!isInstantRelease(player)) {
            return false;
        }
        CompoundTag data = existingPlayerData(player);
        String msgKey = instantReleaseMessageKey(data);
        if (!completeAbsorptionRelease(player, data.copy(), true, false)) {
            return false;
        }
        player.displayClientMessage(Component.translatable(msgKey), false);
        return true;
    }

    public static boolean holdsStoryNpcKey(ServerPlayer player, String storyNpcKey) {
        if (player == null || storyNpcKey == null || storyNpcKey.isEmpty()) {
            return false;
        }
        CompoundTag data = existingPlayerData(player);
        return data != null && storyNpcKey.equals(AbsorptionClaimRules.storyNpcKey(data)) && hasAbsorptionClaim(player);
    }

    public static boolean holdsStoryNpcKey(MinecraftServer server, String storyNpcKey) {
        if (server == null || storyNpcKey == null || storyNpcKey.isEmpty()) {
            return false;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (holdsStoryNpcKey(player, storyNpcKey)) {
                return true;
            }
        }
        return false;
    }

    /** Administrative /untf and /untransfur release aligned with takeover & bonded wrap separation. */
    public static boolean forceReleaseByCommand(ServerPlayer player) {
        if (!hasAbsorptionClaim(player) || !ProcessTransfur.isPlayerTransfurred(player)) return false;
        return completeAbsorptionRelease(player, existingPlayerData(player).copy(), false, true);
    }

    private static void completeCapture(
            ServerPlayer player,
            UUID captureId,
            ChangedEntity originalSource,
            @Nullable IAbstractChangedEntity result,
            Mode mode,
            Reason reason,
            @Nullable ResourceLocation originalType,
            @Nullable ResourceLocation originalPlayerForm,
            boolean specialCompletion,
            boolean fusionSplit,
            boolean whiteKnightSplit,
            boolean darkYufengSplit,
            boolean sourceWasRelated,
            boolean negotiationDisabled) {
        ServerPlayer recipient = currentPlayerEntity(player);
        CompoundTag data = existingPlayerData(recipient);
        // A callback belongs to one attempt, including across PlayerEvent.Clone.
        // Never let an interrupted/older completion overwrite a newer claim.
        if (!matchesCapture(data, captureId) || !data.getBoolean(CAPTURE_PENDING)
                || expiredCapture(recipient, data)) return;
        recipient.getPersistentData().remove(CSP_EXPOSURE);
        // A previously appended completion callback must not resurrect the
        // snapshot/respawn negotiation after a live native-wrap takeover wins.
        if (TakeoverService.active(recipient)) return;
        ChangedEntity source = originalSource;
        if (mode != Mode.ABSORPTION
                && (!source.isAlive() || source.isRemoved())) {
            return;
        }

        if (!data.contains(SOURCE_SNAPSHOT, Tag.TAG_COMPOUND)) {
            captureSourceState(data, source, specialCompletion);
        }
        String storyNpcKey = mode == Mode.ABSORPTION ? recordStoryNpcKey(data, source) : "";
        data.putUUID(SOURCE_UUID, source.getUUID());
        data.putString(SOURCE_DIMENSION, source.level().dimension().location().toString());
        rememberSource(data, source);
        putLocation(data, ORIGINAL_SOURCE_TYPE, originalType);
        putLocation(data, ORIGINAL_PLAYER_FORM, originalPlayerForm);
        ResourceLocation resultForm = result != null
                && result.getSelfVariant() != null
                        ? result.getSelfVariant().getFormId()
                        : currentForm(recipient);
        putLocation(data, RESULT_PLAYER_FORM, resultForm);
        data.putString(MODE, mode.name());
        data.putString(REASON, reason.name());
        data.putBoolean(SPECIAL_COMPLETION, specialCompletion);
        data.putBoolean(FUSION_SPLIT, fusionSplit);
        data.putBoolean(WHITE_KNIGHT_SPLIT, whiteKnightSplit);
        data.putBoolean(DARK_YUFENG_SPLIT, darkYufengSplit);
        data.putBoolean(SOURCE_WAS_RELATED, sourceWasRelated);
        int required = data.contains(REQUIRED, Tag.TAG_INT)
                ? data.getInt(REQUIRED)
                : requiredProgress(source, recipient, mode, reason);
        data.putInt(REQUIRED, required);
        data.putInt(PROGRESS,
                specialCompletion ? Math.max(18, required / 3) : 0);
        data.putInt(ATTEMPTS, 0);
        data.putInt(USED_APPROACHES, 0);
        data.putBoolean(NEGOTIATION_FAILED, false);
        data.putBoolean(NEGOTIATION_DISABLED, negotiationDisabled);
        data.remove(NEGOTIATION_RETRY_AT);
        data.putBoolean(EXTERNAL_RELEASE_PENDING, false);
        data.putBoolean(RELEASE_WHEN_SAFE, false);
        data.putBoolean(OPENED, false);
        data.putBoolean(CAPTURE_PENDING, false);
        data.remove(CAPTURE_PENDING_AT);
        data.remove(EXPECTED_PLAYER_FORM);
        data.putBoolean(FORM_RESTORE_PENDING,
                mode == Mode.ABSORPTION
                        && !ProcessTransfur.isPlayerTransfurred(recipient)
                        && resultForm != null);
        boolean playerCanAct = recipient.isAlive();
        data.putBoolean(RESPAWN_NOTICE, playerCanAct);

        if (mode != Mode.ABSORPTION) {
            CompoundTag marker = new CompoundTag();
            marker.putUUID(CLAIMED_PLAYER, recipient.getUUID());
            marker.putUUID(CAPTURE_ID, captureId);
            putLocation(marker, ORIGINAL_SOURCE_TYPE, originalType);
            marker.putString(MODE, mode.name());
            marker.putBoolean(CAPTURE_PENDING, false);
            source.getPersistentData().put(SOURCE_ROOT, marker);
            source.setPersistenceRequired();
            CreaturePersonality.ensure(source);
            CreatureIdentity.ensure(source);
            CreatureLifeMemory.ensure(source);
            CreatureCommunityData.bind(source);
            source.setPersistenceRequired();
        }

        // TrueTransfur permanent-risk gamerule: low-reputation / pursuit captures always become
        // permanent, and other involuntary transfurs roll the configured risk chance.
        if (recipient.isAlive()
                && net.parkabird.changedsynergy.init.ChangedSynergyGameRules.permanentTransfurRisk(recipient.level())
                && net.parkabird.changedsynergy.compat.PermanentTransfurService.supportsPermanent()
                && !TrueTransfurCompat.isPermanentPlayer(recipient)
                && !net.parkabird.changedsynergy.origin.NativeOriginService.isNative(recipient)) {
            boolean lowRep = FactionReputation.score(source, recipient) <= -100
                    || FactionPursuitService.isPursuing(source, recipient);
            boolean triggered = lowRep
                    || recipient.getRandom().nextDouble() < ChangedSynergyConfig.COMMON.permanentTransfurRiskChance.get();
            if (triggered) {
                TransfurVariant<?> permanentVariant = result != null && result.getSelfVariant() != null
                        ? result.getSelfVariant()
                        : null;
                if (permanentVariant == null) {
                    var activeVariant = ProcessTransfur.getPlayerTransfurVariant(recipient);
                    permanentVariant = activeVariant != null ? activeVariant.getParent() : source.getSelfVariant();
                }
                if (permanentVariant != null
                        && net.parkabird.changedsynergy.compat.PermanentTransfurService.applyPermanentTransfur(
                                recipient,
                                permanentVariant,
                                source,
                                mode == Mode.ABSORPTION ? TransfurCause.GRAB_ABSORB : TransfurCause.GRAB_REPLICATE,
                                true)) {
                    source.getPersistentData().remove(SOURCE_ROOT);
                    if (lowRep) {
                        FactionPursuitService.resolvePursuitToNeutral(source, recipient);
                        recipient.displayClientMessage(Component.translatable(
                                "message.changed_synergy.permanent_risk.low_reputation",
                                source.getDisplayName()), false);
                    } else {
                        recipient.displayClientMessage(Component.translatable(
                                "message.changed_synergy.permanent_risk.triggered",
                                source.getDisplayName()), false);
                    }
                    return;
                }
            }
        }

        // Negotiation always settles combat. Balanced growth still requires a deliberate gift.
        if (mode == Mode.ASSIMILATION) {
            LatexSocialEvents.clearPendingCombatReactions(source, recipient);
            LatexSocialEvents.calmTowards(source, recipient);
            var activeForm = ProcessTransfur.getPlayerTransfurVariant(recipient);
            boolean survivedConscious = playerCanAct
                    && (activeForm == null || activeForm.willSurviveTransfur)
                    && !net.parkabird.changedsynergy.compat.ChangedAddonCompat.isConsciousnessMinigameActive(recipient);
            if (survivedConscious && !CreaturePersonality.balanced()) {
                CreaturePersonality.establishRelationship(source, recipient);
                CreaturePersonality.setFamiliarity(
                    source,
                    recipient,
                    Math.max(isPeacefulReason(reason) ? 14 : 8,
                            CreaturePersonality.familiarity(
                            source, recipient)));
            }
        } else if (!storyNpcKey.isEmpty() && recipient.server != null) {
            var npcStore = net.parkabird.changedsynergy.npc.StoryNpcData.get(recipient.server);
            var npcRecord = npcStore.records.get(storyNpcKey);
            if (npcRecord != null) {
                npcRecord.putUUID("AbsorbedBy", recipient.getUUID());
                npcStore.setDirty();
            }
        }

        if (playerCanAct && !negotiationDisabled
                && (mode != Mode.ABSORPTION || ordinaryReversalEnabled())) {
            recipient.sendSystemMessage(Component.translatable(
                    mode == Mode.ABSORPTION
                            ? "message.changed_synergy.negotiation.absorption_available"
                            : "message.changed_synergy.negotiation.available",
                    mode == Mode.ABSORPTION
                            ? absorptionSourceName(recipient)
                            : source.getDisplayName()));
        }
        syncAbsorptionState(recipient, mode == Mode.ABSORPTION);
    }

    /** Writes only clone-safe metadata; pending claims are never exposed in UI. */
    private static void stageAbsorptionCapture(
            ServerPlayer player,
            ChangedEntity source,
            Reason reason,
            @Nullable ResourceLocation originalType,
            @Nullable ResourceLocation originalPlayerForm,
            boolean specialCompletion,
            boolean whiteKnightSplit,
            boolean darkYufengSplit,
            boolean sourceWasRelated,
            boolean negotiationDisabled) {
        CompoundTag data = playerData(player);
        captureSourceState(data, source, specialCompletion);
        recordStoryNpcKey(data, source);
        data.putUUID(SOURCE_UUID, source.getUUID());
        rememberSource(data, source);
        putLocation(data, ORIGINAL_SOURCE_TYPE, originalType);
        putLocation(data, ORIGINAL_PLAYER_FORM, originalPlayerForm);
        data.remove(RESULT_PLAYER_FORM);
        data.putString(MODE, Mode.ABSORPTION.name());
        data.putString(REASON, reason.name());
        data.putBoolean(SPECIAL_COMPLETION, specialCompletion);
        data.putBoolean(FUSION_SPLIT, false);
        data.putBoolean(WHITE_KNIGHT_SPLIT, whiteKnightSplit);
        data.putBoolean(DARK_YUFENG_SPLIT, darkYufengSplit);
        data.putBoolean(SOURCE_WAS_RELATED, sourceWasRelated);
        data.putBoolean(NEGOTIATION_DISABLED, negotiationDisabled);
        data.putInt(REQUIRED, requiredProgress(
                source, player, Mode.ABSORPTION, reason));
        data.putInt(PROGRESS, specialCompletion
                ? Math.max(18, data.getInt(REQUIRED) / 3) : 0);
        data.putInt(ATTEMPTS, 0);
        data.putInt(USED_APPROACHES, 0);
        data.putBoolean(NEGOTIATION_FAILED, false);
        data.remove(NEGOTIATION_RETRY_AT);
        data.putBoolean(EXTERNAL_RELEASE_PENDING, false);
        data.putBoolean(RELEASE_WHEN_SAFE, false);
        data.putBoolean(OPENED, false);
        data.putBoolean(RESPAWN_NOTICE, false);
        data.putBoolean(CAPTURE_PENDING, true);
    }

    private static ServerPlayer currentPlayerEntity(ServerPlayer original) {
        ServerPlayer current = original.server.getPlayerList()
                .getPlayer(original.getUUID());
        return current == null ? original : current;
    }

    private static boolean completeAbsorptionRelease(
            ServerPlayer player,
            CompoundTag claim,
            boolean negotiated,
            boolean commandRelease) {
        boolean priorForm = AbsorptionClaimRules.hasPriorForm(claim);
        boolean instantRelease = claim.getBoolean(INSTANT_RELEASE);
        if (commandRelease || instantRelease) {
            if (!priorForm && isPermanentOriginPlayer(player)) return false;
        } else {
            if (!priorForm && TrueTransfurCompat.blocksReversal(player)) return false;
        }
        ChangedEntity released = createReleasedAbsorber(player, claim);

        CompoundTag live = existingPlayerData(player);
        if (live != null) {
            live.putBoolean(ABSORPTION_RELEASING, true);
        }
        releasePlayerFromAbsorption(player, claim, commandRelease);

        if (released != null) {
            if (commandRelease || !negotiated) {
                LatexSocialMemory.settleConflictAfterCommandRelease(released, player);
            } else {
                LatexSocialMemory.settleAfterNegotiatedRelease(released, player);
            }
            FactionHostilityGrace.begin(released, player);
            LatexSocialEvents.clearPendingCombatReactions(released, player);
            LatexSocialEvents.calmTowards(released, player);
            if (negotiated) CreaturePersonality.establishRelationship(released, player);
            if (negotiated && !CreaturePersonality.balanced()) {
                CreaturePersonality.setFamiliarity(
                    released,
                    player,
                    Math.max(claim.getBoolean(SPECIAL_COMPLETION) ? 34 : 24,
                            CreaturePersonality.familiarity(released, player)));
            }
            released.setPersistenceRequired();
            if (claim.getBoolean(FUSION_SPLIT) || claim.getBoolean(WHITE_KNIGHT_SPLIT)) {
                LatexFusionIntent.beginReleaseCooldown(released, player);
            }
        } else {
            ChangedSynergyMod.LOGGER.warn(
                    "Absorption release for {} restored player without spawning source entity (type={}, storyNpcKey={})",
                    player.getGameProfile().getName(),
                    readLocation(claim, ORIGINAL_SOURCE_TYPE),
                    AbsorptionClaimRules.storyNpcKey(claim));
        }
        if (commandRelease) {
            FactionHostilityGrace.beginGlobal(player);
        }

        Cue cue = claim.getBoolean(WHITE_KNIGHT_SPLIT)
                ? Cue.NEGOTIATION_RELEASE_WHITE_KNIGHT
                : isChangedType(
                        readLocation(claim, ORIGINAL_SOURCE_TYPE),
                        "white_latex_knight")
                        ? Cue.NEGOTIATION_RELEASE_WHITE_KNIGHT_HUMAN
                : claim.getBoolean(DARK_YUFENG_SPLIT)
                        ? Cue.NEGOTIATION_RELEASE_DARK_YUFENG
                        : claim.getBoolean(SPECIAL_COMPLETION)
                                ? Cue.NEGOTIATION_RELEASE_COMPLETION
                                : Cue.NEGOTIATION_RELEASE_ABSORPTION;
        if (negotiated) net.parkabird.changedsynergy.advancement.SynergyAdvancements.grant(
                player,
                net.parkabird.changedsynergy.advancement.SynergyAdvancements
                        .NEGOTIATED_RELEASE);
        if (negotiated && claim.getBoolean(FUSION_SPLIT)) {
            net.parkabird.changedsynergy.advancement.SynergyAdvancements.grant(
                    player,
                    net.parkabird.changedsynergy.advancement.SynergyAdvancements
                            .FUSION_SEPARATION);
        }
        clearPlayerData(player);
        if (!priorForm && commandRelease) {
            MergedPlayerIdentity.clear(player);
        }
        if (negotiated && released != null && !sharedBodyClaim(claim)) NpcDialogue.trigger(released, player, cue);
        return true;
    }

    public static boolean tryCompleteQueuedRelease(ServerPlayer player) {
        if (!isReleaseQueued(player) || !ProcessTransfur.isPlayerTransfurred(player)) {
            return false;
        }
        CompoundTag data = existingPlayerData(player);
        if (data == null) {
            return false;
        }
        tickQueuedRelease(player, data);
        return !hasAbsorptionClaim(player);
    }

    private static void tickQueuedRelease(
            ServerPlayer player,
            CompoundTag data) {
        if (AbsorptionClaimRules.canCancelQueuedReleaseForReversalBlock(
                data, TrueTransfurCompat.blocksReversal(player))) {
            data.putBoolean(RELEASE_WHEN_SAFE, false);
            syncAbsorptionState(player, false);
            return;
        }
        boolean instant = data.getBoolean(INSTANT_RELEASE);
        String msgKey = instantReleaseMessageKey(data);
        if (completeAbsorptionRelease(player, data.copy(), true, false) && instant) {
            player.displayClientMessage(Component.translatable(msgKey), false);
        }
    }

    @Nullable
    private static ChangedEntity createReleasedAbsorber(
            ServerPlayer player,
            CompoundTag claim) {
        if (sharedBodyClaim(claim)) {
            var store = net.parkabird.changedsynergy.npc.StoryNpcData.get(player.server);
            var record = store.records.get(AbsorptionClaimRules.storyNpcKey(claim));
            if (record != null) {
                var existing = net.parkabird.changedsynergy.npc.StoryNpcService.actor(player.server, record);
                if (existing != null) return existing;
                // Keep the home snapshot recoverable if there is no space to separate locally.
                record.putBoolean("ConfirmedGone", true);
                record.putLong("Due", player.server.overworld().getGameTime() + 60);
                store.setDirty();
            }
        }
        boolean completedBody = claim.getBoolean(SPECIAL_COMPLETION);
        ResourceLocation typeId = completedBody
                ? null : readLocation(claim, ORIGINAL_SOURCE_TYPE);
        EntityType<?> type = typeId == null
                ? null : ForgeRegistries.ENTITY_TYPES.getValue(typeId);
        if (type == null) {
            type = entityTypeForForm(
                    player.server,
                    readLocation(claim, RESULT_PLAYER_FORM));
        }
        Entity created = type == null ? null : type.create(player.serverLevel());
        if (!(created instanceof ChangedEntity released)) {
            ChangedSynergyMod.LOGGER.warn(
                    "Failed to construct released absorber entity for {} (type={}, resultForm={})",
                    player.getGameProfile().getName(),
                    typeId,
                    readLocation(claim, RESULT_PLAYER_FORM));
            return null;
        }

        if ((!completedBody || claim.getBoolean(FORGIVEN))
                && claim.contains(SOURCE_SNAPSHOT, Tag.TAG_COMPOUND)) {
            loadSourceSnapshot(
                    released,
                    claim.getCompound(SOURCE_SNAPSHOT).copy(),
                    released.getUUID());
        }
        if (claim.contains(SOURCE_APPEARANCE, Tag.TAG_COMPOUND)) {
            released.getBasicPlayerInfo().load(
                    claim.getCompound(SOURCE_APPEARANCE));
        }

        // Loading appearance/alpha scale can change dimensions after construction.
        // Anchor near the player before refreshing dimensions and finding landing space.
        released.setPos(player.position());
        released.refreshDimensions();
        Optional<Vec3> safe = BondedTeleportSafety.findSafeReleaseLanding(
                player.serverLevel(),
                released,
                player);
        if (safe.isEmpty()) {
            ChangedSynergyMod.LOGGER.warn(
                    "No release landing available for {} (type={}, playerAlive={}, sameLevel={})",
                    player.getGameProfile().getName(),
                    typeId,
                    player.isAlive(),
                    player.level() == player.serverLevel());
            released.discard();
            return null;
        }
        Vec3 landing = safe.get();
        released.moveTo(
                landing.x, landing.y, landing.z,
                player.getYRot() + 180.0F, 0.0F);
        released.getPersistentData().remove(SOURCE_ROOT);
        released.getPersistentData().remove(RELEASE_ROOT);
        released.setPersistenceRequired();
        CreaturePersonality.ensure(released);
        CreatureIdentity.ensure(released);
        CreatureLifeMemory.ensure(released);
        CreatureCommunityData.bind(released);
        String storyNpcKey = net.parkabird.changedsynergy.npc.StoryNpcService.resolveTrackingKey(released);
        if (storyNpcKey.isEmpty()) {
            storyNpcKey = AbsorptionClaimRules.storyNpcKey(claim);
        }
        CompoundTag npcRecord = null;
        UUID previousActor = null;
        boolean detachDuplicateResident = false;
        if (!storyNpcKey.isEmpty() && player.server != null) {
            var npcStore = net.parkabird.changedsynergy.npc.StoryNpcData.get(player.server);
            npcRecord = npcStore.records.get(storyNpcKey);
            if (npcRecord != null) {
                ChangedEntity existingLiveActor = net.parkabird.changedsynergy.npc.StoryNpcService.actor(player.server, npcRecord);
                if (existingLiveActor != null) {
                    detachDuplicateResident = true;
                    released.getPersistentData().remove(net.parkabird.changedsynergy.npc.StoryNpcService.DATA);
                    released.getPersistentData().remove(StructureResidentGoal.DATA);
                    if (npcRecord.hasUUID("AbsorbedBy") && player.getUUID().equals(npcRecord.getUUID("AbsorbedBy"))) {
                        npcRecord.remove("AbsorbedBy");
                        npcStore.setDirty();
                    }
                    npcRecord = null;
                } else {
                    var npcTag = released.getPersistentData().getCompound(net.parkabird.changedsynergy.npc.StoryNpcService.DATA);
                    npcTag.putInt("Generation", npcRecord.getInt("Generation"));
                    npcTag.putString("Key", storyNpcKey);
                    released.getPersistentData().put(net.parkabird.changedsynergy.npc.StoryNpcService.DATA, npcTag);
                    // Update Actor BEFORE addFreshEntity so StoryNpcService.join accepts this restored resident/NPC.
                    previousActor = npcRecord.hasUUID("Actor") ? npcRecord.getUUID("Actor") : null;
                    npcRecord.putUUID("Actor", released.getUUID());
                }
            }
        }
        if (!player.serverLevel().addFreshEntity(released)) {
            ChangedSynergyMod.LOGGER.warn(
                    "ServerLevel.addFreshEntity rejected released absorber for {} (type={}, storyNpcKey={}, detached={})",
                    player.getGameProfile().getName(), typeId, storyNpcKey, detachDuplicateResident);
            if (npcRecord != null) {
                if (previousActor != null) {
                    npcRecord.putUUID("Actor", previousActor);
                } else {
                    npcRecord.remove("Actor");
                }
            }
            released.discard();
            return null;
        }
        if (npcRecord != null) {
            npcRecord.putUUID("Actor", released.getUUID());
            npcRecord.putLong("Due", 0L);
            npcRecord.putBoolean("ConfirmedGone", false);
            npcRecord.remove("AbsorbedBy");
            net.parkabird.changedsynergy.npc.StoryNpcData.get(player.server).setDirty();
        }
        if (claim.hasUUID(SOURCE_UUID)) {
            UUID previousId = claim.getUUID(SOURCE_UUID);
            CreatureMorphAliasData.get(player.server)
                    .record(previousId, released.getUUID());
            PlayerRelationshipSettings.replaceContactReference(
                    player,
                    previousId,
                    released,
                    claim.getBoolean(SOURCE_WAS_RELATED));
        }
        if (sharedBodyClaim(claim) || claim.getBoolean(INSTANT_RELEASE)) {
            net.parkabird.changedsynergy.npc.StoryNpcService.scheduleReturnOrStation(released);
        }
        return released;
    }

    private static void releasePlayerFromAbsorption(
            ServerPlayer player,
            CompoundTag claim,
            boolean commandRelease) {
        ProcessTransfur.getPlayerTransfurVariantSafe(player).ifPresent(instance -> {
            if (player.level() instanceof ServerLevel level) {
                ChangedEntity appearance = instance.getChangedEntity();
                level.sendParticles(
                        ChangedParticles.drippingLatex(
                                appearance.getTransfurColor(
                                        TransfurCause.DEFAULT)),
                        player.getX(), player.getY() + 1.0D, player.getZ(),
                        28, 0.25D, 0.45D, 0.25D, 0.0D);
            }
        });
        if (AbsorptionClaimRules.hasPriorForm(claim)) {
            restoreOriginalPlayerForm(player, claim);
        } else if (ProcessTransfur.isPlayerTransfurred(player)) {
            if (commandRelease) {
                // CommandTransfur sits on the active stack, bypassing lethal reversal checks safely.
                ProcessTransfur.removePlayerTransfurVariant(player);
            } else if (claim.getBoolean(INSTANT_RELEASE) && !isPermanentOriginPlayer(player)) {
                net.parkabird.changedsynergy.compat.PermanentTransfurService.setTrueTransfurBackend(player, false);
                ProcessTransfur.removePlayerTransfurVariant(player);
            } else {
                TrueTransfurCompat.removeOrKeepForm(player);
            }
        }
        ProcessTransfur.setPlayerTransfurProgress(player, 0.0F);
        player.refreshDimensions();
        playReverseTransfurSound(player);
    }

    private static void loadSourceSnapshot(
            ChangedEntity entity,
            CompoundTag snapshot,
            UUID targetUuid) {
        stripTransientSnapshotTags(snapshot);
        entity.load(snapshot);
        entity.setUUID(targetUuid);
        entity.stopSleeping();
        entity.getPersistentData().remove("SynergyPursuitSquad");
    }

    private static void stripTransientSnapshotTags(CompoundTag snapshot) {
        for (String volatileKey : new String[] {
                "UUID", "UUIDMost", "UUIDLeast", "Pos", "Motion",
                "Rotation", "FallDistance", "Fire", "Air", "OnGround",
                "PortalCooldown", "Passengers", "Leash", "DeathTime",
                "SleepingX", "SleepingY", "SleepingZ"}) {
            snapshot.remove(volatileKey);
        }
        if (snapshot.contains("ForgeData", Tag.TAG_COMPOUND)) {
            CompoundTag forgeData = snapshot.getCompound("ForgeData");
            forgeData.remove("SynergyPursuitSquad");
            forgeData.remove("TrueTransfurControlled");
            forgeData.remove("TrueTransfurOwner");
        }
    }

    private static void captureSourceState(
            CompoundTag data,
            ChangedEntity source,
            boolean incompleteCompletion) {
        CreaturePersonality.ensure(source);
        if (!incompleteCompletion
                && CreatureSocialProfile.allowsPersonalRelationship(source)) {
            CreatureIdentity.ensure(source);
        }
        data.putString(SOURCE_TRAIT,
                CreaturePersonality.dominantTrait(source).name());
        data.putString(SOURCE_NAME, source.getDisplayName().getString());

        CompoundTag appearance = new CompoundTag();
        source.getBasicPlayerInfo().save(appearance);
        data.put(SOURCE_APPEARANCE, appearance);

        CompoundTag snapshot = new CompoundTag();
        source.saveWithoutId(snapshot);
        stripTransientSnapshotTags(snapshot);
        data.put(SOURCE_SNAPSHOT, snapshot);
    }

    private static Trait sourceTrait(CompoundTag data) {
        return readEnum(
                data.getString(SOURCE_TRAIT), Trait.class, Trait.CURIOUS);
    }

    private static void sendAbsorptionLine(
            ServerPlayer player,
            CompoundTag data,
            String group) {
        String branch = readView(data).reason().name()
                .toLowerCase(Locale.ROOT);
        if ("open".equals(group)) {
            if (data.getBoolean(WHITE_KNIGHT_SPLIT)) {
                branch = "white_knight_fusion";
            } else if (isChangedType(
                    readLocation(data, ORIGINAL_SOURCE_TYPE),
                    "white_latex_knight")) {
                branch = "white_knight_human";
            } else if (data.getBoolean(DARK_YUFENG_SPLIT)) {
                branch = "dark_yufeng_fusion";
            }
        }
        String key = "dialogue.changed_synergy.negotiation."
                + branch + "." + group + ".0";
        if (!NpcDialogue.hasTranslatedLine(key)) return;
        Component line = Component.translatable(key);
        player.sendSystemMessage(Component.translatable(
                "message.changed_synergy.negotiation.inner_voice",
                absorptionSourceName(player),
                line));
    }

    private static void beginRelease(
            ServerPlayer player,
            ChangedEntity source,
            View view,
            View before) {
        if (hasReleaseHold(source) || TrueTransfurCompat.blocksReversal(player)) {
            return;
        }

        long now = source.level().getGameTime();
        CompoundTag release = new CompoundTag();
        release.putUUID(CAPTURE_ID, captureId(playerData(player)));
        release.putUUID(RELEASE_PLAYER, player.getUUID());
        release.putLong(RELEASE_REVERSE_AT, now + RELEASE_REVERSE_DELAY);
        release.putLong(RELEASE_END_AT, now + RELEASE_DURATION);
        release.putBoolean(RELEASE_REVERSED, false);
        release.putInt(RELEASE_PREVIOUS_PROGRESS, before.progress());
        release.putInt(RELEASE_PREVIOUS_USED, before.usedApproaches());
        release.putInt(RELEASE_PREVIOUS_ATTEMPTS, before.attempts());
        source.getPersistentData().put(RELEASE_ROOT, release);
        trackReleaseHold(player.getUUID(), release.getLong(RELEASE_END_AT));
        player.closeContainer();

        if (CreatureGrabService.tryStartNegotiatedRelease(
                source, player, RELEASE_DURATION)) {
            NpcDialogue.trigger(source, player, releaseHoldCue(view));
            return;
        }

        // Addon is optional. Never leave a completed negotiation stuck when
        // its presentation layer is unavailable.
        applyPlayerReversal(player, view.whiteKnightSplit());
        release.putBoolean(RELEASE_REVERSED, true);
        source.getPersistentData().put(RELEASE_ROOT, release);
        finishReleaseHold(source, player);
    }

    public static void applyPlayerReversal(
            ServerPlayer player,
            boolean whiteKnightSplit) {
        applyPlayerReversal(player, whiteKnightSplit, true);
    }

    private static void applyPlayerReversal(
            ServerPlayer player,
            boolean whiteKnightSplit,
            boolean showLatexParticles) {
        if (TrueTransfurCompat.blocksReversal(player)) return;
        if (showLatexParticles) {
            ProcessTransfur.getPlayerTransfurVariantSafe(player).ifPresent(instance -> {
                if (player.level() instanceof ServerLevel level) {
                    ChangedEntity appearance = instance.getChangedEntity();
                    level.sendParticles(
                            ChangedParticles.drippingLatex(
                                    appearance.getTransfurColor(
                                            TransfurCause.DEFAULT)),
                            player.getX(), player.getY() + 1.0D, player.getZ(),
                            40, 0.2D, 0.5D, 0.2D, 0.0D);
                }
            });
        }
        if (whiteKnightSplit) {
            restoreOriginalPlayerForm(player);
        } else if (ProcessTransfur.isPlayerTransfurred(player)) {
            TrueTransfurCompat.removeOrKeepForm(player);
        }
        ProcessTransfur.setPlayerTransfurProgress(player, 0.0F);
        playReverseTransfurSound(player);
    }

    private static void playReverseTransfurSound(ServerPlayer player) {
        SoundEvent addonSound = ForgeRegistries.SOUND_EVENTS
                .getValue(ADDON_UNTRANSFUR_SOUND);
        if (addonSound != null) {
            player.level().playSound(
                    null,
                    player.getX(), player.getY(), player.getZ(),
                    addonSound,
                    SoundSource.PLAYERS,
                    1.0F,
                    1.0F);
        } else {
            ChangedSounds.broadcastSound(
                    player,
                    ChangedSounds.TRANSFUR_BY_NOT_LATEX,
                    1.0F,
                    1.0F);
        }
    }

    private static boolean isOrganicPlayerForm(ServerPlayer player) {
        return ProcessTransfur.getPlayerTransfurVariantSafe(player)
                .map(instance -> LatexSocialMemory.isOrganic(
                        instance.getChangedEntity()))
                .orElse(false);
    }

    /** Organic assimilation cannot be negotiated, but a completed night's sleep can undo it. */
    public static boolean releaseOrganicAfterSleep(ServerPlayer player) {
        if (!ChangedSynergyConfig.COMMON.organicSleepReversal.get()
                || !ordinaryReversalEnabled() || TrueTransfurCompat.blocksReversal(player)) return false;
        var instance = ProcessTransfur.getPlayerTransfurVariantSafe(player)
                .filter(value -> LatexSocialMemory.isOrganic(value.getChangedEntity()))
                .orElse(null);
        if (instance == null) return false;
        ChangedEntity form = instance.getChangedEntity();
        var color = form.getTransfurColor(TransfurCause.DEFAULT);
        ((ServerLevel)player.level()).sendParticles(
                ChangedParticles.gas(color),
                player.getX(), player.getY() + 1.0D, player.getZ(),
                40, 0.2D, 0.5D, 0.2D, 0.0D);
        abandonClaim(player);
        applyPlayerReversal(player, false, false);
        return true;
    }

    /** Gameplay reversals can be disabled without removing administrative recovery. */
    public static boolean ordinaryReversalEnabled() {
        return ChangedSynergyConfig.COMMON.ordinaryTransfurReversal.get();
    }

    private static Cue releaseHoldCue(View view) {
        // Physical release holds belong to assimilation only. Absorption is
        // separated directly from the player's current body after agreement.
        return Cue.NEGOTIATION_RELEASE_HOLD_ASSIMILATION;
    }

    private static Cue releaseCue(View view) {
        return Cue.NEGOTIATION_RELEASE_ASSIMILATION;
    }

    private static void restoreOriginalPlayerForm(
            ServerPlayer player,
            CompoundTag claim) {
        ResourceLocation formId = readLocation(claim, ORIGINAL_PLAYER_FORM);
        if (formId == null) {
            if (ProcessTransfur.isPlayerTransfurred(player)) {
                TrueTransfurCompat.removeOrKeepForm(player);
            }
            return;
        }
        Optional<Registry<TransfurVariant<?>>> registry = player.level().registryAccess()
                .registry(TRANSFUR_VARIANT_REGISTRY);
        TransfurVariant<?> variant = registry.map(value -> value.get(formId))
                .orElse(null);
        if (variant == null && sharedBodyClaim(claim)) {
            variant = net.ltxprogrammer.changed.init.ChangedRegistry.TRANSFUR_VARIANT.get().getValue(formId);
        }
        if (variant == null) {
            if (ProcessTransfur.isPlayerTransfurred(player)) {
                TrueTransfurCompat.removeOrKeepForm(player);
            }
            return;
        }
        var restored = ProcessTransfur.setPlayerTransfurVariant(player, variant);
        if (sharedBodyClaim(claim) && restored != null && restored.getParent() == variant
                && claim.contains("PriorVariantData", Tag.TAG_COMPOUND)) {
            restored.getChangedEntity().readPlayerVariantData(claim.getCompound("PriorVariantData"));
            net.ltxprogrammer.changed.Changed.PACKET_HANDLER.send(
                    PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    net.ltxprogrammer.changed.network.packet.SyncTransfurPacket.Builder.of(player));
        }
    }

    private static void restoreOriginalPlayerForm(ServerPlayer player) {
        CompoundTag claim = existingPlayerData(player);
        if (claim == null) {
            if (ProcessTransfur.isPlayerTransfurred(player)) {
                TrueTransfurCompat.removeOrKeepForm(player);
            }
            return;
        }
        restoreOriginalPlayerForm(player, claim);
    }

    private static boolean restoreCapturedResultForm(
            ServerPlayer player,
            CompoundTag claim) {
        ResourceLocation formId = readLocation(claim, RESULT_PLAYER_FORM);
        if (formId == null) {
            return false;
        }
        Optional<Registry<TransfurVariant<?>>> registry = player.level().registryAccess()
                .registry(TRANSFUR_VARIANT_REGISTRY);
        TransfurVariant<?> variant = registry.map(value -> value.get(formId))
                .orElse(null);
        if (variant == null) {
            return false;
        }
        // Recovery belongs to the confirmed capture, not a new external TF.
        claim.putBoolean(ABSORPTION_RELEASING, true);
        try {
            ProcessTransfur.setPlayerTransfurVariant(player, variant);
            ProcessTransfur.setPlayerTransfurProgress(player, 0.0F);
        } finally {
            claim.remove(ABSORPTION_RELEASING);
            claim.remove(EXTERNAL_FORM_REMOVED);
        }
        return ProcessTransfur.isPlayerTransfurred(player);
    }

    private static int requiredProgress(
            ChangedEntity source,
            ServerPlayer player,
            Mode mode,
            Reason reason) {
        int required = mode == Mode.ABSORPTION ? 96 : 86;
        required += switch (reason) {
            case SELF_DEFENSE -> 30;
            case FACTION_RETALIATION -> 22;
            case CACHE_DEFENSE -> 26;
            case SPECIAL_COMPLETION -> -24;
            case FUSION_STRENGTH -> 10;
            case FUSION_CURIOSITY -> -8;
            case FUSION_PLAY -> -12;
            case FUSION_COMPLETION -> -28;
            default -> 0;
        };
        required += switch (CreaturePersonality.dominantTrait(source)) {
            case POLITE -> -16;
            case SENSITIVE -> -10;
            case CURIOUS, PLAYFUL -> -6;
            case CALM -> -3;
            case SHOW_OFF -> -2;
            case CAUTIOUS -> 8;
            case PROTECTIVE -> 12;
            case COMPETITIVE -> 15;
        };
        required -= Math.min(18, Math.max(0,
                CreaturePersonality.familiarity(source, player) / 4));
        int reputation = FactionReputation.score(source, player);
        required -= Mth.clamp(reputation / 12, -12, 12);
        return Mth.clamp(required, 58, 145);
    }

    private static int approachGain(
            Approach approach,
            Reason reason,
            Trait trait,
            boolean specialCompletion) {
        int gain = switch (approach) {
            case REASON -> 17;
            case EMPATHY -> 16;
            case APOLOGY -> reason == Reason.SELF_DEFENSE
                            || reason == Reason.CACHE_DEFENSE
                            || reason == Reason.FACTION_RETALIATION
                    ? 27 : 7;
            case BARGAIN -> 18;
            case INSIST -> 13;
            case FOOD_BRIBE -> 0;
        };
        gain += reasonApproachModifier(reason, approach);
        gain += switch (trait) {
            case POLITE -> approach == Approach.REASON ? 9 : 4;
            case SENSITIVE -> approach == Approach.EMPATHY
                    || approach == Approach.APOLOGY ? 8 : -1;
            case CURIOUS -> approach == Approach.REASON
                    || approach == Approach.BARGAIN ? 6 : 0;
            case PLAYFUL -> approach == Approach.BARGAIN ? 7 : 1;
            case SHOW_OFF -> approach == Approach.BARGAIN ? 9 : 0;
            case CALM -> approach == Approach.REASON ? 5 : 1;
            case CAUTIOUS -> approach == Approach.APOLOGY ? 6
                    : approach == Approach.INSIST ? -6 : 0;
            case PROTECTIVE -> approach == Approach.EMPATHY
                    || approach == Approach.APOLOGY ? 5
                    : approach == Approach.INSIST ? -5 : 0;
            case COMPETITIVE -> approach == Approach.INSIST ? 8
                    : approach == Approach.APOLOGY ? -3 : 0;
        };
        if (specialCompletion) {
            gain += approach == Approach.BARGAIN
                    || approach == Approach.EMPATHY ? 14 : 8;
        }
        return gain;
    }

    private static int approachBit(Approach approach) {
        return 1 << approach.ordinal();
    }

    private static List<Approach> preferredSequence(Reason reason) {
        return switch (reason) {
            case COMPANION_SEEKING -> List.of(
                    Approach.EMPATHY, Approach.REASON, Approach.BARGAIN,
                    Approach.APOLOGY, Approach.INSIST);
            case HOST_SEEKING -> List.of(
                    Approach.REASON, Approach.BARGAIN, Approach.EMPATHY,
                    Approach.INSIST, Approach.APOLOGY);
            case SELF_DEFENSE -> List.of(
                    Approach.APOLOGY, Approach.EMPATHY, Approach.REASON,
                    Approach.BARGAIN, Approach.INSIST);
            case FACTION_RETALIATION -> List.of(
                    Approach.APOLOGY, Approach.REASON, Approach.EMPATHY,
                    Approach.BARGAIN, Approach.INSIST);
            case CACHE_DEFENSE -> List.of(
                    Approach.APOLOGY, Approach.BARGAIN, Approach.REASON,
                    Approach.EMPATHY, Approach.INSIST);
            case SPECIAL_COMPLETION -> List.of(
                    Approach.EMPATHY, Approach.BARGAIN, Approach.REASON,
                    Approach.INSIST, Approach.APOLOGY);
            case FUSION_STRENGTH -> List.of(
                    Approach.INSIST, Approach.BARGAIN, Approach.REASON,
                    Approach.EMPATHY, Approach.APOLOGY);
            case FUSION_CURIOSITY -> List.of(
                    Approach.REASON, Approach.EMPATHY, Approach.BARGAIN,
                    Approach.INSIST, Approach.APOLOGY);
            case FUSION_PLAY -> List.of(
                    Approach.BARGAIN, Approach.EMPATHY, Approach.REASON,
                    Approach.INSIST, Approach.APOLOGY);
            case FUSION_COMPLETION -> List.of(
                    Approach.EMPATHY, Approach.BARGAIN, Approach.REASON,
                    Approach.APOLOGY, Approach.INSIST);
        };
    }

    private static int sequenceModifier(
            Reason reason,
            Approach approach,
            int step) {
        List<Approach> sequence = preferredSequence(reason);
        int expected = Mth.clamp(step, 0, sequence.size() - 1);
        int selected = sequence.indexOf(approach);
        if (selected == expected) {
            return 14;
        }
        return selected > expected
                ? -4 * (selected - expected)
                : -8 - 2 * (expected - selected);
    }

    private static int reasonApproachModifier(
            Reason reason,
            Approach approach) {
        if (approach == Approach.FOOD_BRIBE) {
            return 0;
        }
        return switch (reason) {
            case COMPANION_SEEKING -> switch (approach) {
                case EMPATHY -> 9;
                case REASON -> 6;
                case INSIST -> -5;
                default -> 0;
            };
            case HOST_SEEKING -> switch (approach) {
                case BARGAIN -> 10;
                case EMPATHY -> 6;
                case APOLOGY -> -4;
                default -> 0;
            };
            case SELF_DEFENSE -> approach == Approach.APOLOGY ? 8
                    : approach == Approach.INSIST ? -9 : 0;
            case FACTION_RETALIATION -> switch (approach) {
                case APOLOGY -> 7;
                case REASON -> 5;
                case INSIST -> -7;
                default -> 0;
            };
            case CACHE_DEFENSE -> switch (approach) {
                case APOLOGY -> 8;
                case BARGAIN -> 5;
                case INSIST -> -8;
                default -> 0;
            };
            case SPECIAL_COMPLETION -> switch (approach) {
                case EMPATHY, BARGAIN -> 8;
                case INSIST -> -5;
                default -> 0;
            };
            case FUSION_STRENGTH -> switch (approach) {
                case INSIST -> 10;
                case BARGAIN -> 7;
                case APOLOGY -> -5;
                default -> 0;
            };
            case FUSION_CURIOSITY -> switch (approach) {
                case REASON -> 10;
                case EMPATHY -> 7;
                case INSIST -> -4;
                default -> 0;
            };
            case FUSION_PLAY -> switch (approach) {
                case BARGAIN -> 11;
                case EMPATHY -> 6;
                case APOLOGY -> -3;
                default -> 0;
            };
            case FUSION_COMPLETION -> switch (approach) {
                case EMPATHY, BARGAIN -> 10;
                case INSIST -> -6;
                default -> 0;
            };
        };
    }

    private static boolean isPeacefulReason(Reason reason) {
        return reason == Reason.COMPANION_SEEKING
                || reason == Reason.HOST_SEEKING
                || reason == Reason.SPECIAL_COMPLETION
                || reason == Reason.FUSION_STRENGTH
                || reason == Reason.FUSION_CURIOSITY
                || reason == Reason.FUSION_PLAY
                || reason == Reason.FUSION_COMPLETION;
    }

    private static Reason classifyReason(
            ChangedEntity source,
            ServerPlayer player,
            Mode mode,
            boolean specialCompletion) {
        if (specialCompletion) {
            return Reason.SPECIAL_COMPLETION;
        }
        if (CreatureCacheGuardService.isDefendingAgainst(source, player)) {
            return Reason.CACHE_DEFENSE;
        }
        if (FactionPursuitService.isPursuing(source, player)) return Reason.FACTION_RETALIATION;
        if (HumanBoundaryService.isChallenged(source, player)) {
            return Reason.HOST_SEEKING;
        }
        if (TakeoverConflictMemory.initiated(source, player)
                || LatexSocialMemory.isProvoked(source, player)) {
            return Reason.SELF_DEFENSE;
        }
        if (FactionReputation.isHostile(source, player)) {
            return Reason.FACTION_RETALIATION;
        }
        return mode == Mode.ABSORPTION
                ? Reason.HOST_SEEKING : Reason.COMPANION_SEEKING;
    }

    /** Reuses the negotiation panel's "what happened" classification. */
    public static Reason reasonForFinalAbsorption(
            ChangedEntity source,
            ServerPlayer player) {
        ResourceLocation sourceType = ForgeRegistries.ENTITY_TYPES
                .getKey(source.getType());
        return classifyReason(source, player, Mode.ABSORPTION,
                isIncompleteSpecial(sourceType));
    }

    private static boolean isVoluntaryCompanion(
            ChangedEntity source,
            ServerPlayer player) {
        if (LatexSocialMemory.bondedPlayerUuids(source)
                .contains(player.getUUID())) {
            return true;
        }
        CompoundTag social = source.getPersistentData()
                .getCompound("ChangedSynergySocial");
        if (social.hasUUID("PetOwner")
                && player.getUUID().equals(social.getUUID("PetOwner"))) {
            return true;
        }
        return source instanceof TamableLatexEntity pet
                && pet.isTame()
                && player.getUUID().equals(pet.getOwnerUUID());
    }

    private static boolean isIncompleteSpecial(@Nullable ResourceLocation type) {
        if (type == null || !"changed".equals(type.getNamespace())) {
            return false;
        }
        return LatexFusionIntent.isIncompleteFusionSource(type);
    }

    private static int foodBribeGain(Reason reason, Trait trait) {
        int gain = switch (reason) {
            case SELF_DEFENSE, FACTION_RETALIATION, CACHE_DEFENSE -> 29;
            case FUSION_COMPLETION, SPECIAL_COMPLETION -> 39;
            default -> 35;
        };
        gain += switch (trait) {
            case PLAYFUL, CURIOUS, SENSITIVE -> 4;
            case CAUTIOUS -> -3;
            default -> 0;
        };
        return gain;
    }

    private static int findAbsorptionFoodBribeSlot(
            ServerPlayer player,
            CompoundTag data) {
        ChangedEntity target = createFoodProfile(player, data);
        if (target == null) {
            return -1;
        }
        try {
            return findFoodBribeSlot(player, target);
        } finally {
            target.discard();
        }
    }

    private static void consumeFoodBribeSlot(
            ServerPlayer player,
            int slot) {
        if (!player.isCreative()
                && slot >= 0
                && slot < player.getInventory().getContainerSize()) {
            player.getInventory().getItem(slot).shrink(1);
            player.getInventory().setChanged();
        }
        net.parkabird.changedsynergy.advancement.SynergyAdvancements.grant(
                player,
                net.parkabird.changedsynergy.advancement.SynergyAdvancements
                        .FOOD_BRIBE);
    }

    private static int findFoodBribeSlot(
            ServerPlayer player,
            ChangedEntity source) {
        if (RelationshipFavorService.isFeline(source)) {
            for (int slot = 0;
                    slot < player.getInventory().getContainerSize();
                    slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.is(Items.COOKED_COD)
                        || stack.is(Items.COOKED_SALMON)) {
                    return slot;
                }
            }
            return -1;
        }
        int orangeSlot = -1;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (RelationshipFavorService.isDedicatedDietFood(source, stack)) {
                return slot;
            }
            if (orangeSlot < 0
                    && RelationshipFavorService.isOrange(stack)
                    && RelationshipFavorService.acceptsOrange(source)) {
                orangeSlot = slot;
            }
        }
        return orangeSlot;
    }

    @Nullable
    private static ChangedEntity createFoodProfile(
            ServerPlayer player,
            CompoundTag data) {
        ResourceLocation typeId = readLocation(data, ORIGINAL_SOURCE_TYPE);
        EntityType<?> type = typeId == null
                ? null : ForgeRegistries.ENTITY_TYPES.getValue(typeId);
        Entity created = type == null ? null : type.create(player.serverLevel());
        if (!(created instanceof ChangedEntity source)) {
            return null;
        }
        source.moveTo(player.getX(), player.getY(), player.getZ());
        return source;
    }

    private static boolean isChangedType(
            @Nullable ResourceLocation type,
            String path) {
        return type != null
                && "changed".equals(type.getNamespace())
                && path.equals(type.getPath());
    }

    private static boolean isOrdinaryWhiteLatexWolf(ServerPlayer player) {
        return ProcessTransfur.getPlayerTransfurVariantSafe(player)
                .map(instance -> ForgeRegistries.ENTITY_TYPES.getKey(
                        instance.getParent().getEntityType()))
                .map(id -> "changed".equals(id.getNamespace())
                        && ("white_latex_wolf_male".equals(id.getPath())
                                || "white_latex_wolf_female".equals(id.getPath())))
                .orElse(false);
    }

    @Nullable
    private static ResourceLocation currentForm(ServerPlayer player) {
        return ProcessTransfur.getPlayerTransfurVariantSafe(player)
                .map(instance -> instance.getParent().getFormId())
                .orElse(null);
    }

    private static View readView(CompoundTag data) {
        Mode mode = readEnum(data.getString(MODE), Mode.class, Mode.ASSIMILATION);
        Reason reason = readEnum(
                data.getString(REASON), Reason.class, Reason.COMPANION_SEEKING);
        return new View(
                mode,
                reason,
                data.getInt(PROGRESS),
                Math.max(1, data.getInt(REQUIRED)),
                data.getInt(ATTEMPTS),
                data.getInt(USED_APPROACHES),
                data.getBoolean(NEGOTIATION_FAILED),
                data.getBoolean(SPECIAL_COMPLETION),
                data.getBoolean(WHITE_KNIGHT_SPLIT));
    }

    private static <E extends Enum<E>> E readEnum(
            String name,
            Class<E> type,
            E fallback) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    @Nullable
    private static UUID sourceClaimant(ChangedEntity source) {
        CompoundTag marker = source.getPersistentData().getCompound(SOURCE_ROOT);
        return marker.hasUUID(CLAIMED_PLAYER)
                ? marker.getUUID(CLAIMED_PLAYER) : null;
    }

    private static void clearPreviousClaim(ServerPlayer player) {
        CompoundTag old = existingPlayerData(player);
        if (old == null || !old.hasUUID(SOURCE_UUID) || old.getBoolean(CAPTURE_PENDING)
                || Mode.ABSORPTION.name().equals(old.getString(MODE))) {
            return;
        }
        ChangedEntity previous = resolveSource(player, old);
        if (previous != null && player.getUUID().equals(sourceClaimant(previous))) {
            previous.getPersistentData().remove(SOURCE_ROOT);
        }
    }

    public static void abandonForTakeover(ServerPlayer player) {
        abandonClaim(player);
    }

    private static void abandonClaim(ServerPlayer player) {
        clearPreviousClaim(player);
        clearPlayerData(player);
    }

    @Nullable
    private static ChangedEntity findSource(
            MinecraftServer server,
            UUID sourceId) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(sourceId);
            if (entity instanceof ChangedEntity source) {
                return source;
            }
        }
        return null;
    }

    /**
     * Resolves Changed's entity replacement and repairs stale player-side
     * references. Absorption kills the player before replacing the absorber,
     * so either half of that transition may otherwise retain the old UUID.
     */
    @Nullable
    private static ChangedEntity resolveSource(
            ServerPlayer player,
            CompoundTag data) {
        if (!data.hasUUID(SOURCE_UUID)) {
            return null;
        }

        UUID stored = data.getUUID(SOURCE_UUID);
        ChangedEntity exact = findSource(player.server, stored);
        if (exact != null
                && player.getUUID().equals(sourceClaimant(exact))) {
            return exact;
        }

        UUID aliased = CreatureMorphAliasData.get(player.server)
                .resolveAlias(stored);
        if (!aliased.equals(stored)) {
            ChangedEntity replacement = findSource(player.server, aliased);
            if (replacement != null
                    && player.getUUID().equals(sourceClaimant(replacement))) {
                repairSourceReference(data, replacement);
                return replacement;
            }
        }

        // A freshly loaded replacement can exist before an offline player's
        // saved UUID is repaired. The claimant marker identifies that body.
        for (ServerLevel level : player.server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof ChangedEntity candidate
                        && candidate.isAlive()
                        && !candidate.isRemoved()
                        && player.getUUID().equals(sourceClaimant(candidate))) {
                    repairSourceReference(data, candidate);
                    return candidate;
                }
            }
        }
        return null;
    }

    private static void repairSourceReference(
            CompoundTag data,
            ChangedEntity source) {
        data.putUUID(SOURCE_UUID, source.getUUID());
        rememberSource(data, source);
    }

    private static void rememberSource(
            CompoundTag data,
            ChangedEntity source) {
        ResourceLocation type = ForgeRegistries.ENTITY_TYPES.getKey(source.getType());
        data.putString(
                SOURCE_DIMENSION,
                source.level().dimension().location().toString());
        putLocation(data, SOURCE_TYPE, type);
        data.putDouble(SOURCE_X, source.getX());
        data.putDouble(SOURCE_Y, source.getY());
        data.putDouble(SOURCE_Z, source.getZ());
    }

    private static boolean hasPriorRelationship(
            ChangedEntity source,
            ServerPlayer player) {
        return LatexSocialMemory.isBonded(source, player)
                || LatexSocialMemory.isPetOwner(source, player)
                || CreaturePersonality.hasEstablishedRelationship(source, player);
    }

    @Nullable
    private static EntityType<?> entityTypeForForm(
            MinecraftServer server,
            @Nullable ResourceLocation formId) {
        if (formId == null) {
            return null;
        }
        Optional<Registry<TransfurVariant<?>>> registry =
                server.registryAccess().registry(TRANSFUR_VARIANT_REGISTRY);
        TransfurVariant<?> variant = registry
                .map(value -> value.get(formId))
                .orElse(null);
        return variant == null ? null : variant.getEntityType();
    }

    private static String recordStoryNpcKey(CompoundTag data, ChangedEntity source) {
        String npcKey = net.parkabird.changedsynergy.npc.StoryNpcService.resolveTrackingKey(source);
        if (!npcKey.isEmpty()) {
            data.putString(STORY_NPC_KEY, npcKey);
        }
        return npcKey;
    }

    private static void releaseAbsorbedStoryNpcRecord(ServerPlayer player, @Nullable CompoundTag claim) {
        if (claim == null || player.server == null) {
            return;
        }
        String storyNpcKey = AbsorptionClaimRules.storyNpcKey(claim);
        if (storyNpcKey.isEmpty()) {
            return;
        }
        var npcStore = net.parkabird.changedsynergy.npc.StoryNpcData.get(player.server);
        var npcRecord = npcStore.records.get(storyNpcKey);
        if (npcRecord != null && npcRecord.hasUUID("AbsorbedBy")
                && player.getUUID().equals(npcRecord.getUUID("AbsorbedBy"))) {
            npcRecord.remove("AbsorbedBy");
            npcStore.setDirty();
        }
    }

    private static void clearPlayerData(ServerPlayer player) {
        CompoundTag existing = existingPlayerData(player);
        releaseAbsorbedStoryNpcRecord(player, existing);
        PlayerPersistentData.get(player).remove(PLAYER_ROOT);
        if (sharedBodyClaim(existing) && existing.contains("PriorNegotiation", Tag.TAG_COMPOUND)
                && java.util.Objects.equals(currentForm(player), readLocation(existing, ORIGINAL_PLAYER_FORM))) {
            PlayerPersistentData.get(player).put(PLAYER_ROOT, existing.getCompound("PriorNegotiation").copy());
        }
        syncAbsorptionState(player, false);
    }

    private static boolean isAbsorptionClaim(@Nullable CompoundTag data) {
        return data != null
                && data.hasUUID(SOURCE_UUID)
                && !data.getBoolean(CAPTURE_PENDING)
                && !data.getBoolean(EXTERNAL_RELEASE_PENDING)
                && Mode.ABSORPTION.name().equals(data.getString(MODE));
    }

    private static boolean isPermanentOriginPlayer(ServerPlayer player) {
        return net.parkabird.changedsynergy.npc.NpcRites.permanent(player)
                || (net.parkabird.changedsynergy.origin.NativeOriginService.isNative(player)
                        && net.parkabird.changedsynergy.origin.NativeOriginService.enabled(player));
    }

    private static void beginFailureCooldown(CompoundTag data, long now) {
        data.putBoolean(NEGOTIATION_FAILED, true);
        data.putLong(NEGOTIATION_RETRY_AT,
                now + NEGOTIATION_FAILURE_COOLDOWN_TICKS);
    }

    private static void refreshFailureCooldown(
            ServerPlayer player,
            @Nullable CompoundTag data) {
        if (data == null || !data.getBoolean(NEGOTIATION_FAILED)
                || data.getLong(NEGOTIATION_RETRY_AT)
                        > player.level().getGameTime()) {
            return;
        }
        int required = Math.max(1, data.getInt(REQUIRED));
        data.putBoolean(NEGOTIATION_FAILED, false);
        data.remove(NEGOTIATION_RETRY_AT);
        data.putInt(PROGRESS, data.getBoolean(SPECIAL_COMPLETION)
                ? Math.max(18, required / 3) : 0);
        data.putInt(ATTEMPTS, 0);
        data.putInt(USED_APPROACHES, 0);
        data.putBoolean(OPENED, false);
        data.putLong(NEXT_ATTEMPT, 0L);
        if (Mode.ABSORPTION.name().equals(data.getString(MODE))) {
            syncAbsorptionState(player, true);
        }
    }

    private static void syncAbsorptionState(
            ServerPlayer player,
            boolean active) {
        if (player.connection == null) return;
        CompoundTag data = existingPlayerData(player);
        boolean eligible = active && (data == null
                || AbsorptionClaimRules.hasNegotiationEntry(
                        data,
                        ordinaryReversalEnabled(),
                        TrueTransfurCompat.blocksReversal(player)));
        ChangedSynergyNetwork.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new AbsorptionNegotiationStatePacket(eligible));
    }

    @Nullable
    private static CompoundTag existingPlayerData(ServerPlayer player) {
        CompoundTag persisted = PlayerPersistentData.get(player);
        return persisted.contains(PLAYER_ROOT, Tag.TAG_COMPOUND)
                ? persisted.getCompound(PLAYER_ROOT) : null;
    }

    private static CompoundTag playerData(ServerPlayer player) {
        CompoundTag persisted = PlayerPersistentData.get(player);
        if (!persisted.contains(PLAYER_ROOT, Tag.TAG_COMPOUND)) {
            persisted.put(PLAYER_ROOT, new CompoundTag());
        }
        return persisted.getCompound(PLAYER_ROOT);
    }

    private static void putLocation(
            CompoundTag tag,
            String key,
            @Nullable ResourceLocation value) {
        if (value == null) {
            tag.remove(key);
        } else {
            tag.putString(key, value.toString());
        }
    }

    @Nullable
    private static ResourceLocation readLocation(CompoundTag tag, String key) {
        return tag.contains(key, Tag.TAG_STRING)
                ? ResourceLocation.tryParse(canonicalFormId(tag.getString(key))) : null;
    }
}
