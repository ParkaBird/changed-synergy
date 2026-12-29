package net.parkabird.changedsynergy.world;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkStatus;

/** One lookup per writable chunk, including decorations spilling over from a neighbor. */
public interface AreaZeroFeatureGuard {
    void changedSynergy$featureDepth(int delta);

    Predicate<BlockPos> OUTSIDE = pos -> false;

    static Predicate<BlockPos> find(WorldGenRegion region, int x, int z) {
        var chunk = region.getChunk(x, z, ChunkStatus.STRUCTURE_REFERENCES, false);
        if (chunk == null) return OUTSIDE;
        Predicate<BlockPos> combined = OUTSIDE;
        for (var entry : chunk.getAllReferences().entrySet()) {
            if (!(entry.getKey() instanceof ResearchLabStructure lab)) continue;
            boolean areaZero = lab.taigaLandmark();
            boolean nether = lab.netherCamp();
            boolean canopy = lab.jungleCamp();
            if (!areaZero && !nether && !canopy) continue;
            for (long packed : entry.getValue()) {
                var source = region.getChunk(ChunkPos.getX(packed), ChunkPos.getZ(packed), ChunkStatus.STRUCTURE_STARTS, false);
                if (source == null) continue;
                var start = source.getStartForStructure(lab);
                if (start == null || !start.isValid()) continue;
                for (var piece : start.getPieces()) {
                    if (!(piece instanceof ResearchLabStructure.Piece site)) continue;
                    Predicate<BlockPos> guard = null;
                    if (areaZero && site.areaZero()) {
                        guard = site.protectedInterior();
                    } else if ((nether && site.netherCamp()) || (canopy && site.jungleCamp())) {
                        guard = site.protectedTemplateVolume();
                    }
                    if (guard != null) {
                        combined = combined == OUTSIDE ? guard : combined.or(guard);
                    }
                }
            }
        }
        return combined;
    }
}
