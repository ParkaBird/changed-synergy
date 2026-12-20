package net.parkabird.changedsynergy.entity;

import net.ltxprogrammer.changed.entity.AttributePresets;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.entity.beast.AbstractAquaticGenderedEntity;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.level.Level;

/**
 * Swamp-faction aquatic feline (Latex Lily Cat):
 * matches Male Latex Manta Ray aquatic stats/bonuses, drapes its lily leaf over its face
 * above water, and floats the leaf up to reveal its face underwater.
 */
public abstract class AbstractLatexLilyCat extends AbstractAquaticGenderedEntity {
    /** Vanilla lily-pad green used for transfur particles and spawn egg primary color. */
    public static final int PRIMARY_COLOR = 0x386631;
    /** Pond-teal accent matching the lower legs and tail tip. */
    public static final int SECONDARY_COLOR = 0x4B7E91;

    protected AbstractLatexLilyCat(EntityType<? extends AbstractLatexLilyCat> type, Level level) {
        super(type, level);
    }

    @Override
    protected void setAttributes(AttributeMap attributes) {
        super.setAttributes(attributes);
        AttributePresets.sharkLike(attributes);
    }

    @Override
    public Color3 getTransfurColor(TransfurCause cause) {
        return Color3.fromInt(PRIMARY_COLOR);
    }

    /** True when submerged/swimming underwater so the lily leaf lifts off the face. */
    public boolean isFaceRevealed() {
        LivingEntity body = getUnderlyingPlayer() != null ? getUnderlyingPlayer() : this;
        return isFaceRevealed(body);
    }

    public static boolean isFaceRevealed(LivingEntity body) {
        if (body == null) return false;
        return body.isUnderWater() || (body.isInWater() && body.isVisuallySwimming());
    }
}
