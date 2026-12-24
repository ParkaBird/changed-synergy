package net.parkabird.changedsynergy.mixin;

import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.HugeFungusFeature;
import net.minecraft.world.level.levelgen.feature.HugeFungusConfiguration;
import net.parkabird.changedsynergy.world.ResearchLabStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HugeFungusFeature.class)
public class StructureHugeFungusExclusionMixin {
    @Inject(method = {"place", "m_142674_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void changedSynergy$skipNearNetherStructures(
            FeaturePlaceContext<HugeFungusConfiguration> context,
            CallbackInfoReturnable<Boolean> cir) {
        if (!context.level().getBlockState(context.origin().below()).is(context.config().validBaseState.getBlock())) {
            return;
        }
        if (ResearchLabStructure.blocksHugeFungusPlacement(context.level(), context.origin())) {
            cir.setReturnValue(false);
        }
    }
}
