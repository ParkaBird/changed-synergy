package net.parkabird.changedsynergy.client;

import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.compat.ChangedAddonCompat;
import net.parkabird.changedsynergy.network.ChangedSynergyNetwork;
import net.parkabird.changedsynergy.network.PatAnimationControlPacket;
import net.parkabird.changedsynergy.network.PatAnimationSpeedPacket;

/**
 * Drives Synergy's own held pat input and mirrors Addon's pat key only for the
 * shared hand animation. Addon's reaction and wording remain Addon's own.
 */
@Mod.EventBusSubscriber(
        modid = ChangedSynergyMod.MOD_ID,
        value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PatInputClientEvents {
    private static final String ADDON_PAT_KEY = "key.changed_addon.pat_key";
    @Nullable
    private static KeyMapping addonKey;
    private static int activeTarget = -1;
    private static InputSource activeSource;
    private static int reactionTarget = -1;
    private static InputSource reactionSource;
    private static int nextRefresh;

    private PatInputClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            reactionTarget = -1;
            reactionSource = null;
            stop();
            return;
        }
        resolveAddonKey(minecraft);

        InputSource source = SynergyKeyMappings.PAT.isDown()
                ? InputSource.SYNERGY
                : addonKey != null && addonKey.isDown()
                        ? InputSource.ADDON : null;
        if (source == null) {
            reactionTarget = -1;
            reactionSource = null;
        }
        if (source == null
                || minecraft.screen != null
                || !(minecraft.hitResult instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)
                || minecraft.player.distanceToSqr(target) > 36.0D) {
            stop();
            return;
        }

        int targetId = target.getId();
        boolean newStroke = activeTarget != targetId || activeSource != source;
        if (newStroke || minecraft.player.tickCount >= nextRefresh) {
            // A brief ray miss restarts the animation, not the held key's social reaction.
            boolean react = reactionTarget != targetId || reactionSource != source;
            reactionTarget = targetId;
            reactionSource = source;
            activeTarget = targetId;
            activeSource = source;
            nextRefresh = minecraft.player.tickCount + 6;
            ChangedSynergyNetwork.CHANNEL.sendToServer(
                    new PatAnimationControlPacket(
                            targetId,
                            true,
                            react && source == InputSource.SYNERGY));
        }
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null
                || event.getScrollDelta() == 0.0D
                || !PatAnimationClientState.isActive(
                        minecraft.player.getId())) {
            return;
        }
        ChangedSynergyNetwork.CHANNEL.sendToServer(
                new PatAnimationSpeedPacket(event.getScrollDelta()));
        event.setCanceled(true);
    }

    private static void resolveAddonKey(Minecraft minecraft) {
        if (addonKey != null
                || !ModList.get().isLoaded(ChangedAddonCompat.MOD_ID)) {
            return;
        }
        for (KeyMapping mapping : minecraft.options.keyMappings) {
            if (ADDON_PAT_KEY.equals(mapping.getName())) {
                addonKey = mapping;
                return;
            }
        }
    }

    private static void stop() {
        if (activeTarget >= 0 && Minecraft.getInstance().getConnection() != null) {
            ChangedSynergyNetwork.CHANNEL.sendToServer(
                    new PatAnimationControlPacket(
                            activeTarget, false, false));
        }
        activeTarget = -1;
        activeSource = null;
    }

    private enum InputSource {
        SYNERGY,
        ADDON
    }
}
