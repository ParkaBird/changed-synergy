package net.parkabird.changedsynergy.client;

import java.util.HashMap;
import java.util.Map;
import net.ltxprogrammer.changed.init.ChangedKeyMappings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.init.ChangedSynergySoundEvents;
import net.parkabird.changedsynergy.network.BreakawayBandPacket;
import net.parkabird.changedsynergy.network.ChangedSynergyNetwork;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID, value = Dist.CLIENT)
public final class BreakawayBandClient {
    private static final Map<Integer, EntityBoundSoundInstance> SOUNDS = new HashMap<>();
    private static int token;

    private BreakawayBandClient() {}

    public static boolean handle(int key, int scan, int button, int action) {
        if (token == 0 || action == GLFW.GLFW_RELEASE || TakeoverClientState.active()) return false;
        var binding = ChangedKeyMappings.USE_ABILITY;
        if (!(button >= 0 ? binding.matchesMouse(button) : binding.matches(key, scan))) return false;
        if (action == GLFW.GLFW_PRESS)
            ChangedSynergyNetwork.CHANNEL.sendToServer(new BreakawayBandPacket.Trigger(token));
        return true;
    }

    public static void receive(BreakawayBandPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (mc.player.getId() == packet.wearer()) token = packet.token();
        var previous = SOUNDS.remove(packet.wearer());
        if (previous != null) mc.getSoundManager().stop(previous);
        var wearer = mc.level.getEntity(packet.wearer());
        if (packet.charging() && wearer != null) {
            var sound = new EntityBoundSoundInstance(ChangedSynergySoundEvents.BREAKAWAY_BAND_CHARGE.get(),
                    SoundSource.PLAYERS, 1, 1, wearer, mc.level.random.nextLong()) {
                @Override
                public boolean canPlaySound() {
                    // Changed silences the player inside a suit, but the band is still charging.
                    return !wearer.isRemoved() && !isStopped();
                }
            };
            SOUNDS.put(packet.wearer(), sound);
            mc.getSoundManager().play(sound);
        }
    }

    @SubscribeEvent
    public static void removed(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide() || !(event.getEntity() instanceof net.minecraft.world.entity.player.Player))
            return;
        var sound = SOUNDS.remove(event.getEntity().getId());
        if (sound != null) Minecraft.getInstance().getSoundManager().stop(sound);
        if (event.getEntity() == Minecraft.getInstance().player) token = 0;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        token = 0;
        SOUNDS.clear();
    }
}
