package net.parkabird.changedsynergy.ability;

import java.util.Collection;
import java.util.List;
import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.ability.SimpleAbility;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.parkabird.changedsynergy.entity.AbstractLatexFirefly;
import net.parkabird.changedsynergy.entity.CaveMinerLightTracker;
import net.parkabird.changedsynergy.entity.FireflyGlowMode;

/**
 * Latex Firefly ability: cycles body bioluminescence between BLINK, STEADY, and OFF,
 * synchronizing both the body glow layer and the dynamic LightBlock aura.
 */
public final class FireflyBioluminescenceAbility extends SimpleAbility {
    public static final int COOLDOWN_TICKS = 6;

    @Override
    public Collection<Component> getAbilityDescription(IAbstractChangedEntity entity) {
        return List.of(Component.translatable("ability.changed_synergy.firefly_bioluminescence.desc"));
    }

    @Override
    public UseType getUseType(IAbstractChangedEntity entity) {
        return UseType.INSTANT;
    }

    @Override
    public int getCoolDown(IAbstractChangedEntity entity) {
        return COOLDOWN_TICKS;
    }

    @Override
    public boolean canUse(IAbstractChangedEntity entity) {
        if (!(entity.getChangedEntity() instanceof AbstractLatexFirefly)) {
            return false;
        }
        LivingEntity actor = entity.getEntity();
        return actor.isAlive() && !actor.isSpectator();
    }

    @Override
    public boolean canKeepUsing(IAbstractChangedEntity entity) {
        return false;
    }

    @Override
    public void startUsing(IAbstractChangedEntity entity) {
        if (entity.getLevel().isClientSide) {
            return;
        }
        if (!(entity.getChangedEntity() instanceof AbstractLatexFirefly firefly)) {
            return;
        }
        FireflyGlowMode next = firefly.getGlowMode().next();
        firefly.setGlowMode(next);
        LivingEntity actor = entity.getEntity();
        CaveMinerLightTracker.syncNow(actor);
        if (actor instanceof ServerPlayer player) {
            player.displayClientMessage(
                    Component.translatable("ability.changed_synergy.firefly_bioluminescence.mode." + next.key()),
                    true);
        }
        float pitch = switch (next) {
            case STEADY -> 1.25F;
            case BLINK -> 1.05F;
            case OFF -> 0.75F;
        };
        entity.getLevel().playSound(
                null,
                actor.getX(),
                actor.getY(),
                actor.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS,
                0.55F,
                pitch);
    }
}
