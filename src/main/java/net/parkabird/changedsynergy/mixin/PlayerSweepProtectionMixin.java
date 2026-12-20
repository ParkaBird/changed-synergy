package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.parkabird.changedsynergy.event.LatexSocialEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;

/**
 * Excludes latex creatures protected by the player's latex protection filter (or bond/grace)
 * from sword sweep loops before vanilla knockback() and hurt() run.
 */
@Mixin(Player.class)
public abstract class PlayerSweepProtectionMixin {
    @Group(name = "playerSweepProtection", min = 1, max = 1)
    @WrapOperation(
            method = {"attack(Lnet/minecraft/world/entity/Entity;)V", "m_5706_(Lnet/minecraft/world/entity/Entity;)V"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"),
            require = 0,
            remap = false)
    private <T extends Entity> List<T> changedSynergy$filterProtectedSweepTargetsMapped(
            Level level, Class<T> entityClass, AABB area, Operation<List<T>> original) {
        return changedSynergy$filterProtectedSweepTargets(original.call(level, entityClass, area));
    }

    @Group(name = "playerSweepProtection", min = 1, max = 1)
    @WrapOperation(
            method = {"attack(Lnet/minecraft/world/entity/Entity;)V", "m_5706_(Lnet/minecraft/world/entity/Entity;)V"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;m_45976_(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"),
            require = 0,
            remap = false)
    private <T extends Entity> List<T> changedSynergy$filterProtectedSweepTargetsSrg(
            Level level, Class<T> entityClass, AABB area, Operation<List<T>> original) {
        return changedSynergy$filterProtectedSweepTargets(original.call(level, entityClass, area));
    }

    @Unique
    private <T extends Entity> List<T> changedSynergy$filterProtectedSweepTargets(List<T> candidates) {
        if (!((Object) this instanceof ServerPlayer player) || candidates == null || candidates.isEmpty()) {
            return candidates;
        }
        List<T> filtered = null;
        for (int i = 0; i < candidates.size(); i++) {
            T candidate = candidates.get(i);
            boolean skip = candidate instanceof ChangedEntity mob
                    && LatexSocialEvents.isPlayerAttackProtected(mob, player);
            if (skip) {
                if (filtered == null) {
                    filtered = new ArrayList<>(candidates.size() - 1);
                    for (int j = 0; j < i; j++) {
                        filtered.add(candidates.get(j));
                    }
                }
            } else if (filtered != null) {
                filtered.add(candidate);
            }
        }
        return filtered != null ? filtered : candidates;
    }
}
