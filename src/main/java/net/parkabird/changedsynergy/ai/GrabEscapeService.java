package net.parkabird.changedsynergy.ai;

import net.ltxprogrammer.changed.ability.AbstractAbility;
import net.ltxprogrammer.changed.ability.GrabEntityAbilityInstance;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.LivingEntityDataExtension;
import net.ltxprogrammer.changed.init.ChangedAbilities;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Player escape must not depend on an NPC's current AI goal owning its idle tick. */
@Mod.EventBusSubscriber(modid = "changed_synergy")
public final class GrabEscapeService {
    private GrabEscapeService() {}

    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent event) {
        var carrier = event.getEntity();
        if (!(carrier instanceof ChangedEntity || carrier instanceof Player)) return;
        var grab = carrier instanceof net.parkabird.changedsynergy.entity.LatexEagleOwl owl
                ? CreatureGrabService.ability(owl)
                : AbstractAbility.getAbilityInstance(carrier, ChangedAbilities.GRAB_ENTITY_ABILITY.get());
        if (grab == null) return;
        // Dynamically registered or scripted grabs may not be ticked on the client by ChangedAddon
        // (e.g. when Addon is absent or the entity did not roll canUseGrab). Tick idle once per client
        // tick so noPhysics, rotation/position sync, and grab animation stay aligned with vanilla grabs.
        if (carrier instanceof ChangedEntity && carrier.level().isClientSide() && grab.grabbedEntity != null
                && (CreatureGrabService.isScriptedHold(grab)
                        || !net.parkabird.changedsynergy.compat.ChangedAddonCompat.isLoaded())) {
            ((GrabAbilityTick) grab).changedSynergy$tickHoldIfNeeded();
        }
        tick(grab);
    }

    public static void tick(GrabEntityAbilityInstance grab) {
        var carrier = grab.entity.getEntity();
        var held = grab.grabbedEntity;
        // Scripted abilities can be registered without an idle goal. A consumed target may
        // already be absent when RELEASE reaches a tracking client, so check both sides.
        if (held != null && !(held instanceof Player)
                && (held.isRemoved() || !held.isAlive() || held.level() != carrier.level())) {
            grab.releaseEntity(false);
            return;
        }
        var player = PlayerHugService.escapePlayer(grab);
        if (player == null || !player.isAlive() || player.isRemoved() || player.isSpectator()
                || !carrier.isAlive() || carrier.isRemoved() || player.level() != carrier.level()
                || grab.suited && grab.grabbedHasControl || TakeoverService.active(player)
                || carrier.getPersistentData().getBoolean("SynergyTakeoverClient")
                || (carrier.level().isClientSide()
                        ? net.parkabird.changedsynergy.network.FriendlySocialHugState.isLocked(carrier.getId(), player.getId())
                        : net.parkabird.changedsynergy.npc.StigerTailorService.isLockedHold(grab))) return;
        if (!grab.suited) grab.grabbedHasControl = false;
        if (player instanceof LivingEntityDataExtension extension) {
            var linked = extension.getGrabbedBy();
            if (linked != null && linked != carrier) {
                var previous = AbstractAbility.getAbilityInstance(linked, ChangedAbilities.GRAB_ENTITY_ABILITY.get());
                if (previous != null && PlayerHugService.escapePlayer(previous) == player) return;
            }
            if (linked != carrier) extension.setGrabbedBy(carrier);
        }
        grab.handleEscape();
        if (!carrier.level().isClientSide() && grab.grabStrength <= 0) grab.releaseEntity(true);
    }
}
