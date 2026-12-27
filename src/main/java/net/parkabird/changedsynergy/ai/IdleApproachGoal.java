package net.parkabird.changedsynergy.ai;

import java.util.EnumSet;
import java.util.List;
import net.ltxprogrammer.changed.ability.GrabEntityAbility;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.pathfinder.Path;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.npc.NpcConversations;
import net.parkabird.changedsynergy.performance.SynergyPerformanceTracker;

/** Short idle visits. Work, comfort and returning home all take precedence. */
public abstract class IdleApproachGoal<T extends ChangedEntity> extends Goal {
    protected final T mob;
    protected BlockPos destination;
    private Path route;
    private long nextSearch;
    private int remaining;
    private int atSite;

    protected IdleApproachGoal(T mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    public void install() {
        var goals = mob.goalSelector;
        for (var wrapped : List.copyOf(goals.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof RandomStrollGoal stroll) {
                goals.removeGoal(stroll);
                goals.addGoal(7, stroll);
            }
        }
        goals.addGoal(6, this);
    }

    protected boolean idle() {
        return mob.isAlive() && !mob.isNoAi() && !mob.isPassenger() && !mob.isVehicle() && !mob.isLeashed()
                && mob.getUnderlyingPlayer() == null && !TrueTransfurCompat.isInstinctBody(mob)
                && !mob.isSleeping() && !mob.isUsingItem() && !interruptedByDamage() && !mob.isOnFire()
                && mob.getTarget() == null && !mob.isAggressive() && !mob.isInWaterOrBubble()
                && !PlayerOutpostService.hasAssignment(mob) && !NaturalCampService.wantsStation(mob)
                && !NaturalCampService.shouldYieldPlay(mob) && !CreatureSettlementService.hasCargo(mob)
                && !ProvisionerTradeService.isTrading(mob) && !NpcConversations.holds(mob)
                && CreaturePersonality.socialPartner(mob) == null && !SocialAudienceGoal.isActive(mob)
                && !CreaturePeerInteractionService.active(mob) && !CreatureGrabService.isGrabberBusy(mob)
                && !mob.getPersistentData().hasUUID("ChangedSynergyRestOwner")
                && HypnosisQteService.getActiveVictim(mob) == null && GrabEntityAbility.getGrabberSafe(mob).isEmpty()
                && !TakeoverService.carrying(mob);
    }

    protected boolean interruptedByDamage() { return mob.hurtTime > 0; }
    protected int searchDelay() { return 100; }
    protected abstract boolean findSite();
    protected abstract boolean siteValid();
    protected abstract boolean stay(int ticks);

    @Override public boolean canUse() {
        long now = mob.level().getGameTime();
        if (mob.level().isClientSide || now < nextSearch || !mob.onGround() || !mob.getNavigation().isDone() || !idle()
                || !SynergyPerformanceTracker.allowBackground(mob, SynergyPerformanceTracker.Feature.COMMUNITY, 1))
            return false;
        nextSearch = now + searchDelay();
        return findSite();
    }

    protected boolean safeStand(BlockPos feet) {
        var level = mob.level();
        if (!level.hasChunkAt(feet) || !level.getFluidState(feet).isEmpty()
                || !level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)) return false;
        var body = mob.getBoundingBox().move(feet.getX()+0.5-mob.getX(), feet.getY()-mob.getY(), feet.getZ()+0.5-mob.getZ());
        if (level.getBlockCollisions(mob, body).iterator().hasNext()) return false;
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1,-1,-1), feet.offset(1,2,1))) {
            if (!level.hasChunkAt(pos)) return false;
            var state = level.getBlockState(pos);
            if (state.getFluidState().is(FluidTags.LAVA) || state.is(BlockTags.FIRE)
                    || CampfireBlock.isLitCampfire(state) || state.is(Blocks.MAGMA_BLOCK)
                    || state.is(Blocks.CACTUS) || state.is(Blocks.SWEET_BERRY_BUSH)
                    || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.POWDER_SNOW)) return false;
        }
        return true;
    }

    protected boolean acceptRoute(Path path) {
        if (path == null || !path.canReach()) return false;
        for (int i = 0; i < path.getNodeCount(); i++)
            if (!safeStand(path.getNodePos(i))) return false;
        destination = path.getTarget();
        route = path;
        return true;
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void start() {
        atSite = 0;
        remaining = 240;
        if (!mob.blockPosition().equals(destination)) {
            if (!mob.getNavigation().moveTo(route, 0.35)) remaining = 0;
            route = mob.getNavigation().getPath();
        }
    }

    @Override public boolean canContinueToUse() {
        if (remaining <= 0 || destination == null || !idle() || !siteValid() || !safeStand(destination)) return false;
        var nav = mob.getNavigation();
        if (nav.isDone()) return mob.blockPosition().equals(destination);
        return route != null && nav.getPath() == route && safeStand(route.getNextNodePos());
    }

    @Override public void tick() {
        if (--remaining <= 0) return;
        var nav = mob.getNavigation();
        // Changed's high ground speed can carry an animal past the final node.
        if (!nav.isDone() && nav.getPath() == route && destination.closerToCenterThan(mob.position(), 1.75))
            nav.setSpeedModifier(0.16);
        if (nav.isDone() && mob.blockPosition().equals(destination) && !stay(++atSite))
            remaining = 0;
    }

    @Override public void stop() {
        if (route != null && mob.getNavigation().getPath() == route) mob.getNavigation().stop();
        route = null;
        destination = null;
        nextSearch = mob.level().getGameTime() + searchDelay();
    }
}
