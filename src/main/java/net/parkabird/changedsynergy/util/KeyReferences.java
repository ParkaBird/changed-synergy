package net.parkabird.changedsynergy.util;

import javax.annotation.Nullable;
import net.ltxprogrammer.changed.ability.KeyReference;

/**
 * Wire-stable ordinals for Synergy grab-QTE packets.
 * Matches the former {@code AbstractAbilityInstance.KeyReference} enum order so
 * existing clients stay compatible after Changed made KeyReference a class.
 */
public final class KeyReferences {
    /** Former enum declaration order. */
    public static final KeyReference[] WIRE_ORDER = {
            KeyReference.ABILITY,
            KeyReference.ATTACK,
            KeyReference.USE,
            KeyReference.MOVE_FORWARD,
            KeyReference.MOVE_BACKWARD,
            KeyReference.MOVE_LEFT,
            KeyReference.MOVE_RIGHT
    };

    private KeyReferences() {}

    public static int ordinal(@Nullable KeyReference key) {
        if (key == null) return -1;
        for (int i = 0; i < WIRE_ORDER.length; i++) {
            if (WIRE_ORDER[i] == key) return i;
        }
        return -1;
    }

    @Nullable
    public static KeyReference byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < WIRE_ORDER.length ? WIRE_ORDER[ordinal] : null;
    }
}
