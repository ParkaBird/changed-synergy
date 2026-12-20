package net.parkabird.changedsynergy.entity;

import net.ltxprogrammer.changed.entity.AttributePresets;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.GenderedEntity;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.level.Level;

/** Swamp-faction feline latex (Latex Cattail) with locked dark ink-green sclera and feline agility. */
public abstract class AbstractLatexCattail extends ChangedEntity implements GenderedEntity {
    /** Silt-brown coat primary color for particles and spawn egg. */
    public static final int PRIMARY_COLOR = 0x5B4636;
    /** Swamp moss-green accent color for particles and spawn egg. */
    public static final int SECONDARY_COLOR = 0x4C6B3B;
    /** Deep ink-green sclera color sampled directly from the concept art. */
    public static final int SCLERA_COLOR = 0x222D12;

    protected AbstractLatexCattail(EntityType<? extends AbstractLatexCattail> type, Level level) {
        super(type, level);
    }

    @Override
    protected void setAttributes(AttributeMap attributes) {
        super.setAttributes(attributes);
        AttributePresets.catLike(attributes);
    }

    // Changed queries the variant for players too. Only the actor knows if its feet are grounded.
    @Override
    public int getDepthStriderLevel() {
        var player = getUnderlyingPlayer();
        var actor = player != null ? player : this;
        return actor.isInWater() && actor.onGround() && !actor.isSwimming() && !actor.isVisuallySwimming()
                ? 2 : super.getDepthStriderLevel();
    }

    @Override
    public Color3 getTransfurColor(TransfurCause cause) {
        return Color3.fromInt(PRIMARY_COLOR);
    }
}
