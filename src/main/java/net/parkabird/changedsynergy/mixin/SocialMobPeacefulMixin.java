package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.TamableLatexEntity;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.parkabird.changedsynergy.ai.CreaturePersonality;
import net.parkabird.changedsynergy.ai.LatexSocialMemory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps relationships persistent and lets social creatures remain on Peaceful without blocking distance despawn. */
@Mixin(Mob.class)
public abstract class SocialMobPeacefulMixin {
    // This project intentionally ships without a generated refmap, so list both
    // the Mojmap development name and the 1.20.1 SRG production name.
    @Inject(
            method = {"checkDespawn", "m_6043_"},
            at = @At("HEAD"),
            cancellable = true,
            remap = false)
    private void changedSynergy$keepRelationshipsInPeaceful(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (self.level().getDifficulty() != Difficulty.PEACEFUL
                || !(self instanceof ChangedEntity creature)) {
            return;
        }
        boolean nativePet = creature instanceof TamableLatexEntity pet
                && pet.isTame();
        // Read stored relationships directly. Turning the friendship gamerule
        // off must pause that system, not make an existing individual eligible
        // for Peaceful deletion.
        boolean relationship = !CreaturePersonality
                .establishedRelationshipPlayerUuids(creature).isEmpty();
        boolean bond = !LatexSocialMemory.bondedPlayerUuids(creature).isEmpty()
                || LatexSocialMemory.petOwnerUuid(creature).isPresent();
        if (nativePet || relationship || bond) {
            creature.setPersistenceRequired();
            ci.cancel();
        }
    }

    @Group(name = "socialPeacefulDifficulty", min = 1, max = 1)
    @WrapOperation(
            method = {"checkDespawn", "m_6043_"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getDifficulty()Lnet/minecraft/world/Difficulty;"),
            require = 0,
            remap = false)
    private Difficulty changedSynergy$mappedDespawnDifficulty(Level level, Operation<Difficulty> original) {
        return changedSynergy$despawnDifficulty(original.call(level));
    }

    @Group(name = "socialPeacefulDifficulty", min = 1, max = 1)
    @WrapOperation(
            method = {"checkDespawn", "m_6043_"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;m_46791_()Lnet/minecraft/world/Difficulty;"),
            require = 0,
            remap = false)
    private Difficulty changedSynergy$srgDespawnDifficulty(Level level, Operation<Difficulty> original) {
        return changedSynergy$despawnDifficulty(original.call(level));
    }

    @Unique
    private Difficulty changedSynergy$despawnDifficulty(Difficulty actual) {
        // Addon overrides shouldDespawnInPeaceful on ChangedEntity. Bypass only
        // checkDespawn's difficulty-removal branch, then retain its distance checks.
        if ((Object) this instanceof ChangedEntity creature
                && actual == Difficulty.PEACEFUL
                && LatexSocialMemory.isSocialLatex(creature)) {
            return Difficulty.NORMAL;
        }
        return actual;
    }
}
