package net.parkabird.changedsynergy.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.beast.AbstractAquaticEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.performance.SynergyPerformanceTracker;

/** Natural camps share the existing bed reservations and native sleeping pose. */
@Mod.EventBusSubscriber(modid = "changed_synergy")
public final class NaturalCampSleepGoal extends Goal {
    private static final String SLEEP = "ChangedSynergyNaturalCampBed";
    private static final int MAX_TRAVEL_TICKS = 1600;
    private static final int MAX_STALLED_TICKS = 100;
    /** Matches ChangedEntity's RandomStrollGoal (0.3); Synergy outpost walk is usually 0.35. */
    private static final double WALK_SPEED = 0.3D;
    private static final double LIE_HORIZONTAL_SQR = 1.75D * 1.75D;
    private static final double ACCESS_ARRIVAL_SQR = 1.5D * 1.5D;
    private final ChangedEntity mob;
    private BlockPos bed, access, failedBed;
    private Path initialPath;
    private Vec3 lastPos;
    private long nextCheck;
    private int ticks, stalledTicks, repathCooldown, failedAttempts;
    private boolean wasSleepTime, shoreStage;

    public NaturalCampSleepGoal(ChangedEntity mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!(mob.level() instanceof ServerLevel level)) return false;
        boolean sleepNow = PlayerOutpostRestGoal.sleepTime(mob);
        if (!sleepNow) {
            wasSleepTime = false;
            failedBed = null;
            failedAttempts = 0;
            return false;
        }
        if (!wasSleepTime) {
            wasSleepTime = true;
            failedAttempts = 0;
            nextCheck = level.getGameTime() + (mob.getId() & 7) * 2L;
        }
        if (NaturalCampService.hasActiveMealCall(mob) || level.getGameTime() < nextCheck
                || !SynergyPerformanceTracker.featureEnabled(SynergyPerformanceTracker.Feature.COMMUNITY)
                || !NaturalCampService.available(mob) || mob.isSleeping()
                || PlayerOutpostGoal.onCampfire(mob)
                || (mob.isPassenger() && (!(mob.getVehicle() instanceof net.ltxprogrammer.changed.entity.SeatEntity)
                        || CompanionSeatingService.commandedSeat(mob)))
                || mob.isUsingItem() || mob.getTarget() != null || !PlayerOutpostGoal.canNavigate(mob)) {
            return false;
        }
        CreatureComfortGoal.endSeatedActivity(mob);
        Set<BlockPos> chiefBeds = CampBedDesignation.chiefBeds(mob, level);
        boolean chief = CampBedDesignation.isChiefOwner(mob);
        // Remove private beds before retry selection, even when no public bed is reachable.
        boolean privateBeds = !chief && !chiefBeds.isEmpty() && !CampBedDesignation.allowsResidentFallback(
                mob.getPersistentData().getCompound(StructureResidentGoal.DATA).getString("Template"));
        List<BlockPos> candidates = NaturalCampService.sites(mob).beds().stream()
                .filter(p -> !privateBeds || !chiefBeds.contains(p))
                .filter(p -> PlayerOutpostRestGoal.free(mob, level, p)
                        && CreatureNavigationSafety.hasSafeBedClearance(level, mob, p))
                .sorted(Comparator.<BlockPos>comparingInt(p -> level.getBlockState(p).getBlock()
                                instanceof net.parkabird.changedsynergy.block.PerchBlock ? 0 : 1)
                        .thenComparingDouble(p -> mob.distanceToSqr(Vec3.atCenterOf(p))))
                .toList();
        // A route may look reachable to the planner but stop at a shut door. Give another
        // free bed one attempt before retrying that route, without blacklisting the only bed.
        if (failedBed != null && candidates.size() > 1) {
            candidates = candidates.stream().filter(p -> !p.equals(failedBed)).toList();
        }
        failedBed = null;
        List<BlockPos> primary;
        List<BlockPos> fallback;
        if (chiefBeds.isEmpty() || privateBeds) {
            primary = candidates;
            fallback = List.of();
        } else if (chief) {
            primary = candidates.stream().filter(chiefBeds::contains).toList();
            fallback = candidates.stream().filter(p -> !chiefBeds.contains(p)).toList();
        } else {
            primary = candidates.stream().filter(p -> !chiefBeds.contains(p)).toList();
            fallback = candidates.stream().filter(chiefBeds::contains).toList();
        }
        if (selectBed(level, primary) || selectBed(level, fallback)) {
            failedAttempts = 0;
            return true;
        }
        failedAttempts = Math.min(3, failedAttempts + 1);
        nextCheck = level.getGameTime() + CreatureNavigationSafety.sleepRetryBackoffTicks(failedAttempts, mob.getId());
        return false;
    }

    private boolean selectBed(ServerLevel level, List<BlockPos> candidates) {
        if (candidates.isEmpty()) return false;
        initialPath = null;
        shoreStage = false;
        for (BlockPos pos : candidates) {
            if (closeEnoughToLieDown(pos)) {
                bed = pos;
                access = approachSpots(level, mob, pos).stream().findFirst().orElse(pos);
                nextCheck = level.getGameTime() + 200;
                return true;
            }
        }
        // Aquatic residents currently swimming in water cannot path onto dry land with WaterBoundPathNavigation.
        if (mob instanceof AbstractAquaticEntity aquatic && mob.getNavigation() instanceof WaterBoundPathNavigation) {
            BlockPos chosenBed = candidates.get(0);
            BlockPos shore = CreatureNavigationSafety.findAquaticShoreLanding(
                    level, aquatic, Vec3.atCenterOf(chosenBed), NaturalCampService.restBounds(mob));
            if (shore != null) {
                bed = chosenBed;
                access = shore;
                shoreStage = true;
                nextCheck = level.getGameTime() + 200;
                return true;
            }
            return false;
        }
        // Single multi-target A* across all candidate bed approach stands instead of 6 sequential searches.
        Map<BlockPos, BlockPos> standToBed = new LinkedHashMap<>();
        for (BlockPos pos : candidates) {
            List<BlockPos> stands = approachSpots(level, mob, pos);
            if (stands.isEmpty()) stands = List.of(pos);
            for (BlockPos stand : stands) {
                if (standToBed.size() >= 32) break;
                standToBed.putIfAbsent(stand, pos);
            }
            if (standToBed.size() >= 32) break;
        }
        if (standToBed.isEmpty()) return false;
        Path path = NaturalCampService.pathAny(mob, standToBed.keySet(), 1);
        if (NaturalCampService.canApproach(mob, path)) {
            BlockPos pathTarget = path.getTarget();
            BlockPos chosenStand = pathTarget;
            BlockPos chosenBed = standToBed.get(pathTarget);
            if (chosenBed == null) {
                Map.Entry<BlockPos, BlockPos> nearest = standToBed.entrySet().stream()
                        .min(Comparator.comparingDouble(e -> e.getKey().distSqr(pathTarget)))
                        .orElse(null);
                if (nearest == null) return false;
                chosenStand = nearest.getKey();
                chosenBed = nearest.getValue();
            }
            bed = chosenBed;
            access = chosenStand;
            initialPath = path;
            nextCheck = level.getGameTime() + 200;
            return true;
        }
        return false;
    }

    @Override
    public void start() {
        ticks = 0;
        stalledTicks = 0;
        repathCooldown = 0;
        lastPos = mob.position();
        CreatureComfortGoal.endSeatedActivity(mob);
        if (mob.isPassenger() && mob.getVehicle() instanceof net.ltxprogrammer.changed.entity.SeatEntity
                && !CompanionSeatingService.commandedSeat(mob)) {
            mob.stopRiding();
        }
        if (!PlayerOutpostRestGoal.reserve(mob, (ServerLevel) mob.level(), bed)) {
            bed = null;
            access = null;
            initialPath = null;
            shoreStage = false;
            mob.getNavigation().stop();
            return;
        }
        if (initialPath != null && !closeEnoughToLieDown(bed)) {
            mob.getNavigation().moveTo(initialPath, WALK_SPEED);
        } else if (shoreStage && access != null) {
            mob.getNavigation().moveTo(access.getX() + 0.5D, access.getY(), access.getZ() + 0.5D, WALK_SPEED);
        } else if (!closeEnoughToLieDown(bed) && access != null) {
            CreatureTaskNavigation.moveTo(mob, access, 1, WALK_SPEED);
        } else {
            mob.getNavigation().stop();
        }
        initialPath = null;
    }

    @Override
    public boolean canContinueToUse() {
        if (bed == null || !(mob.level() instanceof ServerLevel level) || !PlayerOutpostRestGoal.sleepTime(mob)
                || NaturalCampService.hasActiveMealCall(mob) || !NaturalCampService.available(mob)
                || PlayerOutpostGoal.onCampfire(mob)
                || mob.getTarget() != null || mob.isPassenger() || !level.hasChunkAt(bed)
                || !PlayerOutpostRestGoal.reserved(mob, bed)) {
            return false;
        }
        if (mob.isSleeping()) {
            return mob.getSleepingPos().filter(bed::equals).isPresent()
                    && bed.equals(PlayerOutpostRestGoal.restingPlace(level, bed));
        }
        return ticks < MAX_TRAVEL_TICKS && stalledTicks < MAX_STALLED_TICKS
                && PlayerOutpostRestGoal.free(mob, level, bed);
    }

    @Override
    public void tick() {
        if (!canContinueToUse() || mob.isSleeping()) return;
        ticks++;
        if (shoreStage) {
            boolean onLand = !(mob.getNavigation() instanceof WaterBoundPathNavigation);
            boolean reachedEdge = access != null && mob.distanceToSqr(Vec3.atCenterOf(access)) <= 4.0D;
            if (onLand || reachedEdge) {
                shoreStage = false;
                ServerLevel level = (ServerLevel) mob.level();
                access = approachSpots(level, mob, bed).stream().findFirst().orElse(bed);
                repathCooldown = 0;
                if (reachedEdge && !onLand && access != null) {
                    mob.getMoveControl().setWantedPosition(
                            access.getX() + 0.5D, access.getY(), access.getZ() + 0.5D, WALK_SPEED);
                    return;
                }
            } else {
                if (repathCooldown > 0) {
                    repathCooldown--;
                } else if (access != null) {
                    mob.getNavigation().moveTo(access.getX() + 0.5D, access.getY(), access.getZ() + 0.5D, WALK_SPEED);
                    repathCooldown = 20;
                }
                return;
            }
        }
        // Approach spots sit beside the foot; that can be >1.75 from the head — still lie down once arrived.
        if (arrivedForSleep()) {
            tryLieDown();
            return;
        }
        if (ticks % 20 == 0) {
            double movedSqr = lastPos == null ? 1.0D : mob.position().distanceToSqr(lastPos);
            lastPos = mob.position();
            // Repeatedly starting the same blocked route can keep navigation active indefinitely.
            // Include vertical movement so climbing the stairs counts as progress.
            stalledTicks = movedSqr < 0.04D ? stalledTicks + 20 : 0;
        }
        if (stalledTicks >= MAX_STALLED_TICKS) return;
        if (repathCooldown > 0) {
            repathCooldown--;
            return;
        }
        if (stalledTicks >= 40 && PlayerOutpostGoal.canNavigate(mob) && retargetAlternateApproach()) {
            repathCooldown = 20;
            return;
        }
        if (mob.getNavigation().isDone() && PlayerOutpostGoal.canNavigate(mob)) {
            // Wide walkers aim half a block past a node's center. With an extra block
            // of tolerance the navigator can finish just outside the bedside radius.
            int accuracy = mob.getBbWidth() > 1.0F && mob.distanceToSqr(Vec3.atBottomCenterOf(access)) < 9.0D ? 0 : 1;
            if (!CreatureTaskNavigation.moveTo(mob, access, accuracy, WALK_SPEED)) {
                if (!retargetAlternateApproach()) {
                    stalledTicks = MAX_STALLED_TICKS;
                    return;
                }
            }
            repathCooldown = 15;
        }
    }

    private boolean retargetAlternateApproach() {
        if (!(mob.level() instanceof ServerLevel level) || bed == null) return false;
        CreatureTaskNavigation.clearFailure(mob);
        List<BlockPos> stands = approachSpots(level, mob, bed);
        for (BlockPos stand : stands) {
            if (stand.equals(access)) continue;
            if (CreatureTaskNavigation.moveTo(mob, stand, 1, WALK_SPEED)) {
                access = stand;
                return true;
            }
        }
        // Current bed is a dead end — release and let canUse pick another.
        return false;
    }

    private void tryLieDown() {
        mob.getNavigation().stop();
        mob.setSpeed(0.0F);
        mob.setZza(0.0F);
        mob.setXxa(0.0F);
        if (mob.getPose() == Pose.CROUCHING
                && mob.level().noCollision(mob, mob.getDimensions(Pose.STANDING).makeBoundingBox(mob.position()))) {
            mob.setPose(Pose.STANDING);
        }
        if (!(mob.level() instanceof ServerLevel level)) return;
        if (!PlayerOutpostRestGoal.free(mob, level, bed)) {
            stalledTicks = MAX_STALLED_TICKS;
            return;
        }
        mob.startSleeping(bed);
        mob.getPersistentData().putLong(SLEEP, bed.asLong());
        // Oversized hitboxes get collision-pushed off the mattress; snap back once if still claimed.
        if (mob.isSleeping() && !nearBlock(bed, LIE_HORIZONTAL_SQR)) {
            Vec3 onBed = Vec3.atBottomCenterOf(bed).add(0.0D, 0.6875D, 0.0D);
            mob.setPos(onBed.x, onBed.y, onBed.z);
            if (!nearBlock(bed, LIE_HORIZONTAL_SQR) || mob.getSleepingPos().filter(bed::equals).isEmpty()) {
                mob.stopSleeping();
                mob.getPersistentData().remove(SLEEP);
                stalledTicks = MAX_STALLED_TICKS;
            }
        }
    }

    private boolean arrivedForSleep() {
        if (closeEnoughToLieDown(bed)) return true;
        return access != null && nearBlock(access, ACCESS_ARRIVAL_SQR);
    }

    /** Beside the mattress on the same floor — not a room below within 3D radius 2.5. */
    private boolean closeEnoughToLieDown(BlockPos pos) {
        return nearBlock(pos, LIE_HORIZONTAL_SQR);
    }

    private boolean nearBlock(BlockPos pos, double horizontalSqr) {
        if (pos == null) return false;
        double dx = mob.getX() - (pos.getX() + 0.5D);
        double dy = mob.getY() - pos.getY();
        double dz = mob.getZ() - (pos.getZ() + 0.5D);
        return dy > -0.35D && dy < 1.35D && dx * dx + dz * dz <= horizontalSqr;
    }

    static List<BlockPos> approachSpots(ServerLevel level, ChangedEntity mob, BlockPos bed) {
        var result = new ArrayList<BlockPos>();
        var state = level.getBlockState(bed);
        if (state.getBlock() instanceof BedBlock) {
            var foot = bed.relative(state.getValue(BedBlock.FACING).getOpposite());
            var anchors = List.of(foot, bed);
            for (var base : anchors) {
                for (var dir : Direction.Plane.HORIZONTAL) {
                    var adj = base.relative(dir);
                    if (adj.equals(bed) || adj.equals(foot) || result.contains(adj)) continue;
                    if (NaturalCampService.walkableSurface(level, mob, adj)) result.add(adj);
                }
            }
            if (result.isEmpty() && mob.getBbWidth() > 1.0F) {
                var feet = CreatureNavigationSafety.findSafeWakePosition(level, mob, bed);
                if (feet != null) {
                    var stand = BlockPos.containing(feet);
                    if (stand.distManhattan(foot) == 1 || stand.distManhattan(bed) == 1) result.add(stand);
                }
            }
        } else {
            if (NaturalCampService.walkableSurface(level, mob, bed)) result.add(bed);
            for (var dir : Direction.Plane.HORIZONTAL) {
                var adj = bed.relative(dir);
                if (NaturalCampService.walkableSurface(level, mob, adj)) result.add(adj);
            }
        }
        return result;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        boolean mealInterrupt = NaturalCampService.hasActiveMealCall(mob);
        boolean wasSleeping = mob.isSleeping();
        boolean stalled = !wasSleeping && (stalledTicks >= MAX_STALLED_TICKS || ticks >= MAX_TRAVEL_TICKS);
        if (stalled) failedBed = bed;
        BlockPos wakeBed = mob.getSleepingPos().orElse(bed);
        PlayerOutpostRestGoal.cleanup(mob);
        if (wasSleeping) CreatureNavigationSafety.ensureSafeWakePosition(mob, wakeBed);
        mob.getPersistentData().remove(SLEEP);
        mob.getNavigation().stop();
        CreatureTaskNavigation.clearFailure(mob);
        if (mob.getPose() == Pose.CROUCHING
                && mob.level().noCollision(mob, mob.getDimensions(Pose.STANDING).makeBoundingBox(mob.position()))) {
            mob.setPose(Pose.STANDING);
        }
        bed = null;
        access = null;
        initialPath = null;
        shoreStage = false;
        lastPos = null;
        stalledTicks = 0;
        repathCooldown = 0;
        if (stalled) failedAttempts = Math.min(3, failedAttempts + 1);
        nextCheck = mealInterrupt ? 0L : mob.level().getGameTime() + (stalled
                ? CreatureNavigationSafety.sleepRetryBackoffTicks(failedAttempts, mob.getId()) : 60L);
        if (!mealInterrupt) NaturalCampService.markWantsStation(mob);
    }

    private static void reset(ChangedEntity mob) {
        if (!mob.getPersistentData().contains(SLEEP)) return;
        var bed = BlockPos.of(mob.getPersistentData().getLong(SLEEP));
        PlayerOutpostRestGoal.cleanup(mob);
        if (mob.getSleepingPos().filter(bed::equals).isPresent()) mob.stopSleeping();
        mob.getPersistentData().remove(SLEEP);
    }

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof ChangedEntity mob
                && mob.getPersistentData().contains(SLEEP)) {
            SafeEntityMutationQueue.queue(mob, "natural_camp_sleep_reset",
                    () -> { if (mob.isAlive() && !mob.isRemoved()) reset(mob); });
        }
    }
}
