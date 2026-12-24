package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.parkabird.changedsynergy.world.AreaZeroFeatureGuard;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PlacedFeature.class)
public abstract class AreaZeroDecorationMixin {
    // Structure placement also uses WorldGenRegion. Only guard the biome feature pass.
    @WrapMethod(method = {"placeWithBiomeCheck", "m_226377_"}, remap = false, require = 1)
    private boolean changedSynergy$decorate(WorldGenLevel level, ChunkGenerator generator, RandomSource random,
                                            BlockPos origin, Operation<Boolean> original) {
        if (!(level instanceof AreaZeroFeatureGuard guard)) return original.call(level, generator, random, origin);
        guard.changedSynergy$featureDepth(1);
        try {
            return original.call(level, generator, random, origin);
        } finally {
            guard.changedSynergy$featureDepth(-1);
        }
    }
}
