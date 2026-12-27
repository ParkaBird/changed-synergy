package net.parkabird.changedsynergy.ai;

import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.parkabird.changedsynergy.entity.LatexSilkMoth;

/** Rest briefly at a brighter spot, without leaving the resident's permitted area. */
public final class MothLightRestGoal extends IdleApproachGoal<LatexSilkMoth> {
    private int startingLight;

    public MothLightRestGoal(LatexSilkMoth moth) { super(moth); }

    @Override protected boolean idle() {
        return super.idle() && !NaturalCampService.followingOwner(mob);
    }

    @Override protected boolean safeStand(BlockPos feet) {
        if (mob.getPersistentData().contains(StructureResidentGoal.DATA)
                && (!NaturalCampService.activityBounds(mob).contains(Vec3.atBottomCenterOf(feet))
                    || !NaturalCampService.allowsComfortSite(mob, feet, false))) return false;
        return super.safeStand(feet);
    }

    private boolean brighter(BlockPos pos) {
        if (!mob.level().hasChunkAt(pos)) return false;
        int light = mob.level().getBrightness(LightLayer.BLOCK, pos);
        return light >= 10 && light > startingLight;
    }

    @Override protected boolean findSite() {
        var origin = mob.blockPosition();
        startingLight = mob.level().getBrightness(LightLayer.BLOCK, origin);
        if (startingLight == 15) return false;
        var candidates = new ArrayList<BlockPos>();
        for (var pos : BlockPos.betweenClosed(origin.offset(-6,-2,-6), origin.offset(6,2,6))) {
            if (brighter(pos) && safeStand(pos)) candidates.add(pos.immutable());
        }
        candidates.sort(Comparator.comparingDouble(pos ->
                pos.distSqr(origin)*0.12 - mob.level().getBrightness(LightLayer.BLOCK, pos)*4));
        for (int i = 0; i < Math.min(8, candidates.size()); i++) {
            if (acceptRoute(mob.getNavigation().createPath(candidates.get(i), 0))) return true;
        }
        return false;
    }

    @Override protected boolean siteValid() { return brighter(destination); }
    @Override protected boolean stay(int ticks) { return ticks < 50; }
}
