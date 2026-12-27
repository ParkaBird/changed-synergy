package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.item.LatexTippedArrowItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.item.OutfitPerks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LatexTippedArrowItem.class, remap = false)
public abstract class OutfitArrowMixin {
    @Unique private static final String changedSynergy$boost = "ChangedSynergyCanopyShot";

    // Only the shooter overload. The marker belongs to the projectile, never the recovered stack.
    @Inject(method = {"createArrow(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/projectile/AbstractArrow;",
            "m_6394_(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/projectile/AbstractArrow;"},
            at = @At("RETURN"), require = 1)
    private void changedSynergy$markShot(Level level, ItemStack stack, LivingEntity shooter,
                                          CallbackInfoReturnable<AbstractArrow> cir) {
        if (!level.isClientSide && shooter != null && OutfitPerks.wears(shooter, ChangedSynergyItems.FOREST_CANOPY_OUTFIT))
            cir.getReturnValue().getPersistentData().putBoolean(changedSynergy$boost, true);
    }

    @ModifyConstant(method = "makeAssimilationDecision", constant = @Constant(floatValue = 8F), require = 1)
    private static float changedSynergy$canopyShot(float base, Arrow arrow, LivingEntity target) {
        return arrow.getPersistentData().getBoolean(changedSynergy$boost) ? base + 1F : base;
    }
}
