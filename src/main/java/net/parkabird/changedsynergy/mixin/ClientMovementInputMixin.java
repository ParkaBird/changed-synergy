package net.parkabird.changedsynergy.mixin;

import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import net.parkabird.changedsynergy.client.HypnosisQteClientState;
import net.parkabird.changedsynergy.client.TakeoverClientState;
import net.parkabird.changedsynergy.client.WhiteLatexPillarGrabClientState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Suppresses local movement input while hypnosis QTE, takeover, or White Latex Pillar locks player locomotion. */
@Mixin(KeyboardInput.class)
public abstract class ClientMovementInputMixin {
    @Inject(
            method = {"tick", "m_214106_"},
            at = @At("TAIL"),
            require = 1,
            remap = false)
    private void changedSynergy$consumeLockedMovementInput(
            boolean slowDown,
            float sneakSpeedMultiplier,
            CallbackInfo callback) {
        boolean takeoverLocked = TakeoverClientState.movementLocked();
        boolean hypnosisLocked = HypnosisQteClientState.isControlLocked();
        boolean pillarLocked = WhiteLatexPillarGrabClientState.active();
        if (!takeoverLocked && !hypnosisLocked && !pillarLocked) {
            return;
        }
        Input input = (Input) (Object) this;
        input.leftImpulse = 0.0F;
        input.forwardImpulse = 0.0F;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        if (takeoverLocked || pillarLocked) {
            input.shiftKeyDown = false;
        }
    }
}
