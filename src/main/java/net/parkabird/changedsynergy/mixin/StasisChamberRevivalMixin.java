package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.block.entity.StasisChamberBlockEntity;
import net.ltxprogrammer.changed.entity.ai.ImmediateTransfurDecision;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.parkabird.changedsynergy.ai.BondedRevivalService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Carries a bonded syringe's revival identity through Stasis Chamber transfurs. */
@Mixin(targets = "net.ltxprogrammer.changed.block.entity.StasisChamberBlockEntity$ScheduledCommand", remap = false)
public abstract class StasisChamberRevivalMixin {
    @Unique
    private static final ThreadLocal<StasisChamberBlockEntity> CHANGED_SYNERGY$CHAMBER = new ThreadLocal<>();

    @Inject(method = "lambda$static$16", at = @At("HEAD"))
    private static void changedSynergy$captureChamber(
            StasisChamberBlockEntity chamber, LivingEntity entity, CallbackInfo ci) {
        CHANGED_SYNERGY$CHAMBER.set(chamber);
    }

    @ModifyArg(
            method = "lambda$static$16",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/ltxprogrammer/changed/process/ProcessTransfur;transfur(Lnet/minecraft/world/entity/LivingEntity;Lnet/ltxprogrammer/changed/entity/ai/ImmediateTransfurDecision;)V"),
            index = 1)
    private static ImmediateTransfurDecision<?> changedSynergy$attachRevivalListener(
            ImmediateTransfurDecision<?> decision) {
        StasisChamberBlockEntity chamber = CHANGED_SYNERGY$CHAMBER.get();
        CHANGED_SYNERGY$CHAMBER.remove();
        if (chamber == null) {
            return decision;
        }
        ItemStack syringe = chamber.getItem(0);
        if (!BondedRevivalService.isRevivalVessel(syringe)) {
            return decision;
        }
        CompoundTag revivalRoot = BondedRevivalService.copyRevivalRoot(syringe);
        if (revivalRoot == null) {
            return decision;
        }
        return decision.appendTransfurListener(result ->
                BondedRevivalService.onMediaTransfurCompleted(result, revivalRoot, chamber::chamberEntity));
    }

    @Inject(method = "lambda$static$16", at = @At("RETURN"))
    private static void changedSynergy$releaseChamber(
            StasisChamberBlockEntity chamber, LivingEntity entity, CallbackInfo ci) {
        CHANGED_SYNERGY$CHAMBER.remove();
    }
}
