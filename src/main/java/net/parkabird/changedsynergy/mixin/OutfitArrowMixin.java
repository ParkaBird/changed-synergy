package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.ai.LatexAssimilationDecision;
import net.ltxprogrammer.changed.item.LatexTippedArrowItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.parkabird.changedsynergy.ai.CompanionBow;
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
    @Unique private static final String changedSynergy$companion = "ChangedSynergyCompanionShot";

    // Only the shooter overload. The marker belongs to the projectile, never the recovered stack.
    @Inject(method = {"createArrow(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/projectile/AbstractArrow;",
            "m_6394_(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/projectile/AbstractArrow;"},
            at = @At("RETURN"), require = 1)
    private void changedSynergy$markShot(Level level, ItemStack stack, LivingEntity shooter,
                                          CallbackInfoReturnable<AbstractArrow> cir) {
        if (!level.isClientSide && shooter != null && OutfitPerks.wears(shooter, ChangedSynergyItems.FOREST_CANOPY_OUTFIT))
            cir.getReturnValue().getPersistentData().putBoolean(changedSynergy$boost, true);
        if (!level.isClientSide && shooter instanceof ChangedEntity mob && CompanionBow.managed(mob))
            cir.getReturnValue().getPersistentData().putBoolean(changedSynergy$companion, true);
    }

    @WrapOperation(method = "onLivingDamaged", at = @At(value = "INVOKE",
            target = "Lnet/ltxprogrammer/changed/process/ProcessTransfur;progressTransfur(Lnet/minecraft/world/entity/LivingEntity;Lnet/ltxprogrammer/changed/entity/ai/LatexAssimilationDecision;)Z"),
            require = 1)
    private static boolean changedSynergy$endFightOnConversion(LivingEntity target, LatexAssimilationDecision<?> decision,
                                                               Operation<Boolean> original, LivingDamageEvent hit) {
        if (!(hit.getSource().getDirectEntity() instanceof Arrow arrow)
                || !arrow.getPersistentData().getBoolean(changedSynergy$companion)
                || !(arrow.getOwner() instanceof ChangedEntity shooter)) return original.call(target, decision);
        // Replacements have a different UUID. In-place mob assimilation only reports
        // completion via progressTransfur's return value, without a replacement callback.
        boolean converted = original.call(target, decision.appendTransfurListener(result -> {
            if (result != null && result.getEntity() != target) CompanionBow.converted(shooter, result.getEntity());
        }));
        if (converted) CompanionBow.converted(shooter, target);
        return converted;
    }

    @ModifyConstant(method = "makeAssimilationDecision", constant = @Constant(floatValue = 8F), require = 1)
    private static float changedSynergy$canopyShot(float base, Arrow arrow, LivingEntity target) {
        return arrow.getPersistentData().getBoolean(changedSynergy$boost) ? base + 1F : base;
    }
}
