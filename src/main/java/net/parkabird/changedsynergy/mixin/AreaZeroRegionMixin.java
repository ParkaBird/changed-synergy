package net.parkabird.changedsynergy.mixin;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.parkabird.changedsynergy.world.AreaZeroFeatureGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public abstract class AreaZeroRegionMixin implements AreaZeroFeatureGuard {
    @Unique private int changedSynergy$featureDepth;
    @Unique private Predicate<BlockPos>[] changedSynergy$protectedCells;

    @Override
    public void changedSynergy$featureDepth(int delta) {
        changedSynergy$featureDepth += delta;
    }

    @SuppressWarnings("unchecked")
    @Inject(method = {"ensureCanWrite", "m_180807_"}, at = @At("RETURN"), cancellable = true, remap = false)
    private void changedSynergy$protectFacility(BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        if (changedSynergy$featureDepth == 0 || !result.getReturnValueZ()) return;
        var region = (WorldGenRegion) (Object) this;
        int x = pos.getX() >> 4, z = pos.getZ() >> 4;
        int dx = x - region.getCenter().x, dz = z - region.getCenter().z;
        if (Math.abs(dx) > 1 || Math.abs(dz) > 1) return;
        if (changedSynergy$protectedCells == null) changedSynergy$protectedCells = new Predicate[9];
        int index = (dx + 1) * 3 + dz + 1;
        var cells = changedSynergy$protectedCells[index];
        if (cells == null) changedSynergy$protectedCells[index] = cells = AreaZeroFeatureGuard.find(region, x, z);
        if (cells != AreaZeroFeatureGuard.OUTSIDE && cells.test(pos)) result.setReturnValue(false);
    }
}
