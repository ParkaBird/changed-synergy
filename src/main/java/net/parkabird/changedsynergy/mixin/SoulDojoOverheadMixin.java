package net.parkabird.changedsynergy.mixin;

import net.minecraft.world.level.levelgen.feature.BasaltPillarFeature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import net.parkabird.changedsynergy.world.ResearchLabStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stop the source before the first fluid tick or a hanging pillar can reach the dojo. */
@Mixin({SpringFeature.class, BasaltPillarFeature.class})
public abstract class SoulDojoOverheadMixin {
    @Inject(method = {"place", "m_142674_"}, at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void changedSynergy$protectDojo(FeaturePlaceContext<?> context, CallbackInfoReturnable<Boolean> cir) {
        if (ResearchLabStructure.aboveSoulDojo(context.level(), context.origin())) cir.setReturnValue(false);
    }
}
