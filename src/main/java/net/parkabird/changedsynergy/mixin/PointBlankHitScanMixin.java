package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.parkabird.changedsynergy.ai.BondedSuitService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.vicmatskiv.pointblank.util.HitScan", remap = false)
public abstract class PointBlankHitScanMixin {
    // The shorter overloads just calculate a direction and delegate to these two traces.
    @WrapOperation(method = {
            "getNearestObjectInCrosshair(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/phys/Vec3;"
                    + "Lnet/minecraft/world/phys/Vec3;FDLjava/util/function/Predicate;Ljava/util/function/Predicate;"
                    + "Ljava/util/List;)Lnet/minecraft/world/phys/HitResult;",
            "ensureEntityInCrosshair(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/Entity;"
                    + "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;FDF)Lnet/minecraft/world/phys/HitResult;"},
            at = {@At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;m_6087_()Z"),
                  @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isPickable()Z")},
            require = 0, remap = false)
    private static boolean changedSynergy$ignoreOwnSuit(Entity candidate, Operation<Boolean> original,
            @Local(argsOnly = true) LivingEntity shooter) {
        return original.call(candidate) && !(shooter instanceof Player && candidate instanceof ChangedEntity carrier
                && BondedSuitService.getSuitController(carrier) == shooter);
    }
}
