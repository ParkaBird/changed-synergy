package net.parkabird.changedsynergy.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.beast.AbstractAquaticEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;

/**
 * Shared navigation, campfire, bed wake-up, indoor spider climb, and conservative
 * suffocation recovery helpers for camp residents, outpost members, and companions.
 */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class CreatureNavigationSafety {
    /**
     * Only entities narrower than 0.92F can genuinely pass a 1-block doorway.
     * Wide bodies (taurs >= 1.0F) must keep entityWidth >= 2 in A* planning so they
     * never squeeze into 1-wide gaps and suffocate.
     */
    public static final float MAX_SINGLE_BLOCK_DOOR_WIDTH = 0.92F;

    private static final int UNSTICK_COOLDOWN_TICKS = 20;
    private static final Map<ChangedEntity, Long> LAST_UNSTICK = new WeakHashMap<>();

    private CreatureNavigationSafety() {}

    /** Check once per land search, including random strolls and automatic path recomputations. */
    public static boolean avoidCampDrops(ChangedEntity mob) {
        if (mob.getUnderlyingPlayer() != null || mob.getTarget() != null
                || !(mob.level() instanceof ServerLevel level)
                || !(mob.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation)) return false;
        if (PlayerOutpostService.hasAssignment(mob)) {
            var home = PlayerOutpostData.get(level.getServer()).byMember(mob.getUUID()).orElse(null);
            var member = home == null ? null : home.members.get(mob.getUUID());
            return member != null && member.role != PlayerOutpostData.Role.CREW && PlayerOutpostService.operational(mob);
        }
        return NaturalCampService.member(mob) && !NaturalCampService.followingOwner(mob);
    }

    public static boolean canShrinkPathWidthToSingleBlock(float bbWidth) {
        return bbWidth < MAX_SINGLE_BLOCK_DOOR_WIDTH;
    }

    /** Caps A* node budget growth for multi-floor camps so failed probes cannot stall server TPS. */
    public static float computeExtendedNodeMultiplier(float followRange) {
        if (followRange <= 40.0F) return 1.0F;
        return Math.min(3.0F, 1.0F + (followRange - 40.0F) / 44.0F);
    }

    /** Computes staggered failure backoff ticks (100 -> 200 -> 300) for unreachable sleep targets. */
    public static long sleepRetryBackoffTicks(int failedAttempts, int entityId) {
        int clamped = Math.max(1, Math.min(3, failedAttempts));
        return clamped * 100L + Math.floorMod(entityId, 20);
    }

    /** True for camp residents, player outpost members, and bonded/social companions. */
    public static boolean isManagedResidentOrCompanion(@Nullable ChangedEntity mob) {
        if (mob == null || mob.getUnderlyingPlayer() != null) return false;
        return NaturalCampService.member(mob)
                || NaturalCampService.laboratoryResident(mob)
                || PlayerOutpostService.assigned(mob)
                || CreatureCommunityData.isPlayerCompanion(mob);
    }

    /** Permanently marks fire/lava impassable and adjacent fire costly for camp & outpost walkers. */
    public static void applySafetyMaluses(ChangedEntity mob) {
        mob.setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, -1.0F);
        mob.setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 16.0F);
        mob.setPathfindingMalus(BlockPathTypes.LAVA, -1.0F);
        mob.setPathfindingMalus(BlockPathTypes.DAMAGE_OTHER, 8.0F);
    }

    /**
     * Prevents non-hostile camp/outpost/companion spiders (Stiger, Spidtaur) from climbing
     * straight into indoor ceilings/rafters whenever they brush a doorframe or wall.
     */
    public static boolean shouldSuppressIndoorClimb(ChangedEntity mob) {
        if (mob == null || mob.level().isClientSide || mob.getUnderlyingPlayer() != null) return false;
        if (mob.getTarget() != null && mob.getTarget().isAlive()) return false;
        if (!isManagedResidentOrCompanion(mob)) return false;
        // Suppress climbing when there is an overhead ceiling/roof within 3 blocks above the head.
        Level level = mob.level();
        BlockPos head = BlockPos.containing(mob.getX(), mob.getBoundingBox().maxY + 0.1D, mob.getZ());
        for (int dy = 0; dy <= 3; dy++) {
            BlockPos check = head.above(dy);
            if (!level.hasChunkAt(check)) return false;
            if (!level.getBlockState(check).getCollisionShape(level, check).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Checks whether standing at the given feet position is free of solid block collisions. */
    public static boolean fitsStanding(Level level, ChangedEntity mob, Vec3 feetPos) {
        EntityDimensions standing = mob.getDimensions(Pose.STANDING);
        AABB box = standing.makeBoundingBox(feetPos).deflate(1.0E-4D, 0.0D, 1.0E-4D);
        return level.noCollision(mob, box) && !eyeInSolidBlock(level, mob, feetPos, Pose.STANDING);
    }

    public static boolean fitsCrouching(Level level, ChangedEntity mob, Vec3 feetPos) {
        if (!CompanionOpenDoorGoal.canAutoCrouch(mob)) return false;
        EntityDimensions crouch = mob.getDimensions(Pose.CROUCHING);
        AABB box = crouch.makeBoundingBox(feetPos).deflate(1.0E-4D, 0.0D, 1.0E-4D);
        return level.noCollision(mob, box) && !eyeInSolidBlock(level, mob, feetPos, Pose.CROUCHING);
    }

    /** Mirrors Entity.isInWall() eye-band suffocation check at a candidate feet position. */
    public static boolean eyeInSolidBlock(Level level, ChangedEntity mob, Vec3 feetPos, Pose pose) {
        EntityDimensions dims = mob.getDimensions(pose);
        float eyeHeight = mob.getEyeHeight(pose);
        double eyeWidth = dims.width * 0.8D;
        double eyeY = feetPos.y + eyeHeight;
        AABB eyeBox = AABB.ofSize(new Vec3(feetPos.x, eyeY, feetPos.z), eyeWidth, 1.0E-6D, eyeWidth);
        return BlockPos.betweenClosedStream(eyeBox).anyMatch(pos -> {
            if (!level.hasChunkAt(pos)) return true;
            BlockState state = level.getBlockState(pos);
            return !state.isAir()
                    && state.isSuffocating(level, pos)
                    && net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(
                            state.getCollisionShape(level, pos).move(pos.getX(), pos.getY(), pos.getZ()),
                            net.minecraft.world.phys.shapes.Shapes.create(eyeBox),
                            net.minecraft.world.phys.shapes.BooleanOp.AND);
        });
    }

    /** True when the bed has at least one collision-free wake/approach standing spot for this entity's size. */
    public static boolean hasSafeBedClearance(ServerLevel level, ChangedEntity mob, BlockPos bedPos) {
        if (bedPos == null || !level.hasChunkAt(bedPos)) return false;
        if (level.getBlockState(bedPos).getBlock() instanceof net.parkabird.changedsynergy.block.PerchBlock) {
            return true;
        }
        return findSafeWakePosition(level, mob, bedPos) != null;
    }

    /**
     * Finds a collision-free, non-suffocating floor position beside a bed (preferring
     * adjacent foot/head cells, then a 2-block ring, and finally the mattress itself only
     * if full standing clearance exists).
     */
    @Nullable
    public static Vec3 findSafeWakePosition(ServerLevel level, ChangedEntity mob, BlockPos bedPos) {
        if (bedPos == null || !level.hasChunkAt(bedPos)) return null;
        BlockState state = level.getBlockState(bedPos);
        List<BlockPos> candidates = new ArrayList<>();
        if (state.getBlock() instanceof BedBlock) {
            BlockPos foot = bedPos.relative(state.getValue(BedBlock.FACING).getOpposite());
            for (BlockPos anchor : List.of(foot, bedPos)) {
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos adj = anchor.relative(dir);
                    if (!adj.equals(bedPos) && !adj.equals(foot) && !candidates.contains(adj)) {
                        candidates.add(adj);
                    }
                }
            }
            // Diagonal / 2-block fallback around foot and head for wide taurs near tight corners.
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) continue;
                    BlockPos ring = foot.offset(dx, 0, dz);
                    if (!candidates.contains(ring)) candidates.add(ring);
                }
            }
        } else {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                candidates.add(bedPos.relative(dir));
            }
            candidates.add(bedPos);
        }

        // First pass: prefer full standing clearance.
        Vec3 standingSpot = firstSafeStand(level, mob, candidates, false);
        if (standingSpot != null) return standingSpot;
        // Second pass: allow crouching clearance if the creature can auto-crouch.
        Vec3 crouchSpot = firstSafeStand(level, mob, candidates, true);
        if (crouchSpot != null) return crouchSpot;
        // Last resort: on top of the mattress itself ONLY if completely free of wall/ceiling collision.
        Vec3 onMattress = Vec3.atBottomCenterOf(bedPos).add(0.0D, 0.6875D, 0.0D);
        if (!PlayerOutpostGoal.onCampfire(level, mob.getDimensions(Pose.STANDING).makeBoundingBox(onMattress))
                && fitsStanding(level, mob, onMattress)) {
            return onMattress;
        }
        return null;
    }

    @Nullable
    private static Vec3 firstSafeStand(
            ServerLevel level, ChangedEntity mob, List<BlockPos> candidates, boolean allowCrouch) {
        for (BlockPos pos : candidates) {
            for (int dy : new int[]{0, -1, 1}) {
                BlockPos check = pos.offset(0, dy, 0);
                if (!isSafeFloorCell(level, mob, check)) continue;
                Vec3 feet = surfaceFeet(level, check);
                // A wide body's edge can overlap the mattress even on an otherwise clear carpet.
                double margin = (mob.getDimensions(Pose.STANDING).width - 1.0D) / 2.0D;
                if (margin > 0.0D && margin < 0.5D) {
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        if (level.getBlockState(check.relative(side)).getBlock() instanceof BedBlock) {
                            feet = feet.relative(side.getOpposite(), margin);
                            break;
                        }
                    }
                }
                if (PlayerOutpostGoal.onCampfire(level, mob.getDimensions(Pose.STANDING).makeBoundingBox(feet).inflate(0.1D, 0.1D, 0.1D))) {
                    continue;
                }
                if (!allowCrouch) {
                    if (fitsStanding(level, mob, feet)) return feet;
                } else if (fitsCrouching(level, mob, feet)) {
                    return feet;
                }
            }
        }
        return null;
    }

    private static boolean isSafeFloorCell(ServerLevel level, ChangedEntity mob, BlockPos pos) {
        if (!level.hasChunkAt(pos) || !level.hasChunkAt(pos.below())) return false;
        if (!level.getFluidState(pos).isEmpty()) return false;
        BlockState state = level.getBlockState(pos);
        if (isHazardBlock(state)) return false;
        BlockState below = level.getBlockState(pos.below());
        if (isHazardBlock(below) || !below.isFaceSturdy(level, pos.below(), Direction.UP)) return false;
        return state.isAir()
                || state.is(BlockTags.WOOL_CARPETS)
                || NaturalCampService.isFloorRug(state)
                || state.getCollisionShape(level, pos).isEmpty();
    }

    public static boolean isHazardBlock(BlockState state) {
        return state.is(BlockTags.CAMPFIRES)
                || state.is(BlockTags.FIRE)
                || state.is(Blocks.LAVA)
                || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.CACTUS)
                || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.WITHER_ROSE)
                || state.is(Blocks.POWDER_SNOW);
    }

    private static Vec3 surfaceFeet(BlockGetter level, BlockPos pos) {
        var shape = level.getBlockState(pos).getCollisionShape(level, pos);
        double top = shape.isEmpty() ? 0.0D : Math.max(0.0D, Math.min(0.5D, shape.max(Direction.Axis.Y)));
        return new Vec3(pos.getX() + 0.5D, pos.getY() + top, pos.getZ() + 0.5D);
    }

    /**
     * Safely relocates a waking non-player ChangedEntity off the mattress if standing on the
     * bed would collide with a wall or low ceiling.
     */
    public static void ensureSafeWakePosition(ChangedEntity mob, @Nullable BlockPos bedPos) {
        if (bedPos == null || !(mob.level() instanceof ServerLevel level) || mob.getUnderlyingPlayer() != null) return;
        if (level.getBlockState(bedPos).getBlock() instanceof net.parkabird.changedsynergy.block.PerchBlock) return;
        Vec3 current = mob.position();
        if (fitsStanding(level, mob, current) && !mob.isInWall()) return;
        Vec3 safe = findSafeWakePosition(level, mob, bedPos);
        if (safe == null) return;
        mob.setPos(safe.x, safe.y, safe.z);
        mob.setDeltaMovement(Vec3.ZERO);
        if (!fitsStanding(level, mob, safe) && fitsCrouching(level, mob, safe)) {
            CompanionOpenDoorGoal.crouchForClearance(mob);
        }
    }

    /**
     * For aquatic residents currently swimming in water (WaterBoundPathNavigation) trying to reach
     * dry-land targets (such as beds on The Shoal dock), finds the best water-edge point adjacent
     * to a climbable shore/dock block closest to the target.
     */
    @Nullable
    public static BlockPos findAquaticShoreLanding(
            ServerLevel level, AbstractAquaticEntity mob, Vec3 targetCenter, @Nullable AABB bounds) {
        BlockPos origin = mob.blockPosition();
        List<BlockPos> waterEdges = new ArrayList<>();
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                for (int dy = -2; dy <= 3; dy++) {
                    BlockPos waterPos = origin.offset(dx, dy, dz);
                    if (bounds != null && !bounds.inflate(6.0D, 4.0D, 6.0D).contains(Vec3.atCenterOf(waterPos))) continue;
                    if (!level.hasChunkAt(waterPos) || !level.getFluidState(waterPos).is(FluidTags.WATER)) continue;
                    // Prefer water surface cells (air above) that touch a walkable dry block at y or y+1.
                    if (!level.getFluidState(waterPos.above()).isEmpty()) continue;
                    boolean touchesShore = false;
                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        for (int stepY = 0; stepY <= 1; stepY++) {
                            BlockPos land = waterPos.relative(dir).above(stepY);
                            if (NaturalCampService.walkableSurface(level, mob, land)) {
                                touchesShore = true;
                                break;
                            }
                        }
                        if (touchesShore) break;
                    }
                    if (touchesShore) waterEdges.add(waterPos.immutable());
                }
            }
        }
        if (waterEdges.isEmpty()) return null;
        waterEdges.sort(Comparator.comparingDouble(p -> Vec3.atCenterOf(p).distanceToSqr(targetCenter)));
        for (int i = 0; i < Math.min(6, waterEdges.size()); i++) {
            BlockPos candidate = waterEdges.get(i);
            var path = mob.getNavigation().createPath(candidate, 1);
            if (path != null && path.canReach()) return candidate;
        }
        return waterEdges.get(0);
    }

    /**
     * Conservative last-resort unstick when a managed resident/outpost/companion latex
     * takes IN_WALL suffocation damage (e.g. from crowding, chunk load, or Addon hitboxes).
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onSuffocationHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ChangedEntity mob)
                || !(mob.level() instanceof ServerLevel level)
                || mob.getUnderlyingPlayer() != null
                || !mob.isAlive()
                || !event.getSource().is(DamageTypes.IN_WALL)) {
            return;
        }
        if (!isManagedResidentOrCompanion(mob)) return;
        long now = level.getGameTime();
        Long last = LAST_UNSTICK.get(mob);
        if (last != null && now - last < UNSTICK_COOLDOWN_TICKS) return;

        if (mob.isSleeping()) {
            BlockPos bed = mob.getSleepingPos().orElse(null);
            mob.stopSleeping();
            ensureSafeWakePosition(mob, bed);
            if (!mob.isInWall()) {
                LAST_UNSTICK.put(mob, now);
                event.setCanceled(true);
                return;
            }
        }

        if (mob.isPassenger() && mob.getVehicle() instanceof net.ltxprogrammer.changed.entity.SeatEntity) {
            CreatureComfortGoal.endSeatedActivity(mob);
            if (mob.isPassenger()) mob.stopRiding();
        }
        Vec3 safe = findNearestUnstickSpot(level, mob);
        if (safe == null) return;
        LAST_UNSTICK.put(mob, now);
        mob.setPos(safe.x, safe.y, safe.z);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.getNavigation().stop();
        if (!fitsStanding(level, mob, safe) && fitsCrouching(level, mob, safe)) {
            CompanionOpenDoorGoal.crouchForClearance(mob);
        }
        event.setCanceled(true);
    }

    @Nullable
    private static Vec3 findNearestUnstickSpot(ServerLevel level, ChangedEntity mob) {
        BlockPos origin = mob.blockPosition();
        boolean aquatic = mob instanceof AbstractAquaticEntity;
        List<BlockPos> candidates = new ArrayList<>();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 2; dy++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    candidates.add(origin.offset(dx, dy, dz));
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(p -> mob.distanceToSqr(Vec3.atCenterOf(p))));
        for (BlockPos pos : candidates) {
            if (!level.hasChunkAt(pos) || !level.hasChunkAt(pos.below())) continue;
            BlockState state = level.getBlockState(pos);
            if (isHazardBlock(state)) continue;
            boolean inWater = aquatic && level.getFluidState(pos).is(FluidTags.WATER);
            if (!inWater && !isSafeFloorCell(level, mob, pos)) continue;
            Vec3 feet = inWater ? Vec3.atBottomCenterOf(pos) : surfaceFeet(level, pos);
            if (PlayerOutpostGoal.onCampfire(level, mob.getDimensions(Pose.STANDING).makeBoundingBox(feet).inflate(0.1D, 0.1D, 0.1D))) {
                continue;
            }
            if (fitsStanding(level, mob, feet) || fitsCrouching(level, mob, feet)) {
                return feet;
            }
        }
        return null;
    }
}
