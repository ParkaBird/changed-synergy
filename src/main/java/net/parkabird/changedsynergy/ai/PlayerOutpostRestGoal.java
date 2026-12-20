package net.parkabird.changedsynergy.ai;

import java.util.EnumSet;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.ltxprogrammer.changed.ability.GrabEntityAbility;
import net.ltxprogrammer.changed.block.BarStool;
import net.ltxprogrammer.changed.block.CardboardBoxTall;
import net.ltxprogrammer.changed.block.OfficeChair;
import net.ltxprogrammer.changed.block.Pillow;
import net.ltxprogrammer.changed.block.entity.CardboardBoxTallBlockEntity;
import net.ltxprogrammer.changed.block.entity.ChairBlockEntity;
import net.ltxprogrammer.changed.block.entity.PillowBlockEntity;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.SeatEntity;
import net.ltxprogrammer.changed.entity.beast.AbstractAquaticEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.ai.PlayerOutpostData.Member;
import net.parkabird.changedsynergy.ai.PlayerOutpostData.Outpost;
import net.parkabird.changedsynergy.ai.PlayerOutpostData.Role;

/** Scheduled sleep and interruptible rests use the actual Changed beds and seats. */
public final class PlayerOutpostRestGoal extends Goal {
    private static final String RESTING = "ChangedSynergyPlayerOutpostResting";
    private static final String SEAT = "ChangedSynergyPlayerOutpostRestSeat";
    // Reserve while approaching as well as while resting; no chunk tickets.
    private static final Map<ChangedEntity, BlockPos> ACTIVE_RESTS = new WeakHashMap<>();
    private final ChangedEntity mob;
    private Outpost outpost;
    private BlockPos bed;
    private BlockPos access;
    private Path initialPath;
    private int remaining;
    private int repath;
    private int failedAttempts;
    private boolean seated;
    private boolean sleepingTime;
    private boolean shoreStage;
    private long nextAttempt;
    private int restCursor;

