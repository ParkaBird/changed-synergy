package net.parkabird.changedsynergy.ai;

import java.util.EnumSet;
import net.ltxprogrammer.changed.Changed;
import net.ltxprogrammer.changed.ability.GrabEntityAbility;
import net.ltxprogrammer.changed.ability.GrabEntityAbilityInstance;
import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.Emote;
import net.ltxprogrammer.changed.init.ChangedAbilities;
import net.ltxprogrammer.changed.network.packet.GrabEntityPacket;
import net.ltxprogrammer.changed.network.packet.GrabEntityPacket.GrabType;
import net.parkabird.changedsynergy.dialogue.NpcDialogue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

/**
 * A bonded creature intercepts a hostile arm-grab, strikes the actual grabber,
 * and leaves that grabber as its combat target after the owner is released.
 */
public final class BondedOwnerGrabRescueGoal extends Goal {
    private static final long OWNER_DEFENSE_TICKS = 600L;
    private static final long REGRAB_BLOCK_TICKS = 100L;
    private static final double RESCUE_SPEED = 1.0D;
    private static final double ATTACK_REACH_SQR = 2.75D * 2.75D;

    private final ChangedEntity pet;
    private final CompanionFollowNavigation followNavigation;
    private ServerPlayer owner;
    private LivingEntity grabberEntity;
    private GrabEntityAbilityInstance grabAbility;
    private boolean pillarRescue;
    private int repathTicks;

    public BondedOwnerGrabRescueGoal(ChangedEntity pet) {
        this.pet = pet;
        this.followNavigation = new CompanionFollowNavigation(pet);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        owner = LatexSocialMemory.getPetOwner(pet);
        GrabContext context = findHostileGrab(owner);
        if (context != null && canDefendAgainst(pet, owner, context.grabber())) {
            grabberEntity = context.grabber();
            grabAbility = context.ability();
            pillarRescue = false;
            if (!BondedOwnerDefenseGoal.allowsConfiguredDefense(
                            pet, owner, grabberEntity)) {
                clearState();
                return false;
            }
            LatexSocialMemory.authorizePetDefense(
                    pet, grabberEntity, OWNER_DEFENSE_TICKS);
            return true;
        }
        if (canRescueFromPillar(owner)) {
            grabberEntity = null;
            grabAbility = null;
            pillarRescue = true;
            return true;
        }
        clearState();
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        if (pillarRescue) {
            return canRescueFromPillar(owner);
        }
        GrabContext context = findHostileGrab(owner);
        if (context == null || context.grabber() != grabberEntity
                || !canDefendAgainst(pet, owner, grabberEntity)) {
            return false;
        }
        if (!BondedOwnerDefenseGoal.allowsConfiguredDefense(
                        pet, owner, grabberEntity)) {
            return false;
        }
        grabAbility = context.ability();
        return true;
    }

    @Override
    public void start() {
        repathTicks = 0;
        followNavigation.reset();
        if (pillarRescue) {
            pet.setTarget(null);
            NpcDialogue.emoteOnly(pet, Emote.STARTLED);
            return;
        }
        pet.setTarget(grabberEntity);
        NpcDialogue.emoteOnly(pet, Emote.ANGRY);
    }

    @Override
    public void tick() {
        if (!canContinueToUse()) {
            return;
        }

        if (pillarRescue) {
            pet.getLookControl().setLookAt(owner, 30.0F, 30.0F);
            if (pet.getBoundingBox().inflate(0.8D).intersects(owner.getBoundingBox())
                    || pet.distanceToSqr(owner) <= ATTACK_REACH_SQR) {
                pet.getNavigation().stop();
                pet.swing(InteractionHand.MAIN_HAND);
                WhiteLatexPillarGrabService.rescueByCompanion(owner, pet);
                NpcDialogue.emoteOnly(pet, Emote.HEART);
                return;
            }
            followNavigation.tickProgress(true);
            if (--repathTicks <= 0) {
                repathTicks = 5;
                followNavigation.moveToward(owner, RESCUE_SPEED);
            }
            return;
        }

        pet.setTarget(grabberEntity);
        pet.getLookControl().setLookAt(grabberEntity, 30.0F, 30.0F);
        if (pet.getBoundingBox().inflate(0.8D).intersects(grabberEntity.getBoundingBox())
                || pet.distanceToSqr(grabberEntity) <= ATTACK_REACH_SQR) {
            pet.getNavigation().stop();
            pet.swing(InteractionHand.MAIN_HAND);
            pet.doHurtTarget(grabberEntity);
            releaseOwner();
            return;
        }

        followNavigation.tickProgress(true);
        if (--repathTicks <= 0) {
            repathTicks = 5;
            followNavigation.moveToward(grabberEntity, RESCUE_SPEED);
        }
    }

