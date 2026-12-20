package net.parkabird.changedsynergy.ai;

import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;

/** A bonded companion starts beyond the outer radius and stops inside the inner radius. */
public final class BondedFollowGoal extends PlayerFollowGoal {
    public static final int PRIORITY = -1;

    public BondedFollowGoal(ChangedEntity mob) {
        super(mob, 24, 8);
    }

    @Override double startDistance(ServerPlayer leader) { return PlayerRelationshipSettings.bondedStartDistance(leader); }
    @Override double stopDistance(ServerPlayer leader) { return PlayerRelationshipSettings.bondedStopDistance(leader); }

    private boolean shouldFollow(ServerPlayer leader, double distance) {
        return canWalkWith(leader) && !BondedSuitService.isSuitingOwner(mob, leader)
                && mob.distanceToSqr(TrueTransfurCompat.interactionBody(leader)) > distance * distance;
    }

    @Override public boolean canUse() {
        if (!(mob.level() instanceof ServerLevel) || !LatexSocialMemory.isFollowingOwner(mob)) return false;
        var owner = LatexSocialMemory.getPetOwner(mob);
        if (owner == null || !shouldFollow(owner, startDistance(owner))) return false;
        player = owner;
        return true;
    }

    @Override public boolean canContinueToUse() {
        return player != null && LatexSocialMemory.isPetOwner(mob, player) && LatexSocialMemory.isFollowingOwner(mob)
                && shouldFollow(player, stopDistance(player));
    }

    @Override public void start() {
        CreatureComfortGoal.endSeatedActivity(mob);
        super.start();
    }
}
