package net.parkabird.changedsynergy.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.parkabird.changedsynergy.client.AbilityWheelInput;
import net.parkabird.changedsynergy.client.BreakawayBandClient;
import net.parkabird.changedsynergy.client.HypnosisQteClientState;
import net.parkabird.changedsynergy.client.TakeoverClientState;
import net.parkabird.changedsynergy.client.WhiteLatexPillarGrabClientState;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Intercepts gameplay key presses for hypnosis QTE, takeover, and the shared ability wheel. */
@Mixin(KeyboardHandler.class)
public abstract class ClientKeyboardInputMixin {
    @Inject(
            method = {"keyPress", "m_90893_"},
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false)
    private void changedSynergy$handleLockedKeyPress(
            long window,
            int keyCode,
            int scanCode,
            int action,
            int modifiers,
            CallbackInfo callback) {
        Minecraft mc = Minecraft.getInstance();
        if (window != mc.getWindow().getWindow()) {
            return;
        }
        if (mc.screen == null) {
            if (HypnosisQteClientState.handleContestKey(keyCode, scanCode, action)
                    || HypnosisQteClientState.shouldBlockKeyInput(keyCode, scanCode)
                    || WhiteLatexPillarGrabClientState.handleKeyPress(keyCode, scanCode, action)) {
                callback.cancel();
                return;
            }
            if (AbilityWheelInput.ownsPress()
                    && action != GLFW.GLFW_RELEASE
                    && TakeoverClientState.isSharedWheelInput(keyCode, scanCode, -1)) {
                callback.cancel();
                return;
            }
        }
        if (mc.screen == null && BreakawayBandClient.handle(keyCode, scanCode, -1, action)) {
            callback.cancel();
            return;
        }
        if (action == GLFW.GLFW_PRESS) {
            // Let Forge publish the shared radial-wheel key through its normal
            // input event. Canceling here prevented the event subscriber from
            // ever seeing the key on some production clients.
            if (TakeoverClientState.canOpen()
                    && TakeoverClientState.isSharedWheelInput(keyCode, scanCode, -1)) {
                return;
            }
            TakeoverClientState.press(keyCode, scanCode, -1);
        }
        if (TakeoverClientState.blockKey(keyCode, scanCode)) {
            callback.cancel();
        }
    }
}
