package net.parkabird.changedsynergy.ai;

import static net.parkabird.changedsynergy.init.ChangedSynergyTransfurVariants.canonicalFormId;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.Changed;
import net.ltxprogrammer.changed.ability.GrabEntityAbilityInstance;
import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.beast.AbstractAquaticEntity;
import net.ltxprogrammer.changed.entity.robot.Exoskeleton;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.entity.TransfurContext;
import net.ltxprogrammer.changed.entity.variant.TransfurVariant;
import net.ltxprogrammer.changed.entity.LivingEntityDataExtension;
import net.ltxprogrammer.changed.init.ChangedItems;
import net.ltxprogrammer.changed.init.ChangedDamageSources;
import net.ltxprogrammer.changed.init.ChangedSounds;
import net.ltxprogrammer.changed.init.ChangedTags;
import net.ltxprogrammer.changed.init.ChangedRegistry;
import net.ltxprogrammer.changed.network.packet.GrabEntityPacket;
import net.ltxprogrammer.changed.network.packet.GrabEntityPacket.GrabType;
import net.ltxprogrammer.changed.network.packet.SyncTransfurPacket;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.ltxprogrammer.changed.process.TransfurEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.ChangedSynergyConfig.CreatureTransfurMethod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.advancement.SynergyAdvancements;
import net.parkabird.changedsynergy.compat.ChangedAddonCompat;
import net.parkabird.changedsynergy.dialogue.NpcDialogue;
import net.parkabird.changedsynergy.dialogue.NpcDialogue.Cue;
import net.parkabird.changedsynergy.event.LatexSocialEvents;
import net.parkabird.changedsynergy.network.ChangedSynergyNetwork;
import net.parkabird.changedsynergy.network.TakeoverActionPacket;
import net.parkabird.changedsynergy.network.TakeoverStatePacket;

