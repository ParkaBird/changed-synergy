package net.parkabird.changedsynergy.ai;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.Changed;
import net.ltxprogrammer.changed.ability.GrabEntityAbilityInstance;
import net.ltxprogrammer.changed.data.AccessorySlots;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.LivingEntityDataExtension;
import net.ltxprogrammer.changed.entity.animation.StunAnimationParameters;
import net.ltxprogrammer.changed.init.ChangedAbilities;
import net.ltxprogrammer.changed.init.ChangedAccessorySlots;
import net.ltxprogrammer.changed.init.ChangedAnimationEvents;
import net.ltxprogrammer.changed.init.ChangedDamageSources;
import net.ltxprogrammer.changed.init.ChangedEffects;
import net.ltxprogrammer.changed.init.ChangedSounds;
import net.ltxprogrammer.changed.network.packet.GrabEntityPacket;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.compat.TrueTransfurPvpGuard;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.item.BreakawayBandItem;
import net.parkabird.changedsynergy.network.BreakawayBandPacket;
import net.parkabird.changedsynergy.network.ChangedSynergyNetwork;

@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class BreakawayBandService {
    static final int CHARGE_TICKS = 46;
    private static final Map<ServerPlayer, Hold> ACTIVE = new HashMap<>();
    private static int sequence;

    private BreakawayBandService() {}

    private static final class Hold {
        final int token = ++sequence;
        final ItemStack band;
        final LivingEntity controller;
        final GrabEntityAbilityInstance grab;
        @Nullable UUID session;
        long due = -1;
        boolean controllerDamageAllowed;

        Hold(ItemStack band, LivingEntity controller, GrabEntityAbilityInstance grab) {
            this.band = band;
            this.controller = controller;
            this.grab = grab;
        }

        boolean matches(ItemStack stack, LivingEntity actor, GrabEntityAbilityInstance ability, @Nullable UUID id) {
            if (stack != band || actor != controller || ability != grab) return false;
            // suitEntity promotes the same grab in place. A release, even within the
            // same server tick, invalidates it through released() below.
            if (session == null) session = id;
            return java.util.Objects.equals(session, id);
        }
    }

    private static ItemStack equipped(ServerPlayer player) {
        return AccessorySlots.getForEntity(player)
                .flatMap(slots -> slots.getItem(ChangedAccessorySlots.HANDS.get())).orElse(ItemStack.EMPTY);
    }

    @Nullable
    private static Hold current(ServerPlayer player, @Nullable Hold prior) {
        if (!player.isAlive() || player.isSpectator() || player.isRemoved()
                || !(player instanceof LivingEntityDataExtension ext)) return null;
        var actor = ext.getGrabbedBy();
        if (actor == null || actor == player || actor.level() != player.level()
                || !actor.isAlive() || actor.isRemoved()) return null;
        var stack = equipped(player);
        if (!stack.is(ChangedSynergyItems.BREAKAWAY_BAND.get())) return null;

        GrabEntityAbilityInstance grab;
        UUID session = null;
        if (actor instanceof ChangedEntity mob) {
            grab = CreatureGrabService.ability(mob);
            if (grab == null || grab.grabbedEntity != player) return null;
            if (TakeoverService.active(player)) {
                session = InstinctConfinementService.active(player)
                        ? InstinctConfinementService.hostileSession(player, mob)
                        : TakeoverService.hostileSession(player, mob);
                if (session == null || !grab.suited) return null;
            } else {
                if (grab.suited || grab.grabbedHasControl || LatexSocialMemory.isFriendlySuitActive(mob, player)
                        || LatexSocialMemory.isFriendlyArmHoldTarget(mob, player)
                        || PlayfulFriendTransfurGoal.active(mob, player) || CreatureGrabService.isScriptedHold(grab))
                    return null;
                // Addon also sets safe mode during an involuntary secondary transfur.
                if (!LatexSocialMemory.isSecondaryGrabActive(mob, player)
                        && BondedOwnerGrabRescueGoal.isFriendlyGrab(player, mob, grab)) return null;
            }
        } else if (actor instanceof ServerPlayer other && !TakeoverService.active(player)) {
            // A stale link may survive the grabber losing their form for part of a tick.
            var variant = ProcessTransfur.getPlayerTransfurVariant(other);
            if (variant == null || other.isSpectator()) return null;
            grab = variant.getAbilityInstance(ChangedAbilities.GRAB_ENTITY_ABILITY.get());
            if (grab == null || grab.grabbedEntity != player || grab.grabbedHasControl
                    || CreatureGrabService.isSafeGrab(grab)) return null;
        } else return null;
        boolean sameGrab = prior != null && prior.matches(stack, actor, grab, session);
        // A suit can only inherit an already running charge. This also rejects a grab
        // keypress that reaches the server after promotion but before the next tick.
        if (grab.suited) return sameGrab && prior.due >= 0 ? prior : null;
        return sameGrab ? prior : new Hold(stack, actor, grab);
    }

    private static void sync(ServerPlayer player, int token, boolean sound, boolean broadcast) {
        var packet = new BreakawayBandPacket(player.getId(), token, sound);
        if (broadcast) ChangedSynergyNetwork.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet);
        else ChangedSynergyNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    private static void cancel(ServerPlayer player) {
        Hold old = ACTIVE.remove(player);
        if (old != null) sync(player, 0, false, old.due >= 0);
    }

    public static void released(ServerPlayer player, GrabEntityAbilityInstance grab) {
        Hold old = ACTIVE.get(player);
        if (old != null && old.grab == grab) cancel(player);
    }

    public static void trigger(ServerPlayer player, int token) {
        Hold hold = ACTIVE.get(player);
        if (hold == null || hold.token != token || hold.due >= 0) return;
        if (current(player, hold) != hold) {
            cancel(player);
            return;
        }
        // A protected opponent must stay protected even if permissions change mid-charge.
        hold.controllerDamageAllowed = mayShock(player, hold.controller);
        hold.due = player.server.overworld().getGameTime() + CHARGE_TICKS;
        sync(player, hold.token, true, true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        long now = event.getServer().overworld().getGameTime();
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            Hold old = ACTIVE.get(player);
            Hold hold = current(player, old);
            if (old != hold) {
                cancel(player);
                if (hold != null) {
                    ACTIVE.put(player, hold);
                    sync(player, hold.token, false, false);
                }
            } else if (hold != null && hold.due >= 0 && now >= hold.due) {
                cancel(player);
                discharge(player, hold);
            }
        }
    }

    private static boolean release(ServerPlayer player, Hold hold) {
        if (hold.controller instanceof ChangedEntity mob) {
            if (hold.session != null) {
                if (InstinctConfinementService.active(player))
                    return hold.session.equals(InstinctConfinementService.hostileSession(player, mob))
                            && InstinctConfinementService.release(player);
                return TakeoverService.breakAway(player, mob, hold.session);
            }
            LatexSocialMemory.endSecondaryGrab(mob, player);
            return CreatureGrabService.releaseHold(mob, player, hold.grab, true, true);
        }
        // A direct PvP grab is owned by the player's ability, not the rendered latex body.
        boolean suited = hold.grab.suited;
        hold.grab.releaseEntity(false);
        if (hold.grab.grabbedEntity != null) return false;
        if (suited) TrueTransfurCompat.clearTemporarySuit(player);
        var packet = new GrabEntityPacket(hold.controller, player, GrabEntityPacket.GrabType.RELEASE);
        Changed.PACKET_HANDLER.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> hold.controller), packet);
        return true;
    }

    private static boolean mayShock(ServerPlayer player, LivingEntity controller) {
        if (controller instanceof ServerPlayer other)
            return player.server.isPvpAllowed() && player.canHarmPlayer(other);
        if (!TrueTransfurPvpGuard.allows(player, controller)) return false;
        if (controller instanceof ChangedEntity mob) {
            var owner = TrueTransfurCompat.bodyOwner(mob);
            if (owner != null) return owner != player && player.server.isPvpAllowed() && player.canHarmPlayer(owner);
            if (TrueTransfurCompat.isInstinctBody(mob)) return false;
        }
        return true;
    }

    private static void discharge(ServerPlayer player, Hold hold) {
        boolean damageController = hold.controllerDamageAllowed && mayShock(player, hold.controller);
        float health = player.getHealth();
        if (!release(player, hold)) return;
        // Separating a temporary suit can restore the underlying body's saved health.
        // Never let that erase a lethal risk that existed at the instant of discharge.
        if (player.getHealth() > health) player.setHealth(health);
        // Restore the real bodies before damage. Otherwise lethal hits cause an
        // emergency wake-up and the wearer escapes without paying the cost.
        BreakawayBandItem.discharge(hold.band);
        if (hold.controller instanceof ChangedEntity mob) LatexSocialMemory.blockGrabAgainst(mob, player, 60);
        ChangedSounds.broadcastSound(player, ChangedSounds.TSC_WEAPON_SHOCK, 1, 1);
        if (damageController) shock(hold.controller);
        shock(player);
    }

    private static void shock(LivingEntity victim) {
        victim.hurt(ChangedDamageSources.ELECTROCUTION.source(victim.level().registryAccess()), 4.0F);
        if (!victim.isAlive()) return;
        victim.addEffect(new MobEffectInstance(ChangedEffects.SHOCK.get(), 3, 0, false, false, true));
        ChangedAnimationEvents.broadcastEntityAnimation(victim, ChangedAnimationEvents.SHOCK_STUN.get(),
                StunAnimationParameters.INSTANCE);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) cancel(player);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer player) cancel(player);
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) {
        ACTIVE.clear();
    }
}
