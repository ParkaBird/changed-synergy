package net.parkabird.changedsynergy.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.ltxprogrammer.changed.ability.AbstractAbility;
import net.ltxprogrammer.changed.ability.KeyReference;
import net.ltxprogrammer.changed.ability.active.GrabEntityAbilityInstance;
import net.ltxprogrammer.changed.init.ChangedAbilities;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.network.GrabQteSyncPacket;
import net.parkabird.changedsynergy.util.KeyReferences;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Applies QTE key sync packets after the corresponding grab packet is ready. */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(
        modid = ChangedSynergyMod.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT)
public final class GrabQteClientState {
    private static final Map<Integer, Pending> PENDING = new HashMap<>();

    private GrabQteClientState() {
    }

    public static void receive(GrabQteSyncPacket packet) {
        Pending pending = new Pending(packet, clientGameTime());
        if (!apply(packet)) {
            PENDING.put(packet.grabberId(), pending);
        } else {
            PENDING.remove(packet.grabberId());
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().level == null) {
            return;
        }
        long now = clientGameTime();
        Iterator<Pending> iterator = PENDING.values().iterator();
        while (iterator.hasNext()) {
            Pending pending = iterator.next();
            if (now - pending.receivedAt() > 40L || apply(pending.packet())) {
                iterator.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        PENDING.clear();
    }

    private static boolean apply(GrabQteSyncPacket packet) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return false;
        }
        Entity source = level.getEntity(packet.grabberId());
        Entity target = level.getEntity(packet.grabbedId());
        if (!(source instanceof LivingEntity grabber)
                || !(target instanceof LivingEntity grabbed)) {
            return false;
        }
        GrabEntityAbilityInstance ability = AbstractAbility.getAbilityInstance(
                grabber, ChangedAbilities.GRAB_ENTITY_ABILITY.get());
        if (ability == null || ability.grabbedEntity != grabbed
                && net.parkabird.changedsynergy.ai.PlayerHugService.escapePlayer(ability) != grabbed) {
            return false;
        }
        KeyReference current = decodeKey(packet.currentKey());
        if (packet.escapeDraws() < 0) return false;
        if (packet.escapeDraws() > 0) {
            ((net.parkabird.changedsynergy.ai.GrabEscapeState)ability)
                    .changedSynergy$restoreEscape(packet.escapeSeed(), packet.escapeDraws());
        }
        // Legacy/local packets without a sequence still wait for the native seed.
        if (current != null && ability.escapeKeyRandom == null) {
            return false;
        }
        ability.currentEscapeKey = current;
        ability.lastEscapeKey = decodeKey(packet.lastKey());
        ability.ticksUnpressed = Math.max(0, packet.ticksUnpressed());
        return true;
    }

    private static KeyReference decodeKey(int ordinal) {
        return KeyReferences.byOrdinal(ordinal);
    }

    private static long clientGameTime() {
        return Minecraft.getInstance().level == null
                ? 0L : Minecraft.getInstance().level.getGameTime();
    }

    private record Pending(GrabQteSyncPacket packet, long receivedAt) {
    }
}
