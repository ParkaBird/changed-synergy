package net.parkabird.changedsynergy.client.model;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.parkabird.changedsynergy.entity.AbstractLatexDragonfly;

/** Opposed strokes on the two pairs of hinges, with blade twist leading the sweep. */
final class DragonflyWings {
    private final Blade[] blades;

    DragonflyWings(ModelPart torso) {
        blades = new Blade[] {
                blade(torso, "Right", 1, false), blade(torso, "Left", -1, false),
                blade(torso, "Right", 1, true), blade(torso, "Left", -1, true)
        };
    }

    private static Blade blade(ModelPart torso, String side, int sign, boolean rear) {
        String name = side + "Wing" + (rear ? "2" : "");
        ModelPart pivot = torso.getChild(name).getChild(side + (rear ? "WingPivot2" : "WingPivot"));
        return new Blade(pivot, pivot.getChild(name + "Flap"), sign, rear);
    }

    void animate(AbstractLatexDragonfly entity, float age, float partial) {
        var player = entity.getUnderlyingPlayer();
        var actor = player == null ? entity : player;
        boolean rest = actor.isSleeping() || actor.isInWaterOrBubble() || actor.isPassenger() || !actor.isAlive();
        boolean glide = actor.isFallFlying();
        boolean powered = player == null ? entity.isFlying() : player.getAbilities().flying;
        float elapsed = entity.flapAge(partial);
        float pulse = elapsed >= 0 && elapsed < 8 ? Mth.sin(elapsed * Mth.PI / 8) : 0;
        float idle = glide ? 0 : powered ? 1 : actor.onGround() ? 0 : 0.24F;
        // Keep all four wings beating out of phase through a jump, even during a glide.
        float drive = rest ? 0 : Mth.lerp(pulse * pulse, idle, 1.1F);
        float clock = age + (actor.getId() & 31) * 3.7F;
        for (Blade blade : blades) blade.pose(clock, drive, glide, rest);
    }

    private record Blade(ModelPart pivot, ModelPart flap, int sign, boolean rear) {
        void pose(float clock, float drive, boolean glide, boolean rest) {
            // ~5.7 beats/s at full power. Never change the authored spread by enough to cross pairs.
            float phase = clock * 1.79F + (rear ? 2.45F : 0);
            float slow = Mth.sin(clock * (glide ? 0.34F : 0.12F) + (rear ? 0.9F : 0));
            float sweep = (rear ? 0.47F : 0.54F) * Mth.sin(phase);
            float fold = rest ? 0.83F : glide ? 0.16F : 0.035F * slow;
            pivot.yRot += sign * (fold + drive * (0.29F + sweep));
            flap.zRot += sign * (drive * 0.14F * Mth.cos(phase) + (rest ? 0 : 0.025F * slow));
            flap.xRot += drive * 0.24F * Mth.cos(phase + 0.38F);
        }
    }
}
