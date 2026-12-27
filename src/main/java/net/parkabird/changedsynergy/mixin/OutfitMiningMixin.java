package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.ltxprogrammer.changed.entity.ai.DarkLatexInventory;
import net.minecraft.world.level.block.state.BlockState;
import net.parkabird.changedsynergy.item.OutfitPerks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.ltxprogrammer.changed.entity.ai.DarkLatexCaveHarvestGoal", remap = false)
public abstract class OutfitMiningMixin {
    @Shadow private DarkLatexInventory inventory;

    @ModifyReturnValue(method = "getDigSpeed", at = @At("RETURN"), require = 1)
    private float changedSynergy$miningSpeed(float speed, BlockState state) {
        return OutfitPerks.miningSpeed(inventory.entity, inventory.getSelected(), state, speed);
    }
}
