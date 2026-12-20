package net.parkabird.changedsynergy.ai;

import java.util.EnumSet;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;

/** Shared movement lifecycle. Each relationship owns its own eligibility and distance settings. */
abstract class PlayerFollowGoal extends Goal {
    private static final double FOLLOW_SPEED = 0.35D;
    protected final ChangedEntity mob;
    protected ServerPlayer player;
    private final double teleportDistanceSqr;
    private final double stuckTeleportDistanceSqr;
    private final CompanionFollowNavigation followNavigation;
    private int repathTicks;
    private int teleportRetryTicks;
    private float oldWaterCost;
    private float oldDangerFire;
    private float oldDamageFire;
    private float oldLava;
    private float oldDamageOther;

    PlayerFollowGoal(ChangedEntity mob, double teleportDistance, double stuckDistance) {
        this.mob = mob;
        teleportDistanceSqr = teleportDistance * teleportDistance;
        stuckTeleportDistanceSqr = stuckDistance * stuckDistance;
        followNavigation = new CompanionFollowNavigation(mob);
        setFlags(EnumSet.of(Flag.MOVE));
    }

    abstract double startDistance(ServerPlayer leader);
    abstract double stopDistance(ServerPlayer leader);

    protected final boolean canWalkWith(ServerPlayer leader) {
        if (leader == null || !leader.isAlive() || leader.isSpectator() || leader.level() != mob.level()
                || !mob.isAlive() || mob.isNoAi() || mob.isPassenger() || mob.isLeashed() || mob.getTarget() != null
                || !StructureResidentGoal.mayFollow(mob, leader) || SocialAudienceGoal.isActive(mob)
                || CreaturePeerInteractionService.active(mob) || PlayerOutpostService.assigned(mob)
                || CreatureGrabService.isGrabberBusy(mob) || HypnosisQteService.getActiveVictim(mob) != null) return false;
        var body = TrueTransfurCompat.interactionBody(leader);
        return body != null && body.isAlive() && !body.isRemoved() && body.level() == mob.level()
                && (body != leader || !TrueTransfurCompat.isInstinctShell(leader));
    }

    @Override
    public void start() {
        if (CreatureSettlementService.hasCargo(mob)) CreatureSettlementService.dropCargo(mob);
        repathTicks = 0;
        teleportRetryTicks = 0;
        oldWaterCost = mob.getPathfindingMalus(BlockPathTypes.WATER);
        oldDangerFire = mob.getPathfindingMalus(BlockPathTypes.DANGER_FIRE);
        oldDamageFire = mob.getPathfindingMalus(BlockPathTypes.DAMAGE_FIRE);
        oldLava = mob.getPathfindingMalus(BlockPathTypes.LAVA);
        oldDamageOther = mob.getPathfindingMalus(BlockPathTypes.DAMAGE_OTHER);
        mob.setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
        CreatureNavigationSafety.applySafetyMaluses(mob);
        mob.getNavigation().stop();
        followNavigation.reset();
    }

    @Override
    public final void tick() {
        if (player == null) {
            return;
        }
        if (teleportRetryTicks > 0) {
            teleportRetryTicks--;
        }
        var body = TrueTransfurCompat.interactionBody(player);
        double distanceSqr = mob.distanceToSqr(body);
        double stopDistance = stopDistance(player);
        double startDistance = startDistance(player);
        followNavigation.tickProgress(
                distanceSqr > stopDistance * stopDistance);
        if (distanceSqr <= stopDistance * stopDistance) {
            mob.getNavigation().stop();
            repathTicks = 0;
            return;
        }
        if (distanceSqr <= startDistance * startDistance
                && mob.getNavigation().isDone()) {
            followNavigation.resetProgress();
            return;
        }
        mob.getLookControl().setLookAt(body, 30.0F, 30.0F);
        if (--repathTicks <= 0) {
            repathTicks = 5;
            boolean farAway = distanceSqr
                    >= teleportDistanceSqr;
            boolean stuckAway = followNavigation.isStalled()
                    && distanceSqr >= stuckTeleportDistanceSqr;
            boolean inHazard = mob.isOnFire() || mob.isInLava()
                    || BondedTeleportSafety.isDangerous(mob.level().getBlockState(mob.blockPosition()))
                    || BondedTeleportSafety.isDangerous(mob.level().getBlockState(mob.blockPosition().below()));
            if ((farAway || stuckAway || inHazard)
                    && teleportRetryTicks <= 0
                    && !mob.isPassenger() && !mob.isLeashed()
                    && mob.level() instanceof ServerLevel level) {
                if (BondedTeleportSafety.teleportNearOwner(level, mob, player)) {
                    followNavigation.reset();
                    mob.clearFire();
                    return;
                }
                // A flying owner or a cramped room may currently have no safe
                // landing. Retry later instead of repeatedly scanning or
                // dropping the creature into open air.
                teleportRetryTicks = inHazard ? 20 : 60;
            }
            followNavigation.moveToward(body, FOLLOW_SPEED);
        }
    }

    @Override
    public final void stop() {
        player = null;
        mob.getNavigation().stop();
        mob.setPathfindingMalus(BlockPathTypes.WATER, oldWaterCost);
        if (CreatureNavigationSafety.isManagedResidentOrCompanion(mob)) {
            CreatureNavigationSafety.applySafetyMaluses(mob);
        } else {
            mob.setPathfindingMalus(BlockPathTypes.DANGER_FIRE, oldDangerFire);
            mob.setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, oldDamageFire);
            mob.setPathfindingMalus(BlockPathTypes.LAVA, oldLava);
            mob.setPathfindingMalus(BlockPathTypes.DAMAGE_OTHER, oldDamageOther);
        }
        followNavigation.reset();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
