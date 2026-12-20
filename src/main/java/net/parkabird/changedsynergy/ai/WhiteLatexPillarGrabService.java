package net.parkabird.changedsynergy.ai;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.Changed;
import net.ltxprogrammer.changed.ability.GrabEntityAbility;
import net.ltxprogrammer.changed.ability.GrabEntityAbilityInstance;
import net.ltxprogrammer.changed.block.WhiteLatexPillar;
import net.ltxprogrammer.changed.block.WhiteLatexTransportInterface;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.TamableLatexEntity;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.entity.TransfurContext;
import net.ltxprogrammer.changed.entity.ai.LatexAssimilationDecision;
import net.ltxprogrammer.changed.init.ChangedAttributes;
import net.ltxprogrammer.changed.init.ChangedParticles;
import net.ltxprogrammer.changed.init.ChangedSounds;
import net.ltxprogrammer.changed.init.ChangedTransfurVariants;
import net.ltxprogrammer.changed.network.packet.GrabEntityPacket.GrabType;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.compat.FirearmCompat;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.dialogue.NpcDialogue;
import net.parkabird.changedsynergy.dialogue.NpcDialogue.Cue;
import net.parkabird.changedsynergy.event.FactionReputationEvents;
import net.parkabird.changedsynergy.event.HuntAIEvents;
import net.parkabird.changedsynergy.event.NpcDispositionEvents;
import net.parkabird.changedsynergy.init.ChangedSynergyGameRules;
import net.parkabird.changedsynergy.network.ChangedSynergyNetwork;
import net.parkabird.changedsynergy.network.WhiteLatexPillarGrabStatePacket;
import net.parkabird.changedsynergy.npc.CampMembershipService;
import net.parkabird.changedsynergy.origin.NativeOriginService;
import net.parkabird.changedsynergy.performance.SynergyPerformanceTracker;
import net.parkabird.changedsynergy.performance.SynergyPerformanceTracker.Feature;

