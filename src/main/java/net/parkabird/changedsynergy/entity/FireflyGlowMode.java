package net.parkabird.changedsynergy.entity;

import net.minecraft.util.Mth;

/** Bioluminescence mode and pure pulse/light curve math for Latex Firefly. */
public enum FireflyGlowMode {
    BLINK(0, "blink"),
    STEADY(1, "steady"),
    OFF(2, "off");

    public static final int STEADY_LIGHT_LEVEL = 12;
    public static final int BLINK_PERIOD_TICKS = 60;
    public static final int BLINK_LIT_TICKS = 24;

    private static final float LOW = 0.10F;
    private static final float MEDIUM = 0.36F;
    private static final float HIGH = 0.72F;

    private final int id;
    private final String key;

    FireflyGlowMode(int id, String key) {
        this.id = id;
        this.key = key;
    }

    public int id() {
        return id;
    }

    public String key() {
        return key;
    }

    public FireflyGlowMode next() {
        return switch (this) {
            case BLINK -> STEADY;
            case STEADY -> OFF;
            case OFF -> BLINK;
        };
    }

    public static FireflyGlowMode fromId(int id) {
        return switch (id) {
            case 1 -> STEADY;
            case 2 -> OFF;
            default -> BLINK;
        };
    }

    public static int phase(long gameTime, int actorId) {
        return Math.floorMod(Math.floorMod(gameTime, BLINK_PERIOD_TICKS) + actorId * 17L, BLINK_PERIOD_TICKS);
    }

    /** Smooth visual emissive intensity in [0, 1] for rendering body bioluminescence. */
    public static float computeGlowIntensity(FireflyGlowMode mode, float timeTicks, int phaseOffset) {
        if (mode == null || mode == OFF) {
            return 0.0F;
        }
        if (mode == STEADY) {
            return 1.0F;
        }
        float phase = (timeTicks + phaseOffset) % BLINK_PERIOD_TICKS;
        if (phase < 0.0F) {
            phase += BLINK_PERIOD_TICKS;
        }
        if (phase >= BLINK_LIT_TICKS) {
            return 0.0F;
        }
        float wave = Mth.sin((phase / (float) BLINK_LIT_TICKS) * Mth.PI);
        return Mth.clamp(wave * wave, 0.0F, 1.0F);
    }

    // Interpolate between server light changes. A delayed packet must not leave
    // an illuminated firefly dark or start a second pulse from an old sample.
    public float sampleIntensity(int phase, float elapsed) {
        if (this != BLINK) return this == STEADY ? 1.0F : 0.0F;
        float predicted = computeGlowIntensity(this, Math.min(phase + elapsed, BLINK_LIT_TICKS), 0);
        int light = computeDynamicLightLevel(this, phase, 0);
        return switch (light) {
            case 12 -> Math.max(HIGH, predicted);
            case 8 -> Mth.clamp(predicted, MEDIUM, HIGH);
            case 4 -> Mth.clamp(predicted, LOW, MEDIUM);
            default -> Math.min(LOW, predicted);
        };
    }

    /** Quantized LightBlock level (0, 4, 8, 12) synced to the visual glow pulse. */
    public static int computeDynamicLightLevel(FireflyGlowMode mode, long gameTime, int phaseOffset) {
        if (mode == null || mode == OFF) {
            return 0;
        }
        if (mode == STEADY) {
            return STEADY_LIGHT_LEVEL;
        }
        float intensity = computeGlowIntensity(mode, (float) Math.floorMod(gameTime, BLINK_PERIOD_TICKS), phaseOffset);
        if (intensity >= HIGH) return 12;
        if (intensity >= MEDIUM) return 8;
        if (intensity >= LOW) return 4;
        return 0;
    }
}
