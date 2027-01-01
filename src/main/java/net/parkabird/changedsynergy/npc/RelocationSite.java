package net.parkabird.changedsynergy.npc;

import java.util.*;
import net.ltxprogrammer.changed.block.OfficeChair;
import net.ltxprogrammer.changed.block.Pillow;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.init.ChangedBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.parkabird.changedsynergy.ai.BondedTeleportSafety;

/** Only fixed, standalone characters have a relocation contract. No furniture scan in AI ticks. */
enum RelocationSite {
    TAILOR, RESEARCHER, SUBJECT, HERMIT, HOSTESS;

    static RelocationSite forProfile(String id) {
        return switch (id) {
            case StigerTailorService.PROFILE_ID -> TAILOR;
            case "changed_synergy:lab_researcher" -> RESEARCHER;
            case AreaZeroSubject.ID -> SUBJECT;
            case NetherEncounterService.WARPED_RESIDENT_ID -> HERMIT;
            case NetherEncounterService.CRIMSON_RESIDENT_ID -> HOSTESS;
            default -> null;
        };
    }

    private Block furniture() {
        return switch (this) {
            case TAILOR -> Blocks.LOOM;
            case RESEARCHER -> Blocks.BOOKSHELF;
            case SUBJECT -> Blocks.SMOKER;
            case HERMIT -> Blocks.SHROOMLIGHT;
            case HOSTESS -> ChangedBlocks.OFFICE_CHAIR.get();
        };
    }

    String furnitureKey() {
        return this == RESEARCHER ? "message.changed_synergy.move.shelves" : furniture().getDescriptionId();
    }

    private boolean matches(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
        var state = level.getBlockState(pos);
        if (this == RESEARCHER && state.is(Blocks.CHISELED_BOOKSHELF)) return true;
        if (!state.is(furniture())) return false;
        if (this != HOSTESS) return true;
        var top = level.getBlockState(pos.above());
        return state.getValue(OfficeChair.HALF) == DoubleBlockHalf.LOWER
                && top.is(furniture()) && top.getValue(OfficeChair.HALF) == DoubleBlockHalf.UPPER;
    }

    static final int RADIUS = 5;
    private static final int LIGHT = 7, PILLOWS = 3;
    record Survey(BlockPos station, String error, int count) {}

    BlockPos nearest(ServerLevel level, BlockPos center, int vertical) {
        BlockPos best = null;
        for (var pos : BlockPos.betweenClosed(center.offset(-RADIUS, -vertical, -RADIUS),
                center.offset(RADIUS, vertical, RADIUS))) {
            if ((best == null || pos.distSqr(center) < best.distSqr(center)) && matches(level, pos))
                best = pos.immutable();
        }
        return best;
    }

    Survey inspect(ServerLevel level, ChangedEntity npc, BlockPos anchor) {
        if (anchor == null || !matches(level, anchor)) return new Survey(null, "missing", 0);
        var result = inspectFloor(level, npc, anchor);
        // The hermit specifically likes shroomlights at eye level. Never pool cushions across floors.
        if (this == HERMIT && result.station() == null) {
            var lower = inspectFloor(level, npc, anchor.below());
            if (lower.station() != null || lower.count() > result.count() || result.error().equals("space"))
                return lower;
        }
        return result;
    }

    private static Survey inspectFloor(ServerLevel level, ChangedEntity npc, BlockPos center) {
        Set<BlockPos> walk = new HashSet<>(), lit = new HashSet<>(), pillows = new HashSet<>();
        List<BlockPos> stations = new ArrayList<>();
        for (var cursor : BlockPos.betweenClosed(center.offset(-RADIUS, 0, -RADIUS), center.offset(RADIUS, 0, RADIUS))) {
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
            else if (rise == 0 && !p.equals(center) && p.distSqr(center) <= 2) stations.add(p);
            if (level.getBrightness(LightLayer.BLOCK, pillow ? p.above() : p) >= LIGHT) lit.add(p);
        }
        if (stations.isEmpty()) return new Survey(null, "space", 0);
        if (pillows.size() < PILLOWS) return new Survey(null, "pillows", pillows.size());
        // A single connected component must contain a standing spot and all three cushions.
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