/**
 * Server-authoritative White Latex Pillar restraint grab.
 * Replaces near-instant pillar transfur on humans with a struggle-escape grab that
 * alerts nearby latexes and lets approaching pursuers pick the player off the pillar.
 */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class WhiteLatexPillarGrabService {
    public static final int REACTION_GRACE_TICKS = 10;
    public static final float WRONG_KEY_PENALTY = 0.04F;
    public static final int IDLE_RECOVERY_DELAY_TICKS = 15;
    public static final float IDLE_RECOVERY_PER_TICK = 0.0025F;
    public static final int MIN_INPUT_INTERVAL_TICKS = 2;
    public static final float MIN_ATTRIBUTE_SCALE = 0.6F;
    public static final float MAX_ATTRIBUTE_SCALE = 1.8F;
    public static final double ANCHOR_RADIAL_DISTANCE = 0.70D;
    public static final double RELEASE_NUDGE_DISTANCE = 0.35D;
    public static final long PILLAR_CONTAGION_TICKS = 500L;
    private static final double PILLAR_CONTACT_MARGIN = 0.06D;
    private static final Set<RelativeMovement> KEEP_ROTATION =
            EnumSet.of(RelativeMovement.Y_ROT, RelativeMovement.X_ROT);
    private static final long HANDOFF_IMMUNITY_TICKS = 60L;
    private static final double PURSUER_PICKOFF_REACH_SQR = 2.6D * 2.6D;
    private static final double TELEPORT_BREAK_DISTANCE_SQR = 3.5D * 3.5D;
    private static final double NON_WHITE_WITNESS_RANGE_SQR = 16.0D * 16.0D;

    private static final Map<UUID, Entry> ACTIVE = new HashMap<>();
    private static final Map<UUID, Long> IMMUNITY_UNTIL = new HashMap<>();

    private WhiteLatexPillarGrabService() {
    }

    public record StruggleResult(float newStrength, boolean matched, boolean escaped) {
    }

    private static final class Entry {
        final UUID sessionId = UUID.randomUUID();
        final ResourceKey<Level> dimension;
        final BlockPos pillarBasePos;
        final Vec3 anchorPos;
        final Vec3 outwardDir;
        float grabStrength = 1.0F;
        int expectedKey;
        int ticksGrabbed;
        int ticksSinceInput;
        long nextAllowedInputTick;
        long nextSyncTick;
        boolean pursuerAlerted;
        boolean alertAnnounced;

        Entry(ResourceKey<Level> dimension, BlockPos pillarBasePos, Vec3 anchorPos, Vec3 outwardDir, int expectedKey) {
            this.dimension = dimension;
            this.pillarBasePos = pillarBasePos;
            this.anchorPos = anchorPos;
            this.outwardDir = outwardDir;
            this.expectedKey = expectedKey;
        }
    }

    public static boolean isEnabled() {
        return ChangedSynergyConfig.COMMON.whiteLatexPillarGrab.get();
    }

    public static boolean isGrabbed(@Nullable Player player) {
        return player != null && ACTIVE.containsKey(player.getUUID());
    }

    public static boolean isImmune(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        Long until = IMMUNITY_UNTIL.get(player.getUUID());
        return until != null && player.level().getGameTime() < until;
    }

    @Nullable
    public static BlockPos getPinnedPillarPos(@Nullable ServerPlayer player) {
        Entry entry = player == null ? null : ACTIVE.get(player.getUUID());
        return entry == null ? null : entry.pillarBasePos;
    }

    public static boolean isHoldingAt(Level level, BlockPos basePos) {
        if (ACTIVE.isEmpty()) {
            return false;
        }
        ResourceKey<Level> dim = level.dimension();
        for (Entry entry : ACTIVE.values()) {
            if (entry.dimension.equals(dim) && entry.pillarBasePos.equals(basePos)) {
                return true;
            }
        }
        return false;
    }

    public static BlockPos canonicalBasePos(BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof WhiteLatexPillar
                && state.getValue(WhiteLatexPillar.HALF) == DoubleBlockHalf.UPPER) {
            return pos.below().immutable();
        }
        return pos.immutable();
    }

    public static boolean isExtendedPillar(Level level, BlockPos basePos) {
        if (!level.isLoaded(basePos)) {
            return false;
        }
        BlockState state = level.getBlockState(basePos);
        return state.getBlock() instanceof WhiteLatexPillar
                && state.getValue(WhiteLatexPillar.EXTENDED);
    }

    /** Overflow-safe input rate-limit gate; initial nextAllowedTick of 0 always permits the first press. */
    public static boolean isInputRateLimited(long now, long nextAllowedTick) {
        return now < nextAllowedTick;
    }

    /** Pure attribute-scaling helper for grab struggle strength. */
    public static float computeAttributeScale(double currentValue, double baseValue) {
        if (!Double.isFinite(currentValue) || !Double.isFinite(baseValue) || baseValue <= 1.0E-6D) {
            return 1.0F;
        }
        return Mth.clamp((float) (currentValue / baseValue), MIN_ATTRIBUTE_SCALE, MAX_ATTRIBUTE_SCALE);
    }

    /** Pure struggle-input transition for deterministic unit testing. */
    public static StruggleResult applyStruggleInput(
            float currentStrength,
            int ticksGrabbed,
            int expectedKey,
            int pressedKey,
            float configuredStep,
            float attributeScale) {
        float clamped = Mth.clamp(currentStrength, 0.0F, 1.0F);
        if (pressedKey < 0 || pressedKey > 3) {
            return new StruggleResult(clamped, false, clamped <= 0.0F);
        }
        if (pressedKey == expectedKey) {
            float scale = Mth.clamp(attributeScale, MIN_ATTRIBUTE_SCALE, MAX_ATTRIBUTE_SCALE);
            float step = Math.max(0.01F, configuredStep) * scale;
            float next = Math.max(0.0F, clamped - step);
            return new StruggleResult(next, true, next <= 0.0F);
        }
        if (ticksGrabbed < REACTION_GRACE_TICKS) {
            return new StruggleResult(clamped, false, false);
        }
        float penalized = Math.min(1.0F, clamped + WRONG_KEY_PENALTY);
        return new StruggleResult(penalized, false, false);
    }

    /** Pure idle grip recovery step while the player is not pressing struggle keys. */
    public static float applyIdleTick(float currentStrength, int ticksGrabbed, int ticksSinceInput) {
        float clamped = Mth.clamp(currentStrength, 0.0F, 1.0F);
        if (ticksGrabbed >= REACTION_GRACE_TICKS && ticksSinceInput > IDLE_RECOVERY_DELAY_TICKS) {
            return Math.min(1.0F, clamped + IDLE_RECOVERY_PER_TICK);
        }
        return clamped;
    }

    /** Chooses a fresh directional key (0..3), avoiding immediate repeat when possible. */
    public static int nextExpectedKey(int previousKey, RandomSource random) {
        if (previousKey < 0 || previousKey > 3) {
            return random.nextInt(4);
        }
        return (previousKey + 1 + random.nextInt(3)) % 4;
    }

    /** Computes an outer-surface anchor position pressed against the pillar's contacted face. */
    public static Vec3 computeAnchorPosition(BlockPos pillarBasePos, Vec3 playerPos) {
        double cx = pillarBasePos.getX() + 0.5D;
        double cz = pillarBasePos.getZ() + 0.5D;
        double dx = playerPos.x - cx;
        double dz = playerPos.z - cz;
        double horizontalLenSqr = dx * dx + dz * dz;
        double nx;
        double nz;
        if (horizontalLenSqr < 1.0E-4D) {
            nx = 0.0D;
            nz = 1.0D;
        } else {
            double invLen = 1.0D / Math.sqrt(horizontalLenSqr);
            nx = dx * invLen;
            nz = dz * invLen;
        }
        return new Vec3(cx + nx * ANCHOR_RADIAL_DISTANCE, pillarBasePos.getY(), cz + nz * ANCHOR_RADIAL_DISTANCE);
    }

    /**
     * Called when a human player contacts an extended White Latex Pillar.
     *
     * @return true if the player is now held by a pillar or currently protected by pillar immunity.
     */
    public static boolean onPillarContact(ServerPlayer player, BlockPos hitPos, BlockState state) {
        if (!isEnabled() || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        BlockPos basePos = canonicalBasePos(hitPos, state);
        if (!isExtendedPillar(level, basePos)) {
            return false;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            return true;
        }
        if (isImmune(player)) {
            return true;
        }
        if (!canBeginGrab(player, basePos)) {
            return false;
        }

        if (player.isPassenger()) {
            player.stopRiding();
        }
        Vec3 safeAnchor = resolveSafeAnchor(level, player, basePos);
        Vec3 center = new Vec3(basePos.getX() + 0.5D, basePos.getY(), basePos.getZ() + 0.5D);
        Vec3 outward = safeAnchor.subtract(center);
        Vec3 horizontalOutward = new Vec3(outward.x, 0.0D, outward.z);
        Vec3 outwardDir = horizontalOutward.lengthSqr() < 1.0E-4D
                ? new Vec3(0.0D, 0.0D, 1.0D)
                : horizontalOutward.normalize();

        Entry entry = new Entry(
                level.dimension(),
                basePos,
                safeAnchor,
                outwardDir,
                player.getRandom().nextInt(4));
        ACTIVE.put(player.getUUID(), entry);

        pinPlayerToAnchor(player, entry);
        ChangedSounds.broadcastSound(player, ChangedSounds.LATEX_GRAB_ENTITY, 0.9F, 0.92F);
        spawnBindParticles(level, entry.anchorPos, 8);
        dispatchPillarAlerts(level, player, entry, true);
        syncState(player, entry, level.getGameTime());
        return true;
    }

    public static void handleStruggleInput(ServerPlayer player, UUID sessionId, int keyIndex) {
        Entry entry = ACTIVE.get(player.getUUID());
        if (entry == null || !entry.sessionId.equals(sessionId)
                || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        if (isInputRateLimited(now, entry.nextAllowedInputTick)) {
            return;
        }
        entry.nextAllowedInputTick = now + MIN_INPUT_INTERVAL_TICKS;

        float configuredStep = ChangedSynergyConfig.COMMON.whiteLatexPillarEscapeStep.get().floatValue();
        float attrScale = readPlayerStruggleScale(player);
        StruggleResult result = applyStruggleInput(
                entry.grabStrength,
                entry.ticksGrabbed,
                entry.expectedKey,
                keyIndex,
                configuredStep,
                attrScale);
        entry.grabStrength = result.newStrength();
        if (result.matched()) {
            entry.ticksSinceInput = 0;
            entry.expectedKey = nextExpectedKey(entry.expectedKey, player.getRandom());
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ChangedSounds.LATEX_DRIP.get(), SoundSource.PLAYERS, 0.55F,
                    1.05F + (1.0F - entry.grabStrength) * 0.35F);
            spawnBindParticles(level, entry.anchorPos, 4);
        } else {
            entry.ticksSinceInput = 0;
        }

        if (result.escaped()) {
            releaseEscaped(player, entry, level);
            return;
        }
        syncState(player, entry, now);
    }

    /** Releases a pinned player when a bonded companion pulls them free. */
    public static boolean rescueByCompanion(ServerPlayer owner, ChangedEntity rescuer) {
        Entry entry = ACTIVE.get(owner.getUUID());
        if (entry == null || !(owner.level() instanceof ServerLevel level)) {
            return false;
        }
        ACTIVE.remove(owner.getUUID());
        grantImmunity(owner, configuredImmunityTicks());
        nudgePlayerFree(level, owner, entry, rescuer.position());
        ChangedSounds.broadcastSound(owner, ChangedSounds.LATEX_UNGRAB_ENTITY, 0.9F, 1.05F);
        spawnBindParticles(level, entry.anchorPos, 10);
        sendClear(owner);
        return true;
    }

    /** Immediately releases a pillar hold when a pursuer or another system takes ownership. */
    public static void releaseForPursuerHandoff(ServerPlayer player) {
        if (ACTIVE.remove(player.getUUID()) == null) {
            return;
        }
        grantImmunity(player, HANDOFF_IMMUNITY_TICKS);
        sendClear(player);
    }

    public static void forceClear(ServerPlayer player) {
        if (ACTIVE.remove(player.getUUID()) != null) {
            sendClear(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Entry entry = ACTIVE.get(player.getUUID());
        if (entry == null) {
            if (isEnabled() && !isImmune(player) && canBeginGrabBasic(player)) {
                BlockPos touched = findTouchedExtendedPillar(player);
                if (touched != null) {
                    onPillarContact(player, touched, player.level().getBlockState(touched));
                }
            }
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            forceClear(player);
            return;
        }

        if (!isEnabled()
                || !entry.dimension.equals(level.dimension())
                || !player.isAlive()
                || player.isRemoved()
                || player.isCreative()
                || player.isSpectator()
                || ProcessTransfur.isPlayerTransfurred(player)
                || TakeoverService.active(player)
                || HypnosisQteService.isPlayerControlLocked(player)
                || BondedSuitService.getWrappingPet(player) != null
                || NativeOriginService.pending(player)
                || TrueTransfurCompat.isNonInteractive(player)
                || TrueTransfurCompat.isInstinctShell(player)
                || FactionReputationEvents.shouldBlockWhiteLatexEntry(player, entry.pillarBasePos)
                || !isExtendedPillar(level, entry.pillarBasePos)) {
            forceClear(player);
            return;
        }

        if (GrabEntityAbility.getGrabber(player) != null) {
            releaseForPursuerHandoff(player);
            return;
        }

        if (player.position().distanceToSqr(entry.anchorPos) > TELEPORT_BREAK_DISTANCE_SQR) {
            forceClear(player);
            return;
        }

        if (player.isPassenger()) {
            player.stopRiding();
        }

        entry.ticksGrabbed++;
        entry.ticksSinceInput++;
        entry.grabStrength = applyIdleTick(entry.grabStrength, entry.ticksGrabbed, entry.ticksSinceInput);
        pinPlayerToAnchor(player, entry);

        if (entry.ticksGrabbed % 4 == 0 && tryPursuerPickoff(level, player, entry)) {
            return;
        }

        if (entry.ticksGrabbed % 20 == 0) {
            dispatchPillarAlerts(level, player, entry, false);
        }

        if (entry.ticksGrabbed % 10 == 0) {
            applyOptionalPassiveTransfur(player);
            if (ProcessTransfur.isPlayerTransfurred(player)) {
                forceClear(player);
                return;
            }
            spawnBindParticles(level, entry.anchorPos, 2);
        }

        long now = level.getGameTime();
        if (now >= entry.nextSyncTick) {
            syncState(player, entry, now);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isGrabbed(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && isGrabbed(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && isGrabbed(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && isGrabbed(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer player && isGrabbed(player)) {
            event.setCanceled(true);
        }
    }


    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            IMMUNITY_UNTIL.remove(player.getUUID());
            forceClear(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            forceClear(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID uuid = event.getEntity().getUUID();
        ACTIVE.remove(uuid);
        IMMUNITY_UNTIL.remove(uuid);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
        IMMUNITY_UNTIL.clear();
    }

    private static boolean canBeginGrabBasic(ServerPlayer player) {
        return player.isAlive()
                && !player.isRemoved()
                && !player.isCreative()
                && !player.isSpectator()
                && !ProcessTransfur.isPlayerTransfurred(player)
                && !WhiteLatexTransportInterface.isEntityInWhiteLatex(player);
    }

    @Nullable
    private static BlockPos findTouchedExtendedPillar(ServerPlayer player) {
        AABB contactBox = player.getBoundingBox().inflate(PILLAR_CONTACT_MARGIN);
        for (BlockPos candidate : BlockPos.betweenClosed(
                BlockPos.containing(contactBox.minX, contactBox.minY, contactBox.minZ),
                BlockPos.containing(contactBox.maxX, contactBox.maxY, contactBox.maxZ))) {
            if (!player.level().isLoaded(candidate)) {
                continue;
            }
            BlockState state = player.level().getBlockState(candidate);
            if (!(state.getBlock() instanceof WhiteLatexPillar)
                    || !state.getValue(WhiteLatexPillar.EXTENDED)) {
                continue;
            }
            boolean touching = state.getCollisionShape(
                            player.level(), candidate, CollisionContext.of(player))
                    .toAabbs().stream()
                    .map(box -> box.move(candidate.getX(), candidate.getY(), candidate.getZ()))
                    .anyMatch(contactBox::intersects);
            if (touching) {
                return candidate.immutable();
            }
        }
        return null;
    }

    private static boolean canBeginGrab(ServerPlayer player, BlockPos basePos) {
        return canBeginGrabBasic(player)
                && !FactionReputationEvents.shouldBlockWhiteLatexEntry(player, basePos)
                && GrabEntityAbility.getGrabber(player) == null
                && !TakeoverService.active(player)
                && !HypnosisQteService.isPlayerControlLocked(player)
                && BondedSuitService.getWrappingPet(player) == null
                && !NativeOriginService.pending(player)
                && !TrueTransfurCompat.isNonInteractive(player)
                && !TrueTransfurCompat.isInstinctShell(player)
                && FirearmCompat.ridingSuperbVehicle(player) == null;
    }

    private static void pinPlayerToAnchor(ServerPlayer player, Entry entry) {
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        if (player.position().distanceToSqr(entry.anchorPos) > 0.0025D) {
            player.connection.teleport(
                    entry.anchorPos.x,
                    entry.anchorPos.y,
                    entry.anchorPos.z,
                    0.0F,
                    0.0F,
                    KEEP_ROTATION);
        }
    }

    private static void releaseEscaped(ServerPlayer player, Entry entry, ServerLevel level) {
        ACTIVE.remove(player.getUUID());
        grantImmunity(player, configuredImmunityTicks());
        nudgePlayerFree(level, player, entry, null);
        ChangedSounds.broadcastSound(player, ChangedSounds.LATEX_UNGRAB_ENTITY, 0.85F, 1.05F);
        spawnBindParticles(level, entry.anchorPos, 10);
        sendClear(player);
    }

    private static void nudgePlayerFree(
            ServerLevel level,
            ServerPlayer player,
            Entry entry,
            @Nullable Vec3 preferredTarget) {
        Vec3 dir = entry.outwardDir;
        if (preferredTarget != null) {
            Vec3 toward = preferredTarget.subtract(entry.anchorPos);
            Vec3 flat = new Vec3(toward.x, 0.0D, toward.z);
            if (flat.lengthSqr() > 1.0E-4D) {
                dir = flat.normalize();
            }
        }
        Vec3 candidate = entry.anchorPos.add(dir.scale(RELEASE_NUDGE_DISTANCE));
        if (hasClearFit(level, player, candidate)) {
            player.connection.teleport(candidate.x, candidate.y, candidate.z, 0.0F, 0.0F, KEEP_ROTATION);
        }
        player.setDeltaMovement(dir.scale(0.18D).add(0.0D, 0.06D, 0.0D));
        player.hurtMarked = true;
    }

    private static Vec3 resolveSafeAnchor(ServerLevel level, ServerPlayer player, BlockPos basePos) {
        Vec3 primary = computeAnchorPosition(basePos, player.position());
        if (hasClearFit(level, player, primary)) {
            return primary;
        }
        double cx = basePos.getX() + 0.5D;
        double cy = basePos.getY();
        double cz = basePos.getZ() + 0.5D;
        Vec3[] fallbacks = {
                new Vec3(cx + ANCHOR_RADIAL_DISTANCE, cy, cz),
                new Vec3(cx - ANCHOR_RADIAL_DISTANCE, cy, cz),
                new Vec3(cx, cy, cz + ANCHOR_RADIAL_DISTANCE),
                new Vec3(cx, cy, cz - ANCHOR_RADIAL_DISTANCE)
        };
        for (Vec3 candidate : fallbacks) {
            if (hasClearFit(level, player, candidate)) {
                return candidate;
            }
        }
        return player.position();
    }

    private static boolean hasClearFit(ServerLevel level, ServerPlayer player, Vec3 target) {
        Vec3 delta = target.subtract(player.position());
        return level.noCollision(player, player.getBoundingBox().move(delta));
    }

    private static boolean tryPursuerPickoff(ServerLevel level, ServerPlayer player, Entry entry) {
        if (!ChangedSynergyConfig.COMMON.whiteLatexPillarPursuerPickoff.get()
                || !Changed.config.server.isGrabEnabled.get()) {
            return false;
        }
        List<ChangedEntity> pursuers = level.getEntitiesOfClass(
                        ChangedEntity.class,
                        player.getBoundingBox().inflate(2.8D),
                        mob -> isEligiblePursuerPickoff(mob, player))
                .stream()
                .sorted(Comparator.comparingDouble(mob -> mob.distanceToSqr(player)))
                .toList();
        for (ChangedEntity mob : pursuers) {
            if (mob.isPassenger()) {
                mob.stopRiding();
            }
            GrabEntityAbilityInstance ability = CreatureGrabService.ensureAbility(mob);
            if (ability == null || ability.grabbedEntity != null || ability.getController().isCoolingDown()) {
                continue;
            }
            ability.suited = false;
            ability.grabbedHasControl = false;
            ability.grabStrength = 1.0F;
            ability.attackDown = false;
            ability.useDown = false;
            if (!ability.grabEntity(player)) {
                continue;
            }
            ability.attackDown = true;
            CreatureGrabService.sendGrabPacket(mob, player, GrabType.ARMS);
            mob.getNavigation().stop();
            mob.setTarget(null);
            HuntMemory.seeTarget(mob, player);
            ChangedSounds.broadcastSound(mob, ChangedSounds.LATEX_GRAB_ENTITY, 1.0F, 1.0F);
            releaseForPursuerHandoff(player);
            return true;
        }
        return false;
    }

    private static boolean isEligiblePursuerPickoff(ChangedEntity mob, ServerPlayer player) {
        if (!mob.isAlive()
                || mob.isNoAi()
                || mob.getUnderlyingPlayer() != null
                || TrueTransfurCompat.isInstinctBody(mob)
                || mob.distanceToSqr(player) > PURSUER_PICKOFF_REACH_SQR
                || CreatureSocialProfile.isJuvenile(mob)
                || HypnosisProfile.isHypnoticCreature(mob)
                || CreatureGrabService.isGrabberBusy(mob)
                || GrabEscapeStunService.isStunned(mob)) {
            return false;
        }
        boolean pursuing = mob.getTarget() == player || HuntMemory.targets(mob, player);
        return pursuing
                && NpcDispositionEvents.hasHostileDisposition(mob, player)
                && LatexSocialMemory.mayInitiateHostileGrab(mob, player)
                && mob.hasLineOfSight(player);
    }

    private static void dispatchPillarAlerts(
            ServerLevel level,
            ServerPlayer player,
            Entry entry,
            boolean initial) {
        double radius = ChangedSynergyConfig.COMMON.whiteLatexPillarAlertRadius.get();
        if (radius <= 0.0D
                || !SynergyPerformanceTracker.featureEnabled(Feature.HUNT)
                || !level.getGameRules().getBoolean(ChangedSynergyGameRules.NPC_AI)) {
            return;
        }
        double radiusSqr = radius * radius;
        List<ChangedEntity> nearby = level.getEntitiesOfClass(
                ChangedEntity.class,
                player.getBoundingBox().inflate(radius),
                mob -> mob.isAlive()
                        && mob.distanceToSqr(player) <= radiusSqr
                        && HuntAIEvents.isEligibleHunter(mob));
        if (nearby.isEmpty()) {
            return;
        }

        // 1. Identify active hostile witnesses currently seeing or pursuing the trapped player.
        Set<HunterFaction> hostileWitnessFactions = EnumSet.noneOf(HunterFaction.class);
        List<ChangedEntity> hostileWitnesses = nearby.stream()
                .filter(mob -> NpcDispositionEvents.hasHostileDisposition(mob, player)
                        && (mob.getTarget() == player || mob.hasLineOfSight(player)))
                .toList();
        for (ChangedEntity witness : hostileWitnesses) {
            hostileWitnessFactions.add(HunterFaction.of(witness));
        }

        ChangedEntity leadResponder = null;
        long now = level.getGameTime();

        // 2. White Hive distress pulse: alert already-hostile White-faction hunters to converge.
        List<ChangedEntity> whiteHunters = nearby.stream()
                .filter(mob -> HunterFaction.of(mob) == HunterFaction.WHITE
                        && mob.getTarget() == null
                        && !LatexSocialMemory.shouldRemainNeutral(mob, player)
                        && HuntAIEvents.isHostilePlayerRelation(mob, player))
                .sorted(Comparator.comparingDouble(mob -> mob.distanceToSqr(player)))
                .limit(8)
                .toList();
        for (int index = 0; index < whiteHunters.size(); index++) {
            ChangedEntity ally = whiteHunters.get(index);
            rallyToPillar(ally, player, entry.anchorPos, now, index, true);
            if (leadResponder == null) {
                leadResponder = ally;
            }
            entry.pursuerAlerted = true;
        }

        if (!hostileWitnesses.isEmpty()) {
            entry.pursuerAlerted = true;
            if (leadResponder == null) {
                leadResponder = hostileWitnesses.get(0);
            }
        }

        // 3. Hostile-sight / White-hive neutral contagion: temporarily suspend polite stranger neutrality.
        if (ChangedSynergyConfig.COMMON.whiteLatexPillarNeutralContagion.get()) {
            Set<HunterFaction> contagiousFactions = EnumSet.of(HunterFaction.WHITE);
            contagiousFactions.addAll(hostileWitnessFactions);
            List<ChangedEntity> recruits = nearby.stream()
                    .filter(mob -> contagiousFactions.contains(HunterFaction.of(mob)))
                    .filter(mob -> isEligibleForNeutralContagion(mob, player))
                    .filter(mob -> HunterFaction.of(mob) == HunterFaction.WHITE
                            || canWitnessHostileSighting(mob, player, hostileWitnesses))
                    .sorted(Comparator.comparingDouble(mob -> mob.distanceToSqr(player)))
                    .limit(6)
                    .toList();
            for (int index = 0; index < recruits.size(); index++) {
                ChangedEntity recruit = recruits.get(index);
                PoliteHumanInteraction.cancelApproach(recruit, player);
                LatexSocialMemory.markPillarAlertHostility(recruit, player, PILLAR_CONTAGION_TICKS);
                rallyToPillar(recruit, player, entry.anchorPos, now, index, true);
                if (leadResponder == null) {
                    leadResponder = recruit;
                }
                entry.pursuerAlerted = true;
            }
        }

        if (leadResponder != null && !entry.alertAnnounced) {
            entry.alertAnnounced = true;
            NpcDialogue.trigger(leadResponder, player, Cue.ALERT);
        }
        if (!initial && entry.pursuerAlerted) {
            syncState(player, entry, now);
        }
    }

    private static boolean canWitnessHostileSighting(
            ChangedEntity candidate,
            ServerPlayer player,
            List<ChangedEntity> hostileWitnesses) {
        if (candidate.distanceToSqr(player) <= NON_WHITE_WITNESS_RANGE_SQR && candidate.hasLineOfSight(player)) {
            return true;
        }
        HunterFaction faction = HunterFaction.of(candidate);
        for (ChangedEntity witness : hostileWitnesses) {
            if (HunterFaction.of(witness) == faction
                    && candidate.distanceToSqr(witness) <= NON_WHITE_WITNESS_RANGE_SQR
                    && candidate.hasLineOfSight(witness)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isEligibleForNeutralContagion(ChangedEntity mob, ServerPlayer player) {
        if (LatexSocialMemory.isOrganic(mob)
                || CreatureSocialProfile.isJuvenile(mob)
                || CreatureSocialProfile.isPermanentlyExcluded(mob)
                || LatexSocialMemory.isBonded(mob, player)
                || LatexSocialMemory.isPetOwner(mob, player)
                || LatexSocialMemory.hasActiveBond(mob)
                || mob instanceof TamableLatexEntity tamable && tamable.isTame()
                || CreaturePersonality.hasTrustedRelationship(mob, player)
                || PoliteHumanInteraction.isAcquainted(mob, player)
                || FactionReputation.isRecognized(mob, player)
                || LatexSocialMemory.isTruced(mob, player)
                || LatexSocialMemory.isWarningGraceActive(mob, player)
                || FactionHostilityGrace.active(mob, player)
                || HumanBoundaryService.isBackingOff(mob, player)
                || NativeOriginService.protectedMember(mob, player)
                || CampMembershipService.protectedMember(mob, player)
                || CampMembershipService.hasChiefPeace(mob, player)
                || InvoluntaryTransfurNegotiation.canNegotiate(player, mob)
                || LatexSocialMemory.isSettledAfterSecondaryTransfur(mob, player)) {
            return false;
        }
        return PoliteHumanInteraction.shouldWithholdHostility(mob, player)
                || LatexSocialRelation.between(mob, player) == LatexSocialRelation.HUMAN
                        && HumanIntent.of(mob) == HumanIntent.GREET;
    }

    private static void rallyToPillar(
            ChangedEntity ally,
            ServerPlayer player,
            Vec3 anchorPos,
            long now,
            int index,
            boolean confirmed) {
        long until = now + Math.max(1L, Math.round(
                ChangedSynergyConfig.COMMON.huntSearchSeconds.get() * 20.0D
                        * CreaturePersonality.searchDurationMultiplier(ally)));
        double angle = index * (Math.PI / 3.0D);
        Vec3 flankPoint = anchorPos.add(Math.cos(angle) * 2.0D, 0.0D, Math.sin(angle) * 2.0D);
        if (confirmed) {
            HuntMemory.investigateConfirmed(ally, player, flankPoint, until);
        } else {
            HuntMemory.investigate(ally, player, flankPoint, until);
        }
        if (ally.hasLineOfSight(player) && HuntAIEvents.canReacquire(ally, player, true)) {
            HuntMemory.seeTarget(ally, player);
            ally.setTarget(player);
        }
    }

    private static void applyOptionalPassiveTransfur(ServerPlayer player) {
        double perSecond = ChangedSynergyConfig.COMMON.whiteLatexPillarTransfurPerSecond.get();
        if (perSecond <= 0.0D) {
            return;
        }
        // Applied every 10 ticks (0.5 s).
        float progress = (float) (perSecond * 0.5D);
        LatexAssimilationDecision<?> decision = LatexAssimilationDecision.fromBlockOrItem(
                ChangedTransfurVariants.PURE_WHITE_LATEX_WOLF.get(),
                TransfurContext.hazard(TransfurCause.WHITE_LATEX),
                progress);
        ProcessTransfur.progressTransfur(player, decision);
    }

    private static float readPlayerStruggleScale(ServerPlayer player) {
        AttributeInstance attr = player.getAttribute(ChangedAttributes.GRAB_STRUGGLE_STRENGTH.get());
        if (attr == null) {
            return 1.0F;
        }
        return computeAttributeScale(attr.getValue(), attr.getBaseValue());
    }

    private static long configuredImmunityTicks() {
        return Math.max(20L, Math.round(
                ChangedSynergyConfig.COMMON.whiteLatexPillarRegrabImmunitySeconds.get() * 20.0D));
    }

    private static void grantImmunity(ServerPlayer player, long durationTicks) {
        IMMUNITY_UNTIL.put(player.getUUID(), player.level().getGameTime() + Math.max(1L, durationTicks));
    }

    private static void spawnBindParticles(ServerLevel level, Vec3 anchorPos, int count) {
        level.sendParticles(
                ChangedParticles.drippingLatex(Color3.WHITE),
                anchorPos.x,
                anchorPos.y + 0.95D,
                anchorPos.z,
                count,
                0.28D,
                0.50D,
                0.28D,
                0.0D);
    }

    private static void syncState(ServerPlayer player, Entry entry, long now) {
        entry.nextSyncTick = now + 5L;
        ChangedSynergyNetwork.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new WhiteLatexPillarGrabStatePacket(
                        true,
                        entry.sessionId,
                        entry.pillarBasePos,
                        entry.expectedKey,
                        entry.grabStrength,
                        entry.ticksGrabbed,
                        entry.pursuerAlerted));
    }

    private static void sendClear(ServerPlayer player) {
        ChangedSynergyNetwork.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                WhiteLatexPillarGrabStatePacket.clear());
    }
}
