package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.foxyas.changedaddon.entity.ai.LatexInventory;
import net.minecraft.world.level.block.state.BlockState;
import net.parkabird.changedsynergy.item.OutfitPerks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.foxyas.changedaddon.entity.ai.LatexCaveHarvestGoal", remap = false)
public abstract class AddonOutfitMiningMixin {
    @Shadow private LatexInventory inventory;

    @ModifyReturnValue(method = "getDigSpeed", at = @At("RETURN"), require = 1)
    private float changedSynergy$miningSpeed(float speed, BlockState state) {
        return OutfitPerks.miningSpeed(inventory.entity, inventory.getSelected(), state, speed);
    }
}
