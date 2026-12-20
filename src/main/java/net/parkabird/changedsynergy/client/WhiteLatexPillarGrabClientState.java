package net.parkabird.changedsynergy.client;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.network.ChangedSynergyNetwork;
import net.parkabird.changedsynergy.network.WhiteLatexPillarGrabInputPacket;
import net.parkabird.changedsynergy.network.WhiteLatexPillarGrabStatePacket;
import org.lwjgl.glfw.GLFW;

/** Client mirror and local input router for White Latex Pillar restraint grabs. */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID, value = Dist.CLIENT)
public final class WhiteLatexPillarGrabClientState {
    private static final int STALE_SYNC_TIMEOUT_TICKS = 40;
    @Nullable
    private static WhiteLatexPillarGrabStatePacket current;
    private static int ticksSinceSync;

    private WhiteLatexPillarGrabClientState() {
    }

    public static boolean active() {
        return current != null && current.active();
    }

    @Nullable
    public static WhiteLatexPillarGrabStatePacket current() {
        return active() ? current : null;
    }

    public static void receive(@Nullable WhiteLatexPillarGrabStatePacket packet) {
        if (packet == null || !packet.active()) {
            clear();
            return;
        }
        boolean newSession = current == null || !current.sessionId().equals(packet.sessionId());
        current = packet;
        ticksSinceSync = 0;
        if (newSession) {
            releaseHeldKeys();
        }
    }

    private static void releaseHeldKeys() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options == null) {
            return;
        }
        mc.options.keyUp.setDown(false);
        mc.options.keyDown.setDown(false);
        mc.options.keyLeft.setDown(false);
        mc.options.keyRight.setDown(false);
        mc.options.keyJump.setDown(false);
        mc.options.keyShift.setDown(false);
        mc.options.keySprint.setDown(false);
        mc.options.keyAttack.setDown(false);
        mc.options.keyUse.setDown(false);
    }

    public static void clear() {
        current = null;
        ticksSinceSync = 0;
        GrabQteOverlayRenderer.endPillarGrab();
    }

    /** Captures WASD struggle inputs and suppresses gameplay locomotion/action keys while pinned. */
    public static boolean handleKeyPress(int keyCode, int scanCode, int action) {
        if (!active()) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.options == null) {
            return false;
        }
        int direction = matchDirectionKey(mc, keyCode, scanCode);
        if (direction >= 0) {
            if (action == GLFW.GLFW_PRESS && current != null) {
                ChangedSynergyNetwork.CHANNEL.sendToServer(
                        new WhiteLatexPillarGrabInputPacket(current.sessionId(), direction));
            }
            return true;
        }
        return mc.options.keyJump.matches(keyCode, scanCode)
                || mc.options.keyShift.matches(keyCode, scanCode)
                || mc.options.keySprint.matches(keyCode, scanCode)
                || mc.options.keyAttack.matches(keyCode, scanCode)
                || mc.options.keyUse.matches(keyCode, scanCode)
                || mc.options.keyDrop.matches(keyCode, scanCode)
                || mc.options.keySwapOffhand.matches(keyCode, scanCode);
    }

    /** Suppresses mouse attack/use while pinned, forwarding directional keys if bound to mouse. */
    public static boolean handleMousePress(int button, int action) {
        if (!active()) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.options == null) {
            return false;
        }
        int direction = matchDirectionMouse(mc, button);
        if (direction >= 0) {
            if (action == GLFW.GLFW_PRESS && current != null) {
                ChangedSynergyNetwork.CHANNEL.sendToServer(
                        new WhiteLatexPillarGrabInputPacket(current.sessionId(), direction));
            }
            return true;
        }
        return button == 0
                || button == 1
                || mc.options.keyAttack.matchesMouse(button)
                || mc.options.keyUse.matchesMouse(button)
                || mc.options.keyJump.matchesMouse(button)
                || mc.options.keyShift.matchesMouse(button);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (active() && mc.screen == null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !active()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null
                || mc.level == null
                || !mc.player.isAlive()
                || mc.player.isCreative()
                || mc.player.isSpectator()
                || ++ticksSinceSync > STALE_SYNC_TIMEOUT_TICKS) {
            clear();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static int matchDirectionKey(Minecraft mc, int keyCode, int scanCode) {
        if (mc.options.keyUp.matches(keyCode, scanCode)) return 0;
        if (mc.options.keyDown.matches(keyCode, scanCode)) return 1;
        if (mc.options.keyLeft.matches(keyCode, scanCode)) return 2;
        if (mc.options.keyRight.matches(keyCode, scanCode)) return 3;
        return -1;
    }

    private static int matchDirectionMouse(Minecraft mc, int button) {
        if (mc.options.keyUp.matchesMouse(button)) return 0;
        if (mc.options.keyDown.matchesMouse(button)) return 1;
        if (mc.options.keyLeft.matchesMouse(button)) return 2;
        if (mc.options.keyRight.matchesMouse(button)) return 3;
        return -1;
    }
}
