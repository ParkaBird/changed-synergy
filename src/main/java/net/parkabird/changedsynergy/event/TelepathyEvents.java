package net.parkabird.changedsynergy.event;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.ltxprogrammer.changed.entity.variant.TransfurVariantInstance;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.ltxprogrammer.changed.process.TransfurEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.ai.TelepathyService;
import net.parkabird.changedsynergy.compat.ChangedAddonCompat;

/** Tracks the player's permanent familiarity with telepathic latex speech. */
@Mod.EventBusSubscriber(
        modid = ChangedSynergyMod.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TelepathyEvents {
    private static final Set<UUID> PENDING_CONSCIOUSNESS_CHECK = ConcurrentHashMap.newKeySet();

    private TelepathyEvents() {
    }

    @SubscribeEvent
    public static void onNewlyTransfurred(
            TransfurEvents.NewlyTransfurredEntityEvent event) {
        if (!(event.entity.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        TransfurVariantInstance<?> instance = event.entity.getTransfurVariantInstance();
        if (instance == null
                || !TelepathyService.isEligibleTransfur(
                        true, instance.isTemporaryFromSuit(), instance.willSurviveTransfur)) {
            PENDING_CONSCIOUSNESS_CHECK.remove(player.getUUID());
            return;
        }
        if (ChangedAddonCompat.isConsciousnessMinigameActive(player)) {
            // Wait until Changed Addon Plus's consciousness minigame resolves before counting.
            PENDING_CONSCIOUSNESS_CHECK.add(player.getUUID());
            return;
        }
        PENDING_CONSCIOUSNESS_CHECK.remove(player.getUUID());
        TelepathyService.recordCompletedTransfur(player, instance);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || !(event.player instanceof ServerPlayer player)
                || !PENDING_CONSCIOUSNESS_CHECK.contains(player.getUUID())) {
            return;
        }
        if (!player.isAlive()) {
            PENDING_CONSCIOUSNESS_CHECK.remove(player.getUUID());
            return;
        }
        if (ChangedAddonCompat.isConsciousnessMinigameActive(player)) {
            return;
        }
        PENDING_CONSCIOUSNESS_CHECK.remove(player.getUUID());
        TransfurVariantInstance<?> instance = ProcessTransfur.getPlayerTransfurVariant(player);
        if (instance != null
                && TelepathyService.isEligibleTransfur(
                        true, instance.isTemporaryFromSuit(), instance.willSurviveTransfur)) {
            TelepathyService.recordCompletedTransfur(player, instance);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PENDING_CONSCIOUSNESS_CHECK.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TelepathyService.restoreAdvancement(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING_CONSCIOUSNESS_CHECK.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING_CONSCIOUSNESS_CHECK.clear();
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer original
                && event.getEntity() instanceof ServerPlayer clone) {
            PENDING_CONSCIOUSNESS_CHECK.remove(original.getUUID());
            TelepathyService.copyPlayerData(original, clone);
        }
    }
}
