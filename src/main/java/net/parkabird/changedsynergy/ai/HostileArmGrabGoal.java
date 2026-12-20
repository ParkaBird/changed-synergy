package net.parkabird.changedsynergy.ai;

import net.ltxprogrammer.changed.Changed;
import net.ltxprogrammer.changed.ability.GrabEntityAbility;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.variant.EntityShape;
import net.ltxprogrammer.changed.init.ChangedSounds;
import net.ltxprogrammer.changed.network.packet.GrabEntityPacket.GrabType;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.event.NpcDispositionEvents;
import net.parkabird.changedsynergy.init.ChangedSynergyGameRules;

/** Contact grabs for existing human combat targets when Addon's grab goals are absent. */
public final class HostileArmGrabGoal extends Goal {
    private final ChangedEntity mob;
    private long retryAt;

    public HostileArmGrabGoal(ChangedEntity mob) {
        this.mob = mob;
    }

    @Override public boolean canUse() {
        if (!(mob.getTarget() instanceof ServerPlayer player) || mob.level().getGameTime() < retryAt
                || mob.getUnderlyingPlayer() != null || mob.isPassenger() || mob.isSleeping()
                || !mob.getBoundingBox().inflate(.35, .1, .35).intersects(player.getBoundingBox())
                || mob.getEntityShape() == EntityShape.FERAL || mob.getSelfVariant() == null
                || !Changed.config.server.isGrabEnabled.get()
                || !ChangedSynergyGameRules.enabled(mob.level(), ChangedSynergyGameRules.NPC_AI)
                || TrueTransfurCompat.isInstinctBody(mob) || HypnosisProfile.isHypnoticCreature(mob)
                || EagleOwlTraits.airborne(mob) || ProcessTransfur.isPlayerTransfurred(player)
                || GrabEntityAbility.getGrabber(player) != null || GrabEntityAbility.getGrabber(mob) != null
                || CreatureCacheGuardService.isDefendingAgainst(mob, player)
                || !LatexSocialMemory.mayInitiateHostileGrab(mob, player)
                || !NpcDispositionEvents.hasHostileDisposition(mob, player) || !mob.hasLineOfSight(player)) return false;
        var grab = CreatureGrabService.ability(mob);
        return grab != null && grab.grabbedEntity == null && !grab.getController().isCoolingDown();
    }

    @Override public boolean canContinueToUse() { return false; }

    @Override public void start() {
        if (!(mob.getTarget() instanceof ServerPlayer player)) return;
        var grab = CreatureGrabService.ability(mob);
        // The shared grabEntity hook already owns the attempt roll and failed-roll cooldown.
        if (grab == null || grab.grabbedEntity != null || !grab.grabEntity(player)) return;
        retryAt = mob.level().getGameTime() + 80;
        mob.getNavigation().stop();
        mob.setTarget(null);
        HuntMemory.seeTarget(mob, player);
        CreatureGrabService.sendGrabPacket(mob, player, GrabType.ARMS);
        ChangedSounds.broadcastSound(mob, ChangedSounds.LATEX_GRAB_ENTITY, 1, 1);
    }
}
