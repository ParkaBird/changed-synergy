package net.parkabird.changedsynergy.entity;

import javax.annotation.Nullable;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.Gender;
import net.ltxprogrammer.changed.entity.GenderedEntity;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.entity.TransfurMode;
import net.ltxprogrammer.changed.entity.AttributePresets;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.parkabird.changedsynergy.init.ChangedSynergyEntities;

public final class LatexCrimsonCat extends ChangedEntity implements GenderedEntity {
    public static final int PRIMARY_COLOR = 0xB7313D;
    public static final int SECONDARY_COLOR = 0xF79856;

    public LatexCrimsonCat(EntityType<? extends LatexCrimsonCat> type, Level level) {
        super(type, level);
    }

    @Override
    protected void setAttributes(AttributeMap attributes) {
        super.setAttributes(attributes);
        AttributePresets.catLike(attributes);
    }

    @Override
    protected boolean targetSelectorTest(LivingEntity livingEntity) {
        if (NetherForestTraits.isPiglinKin(livingEntity)) return false;
        return super.targetSelectorTest(livingEntity);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
            @Nullable SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);
        if (reason != MobSpawnType.CONVERSION) {
            NetherForestTraits.equipRandomGoldArmor(this, level.getRandom());
        }
        return result;
    }

    @Override
    public Gender getGender() {
        return getType() == ChangedSynergyEntities.LATEX_CRIMSON_CAT_FEMALE.get() ? Gender.FEMALE : Gender.MALE;
    }

    @Override
    public TransfurMode getTransfurMode() {
        return getGender() == Gender.FEMALE ? TransfurMode.ABSORPTION : TransfurMode.REPLICATION;
    }

    @Override
    public Color3 getTransfurColor(TransfurCause cause) {
        return Color3.fromInt(PRIMARY_COLOR);
    }
}
