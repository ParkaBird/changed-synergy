package net.parkabird.changedsynergy.entity;

import net.ltxprogrammer.changed.entity.AttributePresets;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.Gender;
import net.ltxprogrammer.changed.entity.GenderedEntity;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.entity.TransfurMode;
import net.ltxprogrammer.changed.entity.beast.LatexDeer;
import net.ltxprogrammer.changed.entity.beast.LatexTaur;
import net.ltxprogrammer.changed.entity.variant.EntityShape;
import net.ltxprogrammer.changed.entity.variant.TransfurVariant;
import net.ltxprogrammer.changed.init.ChangedAttributes;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import net.parkabird.changedsynergy.init.ChangedSynergyTransfurVariants;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fusion taur of Changed's Latex Deer and Synergy's Male/Female Latex Muntjac.
 * Mirrors WhiteLatexCentaur's taur locomotion, mounting, and step height,
 * WhiteLatexKnightFusion's fused vitality, and Muntjac's agile jump strength.
 */
public class LatexCervineFusionTaur extends LatexDeer
        implements LatexTaur<LatexCervineFusionTaur>, GenderedEntity {
    private final Gender gender;

    public LatexCervineFusionTaur(
            EntityType<? extends LatexCervineFusionTaur> type,
            Level level,
            Gender gender) {
        super(type, level);
        this.gender = gender;
    }

    public static LatexCervineFusionTaur male(
            EntityType<LatexCervineFusionTaur> type,
            Level level) {
        return new LatexCervineFusionTaur(type, level, Gender.MALE);
    }

    public static LatexCervineFusionTaur female(
            EntityType<LatexCervineFusionTaur> type,
            Level level) {
        return new LatexCervineFusionTaur(type, level, Gender.FEMALE);
    }

    @Override
    protected void setAttributes(AttributeMap attributes) {
        super.setAttributes(attributes);
        AttributePresets.wolfLike(attributes);
        attributes.getInstance(Attributes.MAX_HEALTH).setBaseValue(30.0D);
        attributes.getInstance(Attributes.MOVEMENT_SPEED).setBaseValue(1.2D);
        attributes.getInstance(ForgeMod.SWIM_SPEED.get()).setBaseValue(0.95D);
        attributes.getInstance(ForgeMod.STEP_HEIGHT_ADDITION.get())
                .setBaseValue(computeStepHeightOffset(1.1D));
        attributes.getInstance(ChangedAttributes.JUMP_STRENGTH.get()).setBaseValue(1.25D);
        attributes.getInstance(ChangedAttributes.FALL_RESISTANCE.get()).setBaseValue(2.5D);
    }

    @Override
    public Gender getGender() {
        return gender;
    }

    @Override
    public TransfurMode getTransfurMode() {
        return TransfurMode.REPLICATION;
    }

    @Override
    protected TransfurVariant<?> getTransfurVariant() {
        return gender == Gender.FEMALE
                ? ChangedSynergyTransfurVariants.LATEX_CERVINE_FUSION_TAUR_FEMALE.get()
                : ChangedSynergyTransfurVariants.LATEX_CERVINE_FUSION_TAUR_MALE.get();
    }

    @Override
    public Color3 getTransfurColor(TransfurCause cause) {
        return Color3.getColor("#c4a178");
    }

    @Override
    public boolean isSaddleable() {
        return false;
    }

    @Override
    public void equipSaddle(@Nullable SoundSource source) {
        equipSaddle(this, source);
    }

    @Override
    public boolean isSaddled() {
        return isSaddled(this);
    }

    protected void doPlayerRide(Player player) {
        doPlayerRide(this, player);
    }

    @Override
    public double getPassengersRidingOffset() {
        return super.getPassengersRidingOffset() + getTorsoYOffset(this) - 0.125D;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isSaddled()) {
            doPlayerRide(player);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean isAllowedToSwim() {
        return true;
    }

    @NotNull
    @Override
    public EntityShape getEntityShape() {
        return EntityShape.TAUR;
    }
}
