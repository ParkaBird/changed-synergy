package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;
import net.parkabird.changedsynergy.world.ChangedSpawnPlacementContext;
import org.spongepowered.asm.mixin.Mixin;

/** Marks the exact interval in which a Changed natural-spawn predicate runs. */
@Mixin(SpawnPlacements.class)
public abstract class SpawnPlacementsDaylightContextMixin {
    @WrapMethod(method = {"checkSpawnRules", "m_217074_"})
    private static <T extends net.minecraft.world.entity.Entity> boolean changedSynergy$wrapSpawnRule(
            EntityType<T> type,
            ServerLevelAccessor level,
            MobSpawnType reason,
            BlockPos position,
            RandomSource random,
            Operation<Boolean> original) {
        ChangedSpawnPlacementContext.push(type, reason);
        try {
            return original.call(type, level, reason, position, random);
        } finally {
            ChangedSpawnPlacementContext.pop();
        }
    }
}
