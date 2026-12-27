package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.item.OutfitPerks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BeehiveBlock.class)
public abstract class OutfitHiveMixin {
    // Use the vanilla smoked-hive branch only after a successful bottle or shears harvest.
    @ModifyExpressionValue(method = {"use", "m_6227_"}, at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/CampfireBlock;isSmokeyPos(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"),
            @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/CampfireBlock;m_51248_(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z")
    }, remap = false, require = 1)
    private boolean changedSynergy$safeHarvest(boolean smoked, BlockState state, Level level, BlockPos pos, Player player) {
        return smoked || OutfitPerks.wears(player, ChangedSynergyItems.HONEY_VEST_OUTFIT);
    }
}
