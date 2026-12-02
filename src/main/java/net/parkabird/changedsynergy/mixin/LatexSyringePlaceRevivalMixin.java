package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.init.ChangedBlockEntities;
import net.ltxprogrammer.changed.item.LatexSyringe;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.parkabird.changedsynergy.ai.BondedRevivalService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Preserves bonded revival NBT when a LatexSyringe is placed on the ground as a DroppedSyringe. */
@Mixin(value = LatexSyringe.class, remap = false)
public abstract class LatexSyringePlaceRevivalMixin {
    @Inject(method = {"updateCustomBlockEntityTag", "m_7274_"}, at = @At("RETURN"))
    private void changedSynergy$storeRevivalOnPlacedSyringe(
            BlockPos pos, Level level, Player player, ItemStack stack, BlockState state,
            CallbackInfoReturnable<Boolean> cir) {
        if (level.isClientSide || !BondedRevivalService.isRevivalVessel(stack)) {
            return;
        }
        CompoundTag revivalRoot = BondedRevivalService.copyRevivalRoot(stack);
        if (revivalRoot == null) {
            return;
        }
        level.getBlockEntity(pos, ChangedBlockEntities.DROPPED_SYRINGE.get()).ifPresent(be -> {
            be.getPersistentData().put(BondedRevivalService.MASK_ROOT, revivalRoot);
            be.setChanged();
        });
    }
}
