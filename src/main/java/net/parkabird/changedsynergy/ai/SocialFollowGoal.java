package net.parkabird.changedsynergy.ai;

import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** A non-bonded acquaintance can walk with one player when invited. */
public final class SocialFollowGoal extends PlayerFollowGoal {
    public static final int PRIORITY = -1;

    public SocialFollowGoal(ChangedEntity mob) {
        super(mob, 28, 10);
    }

    @Override double startDistance(ServerPlayer leader) { return PlayerRelationshipSettings.friendStartDistance(leader); }
    @Override double stopDistance(ServerPlayer leader) { return PlayerRelationshipSettings.friendStopDistance(leader); }

    @Override public boolean canUse() {
        if (!(mob.level() instanceof ServerLevel)) return false;
        var partner = CreaturePersonality.socialPartner(mob);
        if (!canWalkWith(partner) || LatexSocialMemory.petOwnerUuid(mob).isPresent()
                || LatexSocialMemory.hasActiveBond(mob) || LatexSocialMemory.isProvoked(mob, partner)) return false;
        player = partner;
        return true;
    }

    @Override public boolean canContinueToUse() {
        return canWalkWith(player) && CreaturePersonality.isSocialFollowing(mob, player)
                && !LatexSocialMemory.isProvoked(mob, player);
    }
}
