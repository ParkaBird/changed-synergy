package net.parkabird.changedsynergy.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.parkabird.changedsynergy.client.BreakawayBandClient;
import net.parkabird.changedsynergy.client.HypnosisQteClientState;
import net.parkabird.changedsynergy.client.TakeoverClientState;
import net.parkabird.changedsynergy.client.WhiteLatexPillarGrabClientState;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Intercepts mouse look and button events during hypnosis QTE and takeover states. */
@Mixin(MouseHandler.class)
public abstract class ClientMouseInputMixin {
    @Inject(
            method = {"turnPlayer", "m_91523_"},
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false)
    private void changedSynergy$lockHypnotizedView(CallbackInfo callback) {
        if (HypnosisQteClientState.isViewFrozen()) {
            callback.cancel();
        }
    }

    /**
     * Rejects gameplay mouse button events before vanilla or firearm mods (e.g. TACZ)
     * can queue them, while keeping GUI screen clicks functional.
     */
    @Inject(
            method = {"onPress", "m_91530_"},
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false)
    private void changedSynergy$handleLockedMouseButton(
            long window,
            int button,
            int action,
            int modifiers,
            CallbackInfo callback) {
        Minecraft mc = Minecraft.getInstance();
        if (window != mc.getWindow().getWindow()) {
            return;
        }
        if (mc.screen == null
                && HypnosisQteClientState.isControlLocked()
                && (button == 0
                        || button == 1
                        || mc.options.keyAttack.matchesMouse(button)
                        || mc.options.keyUse.matchesMouse(button))) {
            callback.cancel();
            return;
        }
        if (mc.screen == null && WhiteLatexPillarGrabClientState.handleMousePress(button, action)) {
            callback.cancel();
            return;
        }
        if (mc.screen == null && BreakawayBandClient.handle(-1, -1, button, action)) {
            callback.cancel();
            return;
        }
        if (action == GLFW.GLFW_PRESS) {
            // Forge's cancellable mouse-pre event owns opening the shared
            // wheel; allow this one input to reach that event first.
            if (TakeoverClientState.canOpen()
                    && TakeoverClientState.isSharedWheelInput(-1, -1, button)) {
                return;
            }
            TakeoverClientState.press(-1, -1, button);
        }
        if (!TakeoverClientState.active() || mc.screen != null) {
            return;
        }
        if (!TakeoverClientState.movementLocked()) {
            for (var key : TakeoverClientState.movementKeys()) {
                if (key.matchesMouse(button)) {
                    return;
                }
            }
            if (mc.options.keyJump.matchesMouse(button)
                    || mc.options.keyShift.matchesMouse(button)
                    || mc.options.keySprint.matchesMouse(button)) {
                return;
            }
            if (mc.options.keyUse.matchesMouse(button)
                    && TakeoverClientState.allowsCurrentBedUse()) {
                return;
            }
        }
        callback.cancel();
    }
}