/** Server authority for body-control sessions and their terminal outcomes. */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class TakeoverService {
    private static final String SAVE = "SynergyTakeover";
    private static final String CLIENT = "SynergyTakeoverClient";
    private static final String RELEASE = "SynergyTakeoverReleasePermit";
    private static final String ORANGE_AT = "SynergyTakeoverOrangeAt";
    private static final String INTENT = "SynergyTakeoverIntent";
    // The decision is made before Changed's absorption threshold is crossed.
    // Keep authorization for the whole realistic grab, not just two seconds.
    private static final long INTENT_TICKS = 600L;
    /** A refused friendly release request can be asked again after this pause. */
    private static final long FRIENDLY_REQUEST_RETRY_TICKS = 100L;
    private static final Map<UUID, Entry> ACTIVE = new HashMap<>();
    private static final Map<UUID, Long> PRONE_UNTIL = new HashMap<>();
    private static final Map<UUID, PendingIntent> PENDING_INTENTS = new HashMap<>();
    private static final Set<UUID> STARTING_PLAYERS = new HashSet<>();
    private TakeoverService() {}

    private static final class Entry {
        final UUID id = UUID.randomUUID();
        final UUID playerId;
        @Nullable final UUID carrierId;
        final TakeoverSession session;
        final String originalForm;
        final String originDimension;
        final Vec3 origin;
        final CompoundTag exoskeleton;
        final String targetForm;
        final CompoundTag inheritedEyes;
        final String carrierName;
        boolean transfurApplied;
        boolean confinement;
        boolean pursuitConfinement;
        boolean atoned;
        boolean pursuitResolved;
        boolean suppressAmbientLines;
        boolean guaranteedNegotiationRelease;
        boolean directOutcome;
        boolean hostileFatalOutcome;
        boolean surrendered;
        boolean surrenderedPunitive;
        boolean surrenderFarewellSpoken;
        long surrenderConfirmUntil = -1;
        boolean negotiationUsed;
        long failedNegotiationAt = -1;
        long nextNegotiationAt = -1;
        long lastSync = Long.MIN_VALUE;
        boolean recoveryPermit;
        long nextReleaseAttempt;
        int releaseAttempts;
        TakeoverSession.Phase announcedPhase;
        long nextAmbientLine;
        long nextBystanderLine;

        Entry(ServerPlayer player, @Nullable ChangedEntity carrier, TakeoverSession session,
                String originalForm, CompoundTag exoskeleton) {
            this.playerId = player.getUUID();
            this.carrierId = carrier == null ? null : carrier.getUUID();
            this.session = session;
            this.originalForm = originalForm;
            this.originDimension = player.level().dimension().location().toString();
            this.origin = player.position();
            this.exoskeleton = exoskeleton.copy();
            TransfurVariant<?> form = carrier == null ? null : carrier.getSelfVariant();
            if (form == null && carrier != null)
                form = TransfurVariant.findEntityTransfurVariant(carrier);
            this.targetForm = form == null ? "" : form.getFormId().toString();
            this.inheritedEyes = carrier == null
                    ? new CompoundTag() : InheritedEyeAppearance.capture(carrier);
            this.carrierName = carrier == null
                    ? "" : Component.Serializer.toJson(carrier.getDisplayName());
            this.announcedPhase = session.getPhase();
            long now = player.level().getGameTime();
            this.nextAmbientLine = now + 240L + player.getRandom().nextInt(241);
            this.nextBystanderLine = now + 400L + player.getRandom().nextInt(401);
        }

        /** Recovery-only entry: never resumes a challenge or grants restart rewards. */
        Entry(ServerPlayer player, CompoundTag saved) {
            this.playerId = player.getUUID();
            this.carrierId = saved.hasUUID("Carrier") ? saved.getUUID("Carrier") : null;
            this.exoskeleton = saved.getCompound("Exoskeleton").copy();
            this.targetForm = canonicalFormId(saved.getString("TargetForm"));
            this.inheritedEyes = saved.getCompound("InheritedEyes").copy();
            this.carrierName = saved.getString("CarrierName");
            this.transfurApplied = saved.getBoolean("TransfurApplied");
        this.confinement = saved.getBoolean("Confinement");
            this.pursuitConfinement = saved.getBoolean("PursuitConfinement");
            this.atoned = saved.getBoolean("Atoned");
            this.suppressAmbientLines = saved.getBoolean("SuppressAmbientLines");
            this.guaranteedNegotiationRelease = saved.getBoolean("GuaranteedNegotiationRelease");
            this.directOutcome = saved.contains("DirectOutcome")
                    ? saved.getBoolean("DirectOutcome")
                    : saved.getBoolean("HostilePermanentOutcome");
            this.hostileFatalOutcome = saved.getBoolean("HostileFatalOutcome");
            this.surrendered = saved.getBoolean("Surrendered");
            this.surrenderedPunitive = saved.getBoolean("SurrenderedPunitive");
            this.negotiationUsed = saved.getBoolean("NegotiationUsed");
            this.failedNegotiationAt = saved.contains("FailedNegotiationAt")
                    ? saved.getLong("FailedNegotiationAt") : -1;
            this.nextNegotiationAt = saved.contains("NextNegotiationAt")
                    ? saved.getLong("NextNegotiationAt") : -1L;
            this.originalForm = canonicalFormId(saved.getString("OriginalForm"));
            this.originDimension = saved.getString("OriginDimension");
            Vec3 point = new Vec3(saved.getDouble("OriginX"), saved.getDouble("OriginY"), saved.getDouble("OriginZ"));
            this.origin = Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z)
                    ? point : player.position();
            this.releaseAttempts = Math.max(0, saved.getInt("ReleaseAttempts"));
            long tick = now(player.server);
            TakeoverSession restored;
            try {
                restored = TakeoverSessionNbt.read(saved, tick);
            } catch (IllegalArgumentException exception) {
                restored = saved.contains("Exoskeleton") ? TakeoverSession.exoskeleton(tick)
                        : TakeoverSession.ordinary(tick, 600, false, false);
            }
            if (restored.getPhase() != TakeoverSession.Phase.FINISHED) {
                restored.interrupt(tick);
            }
            this.session = restored;
            this.announcedPhase = session.getPhase();
        }
    }

    private record PendingIntent(UUID playerId, long until) {}

    private static long now(MinecraftServer server) { return server.overworld().getGameTime(); }

    public static boolean active(Player player) { return player != null && (ACTIVE.containsKey(player.getUUID()) || InstinctConfinementService.active(player)); }

    /** Strict punitive captures include story encounters. Kin confinement also uses strict
     * borrowing, but is a protective session and must not enable the band. */
    @Nullable static UUID hostileSession(ServerPlayer player, ChangedEntity carrier) {
        Entry e = ACTIVE.get(player.getUUID());
        if (e == null || e.confinement || e.atoned || e.transfurApplied
                || !carrier.getUUID().equals(e.carrierId) || !e.session.isStrictBorrow()
                || e.session.getKind() != TakeoverSession.Kind.ORDINARY) return null;
        return switch (e.session.getPhase()) {
            case CONTROLLED, STRUGGLE, SLEEPING, BORROWED -> e.id;
            case RELEASING, FINISHED -> null;
        };
    }

    static boolean breakAway(ServerPlayer player, ChangedEntity carrier, UUID sessionId) {
        if (!sessionId.equals(hostileSession(player, carrier))) return false;
        Entry e = ACTIVE.get(player.getUUID());
        if (!e.session.breakAway(now(player.server))) return false;
        tryRelease(e, player, carrier, true);
        return !ACTIVE.containsKey(player.getUUID());
    }

    /** Administrative escape used by Changed's /untf and /untransfur aliases. */
    public static boolean forceReleaseByCommand(ServerPlayer player) {
        if(InstinctConfinementService.release(player))return true;
        Entry entry = ACTIVE.get(player.getUUID());
        if (entry == null) return false;
        entry.session.emergencyRelease(now(player.server));
        tryRelease(entry, player, carrier(player.server, entry), true);
        return !ACTIVE.containsKey(player.getUUID());
    }

    /** A temporarily returned body may use a bed without reopening ordinary gameplay input. */
    public static boolean allowsBedUse(Player player) {
        Entry e = player == null ? null : ACTIVE.get(player.getUUID());
        return e != null && e.session.getKind() == TakeoverSession.Kind.ORDINARY
                && e.session.getPhase() == TakeoverSession.Phase.BORROWED;
    }

    /** Called only after the level has accepted and completed a real night skip. */
    public static void onCompletedBedSleep(ServerPlayer player) {
        Entry e = player == null ? null : ACTIVE.get(player.getUUID());
        if (e == null || e.session.getKind() != TakeoverSession.Kind.ORDINARY
                || e.session.getPhase() != TakeoverSession.Phase.BORROWED) return;
        ChangedEntity carrier = carrier(player.server, e);
        if (carrier != null && carrier.isAlive()) {
            if (e.confinement) NpcDialogue.trigger(carrier, player, Cue.BOND_KIN_CONFINEMENT_SLEEP);
            else NpcDialogue.trigger(carrier, player, e.session.isStrictBorrow()
                    ? e.hostileFatalOutcome || e.directOutcome
                            ? Cue.TAKEOVER_PUNITIVE_BED_SLEEP
                            : Cue.TAKEOVER_BED_SLEEP_REACTIVE
                    : Cue.TAKEOVER_BED_SLEEP_PROACTIVE);
        }
    }

    /** Safe only on the logical server thread; packet mixins check that precondition. */
    public static boolean blocksPlayerInput(Player player) {
        if(InstinctConfinementService.active(player))return true;
        Entry e = player == null ? null : ACTIVE.get(player.getUUID());
        return e != null && !e.session.hasPlayerControl();
    }

    public static boolean carrying(ChangedEntity carrier) {
        if (carrier == null) return false;
        if(InstinctConfinementService.carrying(carrier))return true;
        UUID id = carrier.getUUID();
        return ACTIVE.values().stream().anyMatch(e -> id.equals(e.carrierId));
    }

    /** True only for the hidden player currently inside this ordinary carrier. */
    public static boolean contains(ChangedEntity carrier, Player player) {
        if (carrier == null || player == null) return false;
        if (InstinctConfinementService.carrier(player) == carrier) return true;
        Entry entry = find(carrier);
        return entry != null && entry.playerId.equals(player.getUUID());
    }

    /** The hidden host is not a second body for native look-at or combat goals. */
    public static boolean hidesPlayer(Player player) {
        if (InstinctConfinementService.active(player)) return true;
        Entry entry = player == null ? null : ACTIVE.get(player.getUUID());
        return entry != null && entry.session.getKind() == TakeoverSession.Kind.ORDINARY
                && switch (entry.session.getPhase()) {
                    case CONTROLLED, STRUGGLE, SLEEPING -> true;
                    default -> false;
                };
    }

    /** Ordinary carriers retain their own AI while the player is inside. */
    public static boolean autonomousCarrier(ChangedEntity carrier) {
        if (InstinctConfinementService.carrying(carrier)) return true;
        Entry entry = carrier == null ? null : find(carrier);
        return entry != null && entry.session.getKind() == TakeoverSession.Kind.ORDINARY
                && switch (entry.session.getPhase()) {
                    case CONTROLLED, STRUGGLE, SLEEPING -> true;
                    default -> false;
                };
    }

    public static boolean allowsWork(ChangedEntity carrier) {
        Entry e = find(carrier);
        return e != null && e.session.getKind() == TakeoverSession.Kind.ORDINARY
                && e.session.getPhase() == TakeoverSession.Phase.CONTROLLED;
    }

    public static boolean allowsNativeRelease(ChangedEntity carrier) {
        if (InstinctConfinementService.carrying(carrier)) return false;
        Entry e = find(carrier);
        return e == null || e.recoveryPermit || carrier.getPersistentData().getBoolean(RELEASE);
    }

    @Nullable private static Entry find(ChangedEntity carrier) {
        UUID id = carrier.getUUID();
        return ACTIVE.values().stream().filter(e -> id.equals(e.carrierId)).findFirst().orElse(null);
    }

    /**
     * The negotiation reason is the canonical takeover cause. Keeping the enum in
     * the intent makes the routing table easy to extend without recreating a
     * second, subtly different set of hostility checks at absorption time.
     */
    private record Intent(InvoluntaryTransfurNegotiation.Reason reason,
            FactionReputation.Standing standing) {
        boolean aggression() {
            return switch (reason) {
                case SELF_DEFENSE, FACTION_RETALIATION, CACHE_DEFENSE -> true;
                default -> false;
            };
        }
    }

    /**
     * Pins the event-stage decision to this exact source/player pair. Assimilation
     * completion may run after target and provocation flags have changed, so it must
     * not re-decide whether the already-authorized absorption is a takeover.
     */
    public static boolean authorizeOrdinary(ChangedEntity carrier, ServerPlayer player,
            InvoluntaryTransfurNegotiation.Reason reason) {
        if (!canAuthorizeOrdinary(carrier, player, reason)) {
            ChangedSynergyMod.LOGGER.debug("Takeover route rejected for {} -> {} (reason={})",
                    carrier.getUUID(), player.getGameProfile().getName(), reason);
            return false;
        }
        CompoundTag intent = new CompoundTag();
        intent.putUUID("Player", player.getUUID());
        intent.putLong("Until", carrier.level().getGameTime() + INTENT_TICKS);
        intent.putString("Reason", reason.name());
        intent.putString("Standing", FactionReputation.standing(carrier, player).name());
        carrier.getPersistentData().put(INTENT, intent);
        PENDING_INTENTS.put(carrier.getUUID(), new PendingIntent(player.getUUID(), intent.getLong("Until")));
        ChangedSynergyMod.LOGGER.debug("Authorized takeover for {} -> {} (reason={}, until={})",
                carrier.getUUID(), player.getGameProfile().getName(), reason,
                intent.getLong("Until"));
        return true;
    }

    @Nullable
    private static Intent intent(ChangedEntity carrier, ServerPlayer player) {
        CompoundTag data = carrier.getPersistentData().getCompound(INTENT);
        if (!data.hasUUID("Player") || !player.getUUID().equals(data.getUUID("Player"))
                || data.getLong("Until") < carrier.level().getGameTime()) {
            carrier.getPersistentData().remove(INTENT);
            PENDING_INTENTS.remove(carrier.getUUID());
            return null;
        }
        try {
            return new Intent(InvoluntaryTransfurNegotiation.Reason.valueOf(
                    data.getString("Reason")), data.contains("Standing")
                    ? FactionReputation.Standing.valueOf(data.getString("Standing"))
                    : FactionReputation.standing(carrier, player));
        } catch (IllegalArgumentException ignored) {
            carrier.getPersistentData().remove(INTENT);
            PENDING_INTENTS.remove(carrier.getUUID());
            return null;
        }
    }

    private static void clearIntent(ChangedEntity carrier) {
        carrier.getPersistentData().remove(INTENT);
        PENDING_INTENTS.remove(carrier.getUUID());
    }

    /** Revokes only this player pair, so an unrelated target cannot clear a live authorization. */
    public static void revokeOrdinaryAuthorization(ChangedEntity carrier, ServerPlayer player) {
        CompoundTag data = carrier.getPersistentData().getCompound(INTENT);
        if (data.hasUUID("Player") && player.getUUID().equals(data.getUUID("Player"))) {
            clearIntent(carrier);
        }
    }

    private static boolean baseOrdinaryEligibility(
            ChangedEntity carrier, ServerPlayer player) {
        if (!allowsOrdinaryWithCurrentRule(carrier, player)
                || !ChangedSynergyConfig.COMMON.takeoverEnabled.get() || !Changed.config.server.isGrabEnabled.get()
                || active(player) || carrying(carrier)
                || !player.isAlive() || !carrier.isAlive() || player.isCreative() || player.isSpectator()
                || TrueTransfurCompat.isInstinctShell(player) || TrueTransfurCompat.isNonInteractive(player)
                || carrier.getUnderlyingPlayer() != null || !CreatureSocialProfile.allowsSynergySystems(carrier)
                || CreatureSocialProfile.isPermanentlyExcluded(carrier)
                || CreatureSocialProfile.isJuvenile(carrier)
                || BondedSuitService.ability(carrier) == null) return false;
        return true;
    }

    /** Only a fatal punitive outcome can retain the capture flow with Keep Conscious off. */
    public static boolean allowsOrdinaryWithCurrentRule(ChangedEntity carrier, ServerPlayer player) {
        if (TransfurConsciousness.isKept(player)) return true;
        if (!ChangedSynergyConfig.COMMON.takeoverEnabled.get()
                || !Changed.config.server.isGrabEnabled.get()
                || !ChangedSynergyConfig.COMMON.takeoverPunitive.get()
                || !ChangedSynergyConfig.COMMON.takeoverHostileFinale.get()
                || carrier.getUnderlyingPlayer() != null
                || TrueTransfurCompat.isInstinctBody(carrier)) return false;
        Intent authorized = intent(carrier, player);
        return authorized != null
                ? authorized.aggression() && authorized.standing() == FactionReputation.Standing.HOSTILE
                : FactionReputation.standing(carrier, player) == FactionReputation.Standing.HOSTILE
                        && isRetaliatoryCapture(carrier, player);
    }

    /** Forced takeover is only a testing choice for creatures with a real grab path. */
    public static boolean supportsConfiguredTakeover(ChangedEntity carrier, ServerPlayer player) {
        return baseOrdinaryEligibility(carrier, player)
                && !LatexSocialMemory.isBonded(carrier, player)
                && !LatexSocialMemory.isPetOwner(carrier, player);
    }

    /** Routes the already-classified negotiation cause into takeover. */
    public static boolean canAuthorizeOrdinary(ChangedEntity carrier, ServerPlayer player,
            InvoluntaryTransfurNegotiation.Reason reason) {
        if (reason == null || !baseOrdinaryEligibility(carrier, player)) return false;
        if (!TransfurConsciousness.isKept(player)
                && !new Intent(reason, FactionReputation.standing(carrier, player)).aggression()) return false;
        if (ChangedSynergyConfig.COMMON.creatureTransfurMethod.get()
                == CreatureTransfurMethod.TAKEOVER
                && supportsConfiguredTakeover(carrier, player)
                && switch (reason) {
                    case COMPANION_SEEKING, HOST_SEEKING, SELF_DEFENSE,
                            FACTION_RETALIATION, CACHE_DEFENSE -> true;
                    default -> false;
                }) return true;
        boolean aggression = switch (reason) {
            case SELF_DEFENSE, FACTION_RETALIATION, CACHE_DEFENSE ->
                    ChangedSynergyConfig.COMMON.takeoverPunitive.get();
            default -> false;
        };
        if (reason == InvoluntaryTransfurNegotiation.Reason.SELF_DEFENSE
                || reason == InvoluntaryTransfurNegotiation.Reason.FACTION_RETALIATION
                || reason == InvoluntaryTransfurNegotiation.Reason.CACHE_DEFENSE)
            return aggression;
        boolean competitive = ChangedSynergyConfig.COMMON.takeoverCompetitive.get()
                && (CreaturePersonality.has(carrier, CreaturePersonality.Trait.COMPETITIVE)
                    || CreaturePersonality.has(carrier, CreaturePersonality.Trait.SHOW_OFF));
        return competitive && !(LatexSocialMemory.isBonded(carrier, player)
                || LatexSocialMemory.isPetOwner(carrier, player));
    }

    public static boolean canBeginOrdinary(ChangedEntity carrier, ServerPlayer player) {
        Intent authorized = intent(carrier, player);
        return authorized != null && baseOrdinaryEligibility(carrier, player);
    }

    /**
     * Final-absorption fallback for grab implementations which replace their
     * decision after Forge's decision event has already returned.
     */
    public static void ensureFinalAbsorptionAuthorization(
            ChangedEntity carrier, ServerPlayer player) {
        if (intent(carrier, player) != null) return;
        authorizeOrdinary(carrier, player,
                InvoluntaryTransfurNegotiation.reasonForFinalAbsorption(
                        carrier, player));
    }

    /** The living carrier whose body currently contains this player. */
    @Nullable
    public static ChangedEntity controllingCarrier(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return null;
        ChangedEntity instinct = InstinctConfinementService.carrier(player);
        if (instinct != null) return instinct;
        Entry entry = ACTIVE.get(player.getUUID());
        return entry == null ? null : carrier(serverPlayer.server, entry);
    }

    /** True while a player temporarily holds movement control during a takeover. */
    public static boolean playerHasControl(@Nullable ServerPlayer player) {
        Entry entry = player == null ? null : ACTIVE.get(player.getUUID());
        return entry != null && entry.session.getPhase() == TakeoverSession.Phase.BORROWED;
    }

    /** Identifies an absorption caused by the player's hostility or a faction response. */
    public static boolean isRetaliatoryCapture(ChangedEntity carrier, ServerPlayer player) {
        return switch (InvoluntaryTransfurNegotiation.reasonForFinalAbsorption(carrier, player)) {
            case SELF_DEFENSE, FACTION_RETALIATION, CACHE_DEFENSE -> true;
            default -> false;
        };
    }

    public static boolean beginOrdinary(ChangedEntity carrier, ServerPlayer player) {
        if (!canBeginOrdinary(carrier, player)) {
            ChangedSynergyMod.LOGGER.debug("Takeover completion had no valid authorization for {} -> {}",
                    carrier.getUUID(), player.getGameProfile().getName());
            return false;
        }
        return beginOrdinaryAuthorized(carrier, player, false);
    }

    /** A bonded creature can intervene after repeated witnessed kin kills. */
    public static boolean beginBondedConfinement(ChangedEntity carrier, ServerPlayer player) {
        if (!ChangedSynergyConfig.COMMON.bondedKinConfinement.get()
                || !TransfurConsciousness.isKept(player)
                || !LatexSocialMemory.isBonded(carrier, player)
                || LatexSocialMemory.isOrganic(carrier)
                || BondedKinIntervention.usesEvacuation(carrier, player)
                || carrier.distanceToSqr(player) > 9.0D) return false;
        BondedSuitService.ensureGrabAbility(carrier);
        if (!baseOrdinaryEligibility(carrier, player)) return false;
        return beginOrdinaryAuthorized(carrier, player, true);
    }

    /** Scripted friendly takeover initiated directly by a story NPC (e.g. Stiger Tailor). */
    public static boolean beginNpcFriendlyTakeover(
            ChangedEntity carrier, ServerPlayer player, boolean suppressAmbientLines) {
        return beginNpcFriendlyTakeover(carrier, player, suppressAmbientLines, false);
    }

    /**
     * Scripted non-fatal strict punitive takeover initiated directly by a story NPC
     * (e.g. Inverted Crib Warped Hermit). Supports both human and already-transformed
     * visitors and restores the player's original form upon timeout or breakout.
     */
    public static boolean beginNpcPunitiveTakeover(ChangedEntity carrier, ServerPlayer player) {
        if (InvoluntaryTransfurNegotiation.hasAbsorptionClaim(player)
                || InvoluntaryTransfurNegotiation.isReleaseParticipant(player)) {
            return false;
        }
        return beginNpcTakeover(carrier, player, true, true, true, false);
    }

    /** Player-requested takeovers use the same guaranteed release as consensual play. */
    public static boolean beginVoluntaryTakeover(ChangedEntity carrier, ServerPlayer player) {
        if (carrier == null || player == null) return false;
        boolean allowed = VoluntaryBondTransfurService.canOfferFriendly(carrier, player)
                && !LatexSocialMemory.isOrganic(carrier)
                && carrier.getType().is(ChangedTags.EntityTypes.LATEX);
        if (!allowed || !beginNpcFriendlyTakeover(carrier, player, false, true)) {
            player.displayClientMessage(Component.translatable(
                    "message.changed_synergy.social.voluntary_takeover_unavailable"), true);
            return false;
        }
        return true;
    }

    /** Only non-organic latex creatures can escalate a friendly play-hug or chase-catch hug into a takeover. */
    public static boolean canPlayHugEscalate(ChangedEntity carrier, ServerPlayer player) {
        return ChangedSynergyConfig.COMMON.takeoverEnabled.get()
                && Changed.config.server.isGrabEnabled.get()
                && carrier != null && carrier.isAlive()
                && player != null && player.isAlive()
                && !player.isCreative() && !player.isSpectator()
                && !ProcessTransfur.isPlayerTransfurred(player)
                && !LatexSocialMemory.isOrganic(carrier)
                && carrier.getType().is(ChangedTags.EntityTypes.LATEX)
                && !active(player) && !carrying(carrier)
                && !TrueTransfurCompat.isInstinctShell(player)
                && !TrueTransfurCompat.isNonInteractive(player);
    }

    /** Probability of escalating an unescaped play-hug or chase-catch hug into a friendly takeover. */
    public static double playHugTakeoverChance(ChangedEntity carrier) {
        return CreaturePersonality.has(carrier, CreaturePersonality.Trait.SHOW_OFF) ? 0.50D : 0.25D;
    }

    /** Friendly takeover escalated from a social play-hug or chase-catch hug: normal friendly takeover lines, guaranteed release on request. */
    public static boolean beginPlayHugFriendlyTakeover(ChangedEntity carrier, ServerPlayer player) {
        if (!canPlayHugEscalate(carrier, player)) {
            return false;
        }
        return beginNpcFriendlyTakeover(carrier, player, false, true);
    }

    /** Shared commit helper for play-hug and chase-catch takeover escalation with clean release fallback. */
    public static void commitPlayHugTakeoverOrRelease(
            ChangedEntity carrier,
            ServerPlayer player,
            GrabEntityAbilityInstance ability) {
        ChangedAddonCompat.configureFriendlyGrab(ability, false);
        ChangedSynergyNetwork.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> carrier),
                new net.parkabird.changedsynergy.network.FriendlySocialHugSyncPacket(
                        carrier.getId(), player.getId(), false, 0));
        if (beginPlayHugFriendlyTakeover(carrier, player)) {
            return;
        }
        if (ability.grabbedEntity == player) {
            ability.releaseEntity(false);
        }
        Changed.PACKET_HANDLER.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> carrier),
                new GrabEntityPacket(carrier, player, GrabType.RELEASE));
    }

    private static boolean beginNpcFriendlyTakeover(
            ChangedEntity carrier,
            ServerPlayer player,
            boolean suppressAmbientLines,
            boolean guaranteedNegotiationRelease) {
        return beginNpcTakeover(carrier, player, false, false, suppressAmbientLines, guaranteedNegotiationRelease);
    }

    private static boolean beginNpcTakeover(
            ChangedEntity carrier,
            ServerPlayer player,
            boolean allowTransformed,
            boolean strictBorrow,
            boolean suppressAmbientLines,
            boolean guaranteedNegotiationRelease) {
        if (!ChangedSynergyConfig.COMMON.takeoverEnabled.get()
                || !Changed.config.server.isGrabEnabled.get()
                || carrier == null || !carrier.isAlive() || player == null || !player.isAlive()
                || player.isCreative() || player.isSpectator()
                || (!allowTransformed && ProcessTransfur.isPlayerTransfurred(player))
                || active(player) || carrying(carrier)
                || TrueTransfurCompat.isInstinctShell(player) || TrueTransfurCompat.isNonInteractive(player)) {
            return false;
        }
        GrabEntityAbilityInstance ability = CreatureGrabService.ensureAbility(carrier);
        if (ability == null) {
            return false;
        }
        ChangedSynergyNetwork.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> carrier),
                new net.parkabird.changedsynergy.network.RevivalGrabAbilityPacket(carrier.getId()));
        ChangedSynergyNetwork.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new net.parkabird.changedsynergy.network.RevivalGrabAbilityPacket(carrier.getId()));
        String form = currentForm(player);
        if (!promoteGrabToSuit(carrier, player, ability)) {
            return false;
        }
        clearIntent(carrier);
        long ticks = 20L * (strictBorrow
                ? ChangedSynergyConfig.COMMON.takeoverPunitiveSeconds.get()
                : ChangedSynergyConfig.COMMON.takeoverSeconds.get());
        TakeoverSession session = TakeoverSession.ordinary(now(player.server), ticks,
                false, strictBorrow, TakeoverSession.SleepOutcome.RELEASE_ON_TIMEOUT);
        Entry entry = new Entry(player, carrier, session, form, new CompoundTag());
        entry.suppressAmbientLines = suppressAmbientLines;
        entry.guaranteedNegotiationRelease = guaranteedNegotiationRelease;
        activateOrdinaryTakeover(entry, carrier, player, ability, true);
        if (!suppressAmbientLines) {
            NpcDialogue.trigger(carrier, player, guaranteedNegotiationRelease
                    ? Cue.TAKEOVER_FRIENDLY_START : Cue.TAKEOVER_PROACTIVE_START);
        }
        save(entry, player);
        return true;
    }

    private static boolean promoteGrabToSuit(
            ChangedEntity carrier,
            ServerPlayer player,
            GrabEntityAbilityInstance ability) {
        STARTING_PLAYERS.add(player.getUUID());
        boolean suited = false;
        boolean wasSafe = CreatureGrabService.isSafeGrab(ability);
        try {
            releasePreviousGrabbers(player, carrier);
            if (carrier.isPassenger()) carrier.stopRiding();
            ChangedAddonCompat.configureFriendlyGrab(ability, false);
            suited = ability.suitEntity(player);
        } finally {
            if (!suited && wasSafe) ChangedAddonCompat.configureFriendlyGrab(ability, true);
            STARTING_PLAYERS.remove(player.getUUID());
        }
        return suited;
    }

    private static void activateOrdinaryTakeover(
            Entry entry,
            ChangedEntity carrier,
            ServerPlayer player,
            GrabEntityAbilityInstance ability,
            boolean syncPlayerSuitDirectly) {
        ACTIVE.put(player.getUUID(), entry);
        InvoluntaryTransfurNegotiation.abandonForTakeover(player);
        ability.suited = true;
        ability.grabbedHasControl = false;
        ability.attackDown = false;
        ability.useDown = false;
        ability.grabStrength = 1.0F;
        if (carrier.getTarget() == player) carrier.setTarget(null);
        SocialAudienceGoal.end(carrier, player);
        PatAnimationService.stop(carrier);
        carrier.getNavigation().stop();
        FactionHostilityGrace.beginGlobal(player);
        LatexSocialEvents.calmTakeoverThreats(player, carrier);
        player.getFoodData().setFoodLevel(20);
        if (player instanceof LivingEntityDataExtension extension) extension.setGrabbedBy(carrier);
        player.getPersistentData().putBoolean(CLIENT, true);
        carrier.getPersistentData().putBoolean(CLIENT, true);
        ProcessTransfur.setPlayerTransfurProgress(player, 0.0F);
        if (syncPlayerSuitDirectly) {
            Changed.PACKET_HANDLER.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> carrier),
                    new GrabEntityPacket(carrier, player, GrabType.SUIT));
            Changed.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player),
                    new GrabEntityPacket(carrier, player, GrabType.SUIT));
            Changed.PACKET_HANDLER.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    SyncTransfurPacket.Builder.of(player));
            ((GrabAbilityTick) ability).changedSynergy$tickHoldIfNeeded();
        } else {
            Changed.PACKET_HANDLER.send(PacketDistributor.TRACKING_ENTITY.with(() -> carrier),
                    new GrabEntityPacket(carrier, player, GrabType.SUIT));
        }
        ChangedSounds.broadcastSound(carrier, ChangedSounds.LATEX_SUIT_ENTITY, 1.0F, 1.0F);
        if (carrier.getSelfVariant() != null) {
            ChangedSounds.broadcastSound(player, carrier.getSelfVariant().sound, 1.0F, 1.0F);
        }
        sync(entry, player, carrier, true);
    }

    /** Authorization permits an approach; capture still needs unobstructed bodily reach. */
    public static boolean canPhysicallyCapture(ChangedEntity carrier, LivingEntity player) {
        if (player instanceof Player rider && net.parkabird.changedsynergy.compat.FirearmCompat.ridingSuperbVehicle(rider) != null) return false;
        if (carrier.level() != player.level() || carrier.isRemoved() || player.isRemoved()) return false;
        var body = carrier.getBoundingBox();
        var target = player.getBoundingBox();
        double bottom = Math.max(body.minY, target.minY);
        double top = Math.min(body.maxY, target.maxY);
        if (top - bottom < 0.25D) return false;
        double dx = Math.max(0, Math.max(body.minX - target.maxX, target.minX - body.maxX));
        double dz = Math.max(0, Math.max(body.minZ - target.maxZ, target.minZ - body.maxZ));
        if (dx * dx + dz * dz > 1.5D * 1.5D) return false;
        // Eye-level visibility can pass over a wall. Check collision shapes at the shared
        // torso height instead, so glass, closed doors, walls and floors remain barriers.
        double contactY = (bottom + top) * 0.5D;
        Vec3 from = new Vec3(carrier.getX(), contactY, carrier.getZ());
        Vec3 to = new Vec3(player.getX(), contactY, player.getZ());
        return carrier.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, carrier)).getType() == HitResult.Type.MISS;
    }

    private static boolean beginOrdinaryAuthorized(ChangedEntity carrier,
            ServerPlayer player, boolean confinement) {
        // All ordinary capture paths share this commit guard, before old holds or forms change.
        if ((confinement ? !TransfurConsciousness.isKept(player)
                : !allowsOrdinaryWithCurrentRule(carrier, player)) || !canPhysicallyCapture(carrier, player)) return false;
        GrabEntityAbilityInstance ability = BondedSuitService.ability(carrier);
        if (ability == null) {
            clearIntent(carrier);
            ChangedSynergyMod.LOGGER.warn("Takeover could not resolve the active grab ability for {} -> {}",
                    carrier.getUUID(), player.getGameProfile().getName());
            return false;
        }
        Intent authorized = intent(carrier, player);
        if (!confinement && authorized == null) return false;
        FactionReputation.Standing standing = confinement
                ? FactionReputation.Standing.NEUTRAL : authorized.standing();
        boolean forcedHostility = !confinement
                && ChangedSynergyConfig.COMMON.creatureTransfurMethod.get()
                        == CreatureTransfurMethod.TAKEOVER
                && (standing == FactionReputation.Standing.DISTRUSTED
                        || standing == FactionReputation.Standing.HOSTILE);
        boolean aggression = !confinement
                && ChangedSynergyConfig.COMMON.takeoverPunitive.get()
                && (authorized.aggression() || forcedHostility);
        boolean pursuitCapture = !confinement
                && FactionPursuitService.isMinimumReputationCapture(carrier, player);
        boolean direct = pursuitCapture || (aggression && ChangedSynergyConfig.COMMON.takeoverHostileFinale.get()
                && standing == FactionReputation.Standing.DISTRUSTED);
        boolean fatal = !pursuitCapture && aggression && ChangedSynergyConfig.COMMON.takeoverHostileFinale.get()
                && standing == FactionReputation.Standing.HOSTILE;
        boolean friendly = !confinement && !aggression && !pursuitCapture;
        String form = currentForm(player);
        // Absorption normally completes from a plain grab. Promote the existing
        // reference through Changed's own suit path so temporary-form bookkeeping
        // and onSuitOther hooks remain consistent.
        // End a prior creature's hold before Changed checks whether this grab can
        // be stolen. Keeping both references alive lets the old holder reclaim the
        // player as soon as the newer takeover ends.
        if (!promoteGrabToSuit(carrier, player, ability)) {
            clearIntent(carrier);
            ChangedSynergyMod.LOGGER.warn("Takeover could not promote the active absorption for {} -> {}",
                    carrier.getUUID(), player.getGameProfile().getName());
            return false;
        }
        clearIntent(carrier);
        if (confinement && LatexSocialMemory.isFriendlySuitActive(carrier, player)) {
            LatexSocialMemory.endFriendlySuit(carrier, player);
            BondedSuitService.syncOwnerSuitState(carrier, player, false);
        }
        long ticks = confinement ? 1200L : 20L * (aggression || pursuitCapture
                ? ChangedSynergyConfig.COMMON.takeoverPunitiveSeconds.get()
                : ChangedSynergyConfig.COMMON.takeoverSeconds.get());
        TakeoverSession session = TakeoverSession.ordinary(now(player.server), ticks,
                friendly && ChangedSynergyConfig.COMMON.takeoverOranges.get(),
                aggression || confinement || pursuitCapture,
                direct ? TakeoverSession.SleepOutcome.TRANSFUR
                        : fatal ? TakeoverSession.SleepOutcome.RELEASE
                                : TakeoverSession.SleepOutcome.RELEASE_ON_TIMEOUT);
        Entry entry = new Entry(player, carrier, session, form, new CompoundTag());
        entry.confinement = confinement;
        entry.pursuitConfinement = pursuitCapture;
        entry.directOutcome = direct;
        entry.hostileFatalOutcome = fatal;
        activateOrdinaryTakeover(entry, carrier, player, ability, false);
        if (confinement) {
            Cue tone = switch (CreaturePersonality.dominantTrait(carrier)) {
                case PROTECTIVE, SENSITIVE -> Cue.BOND_KIN_CONFINEMENT_START_PROTECTIVE;
                case CALM, POLITE, CAUTIOUS -> Cue.BOND_KIN_CONFINEMENT_START_CALM;
                default -> Cue.BOND_KIN_CONFINEMENT_START_FIRM;
            };
            NpcDialogue.trigger(carrier, player, tone);
        } else {
            NpcDialogue.trigger(carrier, player,
                    entry.hostileFatalOutcome ? Cue.TAKEOVER_PUNITIVE_FATAL_START
                    : entry.directOutcome ? Cue.TAKEOVER_DIRECT_START
                    : aggression ? Cue.TAKEOVER_REACTIVE_START : Cue.TAKEOVER_PROACTIVE_START);
        }
        save(entry, player);
        ChangedSynergyMod.LOGGER.info("Started {} takeover for {} by {} (reason={})",
                confinement ? "bonded confinement" : fatal ? "punitive"
                        : direct ? "direct" : aggression ? "confinement" : "friendly",
                player.getGameProfile().getName(), carrier.getUUID(),
                confinement ? "witnessed kin kills" : authorized.reason());
        return true;
    }

    public static boolean beginExoskeleton(ServerPlayer player, Exoskeleton source) {
        if (!TransfurConsciousness.isKept(player) || !ChangedSynergyConfig.COMMON.takeoverEnabled.get()
                || !ChangedSynergyConfig.COMMON.takeoverExoskeleton.get() || active(player)
                || !player.isAlive() || player.isCreative() || player.isSpectator()) return false;
        CompoundTag state = ExoskeletonTakeoverAdapter.capture(source, player);
        if (state.isEmpty()) return false;
        TakeoverSession session = TakeoverSession.exoskeleton(now(player.server),
                20L * ChangedSynergyConfig.COMMON.takeoverExoskeletonSeconds.get());
        Entry entry = new Entry(player, null, session, currentForm(player), state);
        ACTIVE.put(player.getUUID(), entry);
        player.getFoodData().setFoodLevel(20);
        player.getPersistentData().putBoolean(CLIENT, true);
        sync(entry, player, null, true);
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                "takeover.changed_synergy.notice.exoskeleton"), false);
        save(entry, player);
        return true;
    }

    /** Friendly sessions release on their own timer, so the bar stays hidden and a refusal can be asked again. */
    private static boolean friendlyRelease(Entry e) {
        return e.session.getKind() == TakeoverSession.Kind.ORDINARY
                && !e.confinement
                && !e.session.isStrictBorrow()
                && !e.hostileFatalOutcome
                && !e.directOutcome;
    }

    public static void handleAction(ServerPlayer player, UUID sessionId, int action, int key, int sequence) {
        if(InstinctConfinementService.active(player)){InstinctConfinementService.action(player,sessionId,action,key,sequence);return;}
        Entry e = ACTIVE.get(player.getUUID());
        if (e == null || !e.id.equals(sessionId) || !player.isAlive()) return;
        long tick = now(player.server);
        TakeoverSession.Phase phaseBeforeAction = e.session.getPhase();
        TakeoverSession.Result result = null;
        TakeoverSession.Blocker requestBlocker = TakeoverSession.Blocker.NONE;
        ChangedEntity carrier = carrier(player.server, e);
        if (action != TakeoverActionPacket.CONFIRM_SURRENDER && action != TakeoverActionPacket.SURRENDER)
            e.surrenderConfirmUntil = -1;
        switch (action) {
            case TakeoverActionPacket.CONFIRM_SURRENDER -> {
                if (canSurrender(e, player, carrier)) e.surrenderConfirmUntil = tick + TakeoverSession.SURRENDER_CONFIRM_TICKS;
                return;
            }
            case TakeoverActionPacket.CANCEL_SURRENDER -> { return; }
            case TakeoverActionPacket.SURRENDER -> {
                if (tick > e.surrenderConfirmUntil || !canSurrender(e, player, carrier) || !e.session.surrender(tick)) return;
                e.surrenderConfirmUntil = -1;
                e.surrenderedPunitive = e.hostileFatalOutcome || e.pursuitConfinement;
                e.surrendered = true;
                if (e.pursuitConfinement) {
                    e.hostileFatalOutcome = false;
                    e.directOutcome = true;
                } else {
                    e.hostileFatalOutcome = true;
                    e.directOutcome = false;
                }
                e.failedNegotiationAt = -1;
                if (!e.surrenderedPunitive && carrier != null) {
                    CreaturePersonality.establishRelationship(carrier, player);
                    CreaturePersonality.adjustFamiliarity(carrier, player, 12);
                }
                NpcDialogue.trigger(carrier, player, e.surrenderedPunitive
                        ? Cue.TAKEOVER_SURRENDER_PUNITIVE : Cue.TAKEOVER_SURRENDER);
            }
            case TakeoverActionPacket.ATONE -> {
                if (!e.pursuitConfinement || e.atoned || carrier == null
                        || e.session.getKind() != TakeoverSession.Kind.ORDINARY
                        || (e.session.getPhase() != TakeoverSession.Phase.CONTROLLED
                                && e.session.getPhase() != TakeoverSession.Phase.BORROWED)) return;
                if (!AtonementTributeRules.canAfford(player.getInventory())) {
                    player.displayClientMessage(Component.translatable(
                            "takeover.changed_synergy.notice.atonement_insufficient",
                            AtonementTributeRules.totalValue(player.getInventory()),
                            AtonementTributeRules.REQUIRED_VALUE), true);
                    return;
                }
                // Confirm the session can still transition to release before deducting items
                // so a same-tick deadline expiry never consumes tribute without releasing.
                if (!e.session.negotiateRelease(tick) || !AtonementTributeRules.deductTribute(player)) {
                    return;
                }
                e.atoned = true;
                e.pursuitResolved = true;
                e.directOutcome = false;
                e.hostileFatalOutcome = false;
                e.failedNegotiationAt = -1;
                FactionPursuitService.resolvePursuitToNeutral(carrier, player);
                NpcDialogue.trigger(carrier, player, Cue.TAKEOVER_ATONEMENT_ACCEPTED);
                Component notice = Component.translatable("takeover.changed_synergy.notice.atonement_success");
                player.sendSystemMessage(notice);
                player.displayClientMessage(notice, true);
            }
            case TakeoverActionPacket.REQUEST_CONTROL -> {
                if (ChangedSynergyConfig.COMMON.takeoverBorrow.get()) {
                    requestBlocker = blocker(player, carrier);
                    result = e.session.requestBorrow(tick, requestBlocker);
                } else result = TakeoverSession.Result.DISABLED;
            }
            case TakeoverActionPacket.START_STRUGGLE -> {
                if (ChangedSynergyConfig.COMMON.takeoverEscape.get())
                    result = e.session.startStruggle(tick,
                            player.serverLevel().getSeed() ^ e.id.getMostSignificantBits(), 8);
                else result = TakeoverSession.Result.DISABLED;
            }
            case TakeoverActionPacket.CONFIRM_STRUGGLE -> {
                if (carrier != null && e.session.getKind() == TakeoverSession.Kind.ORDINARY
                        && e.session.hasStruggleOpportunity()) {
                    NpcDialogue.trigger(carrier, player, e.session.isStrictBorrow()
                            ? e.hostileFatalOutcome
                                    ? Cue.TAKEOVER_PUNITIVE_FATAL_ESCAPE_CONFIRM
                                    : e.directOutcome
                                            ? Cue.TAKEOVER_DIRECT_ESCAPE_CONFIRM
                                            : Cue.TAKEOVER_ESCAPE_CONFIRM_REACTIVE
                            : Cue.TAKEOVER_ESCAPE_CONFIRM_PROACTIVE);
                }
                return;
            }
            case TakeoverActionPacket.QTE_INPUT -> result = e.session.submitQte(tick, sequence, key);
            case TakeoverActionPacket.RETURN_CONTROL -> {
                if (e.session.returnControl(tick)) result = TakeoverSession.Result.ACCEPTED;
            }
            case TakeoverActionPacket.NEGOTIATE -> {
                if (!ChangedSynergyConfig.COMMON.takeoverNegotiation.get()
                        || e.session.getKind() != TakeoverSession.Kind.ORDINARY
                        || e.session.getPhase() != TakeoverSession.Phase.CONTROLLED
                                && e.session.getPhase() != TakeoverSession.Phase.BORROWED) return;
                boolean repeatable = friendlyRelease(e);
                if (repeatable) {
                    if (tick < e.nextNegotiationAt) return;
                } else if (e.negotiationUsed) return;
                if (!repeatable) e.negotiationUsed = true;
                boolean strict = e.session.isStrictBorrow();
                int reputation = carrier == null ? 0 : FactionReputation.score(carrier, player);
                double chance = strict ? 0.18D : 0.52D;
                chance += Math.max(-0.12D, Math.min(0.22D, reputation / 300.0D));
                if (carrier != null && LatexSocialMemory.isBonded(carrier, player)) chance += 0.18D;
                if (e.guaranteedNegotiationRelease || player.getRandom().nextDouble() < chance) {
                    e.negotiationUsed = true;
                    e.session.negotiateRelease(tick);
                    if (carrier != null) NpcDialogue.trigger(carrier, player,
                            e.guaranteedNegotiationRelease
                                    ? Cue.TAKEOVER_FRIENDLY_RELEASE : Cue.TAKEOVER_NEGOTIATION_SUCCESS);
                    Component notice = Component.translatable(
                            "takeover.changed_synergy.notice.negotiation_success");
                    if (!e.confinement) player.sendSystemMessage(notice);
                    player.displayClientMessage(notice, true);
                } else {
                    if (repeatable) {
                        e.nextNegotiationAt = tick + FRIENDLY_REQUEST_RETRY_TICKS;
                    } else if (e.confinement || strict && !e.directOutcome && !e.hostileFatalOutcome) {
                        e.session.extendConfinement(tick, 200L);
                    } else if (e.hostileFatalOutcome) {
                        e.failedNegotiationAt = tick + Math.max(60L,
                                (e.session.getDeadline() - tick) / 4L);
                    }
                    if (carrier != null && e.confinement) {
                        NpcDialogue.trigger(carrier, player, Cue.BOND_KIN_CONFINEMENT_NEGOTIATION_FAILED);
                    } else if (carrier != null) NpcDialogue.trigger(carrier, player, strict
                            ? e.hostileFatalOutcome
                                    ? Cue.TAKEOVER_NEGOTIATION_FAILED_PUNITIVE_FATAL
                                    : e.directOutcome
                                            ? Cue.TAKEOVER_NEGOTIATION_FAILED_DIRECT
                                            : Cue.TAKEOVER_NEGOTIATION_FAILED_REACTIVE
                            : Cue.TAKEOVER_NEGOTIATION_FAILED);
                    Component notice = Component.translatable(e.hostileFatalOutcome
                            ? "takeover.changed_synergy.notice.negotiation_failed_punitive"
                            : e.confinement || strict && !e.directOutcome
                                    ? "takeover.changed_synergy.notice.negotiation_failed_confinement"
                                    : "takeover.changed_synergy.notice.negotiation_failed");
                    if (!e.confinement) player.sendSystemMessage(notice);
                    player.displayClientMessage(notice, true);
                }
                result = TakeoverSession.Result.ACCEPTED;
            }
            default -> { return; }
        }
        if (result != null && result != TakeoverSession.Result.ACCEPTED
                && action != TakeoverActionPacket.QTE_INPUT) {
            if (carrier != null && e.session.getKind() == TakeoverSession.Kind.ORDINARY)
                speakRefusal(e, carrier, player, result, requestBlocker);
            else player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "takeover.changed_synergy.notice.refused." + result.name().toLowerCase()), true);
        }
        // Apply breakout stun and its short re-grab protection in this same
        // packet task. Waiting for the next server tick left a window in which
        // the carrier could establish a malformed second grab.
        announceTransition(e, player, phaseBeforeAction);
        updateControl(e, player, carrier);
        sync(e, player, carrier, true);
        save(e, player);
    }

    private static boolean canSurrender(Entry e, ServerPlayer player, @Nullable ChangedEntity carrier) {
        return e.session.getKind() == TakeoverSession.Kind.ORDINARY && !e.confinement
                && carrier != null && carrier.isAlive()
                && !LatexSocialMemory.isBonded(carrier, player)
                && !net.parkabird.changedsynergy.npc.StoryNpcService.isNpc(carrier)
                && (e.session.getPhase() == TakeoverSession.Phase.CONTROLLED
                    || e.session.getPhase() == TakeoverSession.Phase.BORROWED);
    }

    private static TakeoverSession.Blocker blocker(ServerPlayer player, @Nullable ChangedEntity carrier) {
        // A suited player does not reliably inherit the carrier's on-ground flag.
        // Judge the body that is actually moving, or every ordinary request can be
        // misclassified as airborne while the player is safely standing still.
        Entity body = carrier == null ? player : carrier;
        if (body.isInLava()) return TakeoverSession.Blocker.UNSAFE_WATER;
        // Aquatic bodies are normally suspended rather than onGround while swimming.
        // Their native controller is safe to lend to the player in water.
        boolean aquaticSwimming = carrier != null
                && (carrier instanceof AbstractAquaticEntity
                        || HunterFaction.isAquatic(carrier))
                && (body.isInWaterOrBubble() || player.isInWaterOrBubble());
        if (body.isInWaterOrBubble() && !aquaticSwimming)
            return TakeoverSession.Blocker.UNSAFE_WATER;
        if (!body.onGround() && !aquaticSwimming) return TakeoverSession.Blocker.AIRBORNE;
        if (TakeoverSafety.threatened(player, body.position(), carrier)) return TakeoverSession.Blocker.COMBAT;
        if (carrier != null && carrier.getTarget() != null)
            return TakeoverSession.Blocker.CRITICAL_WORK;
        return TakeoverSession.Blocker.NONE;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        long tick = now(server);
        tickReleasePoses(server, tick);
        prunePendingIntents(server, tick);
        if (ACTIVE.isEmpty()) return;
        for (Entry e : ACTIVE.values().toArray(Entry[]::new)) {
            ServerPlayer player = server.getPlayerList().getPlayer(e.playerId);
            if (player == null) continue;
            ChangedEntity carrier = carrier(server, e);
            if (e.session.getKind() == TakeoverSession.Kind.EXOSKELETON
                    && !ChangedSynergyConfig.COMMON.exoskeletonSleep.get()
                    && tick >= e.session.getDeadline()) {
                // This is a return of control, not a release: retain the benign
                // form and worn exoskeleton exactly as they are.
                e.session.interrupt(tick);
                e.session.finish(tick);
                sync(e, player, null, true);
                clear(e, player, null);
                continue;
            }
            TakeoverSession.Phase before = e.session.getPhase();
            if (e.session.getPhase() == TakeoverSession.Phase.RELEASING) {
                e.session.tick(tick);
            } else if (!ChangedSynergyConfig.COMMON.takeoverEnabled.get() || !player.isAlive()
                    || player.isCreative() || player.isSpectator()) {
                e.session.interrupt(tick);
            } else if (e.session.getKind() == TakeoverSession.Kind.ORDINARY && (carrier == null || !carrier.isAlive())) {
                e.session.emergencyRelease(tick);
            } else {
                e.session.tick(tick);
                if (e.failedNegotiationAt > 0 && tick >= e.failedNegotiationAt)
                    e.session.failPunitiveNegotiation(tick);
                if (e.hostileFatalOutcome)
                    e.session.completeFatalSleep(tick);
            }
            announceTransition(e, player, before);
            tickDialogue(e, player, carrier, tick);
            if (e.session.getKind() == TakeoverSession.Kind.EXOSKELETON
                    && e.session.getPhase() != TakeoverSession.Phase.RELEASING
                    && ExoskeletonTakeoverAdapter.tick(player, e.exoskeleton, e.id)
                        == ExoskeletonTakeoverAdapter.Motion.NEEDS_RECOVERY)
                e.session.emergencyRelease(tick);
            updateControl(e, player, carrier);
            if (e.hostileFatalOutcome && before == TakeoverSession.Phase.SLEEPING
                    && e.session.getPhase() == TakeoverSession.Phase.RELEASING)
                sync(e, player, carrier, true);
            if (e.session.getPhase() == TakeoverSession.Phase.RELEASING) tryRelease(e, player, carrier);
            if (ACTIVE.get(e.playerId) == e) {
                if (tick - e.lastSync >= 5) sync(e, player, carrier, false);
                save(e, player);
            }
        }
    }

    private static void announceTransition(Entry e, ServerPlayer player, TakeoverSession.Phase before) {
        TakeoverSession.Phase phase = e.session.getPhase();
        if (phase == e.announcedPhase) return;
        e.announcedPhase = phase;
        ChangedEntity carrier = carrier(player.server, e);
        if (phase == TakeoverSession.Phase.RELEASING
                && e.session.getReleaseReason() == TakeoverSession.ReleaseReason.BREAKOUT
                && carrier != null) {
            GrabEscapeStunService.stun(carrier, player);
        }
        if (carrier != null && e.confinement) {
            Cue line = switch (phase) {
                case BORROWED -> Cue.BOND_KIN_CONFINEMENT_BORROW;
                case STRUGGLE -> Cue.BOND_KIN_CONFINEMENT_STRUGGLE;
                case SLEEPING -> Cue.BOND_KIN_CONFINEMENT_SLEEP;
                case CONTROLLED -> before == TakeoverSession.Phase.BORROWED ? Cue.BOND_KIN_CONFINEMENT_RETURNED : null;
                case RELEASING -> e.session.getReleaseReason() == TakeoverSession.ReleaseReason.TIMEOUT
                        ? Cue.BOND_KIN_CONFINEMENT_TIMEOUT : null;
                default -> null;
            };
            if (line != null) NpcDialogue.trigger(carrier, player, line);
        } else if (carrier != null && e.session.getKind() == TakeoverSession.Kind.ORDINARY) {
            boolean reactive = e.session.isStrictBorrow();
            Cue cue = switch (phase) {
                case BORROWED -> e.hostileFatalOutcome || e.directOutcome
                        ? Cue.TAKEOVER_PUNITIVE_BORROW_GRANTED
                        : reactive ? Cue.TAKEOVER_BORROW_GRANTED_REACTIVE
                        : Cue.TAKEOVER_BORROW_GRANTED_PROACTIVE;
                case STRUGGLE -> e.hostileFatalOutcome
                        ? Cue.TAKEOVER_PUNITIVE_FATAL_STRUGGLE
                        : e.directOutcome
                                ? Cue.TAKEOVER_DIRECT_STRUGGLE
                                : reactive ? Cue.TAKEOVER_STRUGGLE_REACTIVE
                        : Cue.TAKEOVER_STRUGGLE_PROACTIVE;
                case SLEEPING -> e.surrendered ? null : e.hostileFatalOutcome
                        ? e.session.isStruggleUsed()
                                ? Cue.TAKEOVER_PUNITIVE_FATAL_SLEEP_FAILED
                                : Cue.TAKEOVER_PUNITIVE_FATAL_SLEEP_EXPIRED
                        : e.directOutcome
                                ? e.session.isStruggleUsed()
                                        ? Cue.TAKEOVER_DIRECT_SLEEP_FAILED
                                        : Cue.TAKEOVER_DIRECT_SLEEP_EXPIRED
                        : e.session.getSleepOutcome() == TakeoverSession.SleepOutcome.TRANSFUR
                        ? e.session.isStruggleUsed()
                                ? reactive ? Cue.TAKEOVER_TRANSFUR_SLEEP_FAILED_REACTIVE
                                        : Cue.TAKEOVER_TRANSFUR_SLEEP_FAILED_PROACTIVE
                                : reactive ? Cue.TAKEOVER_TRANSFUR_SLEEP_EXPIRED_REACTIVE
                                        : Cue.TAKEOVER_TRANSFUR_SLEEP_EXPIRED_PROACTIVE
                        : reactive ? Cue.TAKEOVER_SLEEP_REACTIVE
                                : Cue.TAKEOVER_SLEEP_PROACTIVE;
                case CONTROLLED -> before == TakeoverSession.Phase.BORROWED
                        ? e.hostileFatalOutcome || e.directOutcome
                                ? Cue.TAKEOVER_PUNITIVE_CONTROL_RETURNED
                                : reactive ? Cue.TAKEOVER_CONTROL_RETURNED_REACTIVE
                            : Cue.TAKEOVER_CONTROL_RETURNED_PROACTIVE
                        : null;
                case RELEASING -> e.session.getReleaseReason() == TakeoverSession.ReleaseReason.TIMEOUT
                        ? e.guaranteedNegotiationRelease ? Cue.TAKEOVER_FRIENDLY_RELEASE
                                : reactive ? Cue.TAKEOVER_REACTIVE_TIMEOUT : Cue.TAKEOVER_PROACTIVE_TIMEOUT
                        : null;
                default -> null;
            };
            if (cue != null) NpcDialogue.trigger(carrier, player, cue);
        }
        String key = switch (phase) {
            case BORROWED, STRUGGLE, SLEEPING -> null;
            case RELEASING -> e.session.getReleaseReason() == TakeoverSession.ReleaseReason.BREAKOUT
                    ? "breakout" : e.session.getReleaseReason() == TakeoverSession.ReleaseReason.EMERGENCY
                            ? "emergency" : null;
            default -> null;
        };
        if (key != null) player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                "takeover.changed_synergy.notice." + key), false);
    }

    private static void speakRefusal(Entry e, ChangedEntity carrier, ServerPlayer player,
            TakeoverSession.Result result, TakeoverSession.Blocker blocker) {
        if (e.confinement) {
            NpcDialogue.trigger(carrier, player, Cue.BOND_KIN_CONFINEMENT_REFUSE);
            return;
        }
        boolean reactive = e.session.isStrictBorrow();
        Cue cue = switch (result) {
            case TOO_EARLY -> e.hostileFatalOutcome || e.directOutcome
                    ? Cue.TAKEOVER_PUNITIVE_BORROW_EARLY
                    : reactive ? Cue.TAKEOVER_BORROW_EARLY_REACTIVE
                    : Cue.TAKEOVER_BORROW_EARLY_PROACTIVE;
            case COOLDOWN -> e.hostileFatalOutcome || e.directOutcome
                    ? Cue.TAKEOVER_PUNITIVE_BORROW_COOLDOWN
                    : reactive ? Cue.TAKEOVER_BORROW_COOLDOWN_REACTIVE
                    : Cue.TAKEOVER_BORROW_COOLDOWN_PROACTIVE;
            case BLOCKED -> switch (blocker) {
                case AIRBORNE, UNSAFE_WATER -> Cue.TAKEOVER_BORROW_AIRBORNE;
                case COMBAT -> Cue.TAKEOVER_BORROW_DANGER;
                case CRITICAL_WORK -> Cue.TAKEOVER_BORROW_BUSY;
                default -> e.hostileFatalOutcome || e.directOutcome
                        ? Cue.TAKEOVER_PUNITIVE_BORROW_EARLY
                        : reactive ? Cue.TAKEOVER_BORROW_EARLY_REACTIVE
                        : Cue.TAKEOVER_BORROW_EARLY_PROACTIVE;
            };
            default -> null;
        };
        if (cue != null) NpcDialogue.trigger(carrier, player, cue);
        else player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                "takeover.changed_synergy.notice.refused." + result.name().toLowerCase()), true);
    }

    private static void tickDialogue(Entry e, ServerPlayer player,
            @Nullable ChangedEntity carrier, long tick) {
        if (e.surrendered && !e.surrenderFarewellSpoken && carrier != null
                && e.session.getPhase() == TakeoverSession.Phase.SLEEPING
                && tick >= e.session.getPhaseUntil() - TakeoverSession.SLEEP_TICKS + TakeoverSession.SURRENDER_FAREWELL_TICKS
                && !ChangedAddonCompat.hasTransfurTotem(player)) {
            e.surrenderFarewellSpoken = true;
            NpcDialogue.trigger(carrier, player, e.surrenderedPunitive
                    ? Cue.TAKEOVER_SURRENDER_PUNITIVE_FAREWELL : Cue.TAKEOVER_SURRENDER_FAREWELL);
        }
        if (carrier == null || e.session.getKind() != TakeoverSession.Kind.ORDINARY
                || e.session.getPhase() == TakeoverSession.Phase.SLEEPING
                || e.session.getPhase() == TakeoverSession.Phase.RELEASING
                || e.session.getPhase() == TakeoverSession.Phase.FINISHED) return;
        if (e.confinement) {
            if (tick >= e.nextAmbientLine) {
                NpcDialogue.trigger(carrier, player, Cue.BOND_KIN_CONFINEMENT_AMBIENT);
                e.nextAmbientLine = tick + 500L + carrier.getRandom().nextInt(301);
            }
            return;
        }
        if (!e.suppressAmbientLines && tick >= e.nextAmbientLine) {
            NpcDialogue.trigger(carrier, player, e.hostileFatalOutcome
                    ? Cue.TAKEOVER_PUNITIVE_FATAL_AMBIENT
                    : e.directOutcome
                            ? Cue.TAKEOVER_DIRECT_AMBIENT
                    : e.session.isStrictBorrow()
                    ? Cue.TAKEOVER_REACTIVE_AMBIENT
                    : e.guaranteedNegotiationRelease ? Cue.TAKEOVER_FRIENDLY_AMBIENT : Cue.TAKEOVER_PROACTIVE_AMBIENT);
            e.nextAmbientLine = tick + 300L + carrier.getRandom().nextInt(301);
        }
        if (tick < e.nextBystanderLine) return;
        var nearby = player.serverLevel().getEntitiesOfClass(ChangedEntity.class,
                carrier.getBoundingBox().inflate(10.0D), other -> other != carrier
                    && other.isAlive() && !carrying(other) && other.getTarget() == null
                    && CreatureSocialProfile.allowsDialogue(other));
        if (!nearby.isEmpty()) {
            ChangedEntity speaker = nearby.get(carrier.getRandom().nextInt(nearby.size()));
            NpcDialogue.trigger(speaker, player, Cue.TAKEOVER_BYSTANDER,
                    carrier.getDisplayName());
        }
        e.nextBystanderLine = tick + 500L + carrier.getRandom().nextInt(501);
    }

    private static void updateControl(Entry e, ServerPlayer player, @Nullable ChangedEntity carrier) {
        if (carrier == null) return;
        if (carrier.getTarget() == player) carrier.setTarget(null);
        GrabEntityAbilityInstance ability = BondedSuitService.ability(carrier);
        if (e.session.getPhase() == TakeoverSession.Phase.RELEASING) {
            if (ability != null) {
                ability.grabbedHasControl = false;
                ability.attackDown = ability.useDown = false;
            }
            return;
        }
        if (ability == null || ability.grabbedEntity != player) {
            e.session.emergencyRelease(now(player.server));
            return;
        }
        ability.suited = true;
        ability.grabbedHasControl = e.session.hasPlayerControl();
        ((GrabAbilityTick)ability).changedSynergy$tickHoldIfNeeded();
        if (!ability.grabbedHasControl) {
            ability.attackDown = false;
            ability.useDown = false;
            ability.grabStrength = 1.0F;
            // Native goals own navigation and looking, just as in TT's instinct body.
            // Replacing their look target with current velocity every tick makes
            // melee, wandering and turning fight one another.
        }
    }

    /** Ends every older hold before a new suit is promoted, preventing two grab owners. */
    private static void releasePreviousGrabbers(ServerPlayer player, ChangedEntity carrier) {
        var currentGrabber = net.ltxprogrammer.changed.ability.GrabEntityAbility.getGrabber(player);
        java.util.List<ChangedEntity> candidates = new java.util.ArrayList<>(
                player.level().getEntitiesOfClass(
                        ChangedEntity.class,
                        player.getBoundingBox().inflate(32.0D),
                        other -> other != carrier));
        if (currentGrabber != null && currentGrabber.getEntity() instanceof ChangedEntity heldBy
                && heldBy != carrier && !candidates.contains(heldBy)) {
            candidates.add(heldBy);
        }
        for (ChangedEntity other : candidates) {
            if (CreatureGrabService.releaseHold(other, player, null, true, false)) {
                LatexSocialMemory.endSecondaryGrab(other, player);
                LatexSocialMemory.endFriendlySocialHug(other);
                LatexSocialMemory.endOrganicEvacuation(other);
                ChangedAddonCompat.syncFriendlySuitControl(other, player, false);
                if (other.getTarget() != null
                        && player.getUUID().equals(other.getTarget().getUUID()))
                    other.setTarget(null);
                HuntMemory.clear(other);
                other.getNavigation().stop();
                GrabEscapeStunService.stun(other, player);
            }
        }
        if (player instanceof LivingEntityDataExtension extension
                && extension.getGrabbedBy() != carrier)
            extension.setGrabbedBy(null);
    }

    private static void releaseCarrierHolds(
            ChangedEntity carrier,
            @Nullable ServerPlayer player,
            boolean matchPlayerOnly) {
        boolean released = CreatureGrabService.releaseHold(carrier, player, null, matchPlayerOnly, false);
        carrier.noPhysics = false;
        carrier.setInvisible(false);
        carrier.setTarget(null);
        carrier.setAggressive(false);
        carrier.getNavigation().stop();
        if (player != null) {
            SocialAudienceGoal.end(carrier, player);
            ChangedAddonCompat.syncFriendlySuitControl(carrier, player, false);
            if (!released) {
                CreatureGrabService.sendGrabPacket(carrier, player, GrabType.RELEASE);
            }
        }
    }

    private static void tryRelease(Entry e, ServerPlayer player, @Nullable ChangedEntity carrier) {
        tryRelease(e, player, carrier, false);
    }

    private static void tryRelease(Entry e, ServerPlayer player, @Nullable ChangedEntity carrier, boolean force) {
        long tick = now(player.server);
        if (!force && tick < e.nextReleaseAttempt) return;
        e.nextReleaseAttempt = tick + 10;
        e.releaseAttempts++;
        boolean transfurOutcome = e.session.getReleaseReason()
                == TakeoverSession.ReleaseReason.TRANSFUR
                || (e.pursuitConfinement && !e.atoned
                        && e.session.getReleaseReason() == TakeoverSession.ReleaseReason.SLEEP);
        boolean transfurFailed = false;
        boolean totemReversal = e.hostileFatalOutcome && e.session.getKind() == TakeoverSession.Kind.ORDINARY
                && (e.session.getReleaseReason() == TakeoverSession.ReleaseReason.SLEEP
                        || e.session.getReleaseReason() == TakeoverSession.ReleaseReason.TRANSFUR)
                && (e.directOutcome || ChangedAddonCompat.hasTransfurTotem(player));
        if (totemReversal) {
            // Fatal + direct records an already committed totem reversal across recovery.
            e.directOutcome = true;
            transfurOutcome = true;
        }
        TransfurVariant<?> targetVariant = targetVariant(e);
        if (transfurOutcome && (carrier == null || targetVariant == null
                || !InheritedEyeAppearance.isValid(e.inheritedEyes))) {
            ChangedSynergyMod.LOGGER.warn(
                    "Takeover transfur unavailable for {} (carrier={}, form={}, eyesValid={})",
                    player.getGameProfile().getName(), e.carrierId, e.targetForm,
                    InheritedEyeAppearance.isValid(e.inheritedEyes));
            e.session.fallbackTransfur(tick);
            transfurOutcome = false;
            e.directOutcome = false;
            transfurFailed = true;
        }
        if (transfurOutcome) {
            // Durable intent precedes native separation; APPLIED is persisted as
            // soon as the permanent form exists.
            save(e, player);
        }
        boolean emergency = e.session.getReleaseReason() == TakeoverSession.ReleaseReason.EMERGENCY
                || e.session.getReleaseReason() == TakeoverSession.ReleaseReason.INTERRUPTED;
        boolean directRelease = e.session.getReleaseReason() == TakeoverSession.ReleaseReason.BREAKOUT
                || e.session.getReleaseReason() == TakeoverSession.ReleaseReason.BREAKAWAY
                || e.session.getReleaseReason() == TakeoverSession.ReleaseReason.NEGOTIATED
                || e.session.getReleaseReason() == TakeoverSession.ReleaseReason.EMERGENCY
                || e.hostileFatalOutcome && e.session.getReleaseReason() == TakeoverSession.ReleaseReason.SLEEP
                || e.directOutcome && transfurOutcome;
        Optional<Vec3> safe = directRelease ? Optional.of(player.position())
                : e.session.getKind() == TakeoverSession.Kind.EXOSKELETON
                        ? findRelease(e, player, localOrigin(e, player), carrier, 8, !emergency)
                        : preferredOrdinaryRelease(e, player, carrier, !emergency);
        if (safe.isEmpty() && !directRelease) {
            // Random fallback is deliberately last. Prefer an outdoor surface so
            // ocean and cave captures cannot select a hidden seabed cave or crack.
            safe = TakeoverSafety.findSurface(player, localOrigin(e, player), carrier,
                    32, false, restoredWidth(e), restoredHeight(e));
            if (safe.isEmpty() && (force || emergency || e.session.needsReleaseFallback()))
                safe = findRelease(e, player, localOrigin(e, player), carrier, 16, false);
        }
        // Once normal navigation has had time to work, widen only the placement
        // search. A release must have a finite end even in dense structures.
        if (safe.isEmpty() && (force || e.releaseAttempts >= 12)) {
            safe = emergencyReleasePosition(e, player, carrier);
        }
        if (safe.isEmpty()) { save(e, player); return; }
        Vec3 destination = safe.get();
        if (e.session.getKind() == TakeoverSession.Kind.EXOSKELETON) {
            // Recovery is performed beside the chosen wake location. The adapter's
            // item fallback deliberately rejects positions over four blocks away.
            player.teleportTo(destination.x, destination.y, destination.z);
            var result = e.session.hasSlept()
                    ? ExoskeletonTakeoverAdapter.releaseAway(player, e.exoskeleton)
                    : ExoskeletonTakeoverAdapter.release(player, e.exoskeleton);
            if (!e.session.hasSlept()
                    && (result == ExoskeletonTakeoverAdapter.Release.UNSAFE
                        || result == ExoskeletonTakeoverAdapter.Release.RETRY
                        || result == ExoskeletonTakeoverAdapter.Release.NOT_FOUND))
                result = ExoskeletonTakeoverAdapter.releaseToGround(player, e.exoskeleton, destination);
            if ((result == ExoskeletonTakeoverAdapter.Release.UNSAFE
                    || result == ExoskeletonTakeoverAdapter.Release.RETRY)
                    && e.releaseAttempts < 12) {
                save(e, player);
                return;
            }
            // NOT_FOUND/ALREADY_RELEASED are not proof that the body slot is empty.
            // Preserve the actual item rather than finishing with equipment still worn.
            if (!ExoskeletonTakeoverAdapter.detachRemainingEquipment(player)) {
                save(e, player);
                return;
            }
            ExoskeletonTakeoverAdapter.syncEquipment(player);
        } else if (carrier != null) {
            e.recoveryPermit = true;
            carrier.getPersistentData().putBoolean(RELEASE, true);
            try {
                // Player cloning replaces the ServerPlayer instance while preserving
                // its UUID. Release whichever stale entity reference Changed retained
                // for this session carrier, then restore the current player below.
                releaseCarrierHolds(carrier, player, false);
            } finally {
                carrier.getPersistentData().remove(RELEASE);
                e.recoveryPermit = false;
            }
            // A successful QTE breaks the hold where it happens. Native release
            // has already selected the immediate separation position, so do not
            // reroute the player through the normal safe-location search.
            if (directRelease) destination = player.position();
        }
        if (e.session.getKind() == TakeoverSession.Kind.ORDINARY && carrier != null) {
            STARTING_PLAYERS.add(player.getUUID());
            try {
                releasePreviousGrabbers(player, carrier);
            } finally {
                STARTING_PLAYERS.remove(player.getUUID());
            }
        }
        if (e.hostileFatalOutcome && !totemReversal && e.session.getReleaseReason() == TakeoverSession.ReleaseReason.SLEEP
                && carrier != null) {
            finishFatalTakeover(e, player, carrier, tick);
            return;
        }
        if (e.session.getKind() == TakeoverSession.Kind.ORDINARY
                && transfurOutcome && !e.transfurApplied) {
            STARTING_PLAYERS.add(player.getUUID());
            try {
                if (!applySleepTransfur(player, carrier, targetVariant, e)) {
                    e.session.fallbackTransfur(tick);
                    transfurOutcome = false;
                    e.directOutcome = false;
                    transfurFailed = true;
                    restoreForm(player, e);
                }
            } finally {
                STARTING_PLAYERS.remove(player.getUUID());
            }
            if (e.hostileFatalOutcome && !totemReversal && carrier != null) {
                finishFatalTakeover(e, player, carrier, tick);
                return;
            }
        } else if (!e.transfurApplied) {
            STARTING_PLAYERS.add(player.getUUID());
            try {
                restoreForm(player, e);
            } finally {
                STARTING_PLAYERS.remove(player.getUUID());
            }
        }
        if (totemReversal && e.transfurApplied) {
            e.hostileFatalOutcome = false;
            SynergyAdvancements.grant(player, SynergyAdvancements.TOTEM_REVERSAL);
            if (carrier != null && carrier.isAlive()) {
                NpcDialogue.trigger(carrier, player, Cue.TAKEOVER_TOTEM_REVERSED);
            }
            player.sendSystemMessage(Component.translatable("takeover.changed_synergy.notice.totem_reversed",
                    mergedCarrierName(e, carrier)));
        }
        if (e.transfurApplied) {
            MergedPlayerIdentity.apply(player, mergedCarrierName(e, carrier));
        }
        if (e.session.getKind() == TakeoverSession.Kind.EXOSKELETON
                && (ProcessTransfur.isPlayerTransfurred(player)
                    || ExoskeletonTakeoverAdapter.isWearingExoskeleton(player))) {
            save(e, player);
            return;
        }
        player.teleportTo(destination.x, destination.y, destination.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        player.noPhysics = false;
        if (player instanceof LivingEntityDataExtension extension) extension.setGrabbedBy(null);
        // A takeover can outlast the truce granted when absorption began. Refresh
        // it at wake-up so a player released near the carrier's community is not
        // immediately targeted and transfurred again. A deliberate new attack still
        // clears this ordinary grace through FactionReputationEvents.
        boolean fatalBreakout = e.hostileFatalOutcome
                && e.session.getReleaseReason() == TakeoverSession.ReleaseReason.BREAKOUT;
        if (e.session.getKind() == TakeoverSession.Kind.ORDINARY && !fatalBreakout
                && e.session.getReleaseReason() != TakeoverSession.ReleaseReason.BREAKAWAY)
            FactionHostilityGrace.beginGlobal(player);
        if (ChangedSynergyConfig.COMMON.takeoverWakeProne.get()
                && e.session.isStruggleUsed() && !e.hostileFatalOutcome
                && e.session.getReleaseReason() == TakeoverSession.ReleaseReason.SLEEP)
            beginProneRelease(player, tick);
        e.session.finish(tick);
        if (e.session.claimAchievement()) SynergyAdvancements.grant(player, SynergyAdvancements.TAKEOVER_BREAKOUT);
        CompoundTag rewards = persisted(player);
        long lastOrange = rewards.getLong(ORANGE_AT);
        boolean orangeCooldownReady = !rewards.contains(ORANGE_AT) || tick < lastOrange
                || tick - lastOrange >= TakeoverSession.ORANGE_COOLDOWN_TICKS;
        if (ChangedSynergyConfig.COMMON.takeoverOranges.get()
                && e.session.claimOranges(orangeCooldownReady)) {
            int remainder = addOrangesToInventory(player, 3);
            if (remainder > 0) player.drop(
                    new net.minecraft.world.item.ItemStack(ChangedItems.ORANGE.get(), remainder), false);
            rewards.putLong(ORANGE_AT, tick);
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "takeover.changed_synergy.notice.compensation_items"), false);
        }
        if (e.transfurApplied) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    e.directOutcome
                            ? "takeover.changed_synergy.notice.direct_complete"
                            : "takeover.changed_synergy.notice.transfur_after_sleep_complete",
                    mergedCarrierName(e, carrier)), false);
        } else if (transfurFailed) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "takeover.changed_synergy.notice.transfur_after_sleep_failed"), false);
        }
        if (!e.pursuitResolved
                && PursuitResolutionRules.shouldResetToNeutral(
                        e.pursuitConfinement, e.session.getReleaseReason(), e.atoned)
                && carrier != null) {
            e.pursuitResolved = true;
            FactionPursuitService.resolvePursuitToNeutral(carrier, player);
        }
        if (e.confinement && !e.transfurApplied
                && !(e.hostileFatalOutcome
                        && e.session.getReleaseReason() == TakeoverSession.ReleaseReason.SLEEP)
                && carrier != null && carrier.isAlive()) {
            NpcDialogue.trigger(carrier, player, Cue.BOND_KIN_CONFINEMENT_END);
        }
        sync(e, player, carrier, true);
        clear(e, player, carrier);
        if (fatalBreakout) {
            FactionHostilityGrace.endFatalTakeoverProtection(player, carrier);
            if (carrier != null && carrier.isAlive()) {
                LatexSocialMemory.clearTruce(carrier, player);
                LatexSocialMemory.markProvoked(carrier, player);
                carrier.setTarget(player);
                HuntMemory.seeTarget(carrier, player);
            }
        }
        if (e.session.getKind() == TakeoverSession.Kind.ORDINARY
                && e.transfurApplied && carrier != null && carrier.isAlive()) {
            PatAnimationService.stop(carrier);
            carrier.discard();
        }
    }

    private static void finishFatalTakeover(Entry e, ServerPlayer player,
            ChangedEntity carrier, long tick) {
        if (carrier != null) {
            carrier.noPhysics = false;
            carrier.setInvisible(false);
        }
        player.noPhysics = false;
        if (player instanceof LivingEntityDataExtension extension) extension.setGrabbedBy(null);
        e.session.finish(tick);
        sync(e, player, carrier, true);
        clear(e, player, carrier);
        if (!e.surrendered) player.sendSystemMessage(Component.translatable(
                "takeover.changed_synergy.notice.punitive_fatal_complete"));
        // Changed's helper may leave health at zero without completing the
        // server death transition, producing a death screen that cannot respawn.
        // Commit the death explicitly using Changed's absorption damage source.
        player.setHealth(0.0F);
        player.die(ChangedDamageSources.entityAbsorb(player.level().registryAccess(), carrier));
    }

    private static Component mergedCarrierName(
            Entry entry,
            @Nullable ChangedEntity carrier) {
        if (!entry.carrierName.isEmpty()) {
            try {
                Component saved = Component.Serializer.fromJson(entry.carrierName);
                if (saved != null) return saved;
            } catch (RuntimeException ignored) {
                // Older or damaged recovery data can still use the live entity.
            }
        }
        return carrier == null ? Component.translatable(
                "takeover.changed_synergy.carrier.unknown") : carrier.getDisplayName();
    }

    private static boolean applySleepTransfur(
            ServerPlayer player,
            ChangedEntity carrier,
            TransfurVariant<?> targetVariant,
            Entry entry) {
        try {
            boolean ttSupported = net.parkabird.changedsynergy.compat.PermanentTransfurService.supportsPermanent();
            boolean alreadyPermanent = TrueTransfurCompat.isPermanentPlayer(player)
                    || net.parkabird.changedsynergy.origin.NativeOriginService.isNative(player);
            boolean pursuitPermanent = PursuitResolutionRules.shouldApplyPermanentTransfur(
                    entry.pursuitConfinement, ttSupported, alreadyPermanent,
                    entry.atoned, entry.session.getReleaseReason());
            boolean riskPermanent = !pursuitPermanent
                    && ttSupported && !alreadyPermanent
                    && net.parkabird.changedsynergy.init.ChangedSynergyGameRules.permanentTransfurRisk(player.level())
                    && (FactionPursuitService.isMinimumReputationCapture(carrier, player)
                            || player.getRandom().nextDouble()
                                    < ChangedSynergyConfig.COMMON.permanentTransfurRiskChance.get());
            if (pursuitPermanent || riskPermanent) {
                if (net.parkabird.changedsynergy.compat.PermanentTransfurService.applyPermanentTransfur(
                        player, targetVariant, carrier, TransfurCause.GRAB_ABSORB, true)) {
                    ChangedSounds.broadcastSound(player, targetVariant.sound, 1.0F, 1.0F);
                    player.refreshDimensions();
                    entry.transfurApplied = true;
                    save(entry, player);
                    return true;
                }
            }
            TransfurContext context = TransfurContext.npcLatexHazard(
                    carrier, TransfurCause.GRAB_ABSORB);
            var instance = ProcessTransfur.setPlayerTransfurVariant(
                    player, targetVariant, context, 1.0F, false,
                    candidate -> InheritedEyeAppearance.attach(
                            candidate, entry.inheritedEyes));
            if (instance == null
                    || !InheritedEyeAppearance.attach(instance, entry.inheritedEyes)) {
                return false;
            }
            instance.transfurContext = context;
            instance.transfurProgressionO = 1.0F;
            instance.transfurProgression = 1.0F;
            instance.setTemporaryForSuit(false);
            TransfurConsciousness.applyInvoluntaryOutcome(player, instance);
            ProcessTransfur.setPlayerTransfurProgress(player, 1.0F);
            ProcessTransfur.onNewlyTransfurred(
                    IAbstractChangedEntity.forPlayerWithVariant(player, instance));
            Changed.PACKET_HANDLER.send(
                    PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    SyncTransfurPacket.Builder.of(player));
            ChangedSounds.broadcastSound(player, targetVariant.sound, 1.0F, 1.0F);
            player.refreshDimensions();
            entry.transfurApplied = true;
            save(entry, player);
            return true;
        } catch (RuntimeException exception) {
            ChangedSynergyMod.LOGGER.warn(
                    "Could not complete takeover sleep transfur for {}",
                    player.getGameProfile().getName(), exception);
            return false;
        }
    }

    private static int addOrangesToInventory(ServerPlayer player, int count) {
        var stack = new net.minecraft.world.item.ItemStack(ChangedItems.ORANGE.get(), count);
        player.getInventory().add(stack);
        return stack.getCount();
    }

    private static Optional<Vec3> preferredOrdinaryRelease(Entry e, ServerPlayer player,
            @Nullable ChangedEntity carrier, boolean avoidThreats) {
        if (e.session.getKind() != TakeoverSession.Kind.ORDINARY) return Optional.empty();
        // Finishing confinement while awake is a local release, not an evacuation to a bed/cache.
        if (e.confinement && !e.session.hasSlept())
            return findRelease(e, player, localOrigin(e, player), carrier, 8, avoidThreats);
        if (carrier != null && carrier.level() == player.level()) {
            Optional<CreatureCommunityData.Snapshot> community = CreatureCommunityData.snapshot(carrier);
            if (community.isPresent()) {
                Optional<BlockPos> cache = community.get().cache();
                if (cache.isPresent()) {
                    Optional<Vec3> point = findRelease(e, player, cache.get().getCenter(), carrier, 8, avoidThreats);
                    if (point.isPresent()) return point;
                }
                Optional<Vec3> point = findRelease(e, player,
                        community.get().center().getCenter(), carrier, 8, avoidThreats);
                if (point.isPresent()) return point;
            }
            Optional<BlockPos> nearby = CreatureSettlementService.nearestCompatibleCache(carrier, 128.0D);
            if (nearby.isPresent()) {
                Optional<Vec3> point = findRelease(e, player, nearby.get().getCenter(), carrier, 8, avoidThreats);
                if (point.isPresent()) return point;
            }
        }
        BlockPos bed = player.getRespawnPosition();
        if (bed != null && player.getRespawnDimension().equals(player.level().dimension())) {
            Optional<Vec3> point = findRelease(e, player, bed.getCenter(), carrier, 5, avoidThreats);
            if (point.isPresent()) return point;
        }
        return Optional.empty();
    }

    private static Vec3 localOrigin(Entry e, ServerPlayer player) {
        return player.level().dimension().location().toString().equals(e.originDimension)
                ? e.origin : player.position();
    }

    private static Optional<Vec3> findRelease(Entry e, ServerPlayer player, Vec3 anchor,
            @Nullable ChangedEntity carrier, int radius, boolean avoidThreats) {
        double width = 0.6, height = 1.8;
        ResourceLocation id = ResourceLocation.tryParse(resultForm(e));
        var variant = id == null || e.session.getKind() == TakeoverSession.Kind.EXOSKELETON
                ? null : ChangedRegistry.TRANSFUR_VARIANT.get().getValue(id);
        if (variant != null) {
            var dimensions = variant.getEntityType().getDimensions();
            width = Math.max(width, dimensions.width);
            height = Math.max(height, dimensions.height);
        }
        Entity localCarrier = carrier != null && carrier.level() == player.level() ? carrier : null;
        return TakeoverSafety.find(player, anchor, localCarrier, radius, avoidThreats,
                width, height, e.session.hasSlept() && localCarrier != null ? 10.0 : 0.0);
    }

    private static Optional<Vec3> emergencyReleasePosition(Entry e, ServerPlayer player,
            @Nullable ChangedEntity carrier) {
        Entity localCarrier = carrier != null && carrier.level() == player.level() ? carrier : null;
        double width = restoredWidth(e);
        double height = restoredHeight(e);
        for (Vec3 anchor : new Vec3[]{player.position(), localOrigin(e, player),
                player.serverLevel().getSharedSpawnPos().getCenter()}) {
            Optional<Vec3> found = TakeoverSafety.findEmergency(
                    player, anchor, localCarrier, width, height);
            if (found.isPresent()) return found;
            if (player.serverLevel().dimensionType().hasCeiling()
                    && player.getY() < player.serverLevel().dimensionType().logicalHeight()) continue;
            BlockPos column = BlockPos.containing(anchor);
            int surfaceY = player.serverLevel().getHeight(
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
            found = TakeoverSafety.findEmergency(player,
                    new Vec3(column.getX() + 0.5, surfaceY, column.getZ() + 0.5),
                    localCarrier, width, height);
            if (found.isPresent()) return found;
        }
        // Absolute terminal fallback: use the top motion-blocking surface near the
        // current position. This is intentionally reached only after bounded safe
        // searches, and prevents a permanent black overlay/session lock.
        ServerLevel level = player.serverLevel();
        BlockPos at = BlockPos.containing(player.position());
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
        if (level.dimensionType().hasCeiling() && player.getY() < level.dimensionType().logicalHeight())
            y = at.getY();
        y = Math.max(level.getMinBuildHeight() + 1, Math.min(level.getMaxBuildHeight() - 2, y));
        return Optional.of(new Vec3(at.getX() + 0.5, y, at.getZ() + 0.5));
    }

    private static double restoredWidth(Entry e) {
        ResourceLocation id = ResourceLocation.tryParse(resultForm(e));
        var variant = id == null || e.session.getKind() == TakeoverSession.Kind.EXOSKELETON
                ? null : ChangedRegistry.TRANSFUR_VARIANT.get().getValue(id);
        return variant == null ? 0.6 : Math.max(0.6, variant.getEntityType().getDimensions().width);
    }

    private static double restoredHeight(Entry e) {
        ResourceLocation id = ResourceLocation.tryParse(resultForm(e));
        var variant = id == null || e.session.getKind() == TakeoverSession.Kind.EXOSKELETON
                ? null : ChangedRegistry.TRANSFUR_VARIANT.get().getValue(id);
        return variant == null ? 1.8 : Math.max(1.8, variant.getEntityType().getDimensions().height);
    }

    private static String resultForm(Entry entry) {
        return entry.transfurApplied
                || entry.session.getReleaseReason() == TakeoverSession.ReleaseReason.TRANSFUR
                ? entry.targetForm : entry.originalForm;
    }

    @Nullable
    private static TransfurVariant<?> targetVariant(Entry entry) {
        ResourceLocation id = ResourceLocation.tryParse(entry.targetForm);
        return id == null ? null : ChangedRegistry.TRANSFUR_VARIANT.get().getValue(id);
    }

    private static void beginProneRelease(ServerPlayer player, long tick) {
        // Let the original blackout clear, followed by three fully visible seconds.
        PRONE_UNTIL.put(player.getUUID(), tick
                + TakeoverSession.EYE_OPEN_TICKS + 60L);
        player.setForcedPose(Pose.SWIMMING);
        player.setPose(Pose.SWIMMING);
    }

    private static void tickReleasePoses(MinecraftServer server, long tick) {
        var iterator = PRONE_UNTIL.entrySet().iterator();
        while (iterator.hasNext()) {
            var pose = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(pose.getKey());
            if (player == null || !player.isAlive() || tick >= pose.getValue()
                    || !ChangedSynergyConfig.COMMON.takeoverWakeProne.get()) {
                if (player != null && player.getForcedPose() == Pose.SWIMMING) player.setForcedPose(null);
                iterator.remove();
            } else {
                player.setForcedPose(Pose.SWIMMING);
                player.setPose(Pose.SWIMMING);
            }
        }
    }

    private static void restoreForm(ServerPlayer player, Entry e) {
        if (e.session.getKind() == TakeoverSession.Kind.EXOSKELETON || e.originalForm.isEmpty()) {
            TrueTransfurCompat.removeOrKeepForm(player);
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(e.originalForm);
        var variant = id == null ? null : ChangedRegistry.TRANSFUR_VARIANT.get().getValue(id);
        if (variant == null) {
            TrueTransfurCompat.removeOrKeepForm(player);
            return;
        }
        var current = ProcessTransfur.getPlayerTransfurVariant(player);
        if (current != null && !current.isTemporaryFromSuit() && current.getParent() == variant) {
            return;
        }
        ProcessTransfur.setPlayerTransfurVariant(player, variant);
    }

    private static String currentForm(ServerPlayer player) {
        return ProcessTransfur.getPlayerTransfurVariantSafe(player)
                .filter(v -> !v.isTemporaryFromSuit())
                .map(v -> v.getParent().getFormId().toString()).orElse("");
    }

    private static void clear(Entry e, ServerPlayer player, @Nullable ChangedEntity carrier) {
        ACTIVE.remove(e.playerId);
        persisted(player).remove(SAVE);
        player.getPersistentData().remove(CLIENT);
        if (carrier != null) carrier.getPersistentData().remove(CLIENT);
    }

    private static void save(Entry e, ServerPlayer player) {
        CompoundTag tag = TakeoverSessionNbt.write(e.session);
        tag.putUUID("Session", e.id);
        if (e.carrierId != null) tag.putUUID("Carrier", e.carrierId);
        tag.putString("OriginalForm", e.originalForm);
        tag.putString("TargetForm", e.targetForm);
        if (!e.inheritedEyes.isEmpty()) tag.put("InheritedEyes", e.inheritedEyes.copy());
        if (!e.carrierName.isEmpty()) tag.putString("CarrierName", e.carrierName);
        tag.putBoolean("TransfurApplied", e.transfurApplied);
        tag.putBoolean("Confinement", e.confinement);
        tag.putBoolean("PursuitConfinement", e.pursuitConfinement);
        tag.putBoolean("Atoned", e.atoned);
        tag.putBoolean("SuppressAmbientLines", e.suppressAmbientLines);
        tag.putBoolean("GuaranteedNegotiationRelease", e.guaranteedNegotiationRelease);
        tag.putBoolean("DirectOutcome", e.directOutcome);
        tag.putBoolean("HostileFatalOutcome", e.hostileFatalOutcome);
        tag.putBoolean("Surrendered", e.surrendered);
        tag.putBoolean("SurrenderedPunitive", e.surrenderedPunitive);
        tag.putBoolean("NegotiationUsed", e.negotiationUsed);
        if (e.failedNegotiationAt > 0) tag.putLong("FailedNegotiationAt", e.failedNegotiationAt);
        if (e.nextNegotiationAt > 0) tag.putLong("NextNegotiationAt", e.nextNegotiationAt);
        tag.putString("OriginDimension", e.originDimension);
        tag.putDouble("OriginX", e.origin.x); tag.putDouble("OriginY", e.origin.y); tag.putDouble("OriginZ", e.origin.z);
        tag.putInt("ReleaseAttempts", e.releaseAttempts);
        if (!e.exoskeleton.isEmpty()) tag.put("Exoskeleton", e.exoskeleton.copy());
        persisted(player).put(SAVE, tag);
    }

    private static CompoundTag persisted(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    @Nullable private static ChangedEntity carrier(MinecraftServer server, Entry e) {
        if (e.carrierId == null) return null;
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(e.carrierId);
            if (entity instanceof ChangedEntity changed) return changed;
        }
        return null;
    }

    private static void sync(Entry e, ServerPlayer player, @Nullable ChangedEntity carrier, boolean force) {
        long tick = now(player.server);
        if (!force && tick == e.lastSync) return;
        e.lastSync = tick;
        long effectiveDeadline = e.failedNegotiationAt > 0
                ? Math.min(e.session.getDeadline(), e.failedNegotiationAt)
                : e.session.getDeadline();
        long end = e.session.getPhase() == TakeoverSession.Phase.BORROWED
                || e.session.getPhase() == TakeoverSession.Phase.SLEEPING
                ? e.session.getPhaseUntil() : effectiveDeadline;
        int remaining = (int)Math.max(0, Math.min(Integer.MAX_VALUE, end - tick));
        int releaseRemaining = (int)Math.max(0, Math.min(Integer.MAX_VALUE,
                effectiveDeadline - tick));
        int releaseTotal = (int)Math.max(1, Math.min(Integer.MAX_VALUE,
                effectiveDeadline - e.session.getStartedAt()));
        int cooldown = (int)Math.max(0, Math.min(Integer.MAX_VALUE, e.session.getNextBorrowAt() - tick));
        float fade;
        if (e.session.getPhase() == TakeoverSession.Phase.SLEEPING) {
            long elapsed = Math.max(0L, TakeoverSession.SLEEP_TICKS - remaining);
            fade = Math.min(1.0F, elapsed / (float)(e.hostileFatalOutcome && !e.directOutcome
                    ? TakeoverSession.FATAL_FADE_TICKS : TakeoverSession.EYE_CLOSE_TICKS));
        } else {
            boolean sleepingRelease = (e.session.getPhase() == TakeoverSession.Phase.RELEASING
                    || e.session.getPhase() == TakeoverSession.Phase.FINISHED)
                    && (e.session.getReleaseReason() == TakeoverSession.ReleaseReason.SLEEP
                        || e.session.getReleaseReason() == TakeoverSession.ReleaseReason.TRANSFUR);
            fade = sleepingRelease ? 1.0F : 0.0F;
        }
        int phase = switch (e.session.getPhase()) {
            case CONTROLLED -> TakeoverStatePacket.CONTROLLED;
            case BORROWED -> TakeoverStatePacket.BORROWED;
            case STRUGGLE -> TakeoverStatePacket.STRUGGLE;
            case SLEEPING -> TakeoverStatePacket.SLEEPING;
            case RELEASING -> TakeoverStatePacket.RELEASING;
            case FINISHED -> TakeoverStatePacket.FINISHED;
        };
        boolean atonementAllowed = e.pursuitConfinement && !e.atoned
                && e.session.getKind() == TakeoverSession.Kind.ORDINARY
                && (e.session.getPhase() == TakeoverSession.Phase.CONTROLLED
                        || e.session.getPhase() == TakeoverSession.Phase.BORROWED);
        int atonementCurrent = atonementAllowed ? AtonementTributeRules.totalValue(player.getInventory()) : 0;
        var packet = new TakeoverStatePacket(e.id, e.session.getKind().ordinal(), phase,
                carrier == null ? -1 : carrier.getId(), player.getId(),
                releaseRemaining, releaseTotal, cooldown,
                e.session.isStruggleUsed(), e.negotiationUsed,
                ChangedSynergyConfig.COMMON.takeoverNegotiation.get(),
                e.hostileFatalOutcome && !e.directOutcome ? 2 : e.directOutcome ? 1 : 0,
                e.session.getExpectedKey(), e.session.getQteIndex(),
                e.session.getQteIndex(), e.session.getQteLength(), fade,
                carrier == null ? "Exoskeleton" : carrier.getDisplayName().getString(),
                canSurrender(e, player, carrier),
                targetVariant(e) == null ? 0 : targetVariant(e).getColors().getFirst().toInt() & 0xFFFFFF,
                e.pursuitConfinement, atonementAllowed, atonementCurrent, AtonementTributeRules.REQUIRED_VALUE,
                !friendlyRelease(e), friendlyRelease(e)
                        ? (int) Math.max(0, Math.min(Integer.MAX_VALUE, e.nextNegotiationAt - tick)) : 0);
        ChangedSynergyNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Entry e = ACTIVE.get(player.getUUID());
        if (e == null) return;
        if (event.getSource().is(DamageTypes.GENERIC_KILL)) {
            e.session.interrupt(now(player.server));
            tryRelease(e, player, carrier(player.server, e), true);
            return;
        }
        // A forced exoskeleton has no separate living carrier to protect. While it
        // controls the body, ordinary combat/environment damage must not turn into
        // an early escape route. Administrative kill and lifecycle recovery above
        // remain available for guaranteed cleanup.
        if (e.session.getKind() == TakeoverSession.Kind.EXOSKELETON) {
            event.setCanceled(true);
            return;
        }
        if (event.getAmount() >= player.getHealth() || player.getY() < player.level().getMinBuildHeight() + 2) {
            e.session.emergencyRelease(now(player.server));
            event.setCanceled(true);
            return;
        }
        if (!e.session.hasPlayerControl()) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCarrierHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()
                || !(event.getEntity() instanceof ChangedEntity carrier)) return;
        Entry e = find(carrier);
        if (e != null && carrier.getHealth() - event.getAmount() <= carrier.getMaxHealth() * 0.25F)
            e.session.emergencyRelease(now(carrier.getServer()));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (event.getEntity() instanceof ServerPlayer player) {
            Entry e = ACTIVE.get(player.getUUID());
            if (e != null) e.session.interrupt(now(player.server));
        } else if (event.getEntity() instanceof ChangedEntity carrier) {
            Entry e = find(carrier);
            if (e != null) e.session.emergencyRelease(now(carrier.getServer()));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PRONE_UNTIL.remove(player.getUUID());
        if (player.getForcedPose() == Pose.SWIMMING) player.setForcedPose(null);
        Entry e = ACTIVE.get(player.getUUID());
        if (e == null) return;
        e.session.interrupt(now(player.server));
        tryRelease(e, player, carrier(player.server, e), true);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Entry e = ACTIVE.get(player.getUUID());
        if (e == null) return;
        ChangedEntity carrier = carrier(player.server, e);
        if (event.isWasDeath()) {
            if (carrier != null) {
                e.recoveryPermit = true;
                carrier.getPersistentData().putBoolean(RELEASE, true);
                try {
                    releaseCarrierHolds(carrier, player, false);
                } finally {
                    carrier.getPersistentData().remove(RELEASE);
                    e.recoveryPermit = false;
                }
            }
            if (player instanceof LivingEntityDataExtension extension) extension.setGrabbedBy(null);
            player.noPhysics = false;
            sync(e, player, carrier, true);
            clear(e, player, carrier);
            return;
        }
        e.session.interrupt(now(player.server));
        tryRelease(e, player, carrier, true);
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Entry e = ACTIVE.get(player.getUUID());
        if (e == null) return;
        e.session.interrupt(now(player.server));
        tryRelease(e, player, carrier(player.server, e), true);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // Release can teleport, untransfur, or touch missing carriers. Never let that
        // fail PlayerList.placeNewPlayer with "Invalid player data".
        player.server.execute(() -> recoverAfterLogin(player));
    }

    private static void recoverAfterLogin(ServerPlayer player) {
        if (player.connection == null) return;
        try {
            Entry pending = ACTIVE.get(player.getUUID());
            if (pending != null) {
                pending.session.interrupt(now(player.server));
                tryRelease(pending, player, carrier(player.server, pending), true);
                if (ACTIVE.get(player.getUUID()) == pending) {
                    sync(pending, player, carrier(player.server, pending), true);
                }
                return;
            }
            CompoundTag root = persisted(player);
            if (!root.contains(SAVE)) return;
            Entry recovery = new Entry(player, root.getCompound(SAVE));
            ACTIVE.put(player.getUUID(), recovery);
            tryRelease(recovery, player, carrier(player.server, recovery), true);
            if (ACTIVE.get(player.getUUID()) == recovery) {
                sync(recovery, player, carrier(player.server, recovery), true);
            }
        } catch (RuntimeException exception) {
            ChangedSynergyMod.LOGGER.error(
                    "Takeover login recovery failed for {}; clearing persisted session",
                    player.getUUID(), exception);
            ACTIVE.remove(player.getUUID());
            persisted(player).remove(SAVE);
            player.getPersistentData().remove(CLIENT);
            player.noPhysics = false;
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ChangedEntity carrier)
                || !carrier.getPersistentData().getBoolean(CLIENT) || carrying(carrier)) return;
        // A carrier can load before its former player after a clean process restart.
        // Such a session is deliberately recovered rather than resumed, so discard
        // the stale native grab reference instead of letting it survive indefinitely.
        carrier.getPersistentData().putBoolean(RELEASE, true);
        try {
            releaseCarrierHolds(carrier, null, false);
        } finally {
            carrier.getPersistentData().remove(RELEASE);
            carrier.getPersistentData().remove(CLIENT);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onNewlyTransfurred(TransfurEvents.NewlyTransfurredEntityEvent event) {
        if (!(event.entity.getEntity() instanceof ServerPlayer player)
                || STARTING_PLAYERS.contains(player.getUUID())) return;
        Entry interrupted = ACTIVE.get(player.getUUID());
        if (interrupted != null) interruptForExternalTransfur(player, interrupted);
        cancelPendingForPlayer(player.server, player.getUUID());
    }

    /** A different creature completed the transfur. Drop the old native hold and
     * session locks without restoring the form that the new transfur just selected. */
    private static void interruptForExternalTransfur(ServerPlayer player, Entry entry) {
        ChangedEntity oldCarrier = carrier(player.server, entry);
        if (oldCarrier != null) {
            entry.recoveryPermit = true;
            oldCarrier.getPersistentData().putBoolean(RELEASE, true);
            try {
                releaseCarrierHolds(oldCarrier, player, true);
            } finally {
                oldCarrier.getPersistentData().remove(RELEASE);
                entry.recoveryPermit = false;
            }
        }
        // The carrier may already have left the loaded world. Only clear this session's
        // old hold; a newer creature's capture must retain its own grab reference.
        if (player instanceof LivingEntityDataExtension extension
                && extension.getGrabbedBy() != null
                && extension.getGrabbedBy().getUUID().equals(entry.carrierId)) {
            extension.setGrabbedBy(null);
            player.noPhysics = false;
        }
        entry.session.interrupt(now(player.server));
        entry.session.finish(now(player.server));
        sync(entry, player, oldCarrier, true);
        clear(entry, player, oldCarrier);
    }

    private static void prunePendingIntents(MinecraftServer server, long tick) {
        if (PENDING_INTENTS.isEmpty()) return;
        for (var pending : new HashMap<>(PENDING_INTENTS).entrySet()) {
            PendingIntent intent = pending.getValue();
            if (intent.until() >= tick) continue;
            ChangedEntity carrier = findCarrier(server, pending.getKey());
            if (carrier != null) clearIntent(carrier);
            else PENDING_INTENTS.remove(pending.getKey());
        }
    }

    private static void cancelPendingForPlayer(MinecraftServer server, UUID playerId) {
        if (server == null) return;
        for (var pending : new HashMap<>(PENDING_INTENTS).entrySet()) {
            PendingIntent intent = pending.getValue();
            if (!playerId.equals(intent.playerId())) continue;
            ChangedEntity carrier = findCarrier(server, pending.getKey());
            if (carrier != null) {
                clearIntent(carrier);
                if (carrier.getTarget() != null && playerId.equals(carrier.getTarget().getUUID()))
                    carrier.setTarget(null);
                HuntMemory.clear(carrier);
                carrier.getNavigation().stop();
            } else PENDING_INTENTS.remove(pending.getKey());
        }
    }

    @Nullable
    private static ChangedEntity findCarrier(MinecraftServer server, UUID carrierId) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(carrierId);
            if (entity instanceof ChangedEntity changed) return changed;
        }
        return null;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
        PRONE_UNTIL.clear();
        PENDING_INTENTS.clear();
        STARTING_PLAYERS.clear();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        MinecraftServer server = event.getServer();
        for (Entry e : ACTIVE.values().toArray(Entry[]::new)) {
            ServerPlayer player = server.getPlayerList().getPlayer(e.playerId);
            if (player == null) continue;
            e.session.interrupt(now(server));
            tryRelease(e, player, carrier(server, e), true);
        }
    }

    private static boolean serverInputLocked(Player player) {
        return !player.level().isClientSide() && active(player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(AttackEntityEvent event) {
        if (serverInputLocked(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteract(PlayerInteractEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        boolean bedUse = event instanceof PlayerInteractEvent.RightClickBlock block
                && allowsBedUse(event.getEntity())
                && event.getEntity().level().getBlockState(block.getPos()).getBlock() instanceof BedBlock;
        if (serverInputLocked(event.getEntity()) && !bedUse) {
            event.setCanceled(true);
            return;
        }
        if (event instanceof PlayerInteractEvent.EntityInteract interaction
                && (interaction.getTarget() instanceof ChangedEntity carrier && carrying(carrier)
                    || interaction.getTarget() instanceof Player controlled && active(controlled)))
            event.setCanceled(true);
    }

}