    public PlayerOutpostRestGoal(ChangedEntity mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override public boolean canUse() {
        if (!(mob.level() instanceof ServerLevel level)
                || level.getGameTime() < nextAttempt || !PlayerOutpostService.operational(mob)
                || mob.isSleeping() || mob.isPassenger() || !available(mob) || !PlayerOutpostGoal.canNavigate(mob)
                || CreatureSettlementService.hasCargo(mob)
                || PlayerOutpostGoal.hasCargo(mob) || PlayerOutpostWorkGoal.hasCargo(mob)
                || PlayerOutpostMealGoal.wantsMeal(mob)) return false;
        outpost = PlayerOutpostData.get(level.getServer()).byMember(mob.getUUID()).orElse(null);
        if (outpost == null || !outpost.active(level) || !outpost.contains(mob.blockPosition())
                || !eligible(outpost.members.get(mob.getUUID()))) return false;
        PlayerOutpostData.get(level.getServer()).refreshRestPlaces(level, outpost);
        sleepingTime = sleepTime(mob);
        if (sleepingTime) {
            if (!ChangedSynergyConfig.COMMON.playerOutpostRest.get()) return false;
            bed = select(level, outpost.beds, false);
            if (bed == null && PlayerOutpostSupplyType.of(mob) == PlayerOutpostSupplyType.NECTAR)
                bed = select(level, outpost.restPoints.stream()
                        .filter(pos -> level.hasChunkAt(pos) && isYellowPillow(level.getBlockState(pos))).toList(), false);
        } else {
            if (!ChangedSynergyConfig.COMMON.playerOutpostIdleRest.get()) return false;
            nextAttempt = level.getGameTime() + 100L + mob.getRandom().nextInt(101);
            if (mob.getRandom().nextInt(3) != 0) return false;
            bed = select(level, outpost.restPoints, true);
        }
        if (bed == null) {
            failedAttempts = Math.min(3, failedAttempts + 1);
            nextAttempt = level.getGameTime() + CreatureNavigationSafety.sleepRetryBackoffTicks(failedAttempts, mob.getId());
        } else {
            failedAttempts = 0;
        }
        return bed != null;
    }

    private BlockPos select(ServerLevel level, java.util.Collection<BlockPos> places, boolean nearWork) {
        Member member = outpost.members.get(mob.getUUID());
        access = null;
        initialPath = null;
        shoreStage = false;
        List<BlockPos> candidates = places.stream()
                .filter(p -> free(level, p)
                        && (!isBed(level.getBlockState(p)) || CreatureNavigationSafety.hasSafeBedClearance(level, mob, p)))
                .filter(p -> !nearWork || member.role != Role.SUPPLY
                        || PlayerOutpostGoal.workArea(outpost, member).inflate(2).contains(Vec3.atCenterOf(p)))
                .sorted(Comparator.<BlockPos>comparingInt(p -> CreatureRestPlaces.rank(level, p))
                        .thenComparingDouble(p -> mob.distanceToSqr(Vec3.atCenterOf(p))))
                .toList();
        if (candidates.isEmpty()) return null;
        for (BlockPos pos : candidates) {
            if (nearBedOrSeat(pos)) {
                access = NaturalCampSleepGoal.approachSpots(level, mob, pos).stream().findFirst().orElse(pos);
                restCursor = 0;
                return pos;
            }
        }
        if (mob instanceof AbstractAquaticEntity aquatic && mob.getNavigation() instanceof WaterBoundPathNavigation) {
            BlockPos chosen = candidates.get(0);
            BlockPos shore = CreatureNavigationSafety.findAquaticShoreLanding(
                    level, aquatic, Vec3.atCenterOf(chosen), null);
            if (shore != null) {
                access = shore;
                shoreStage = true;
                return chosen;
            }
            return null;
        }
        // Single multi-target A* across walkable stand cells beside beds/seats instead of 8 single probes.
        Map<BlockPos, BlockPos> standToPlace = new LinkedHashMap<>();
        int start = Math.floorMod(restCursor, candidates.size());
        for (int offset = 0; offset < candidates.size() && standToPlace.size() < 32; offset++) {
            BlockPos pos = candidates.get((start + offset) % candidates.size());
            List<BlockPos> stands = isBed(level.getBlockState(pos))
                    ? NaturalCampSleepGoal.approachSpots(level, mob, pos)
                    : List.of(pos);
            if (stands.isEmpty()) stands = List.of(pos);
            for (BlockPos stand : stands) {
                if (standToPlace.size() >= 32) break;
                standToPlace.putIfAbsent(stand, pos);
            }
        }
        if (standToPlace.isEmpty()) return null;
        Path path = mob.getNavigation().createPath(standToPlace.keySet(), 1);
        if (path != null && path.canReach()) {
            BlockPos pathTarget = path.getTarget();
            BlockPos chosenStand = pathTarget;
            BlockPos chosenPlace = standToPlace.get(pathTarget);
            if (chosenPlace == null) {
                Map.Entry<BlockPos, BlockPos> nearest = standToPlace.entrySet().stream()
                        .min(Comparator.comparingDouble(e -> e.getKey().distSqr(pathTarget)))
                        .orElse(null);
                if (nearest == null) return null;
                chosenStand = nearest.getKey();
                chosenPlace = nearest.getValue();
            }
            access = chosenStand;
            initialPath = path;
            restCursor = 0;
            return chosenPlace;
        }
        restCursor = (start + 8) % candidates.size();
        return null;
    }

    private boolean nearBedOrSeat(BlockPos pos) {
        if (pos == null) return false;
        double dx = mob.getX() - (pos.getX() + 0.5D);
        double dy = mob.getY() - pos.getY();
        double dz = mob.getZ() - (pos.getZ() + 0.5D);
        return dy > -0.5D && dy < 1.5D && dx * dx + dz * dz <= 5.25D;
    }

    @Override public boolean canContinueToUse() {
        if (!(mob.level() instanceof ServerLevel level) || outpost == null || bed == null
                || !PlayerOutpostService.operational(mob)
                || !(sleepingTime ? ChangedSynergyConfig.COMMON.playerOutpostRest.get()
                        : ChangedSynergyConfig.COMMON.playerOutpostIdleRest.get())
                || sleepTime(mob) != sleepingTime || !outpost.active(level) || !available(mob) || remaining <= 0
                || PlayerOutpostData.get(level.getServer()).byMember(mob.getUUID()).orElse(null) != outpost
                || !eligible(outpost.members.get(mob.getUUID())) || !outpost.contains(bed)
                || !bed.equals(ACTIVE_RESTS.get(mob)) || !level.hasChunkAt(bed)
                || !(outpost.beds.contains(bed) || outpost.restPoints.contains(bed))) return false;
        if (mob.isSleeping()) return isBed(level.getBlockState(bed))
                && bed.equals(restingPlace(level, bed)) && mob.getSleepingPos().filter(bed::equals).isPresent();
        if (seated) return isRestPoint(level.getBlockState(bed)) && isResting(mob)
                && bed.equals(restingPlace(level, ((SeatEntity)mob.getVehicle()).getAttachedBlockPos()));
        return free(level, bed);
    }

    @Override
    public void start() {
        remaining = 600;
        repath = 0;
        seated = false;
        ACTIVE_RESTS.put(mob, bed);
        if (initialPath != null && !nearBedOrSeat(bed)) {
            mob.getNavigation().moveTo(initialPath, 0.30D);
        } else if (shoreStage && access != null) {
            mob.getNavigation().moveTo(access.getX() + 0.5D, access.getY(), access.getZ() + 0.5D, 0.30D);
        } else {
            mob.getNavigation().stop();
        }
        initialPath = null;
    }

    @Override public void tick() {
        // Orders can clear the reservation between the selector's alternating validity checks.
        // Do not lie down again during that last queued tick.
        if (!canContinueToUse()) { remaining = 0; return; }
        if (!seated || sleepingTime) remaining--;
        if (mob.isSleeping() || seated) {
            Member member = outpost.members.get(mob.getUUID());
            if (member != null) member.workStatus = "resting";
            return;
        }
        if (bed == null) return;
        if (shoreStage) {
            boolean onLand = !(mob.getNavigation() instanceof WaterBoundPathNavigation);
            boolean reachedEdge = access != null && mob.distanceToSqr(Vec3.atCenterOf(access)) <= 4.0D;
            if (onLand || reachedEdge) {
                shoreStage = false;
                ServerLevel level = (ServerLevel) mob.level();
                access = NaturalCampSleepGoal.approachSpots(level, mob, bed).stream().findFirst().orElse(bed);
                repath = 0;
                if (reachedEdge && !onLand && access != null) {
                    mob.getMoveControl().setWantedPosition(
                            access.getX() + 0.5D, access.getY(), access.getZ() + 0.5D, 0.30D);
                    return;
                }
            } else {
                if (--repath <= 0 && access != null) {
                    repath = 20;
                    mob.getNavigation().moveTo(access.getX() + 0.5D, access.getY(), access.getZ() + 0.5D, 0.30D);
                }
                return;
            }
        }
        boolean arrived = nearBedOrSeat(bed) || (access != null && nearBedOrSeat(access));
        if (!arrived) {
            if (--repath <= 0) {
                repath = 20;
                BlockPos navTarget = access != null ? access : bed;
                if (!CreatureTaskNavigation.moveTo(mob, navTarget, 1, 0.30D)) remaining = 0;
            }
            return;
        }
        mob.getNavigation().stop();
        ServerLevel level = (ServerLevel)mob.level();
        if (!free(level, bed)) { remaining = 0; return; }
        if (isBed(level.getBlockState(bed))) {
            mob.startSleeping(bed);
            remaining = 12000;
        } else {
            boolean sat = sit(mob, level, bed);
            if (!sat || !(mob.getVehicle() instanceof SeatEntity seat)) { remaining = 0; return; }
            seated = true;
            remaining = 12000;
            mob.getPersistentData().putBoolean(RESTING, true);
            mob.getPersistentData().putUUID(SEAT, seat.getUUID());
        }
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        boolean wasSleeping = mob.isSleeping();
        BlockPos wakeBed = mob.getSleepingPos().orElse(bed);
        cleanup(mob);
        if (wasSleeping) CreatureNavigationSafety.ensureSafeWakePosition(mob, wakeBed);
        nextAttempt = mob.level().getGameTime() + 100L;
        Member member = outpost == null ? null : outpost.members.get(mob.getUUID());
        if (member != null && member.workStatus.equals("resting")) member.workStatus = "idle";
        remaining = 0;
        seated = false;
        shoreStage = false;
        initialPath = null;
        access = null;
        bed = null;
        outpost = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    private static boolean eligible(Member member) {
        return member != null && (member.role == Role.RESIDENT || member.role == Role.GUARD || member.role == Role.SUPPLY);
    }

    /** Work may interrupt our seat, never another interaction's vehicle. */
    public static boolean isResting(ChangedEntity mob) {
        return mob.getPersistentData().getBoolean(RESTING) && ACTIVE_RESTS.containsKey(mob)
                && mob.getVehicle() instanceof SeatEntity seat && mob.getPersistentData().hasUUID(SEAT)
                && seat.getUUID().equals(mob.getPersistentData().getUUID(SEAT));
    }

    private static boolean available(ChangedEntity mob) {
        var suit = BondedSuitService.ability(mob);
        return mob.isAlive() && !mob.isNoAi() && !mob.isLeashed() && mob.getTarget() == null
                && !PlayerOutpostGoal.onCampfire(mob)
                && !mob.isVehicle() && (!mob.isPassenger() || isResting(mob))
                && !TakeoverService.carrying(mob) && !CreatureGrabService.isGrabberBusy(mob)
                && GrabEntityAbility.getGrabber(mob) == null && (suit == null || suit.grabbedEntity == null)
                && !SocialAudienceGoal.isActive(mob) && HypnosisQteService.getActiveVictim(mob) == null
                && !mob.getPersistentData().hasUUID("ChangedSynergyRestOwner");
    }

    private boolean free(ServerLevel level, BlockPos pos) {
        return free(mob, level, pos);
    }

    public static boolean free(ChangedEntity mob, ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos) || !pos.equals(restingPlace(level, pos))) return false;
        for (var entry : ACTIVE_RESTS.entrySet()) {
            ChangedEntity other = entry.getKey();
            if (other != mob && other.level() == level && other.isAlive() && !other.isRemoved()
                    && pos.equals(entry.getValue())) return false;
        }
        BlockState state = level.getBlockState(pos);
        if(state.getBlock() instanceof net.parkabird.changedsynergy.block.PerchBlock)return PerchSleepService.bird(mob)&&PerchSleepService.free(level,pos,mob);
        if (state.is(net.minecraft.tags.BlockTags.WOOL_CARPETS)) return CreatureRestPlaces.carpetFree(mob,level,pos);
        if (state.getBlock() instanceof BedBlock)
            return level.dimensionType().bedWorks() && !state.getValue(BedBlock.OCCUPIED);
        if (net.parkabird.changedsynergy.block.TrappedPillowBlock.isSafePillow(state.getBlock()))
            return !state.getValue(Pillow.OCCUPIED)
                    && net.parkabird.changedsynergy.block.TrappedPillowBlock.isSafePillowEntity(level.getBlockEntity(pos))
                    && ((PillowBlockEntity) level.getBlockEntity(pos)).getSeatedEntity() == null;
        if (isChairSeat(state))
            return level.getBlockEntity(pos) instanceof ChairBlockEntity chair && chair.getSeatedEntity() == null;
        return state.getBlock() instanceof CardboardBoxTall
                && level.getBlockEntity(pos.above()) instanceof CardboardBoxTallBlockEntity box
                && box.getSeatedEntity() == null;
    }
    static boolean reserve(ChangedEntity mob,ServerLevel level,BlockPos pos) {
        if(!free(mob,level,pos))return false;
        ACTIVE_RESTS.put(mob,pos);return true;
    }
    static boolean reserved(ChangedEntity mob,BlockPos pos){return pos!=null&&pos.equals(ACTIVE_RESTS.get(mob));}