    @Override
    public void stop() {
        pet.getNavigation().stop();
        followNavigation.reset();
        if (!pillarRescue) {
            if (canDefendAgainst(pet, owner, grabberEntity)
                    && BondedOwnerDefenseGoal.allowsConfiguredDefense(pet, owner, grabberEntity)) {
                // The rescue ends the hold, not the fight.
                pet.setTarget(grabberEntity);
            } else if (grabberEntity != null) {
                LatexSocialMemory.clearRejectedFollowingTarget(pet, grabberEntity);
            }
        }
        clearState();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean isInterruptable() {
        return false;
    }

    /** Alerts every loaded bond whose current function-wheel policy permits combat. */
    public static void alertBondedCreatures(
            ServerPlayer owner,
            LivingEntity attacker) {
        if (owner == null || attacker == null || !owner.isAlive()) {
            return;
        }
        for (ChangedEntity pet : LatexSocialMemory.loadedBondedCreatures(owner)) {
            if (!canDefendAgainst(pet, owner, attacker)
                    || !BondedOwnerDefenseGoal.allowsConfiguredDefense(
                            pet, owner, attacker)) {
                continue;
            }
            LatexSocialMemory.authorizePetDefense(
                    pet, attacker, OWNER_DEFENSE_TICKS);
            pet.setTarget(attacker);
        }
    }

    public static boolean canDefendAgainst(
            ChangedEntity pet,
            ServerPlayer owner,
            LivingEntity attacker) {
        if (pet == null || owner == null || attacker == null
                || !BondedOwnerDefenseGoal.canProtectOwner(pet, owner)
                || !pet.isAlive() || !owner.isAlive() || !attacker.isAlive()
                || attacker == owner || attacker == pet
                || pet.level() != attacker.level()) {
            return false;
        }
        if (attacker instanceof Player player
                && (player.isCreative() || player.isSpectator()
                        || !owner.canHarmPlayer(player))) {
            return false;
        }
        if (attacker instanceof ChangedEntity other
                && (LatexSocialMemory.isBonded(other, owner)
                        || LatexSocialMemory.isPetOwner(other, owner)
                        || LatexSocialMemory.hasSamePetOwner(pet, other)
                        || LatexCreatureCombatRules.areCompatriots(pet, other)
                                && !BondedOwnerDefenseGoal.hasRecentConflict(pet, owner, other))) {
            return false;
        }
        return true;
    }

    private GrabContext findHostileGrab(ServerPlayer player) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return null;
        }
        IAbstractChangedEntity abstraction = GrabEntityAbility.getGrabber(player);
        if (abstraction == null) {
            return null;
        }
        LivingEntity currentGrabber = abstraction.getEntity();
        GrabEntityAbilityInstance ability = abstraction
                .getAbilityInstanceSafe(ChangedAbilities.GRAB_ENTITY_ABILITY.get())
                .orElse(null);
        if (currentGrabber == null || ability == null
                || ability.grabbedEntity != player || ability.suited
                || isFriendlyGrab(player, currentGrabber, ability)) {
            return null;
        }
        return new GrabContext(currentGrabber, ability);
    }

    /** A player's transport hold is not an attack; scripted safe holds stay safe. */
    public static boolean isFriendlyGrab(ServerPlayer player, LivingEntity grabber,
            GrabEntityAbilityInstance ability) {
        if (CreatureGrabService.isSafeGrab(ability)) return true;
        boolean attacking = ability.attackDown || player.getLastHurtByMob() == grabber
                && player.tickCount - player.getLastHurtByMobTimestamp() < 100;
        if (grabber instanceof ChangedEntity changed) {
            return LatexSocialMemory.isFriendlyArmHoldTarget(changed, player)
                    || !attacking && !LatexSocialMemory.isProvoked(changed, player)
                            && CreaturePersonality.hasTrustedRelationship(changed, player);
        }
        return grabber instanceof Player && !attacking;
    }

    private void releaseOwner() {
        if (owner == null || grabberEntity == null || grabAbility == null
                || grabAbility.grabbedEntity != owner || grabAbility.suited) {
            return;
        }
        if (grabberEntity instanceof ChangedEntity changedGrabber) {
            LatexSocialMemory.blockGrabAgainst(
                    changedGrabber, owner, REGRAB_BLOCK_TICKS);
            LatexSocialMemory.endSecondaryGrab(changedGrabber, owner);
        }
        grabAbility.attackDown = false;
        grabAbility.useDown = false;
        grabAbility.releaseEntity(false);
        Changed.PACKET_HANDLER.send(
                PacketDistributor.TRACKING_ENTITY.with(() -> grabberEntity),
                new GrabEntityPacket(grabberEntity, owner, GrabType.RELEASE));
    }

    private boolean canRescueFromPillar(ServerPlayer player) {
        return player != null
                && player.isAlive()
                && !player.isSpectator()
                && pet.isAlive()
                && pet.level() == player.level()
                && BondedOwnerDefenseGoal.canProtectOwner(pet, player)
                && WhiteLatexPillarGrabService.isGrabbed(player);
    }

    private void clearState() {
        owner = null;
        grabberEntity = null;
        grabAbility = null;
        pillarRescue = false;
        repathTicks = 0;
    }

    private record GrabContext(
            LivingEntity grabber,
            GrabEntityAbilityInstance ability) {
    }
}
