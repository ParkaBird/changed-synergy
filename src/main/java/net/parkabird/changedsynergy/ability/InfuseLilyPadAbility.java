package net.parkabird.changedsynergy.ability;

import java.util.Collection;
import java.util.List;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.ability.SimpleAbility;
import net.ltxprogrammer.changed.entity.Gender;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.parkabird.changedsynergy.block.TrappedLilyPadData;
import net.parkabird.changedsynergy.entity.AbstractLatexLilyCat;

/**
 * Latex Lily Cat ability: channels latex into a held vanilla Lily Pad (mainhand or offhand),
 * converting it into a White (male) or Pink (female) Trapped Lily Pad at the cost of food exhaustion.
 */
public final class InfuseLilyPadAbility extends SimpleAbility {
    public static final float EXHAUSTION_COST = 6.0F;
    public static final float MINIMUM_HUNGER = 6.0F;
    public static final int CHARGE_TICKS = 20;
    public static final int COOLDOWN_TICKS = 20;

    @Nullable
    private static InteractionHand findLilyPadHand(LivingEntity holder) {
        if (holder.getMainHandItem().is(Items.LILY_PAD)) {
            return InteractionHand.MAIN_HAND;
        }
        if (holder.getOffhandItem().is(Items.LILY_PAD)) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    public static boolean hasEnoughHunger(boolean creative, float foodLevel) {
        return creative || foodLevel > MINIMUM_HUNGER;
    }

    @Override
    public Collection<Component> getAbilityDescription(IAbstractChangedEntity entity) {
        return List.of(Component.translatable("ability.changed_synergy.infuse_lily_pad.desc"));
    }

    @Override
    public UseType getUseType(IAbstractChangedEntity entity) {
        return UseType.CHARGE_TIME;
    }

    @Override
    public int getChargeTime(IAbstractChangedEntity entity) {
        return CHARGE_TICKS;
    }

    @Override
    public int getCoolDown(IAbstractChangedEntity entity) {
        return COOLDOWN_TICKS;
    }

    @Override
    public boolean canUse(IAbstractChangedEntity entity) {
        if (!(entity.getChangedEntity() instanceof AbstractLatexLilyCat)) {
            return false;
        }
        LivingEntity actor = entity.getEntity();
        if (!actor.isAlive() || actor.isSpectator()) {
            return false;
        }
        return hasEnoughHunger(entity.isCreative(), entity.getFoodLevel())
                && findLilyPadHand(actor) != null;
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
        if (!(entity.getChangedEntity() instanceof AbstractLatexLilyCat lilyCat)) {
            return;
        }
        LivingEntity actor = entity.getEntity();
        InteractionHand hand = findLilyPadHand(actor);
        if (hand == null || !hasEnoughHunger(entity.isCreative(), entity.getFoodLevel())) {
            return;
        }
        ItemStack held = actor.getItemInHand(hand);
        boolean pink = lilyCat.getGender() == Gender.FEMALE;
        ItemStack infused = TrappedLilyPadData.createStack(pink, null);
        if (held.getCount() == 1) {
            actor.setItemInHand(hand, infused);
        } else {
            held.shrink(1);
            if (!entity.addItem(infused)) {
                entity.drop(infused, false, false);
            }
        }
        if (!entity.isCreative()) {
            entity.causeFoodExhaustion(EXHAUSTION_COST);
        }
        entity.getLevel().playSound(
                null,
                actor.getX(),
                actor.getY(),
                actor.getZ(),
                SoundEvents.SLIME_SQUISH,
                SoundSource.PLAYERS,
                0.85F,
                1.05F);
    }
}