    /** Changed office chairs (lower half) and bar stools share ChairBlockEntity seating. */
    public static boolean isChairSeat(BlockState state) {
        if (state.getBlock() instanceof BarStool) return true;
        return state.getBlock() instanceof OfficeChair
                && state.hasProperty(OfficeChair.HALF)
                && state.getValue(OfficeChair.HALF) == DoubleBlockHalf.LOWER;
    }

    public static boolean isRestPoint(BlockState state) {
        return state.is(net.minecraft.tags.BlockTags.WOOL_CARPETS)
                || net.parkabird.changedsynergy.block.TrappedPillowBlock.isSafePillow(state.getBlock())
                || state.getBlock() instanceof OfficeChair || state.getBlock() instanceof BarStool
                || state.getBlock() instanceof CardboardBoxTall;
    }
    public static boolean sleepTime(ChangedEntity mob) {
        return mob instanceof net.parkabird.changedsynergy.entity.LatexEagleOwl ? mob.level().isDay() : !mob.level().isDay();
    }

    public static boolean isBed(BlockState state){return state.getBlock() instanceof BedBlock||state.getBlock() instanceof net.parkabird.changedsynergy.block.PerchBlock;}

    public static boolean sit(ChangedEntity mob, ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).is(net.minecraft.tags.BlockTags.WOOL_CARPETS))
            return CreatureRestPlaces.carpetFree(mob,level,pos) && CreatureRestPlaces.sitOnGround(mob,level,pos);
        var entity = level.getBlockEntity(pos);
        return (net.parkabird.changedsynergy.block.TrappedPillowBlock.isSafePillowEntity(entity)
                    && ((PillowBlockEntity) entity).sitEntity(mob))
                || entity instanceof ChairBlockEntity chair && chair.sitEntity(mob)
                || level.getBlockState(pos).getBlock() instanceof CardboardBoxTall
                    && level.getBlockEntity(pos.above()) instanceof CardboardBoxTallBlockEntity box && box.hideEntity(mob);
    }

    /** An unloaded other half must not erase a registration. */
    public static boolean partsLoaded(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if(state.getBlock() instanceof net.parkabird.changedsynergy.block.PerchBlock perch)return level.hasChunkAt(perch.other(pos,state));
        if (state.getBlock() instanceof BedBlock)
            return level.hasChunkAt(pos.relative(state.getValue(BedBlock.PART) == BedPart.HEAD
                    ? state.getValue(BedBlock.FACING).getOpposite() : state.getValue(BedBlock.FACING)));
        if (state.getBlock() instanceof OfficeChair || state.getBlock() instanceof CardboardBoxTall)
            return level.hasChunkAt(state.getValue(OfficeChair.HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below());
        return true;
    }

    /** LivingEntity.startSleeping uses its argument as-is; vanilla bed interaction first selects the head. */
    public static BlockPos restingPlace(Level level, BlockPos pos) {
        if (pos == null || !partsLoaded(level, pos)) return null;
        BlockState state = level.getBlockState(pos);
        if(state.getBlock() instanceof net.parkabird.changedsynergy.block.PerchBlock perch)return perch.complete(level,pos,state)?perch.sleepPos(state,pos).immutable():null;
        if (state.getBlock() instanceof OfficeChair || state.getBlock() instanceof CardboardBoxTall) {
            BlockPos lower = state.getValue(OfficeChair.HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
            BlockState bottom = level.getBlockState(lower), top = level.getBlockState(lower.above());
            return bottom.getBlock() == state.getBlock() && top.getBlock() == state.getBlock()
                    && bottom.getValue(OfficeChair.HALF) == DoubleBlockHalf.LOWER
                    && top.getValue(OfficeChair.HALF) == DoubleBlockHalf.UPPER ? lower.immutable() : null;
        }
        if (!(state.getBlock() instanceof BedBlock)) return pos.immutable();
        var facing = state.getValue(BedBlock.FACING);
        BlockPos head = state.getValue(BedBlock.PART) == BedPart.HEAD ? pos : pos.relative(facing);
        BlockPos foot = head.relative(facing.getOpposite());
        if (!level.hasChunkAt(head) || !level.hasChunkAt(foot)) return null;
        BlockState headState = level.getBlockState(head), footState = level.getBlockState(foot);
        return headState.getBlock() == state.getBlock() && footState.getBlock() == state.getBlock()
                && headState.getValue(BedBlock.PART) == BedPart.HEAD
                && footState.getValue(BedBlock.PART) == BedPart.FOOT
                && headState.getValue(BedBlock.FACING) == facing && footState.getValue(BedBlock.FACING) == facing
                ? head.immutable() : null;
    }

    private static boolean isYellowPillow(BlockState state) {
        var id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && id.getNamespace().equals("changed")
                && id.getPath().equals("yellow_pillow");
    }

    public static void cleanup(ChangedEntity mob) {
        BlockPos reserved = ACTIVE_RESTS.remove(mob);
        if (reserved != null && mob.getSleepingPos().filter(reserved::equals).isPresent()) mob.stopSleeping();
        if (!mob.getPersistentData().getBoolean(RESTING)) return;
        boolean ownSeat = !mob.getPersistentData().hasUUID(SEAT)
                || mob.getVehicle() instanceof SeatEntity seat && seat.getUUID().equals(mob.getPersistentData().getUUID(SEAT));
        mob.getPersistentData().remove(RESTING);
        mob.getPersistentData().remove(SEAT);
        if (ownSeat) CreatureComfortGoal.endSeatedActivity(mob);
    }

    public static void cleanupStale(ChangedEntity mob) {
        if (mob.getPersistentData().getBoolean(RESTING)
                && !ACTIVE_RESTS.containsKey(mob)) cleanup(mob);
    }

    public static void cleanupAllForServer(MinecraftServer server) {
        for (ChangedEntity mob : List.copyOf(ACTIVE_RESTS.keySet())) {
            if (mob.level().getServer() == server) cleanup(mob);
        }
    }
}
