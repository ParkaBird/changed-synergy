package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.block.entity.DroppedSyringeBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.parkabird.changedsynergy.ai.BondedRevivalService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Restores bonded revival NBT when a placed DroppedSyringe is broken or cloned back into an item. */
@Mixin(value = DroppedSyringeBlockEntity.class, remap = false)
public abstract class DroppedSyringeBlockEntityRevivalMixin {
    @Inject(method = "getSyringe", at = @At("RETURN"))
    private void changedSynergy$restoreRevivalTag(CallbackInfoReturnable<ItemStack> cir) {
        DroppedSyringeBlockEntity self = (DroppedSyringeBlockEntity) (Object) this;
        CompoundTag persisted = self.getPersistentData();
        if (!persisted.contains(BondedRevivalService.MASK_ROOT, Tag.TAG_COMPOUND)) {
            return;
        }
        ItemStack stack = cir.getReturnValue();
        if (stack != null && !stack.isEmpty()) {
            stack.getOrCreateTag().put(
                    BondedRevivalService.MASK_ROOT,
                    persisted.getCompound(BondedRevivalService.MASK_ROOT).copy());
        }
    }
}
