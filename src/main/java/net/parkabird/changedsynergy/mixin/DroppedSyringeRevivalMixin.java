package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.block.DroppedSyringe;
import net.ltxprogrammer.changed.block.entity.DroppedSyringeBlockEntity;
import net.ltxprogrammer.changed.entity.ai.LatexAssimilationDecision;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.LivingEntity;
import net.parkabird.changedsynergy.ai.BondedRevivalService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hooks placed DroppedSyringe transfurs to trigger bonded revival on humanoids and owners. */
@Mixin(value = DroppedSyringe.class, remap = false)
public abstract class DroppedSyringeRevivalMixin {
    @Inject(method = "makeAssimilationDecision", at = @At("RETURN"), cancellable = true)
    private void changedSynergy$attachRevivalListener(
            DroppedSyringeBlockEntity blockEntity,
            LivingEntity entity,
            CallbackInfoReturnable<LatexAssimilationDecision<?>> cir) {
        if (blockEntity == null) {
            return;
        }
        CompoundTag persisted = blockEntity.getPersistentData();
        if (!persisted.contains(BondedRevivalService.MASK_ROOT, Tag.TAG_COMPOUND)) {
            return;
        }
        CompoundTag revivalRoot = persisted.getCompound(BondedRevivalService.MASK_ROOT).copy();
        LatexAssimilationDecision<?> decision = cir.getReturnValue();
        if (decision != null) {
            cir.setReturnValue(decision.appendTransfurListener(result ->
                    BondedRevivalService.onMediaTransfurCompleted(result, revivalRoot, null)));
        }
    }
}
