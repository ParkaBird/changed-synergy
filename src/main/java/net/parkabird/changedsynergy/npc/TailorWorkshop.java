package net.parkabird.changedsynergy.npc;

import java.util.*;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.parkabird.changedsynergy.ai.BondedTeleportSafety;
import net.ltxprogrammer.changed.block.Pillow;

/** A bounded, same-floor survey. Run only on a player's request, never in the AI tick. */
final class TailorWorkshop {
    static final int RADIUS = 5;
    private static final int LIGHT = 7, PILLOWS = 3;
    record Survey(BlockPos station, String error, int count) {}

    static BlockPos nearestLoom(ServerLevel level, BlockPos center, int vertical) {
        BlockPos best = null;
        for (var pos : BlockPos.betweenClosed(center.offset(-RADIUS, -vertical, -RADIUS),
                center.offset(RADIUS, vertical, RADIUS))) {
            if (level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.LOOM)
                    && (best == null || pos.distSqr(center) < best.distSqr(center))) best = pos.immutable();
        }
        return best;
    }

    static Survey inspect(ServerLevel level, ChangedEntity npc, BlockPos loom) {
        if (loom == null || !level.hasChunkAt(loom) || !level.getBlockState(loom).is(Blocks.LOOM))
            return new Survey(null, "loom", 0);
        Set<BlockPos> walk = new HashSet<>(), lit = new HashSet<>(), pillows = new HashSet<>();
        List<BlockPos> stations = new ArrayList<>();
        for (var cursor : BlockPos.betweenClosed(loom.offset(-RADIUS, 0, -RADIUS), loom.offset(RADIUS, 0, RADIUS))) {
            BlockPos p = cursor.immutable();
            if (!level.hasChunkAt(p) || !level.getWorldBorder().isWithinBounds(p)) continue;
            var block = level.getBlockState(p);
            boolean pillow = block.getBlock() instanceof Pillow;
            var floor = level.getBlockState(p.below());
            if (!floor.isFaceSturdy(level, p.below(), Direction.UP) || BondedTeleportSafety.isDangerous(floor)
                    || !(pillow || block.is(BlockTags.WOOL_CARPETS) || block.getCollisionShape(level, p).isEmpty())) continue;
            double rise = block.getCollisionShape(level, p).isEmpty() ? 0 : block.getCollisionShape(level, p).max(Direction.Axis.Y);
            var box = npc.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(p).add(0, rise, 0)).deflate(.001);
            if (!level.hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))
                    || level.getBlockCollisions(npc, box).iterator().hasNext()
                    || BlockPos.betweenClosedStream(box).anyMatch(q -> !level.getFluidState(q).isEmpty()
                    || BondedTeleportSafety.isDangerous(level.getBlockState(q)))) continue;
            walk.add(p);
            if (pillow) pillows.add(p);
            else if (rise == 0 && p.distSqr(loom) <= 2) stations.add(p);
            if (level.getBrightness(LightLayer.BLOCK, pillow ? p.above() : p) >= LIGHT) lit.add(p);
        }
        if (stations.isEmpty()) return new Survey(null, "space", 0);
        if (pillows.size() < PILLOWS) return new Survey(null, "pillows", pillows.size());
        // A single connected component must contain the operator and all three cushions.
        int reachable = 0;
        for (var station : stations) {
            if (count(station, lit, pillows) >= PILLOWS) return new Survey(station, "", PILLOWS);
            reachable = Math.max(reachable, count(station, walk, pillows));
        }
        return new Survey(null, reachable < PILLOWS ? "route" : "light", reachable);
    }

    private static int count(BlockPos start, Set<BlockPos> remaining, Set<BlockPos> pillows) {
        if (!remaining.remove(start)) return 0;
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        int result = 0;
        while (!queue.isEmpty()) {
            BlockPos pos = queue.remove();
            if (pillows.contains(pos)) result++;
            for (var direction : Direction.Plane.HORIZONTAL) {
                var next = pos.relative(direction);
                if (remaining.remove(next)) queue.add(next);
            }
        }
        return result;
    }
}
