package net.parkabird.changedsynergy.mixin;

import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.parkabird.changedsynergy.world.ResearchLabStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TreeFeature.class)
public class StructureTreeExclusionMixin {
    @Inject(method = {"place", "m_142674_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void changedSynergy$skipInsideStructures(
            FeaturePlaceContext<TreeConfiguration> context,
            CallbackInfoReturnable<Boolean> cir) {
        if (ResearchLabStructure.blocksTreePlacement(context.level(), context.origin())) {
            cir.setReturnValue(false);
        }
    }
}
