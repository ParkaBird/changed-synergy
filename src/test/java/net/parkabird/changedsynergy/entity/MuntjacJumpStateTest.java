package net.parkabird.changedsynergy.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MuntjacJumpStateTest {
    @Test
    void continuesChargingUntilJumpReleaseEvenAfterSneakReleaseSemantics() {
        MuntjacJumpState state = new MuntjacJumpState();
        state.bind(new Object());

        // Start charge while crouching and grounded
        state.input(true, 10, true);
        assertTrue(state.holding());
        assertTrue(state.pressed());

        // Tick past HOLD_TICKS; server no longer cancels charge when shift is released
        for (int t = 11; t <= 16; t++) {
            state.tick(t, true);
        }
        assertTrue(state.holding());
        assertTrue(state.charging());
        assertTrue(state.charge(16) > 0.0F);

        // Releasing jump finishes charge and releases boost
        float power = state.input(false, 17, true);
        assertTrue(power > 0.0F);
        assertFalse(state.holding());
        assertFalse(state.charging());
    }
}
