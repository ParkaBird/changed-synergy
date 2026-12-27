package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraftforge.common.ForgeMod;
import net.parkabird.changedsynergy.item.OutfitPerks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import static net.parkabird.changedsynergy.init.ChangedSynergyItems.*;

@Mixin(LivingEntity.class)
public abstract class OutfitMovementMixin {
    @ModifyReturnValue(method = {"getFrictionInfluencedSpeed", "m_21330_"}, at = @At("RETURN"), remap = false, require = 1)
    private float changedSynergy$sandSpeed(float speed) {
        var wearer = (LivingEntity)(Object)this;
        if (!wearer.onGround() || wearer.isPassenger() || wearer.isInWater()) return speed;
        var ground = wearer.getBlockStateOn();
        return (ground.is(Blocks.SAND) || ground.is(Blocks.RED_SAND))
                && OutfitPerks.wears(wearer, DESERT_NOMAD_OUTFIT) ? speed * 1.1F : speed;
    }

    // Only vanilla's successful upward climb branch, never falling, sliding or powder snow.
    @ModifyConstant(method = {"handleRelativeFrictionAndCalculateMovement", "m_21074_"},
            constant = @Constant(doubleValue = 0.2D), remap = false, require = 1)
    private double changedSynergy$climbSpeed(double speed) {
        var wearer = (LivingEntity)(Object)this;
        var feet = wearer.getFeetBlockState();
        boolean climb = feet.getBlock() instanceof LadderBlock || feet.is(Blocks.VINE)
                || feet.is(Blocks.TWISTING_VINES) || feet.is(Blocks.TWISTING_VINES_PLANT)
                || feet.is(Blocks.WEEPING_VINES) || feet.is(Blocks.WEEPING_VINES_PLANT)
                || feet.is(Blocks.CAVE_VINES) || feet.is(Blocks.CAVE_VINES_PLANT);
        if (!climb || !OutfitPerks.wears(wearer, RANGER_OUTFIT)) return speed;
        // Travel subtracts gravity before drag. Multiplying the raw impulse by 1.25
        // would turn a normal 0.12 ascent into 0.17 (+42%) instead of 0.15.
        double gravity = wearer.isNoGravity() ? 0 : wearer.getAttributeValue(ForgeMod.ENTITY_GRAVITY.get());
        return speed + Math.max(0, speed - gravity) * .25D;
    }

    // The second call thaws the wearer. Leave it and species-specific thresholds untouched.
    @ModifyArg(method = {"aiStep", "m_8107_"}, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/LivingEntity;setTicksFrozen(I)V"), remap = false, require = 0)
    private int changedSynergy$freeze(int next) {
        var wearer = (LivingEntity)(Object)this;
        return (wearer.tickCount & 1) != 0 && OutfitPerks.wears(wearer, BURROW_SHAWL)
                ? wearer.getTicksFrozen() : next;
    }

    @ModifyArg(method = {"aiStep", "m_8107_"}, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/LivingEntity;m_146917_(I)V"), remap = false, require = 0)
    private int changedSynergy$freezeSrg(int next) {
        return changedSynergy$freeze(next);
    }
}
