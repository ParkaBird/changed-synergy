package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.entity.variant.TransfurVariantInstance;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.item.OutfitPerks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = TransfurVariantInstance.class, remap = false)
public abstract class OutfitFlightMixin {
    @ModifyArg(method = "tickFlying", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;causeFoodExhaustion(F)V"), require = 0)
    private float changedSynergy$flightCost(float cost) {
        var player = ((TransfurVariantInstance<?>)(Object)this).getHost();
        return OutfitPerks.wears(player, ChangedSynergyItems.EAGLE_OWL_AVIATOR_OUTFIT) ? cost * .9F : cost;
    }

    @ModifyArg(method = "tickFlying", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;m_36399_(F)V"), require = 0)
    private float changedSynergy$flightCostSrg(float cost) {
        return changedSynergy$flightCost(cost);
    }
}
