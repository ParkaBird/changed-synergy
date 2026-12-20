package net.parkabird.changedsynergy.entity;

import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.Gender;
import net.ltxprogrammer.changed.entity.GenderedEntity;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.entity.TransfurMode;
import net.ltxprogrammer.changed.entity.beast.LatexCrow;
import net.ltxprogrammer.changed.init.ChangedAttributes;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import net.parkabird.changedsynergy.init.ChangedSynergyEntities;

public final class LatexDuck extends LatexCrow implements GenderedEntity, WingFlapper {
    public static final int PRIMARY_COLOR = 0x193F30;
    public static final int SECONDARY_COLOR = 0xE59539;
    private long flapStart = Long.MIN_VALUE;

    public LatexDuck(EntityType<? extends ChangedEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void setAttributes(AttributeMap attributes) {
        super.setAttributes(attributes);
        // Keep the Crow's land and flight profile, with the Otter's two aquatic overrides.
        attributes.getInstance(ForgeMod.SWIM_SPEED.get()).setBaseValue(1.2);
        attributes.getInstance(ChangedAttributes.AIR_CAPACITY.get()).setBaseValue(60);
    }

    @Override
    public Gender getGender() {
        return getType() == ChangedSynergyEntities.LATEX_DUCK_FEMALE.get() ? Gender.FEMALE : Gender.MALE;
    }

    @Override
    public TransfurMode getTransfurMode() {
        return getGender() == Gender.FEMALE ? TransfurMode.ABSORPTION : TransfurMode.REPLICATION;
    }

    @Override
    public Color3 getTransfurColor(TransfurCause cause) {
        return Color3.fromInt(PRIMARY_COLOR);
    }

    @Override
    public void flapWings() {
        flapStart = level().getGameTime();
    }

    public float flapAge(float partial) {
        return flapStart == Long.MIN_VALUE ? Float.POSITIVE_INFINITY : level().getGameTime() - flapStart + partial;
    }
}
