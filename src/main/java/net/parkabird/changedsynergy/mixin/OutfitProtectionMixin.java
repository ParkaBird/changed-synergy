package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.item.OutfitPerks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Changed 0.15.7 has separate player and mob progress paths. Keep prediction and application in sync.
@Mixin(targets = {"net.ltxprogrammer.changed.entity.ai.AssimilationBehavior$1",
        "net.ltxprogrammer.changed.entity.ai.AssimilationBehavior$2"}, remap = false)
public abstract class OutfitProtectionMixin {
    @WrapOperation(method = {"stepAssimilate", "willAssimilate"}, require = 2,
            at = @At(value = "INVOKE", target = "Lnet/ltxprogrammer/changed/world/enchantments/LatexProtectionEnchantment;getLatexProtection(Lnet/minecraft/world/entity/LivingEntity;F)F"))
    private float changedSynergy$fieldCoat(LivingEntity target, float amount, Operation<Float> protection) {
        float progress = protection.call(target, amount);
        return progress > 0 && OutfitPerks.wears(target, ChangedSynergyItems.FIELD_COAT) ? progress * .9F : progress;
    }
}
