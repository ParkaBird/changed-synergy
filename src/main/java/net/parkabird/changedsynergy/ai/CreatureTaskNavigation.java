package net.parkabird.changedsynergy.ai;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** Failure backoff shared by optional work and patrol goals, not combat or owner following. */
final class CreatureTaskNavigation {
    // Covers a round trip to an offset staircase while keeping the existing 3x node cap.
    private static final int MULTI_FLOOR_RANGE = 112;
    private record Failure(BlockPos target, Vec3 position, long retryAt, int attempts) {}
    private static final Map<ChangedEntity, Failure> FAILURES = new WeakHashMap<>();

    private CreatureTaskNavigation() {}

    static void clearFailure(ChangedEntity mob) { FAILURES.remove(mob); }

    /** A nearby destination on another floor can require a long detour to the stairs. */
    static Path campPath(ChangedEntity mob, Collection<BlockPos> targets, int accuracy) {
        if (targets.isEmpty()) return null;
        int range = NaturalCampService.extendedRange(mob);
        if (targets.stream().anyMatch(p -> Math.abs(p.getY() - mob.getBlockY()) > 1)) {
            range = Math.max(range, MULTI_FLOOR_RANGE);
        }
        var path = mob.getNavigation().createPath(Set.copyOf(targets), 8, false, accuracy, range);
        return usableCampPath(mob, path) ? path : null;
    }

    private static boolean usableCampPath(ChangedEntity mob, Path path) {
        if (path == null || path.getEndNode() == null) return false;
        if (path.canReach()) return path.getEndNode().y >= path.getTarget().getY();
        // A staircase can lead to a landing directly under the bedroom (Lush Cabin).
        // Only real vertical progress justifies that stop. Horizontal proximity alone
        // is useful only for distant return legs outside the normal search range.
        if (NaturalCampService.canApproach(mob, path)) return true;
        var end = path.getEndNode();
        var goal = path.getTarget();
        int dx = end.x - goal.getX(), dz = end.z - goal.getZ();
        if (dx * dx + dz * dz <= 4 && end.y != goal.getY()) return false;
        return PlayerOutpostGoal.workRoute(mob, goal, path);
    }

    static boolean atPlace(ChangedEntity mob, BlockPos pos, double horizontalSqr) {
        double dx = mob.getX() - (pos.getX() + 0.5D);
        double dz = mob.getZ() - (pos.getZ() + 0.5D);
        return atPlace(dx, mob.getY() - pos.getY(), dz, horizontalSqr);
    }

    static boolean atPlace(double dx, double dy, double dz, double horizontalSqr) {
        return dy > -0.35D && dy < 1.35D && dx * dx + dz * dz <= horizontalSqr;
    }

    static boolean moveToCamp(ChangedEntity mob, BlockPos target, int accuracy, double speed) {
        return moveTo(mob, target, accuracy, speed, true);
    }

    static boolean moveTo(ChangedEntity mob, BlockPos target, int accuracy, double speed) {
        return moveTo(mob, target, accuracy, speed, false);
    }

    private static boolean moveTo(ChangedEntity mob, BlockPos target, int accuracy, double speed, boolean camp) {
        var navigation = mob.getNavigation();
        if (!mob.level().hasChunkAt(target)) return false;
        if (!navigation.isDone() && target.equals(navigation.getTargetPos())) return true;
        if (!PlayerOutpostGoal.canNavigate(mob)) return true;
        long now = mob.level().getGameTime();
        Failure previous = FAILURES.get(mob);
        if (previous != null && (!previous.target().equals(target)
                || mob.position().distanceToSqr(previous.position()) >= 4.0D
                || previous.retryAt() - now > 220L)) previous = null;
        if (previous != null && now < previous.retryAt()) return false;
        var path = camp ? campPath(mob, Set.of(target), accuracy) : NaturalCampService.path(mob, target, accuracy);
        boolean closeToGoal = mob.position().distanceToSqr(Vec3.atBottomCenterOf(target)) <= 6.25D;
        // Partial routes that still get closer are allowed; dead-end grinding is handled by failure backoff.
        boolean advances = path != null && (path.canReach()
                || closeToGoal && path.getNodeCount() >= 1
                || path.getNodeCount() >= 2 && path.getEndNode() != null
                    && Vec3.atBottomCenterOf(path.getEndNode().asBlockPos()).distanceToSqr(Vec3.atBottomCenterOf(target))
                        + 1.0D < mob.position().distanceToSqr(Vec3.atBottomCenterOf(target)));
        if (advances && navigation.moveTo(path, speed)) {
            FAILURES.remove(mob);
            return true;
        }
        int attempts = previous == null ? 1 : Math.min(4, previous.attempts() + 1);
        long delay = Math.min(200L, 40L << (attempts - 1));
        FAILURES.put(mob, new Failure(target.immutable(), mob.position(),
                now + delay + Math.floorMod(mob.getId(), 20), attempts));
        return false;
    }
}
