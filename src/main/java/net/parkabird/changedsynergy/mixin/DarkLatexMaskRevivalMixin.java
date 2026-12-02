package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.entity.ai.LatexAssimilationDecision;
import net.ltxprogrammer.changed.init.ChangedSounds;
import net.ltxprogrammer.changed.item.DarkLatexMask;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.parkabird.changedsynergy.ai.BondedRevivalService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives non-player humanoids wearing a DarkLatexMask a gradual multi-step transfur
 * with completion audio, and triggers bonded revival when the mask is a repaired
 * bonded revival mask.
 */
@Mixin(value = DarkLatexMask.class, remap = false)
public abstract class DarkLatexMaskRevivalMixin {
    @Unique
    private static final ThreadLocal<ItemStack> CHANGED_SYNERGY$MASK = new ThreadLocal<>();
    @Unique
    private static final ThreadLocal<LivingEntity> CHANGED_SYNERGY$WEARER = new ThreadLocal<>();

    @Inject(method = "wearTick", at = @At("HEAD"), cancellable = true)
    private void changedSynergy$captureWearTick(ItemStack stack, LivingEntity wearer, CallbackInfo ci) {
        if (wearer != null && !(wearer instanceof Player) && !wearer.level().isClientSide) {
            // Pace non-player humanoid mask assimilation so it progresses visibly over several
            // beats instead of completing in a single instant hit.
            if (wearer.tickCount % 20 != 0) {
                ci.cancel();
                return;
            }
        }
        CHANGED_SYNERGY$MASK.set(stack);
        CHANGED_SYNERGY$WEARER.set(wearer);
    }

    @ModifyArg(
            method = "wearTick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/ltxprogrammer/changed/process/ProcessTransfur;progressTransfur(Lnet/minecraft/world/entity/LivingEntity;Lnet/ltxprogrammer/changed/entity/ai/LatexAssimilationDecision;)Z"),
            index = 1)
    private LatexAssimilationDecision<?> changedSynergy$attachHumanoidMaskRevival(
            LatexAssimilationDecision<?> decision) {
        ItemStack stack = CHANGED_SYNERGY$MASK.get();
        LivingEntity wearer = CHANGED_SYNERGY$WEARER.get();
        CHANGED_SYNERGY$MASK.remove();
        CHANGED_SYNERGY$WEARER.remove();
        // ServerPlayer mask revival is already handled by BondedRevivalEvents.onNewlyTransfurred.
        if (stack == null || wearer == null || wearer instanceof ServerPlayer) {
            return decision;
        }
        LatexAssimilationDecision<?> adjusted = decision;
        if (!(wearer instanceof Player) && !wearer.level().isClientSide) {
            adjusted = adjusted.withTransfurProgress(4.5F)
                    .appendTransfurListener(result -> {
                        if (result != null && result.getEntity() != null) {
                            ChangedSounds.broadcastSound(
                                    result.getEntity(),
                                    ChangedSounds.DARK_LATEX_MASK_COMPLETE_TRANSFUR,
                                    1.0F, 1.0F);
                        }
                    });
        }
        if (!BondedRevivalService.isRepairedMask(stack)
                || !BondedRevivalService.hasRevivalToken(stack)) {
            return adjusted;
        }
        CompoundTag revivalRoot = BondedRevivalService.copyRevivalRoot(stack);
        if (revivalRoot == null) {
            return adjusted;
        }
        return adjusted.appendTransfurListener(result ->
                BondedRevivalService.onMediaTransfurCompleted(result, revivalRoot, null));
    }

    @Inject(method = "wearTick", at = @At("RETURN"))
    private void changedSynergy$releaseWearTick(ItemStack stack, LivingEntity wearer, CallbackInfo ci) {
        CHANGED_SYNERGY$MASK.remove();
        CHANGED_SYNERGY$WEARER.remove();
    }
}
