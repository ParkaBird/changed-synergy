package net.parkabird.changedsynergy.ai;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.latex.LatexType;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.tags.TagKey;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;

/**
 * Shared creature combat policy. Political competition does not by itself
 * authorize combat, including against a player's visible creature body.
 */
public final class LatexCreatureCombatRules {
    public static final float BONDED_SAFETY_HEALTH_RATIO = 0.35F;
    private static final float HEALTH_EPSILON = 0.01F;
    private static final TagKey<EntityType<?>> VILLAGE_CIVILIANS = tag("village_civilians");
    private static final TagKey<EntityType<?>> VILLAGE_PROTECTORS = tag("village_protectors");

    private LatexCreatureCombatRules() {
    }

    public static boolean areCompatriots(ChangedEntity first, ChangedEntity second) {
        return first != second
                && LatexSocialMemory.isSocialLatex(first)
                && LatexSocialMemory.isSocialLatex(second)
                && (LatexSocialRelation.sameSpecies(first, second)
                        || LatexSocialRelation.sameCategory(first, second));
    }

    /** Identity only: this grants neither compatriot status nor personal friendship. */
    public static boolean arePeacefulCompetitors(ChangedEntity first, ChangedEntity second) {
        if (!ChangedSynergyConfig.COMMON.peacefulDarkWhiteRelations.get()) return false;
        boolean firstPlayer = first.getUnderlyingPlayer() != null || TrueTransfurCompat.isInstinctBody(first);
        boolean secondPlayer = second.getUnderlyingPlayer() != null || TrueTransfurCompat.isInstinctBody(second);
        return first != second
                && (firstPlayer || CreatureSocialProfile.allowsSynergySystems(first))
                && (secondPlayer || CreatureSocialProfile.allowsSynergySystems(second))
                && (DarkLatexDisguise.isWhiteLatex(first) && DarkLatexDisguise.isDarkLatex(second)
                        || DarkLatexDisguise.isDarkLatex(first) && DarkLatexDisguise.isWhiteLatex(second));
    }

    public static boolean arePeacefulCompetitors(ChangedEntity creature, ServerPlayer player) {
        return ChangedSynergyConfig.COMMON.peacefulDarkWhiteRelations.get()
                && (DarkLatexDisguise.appearsAsDarkToWhite(creature, player)
                || ProcessTransfur.getPlayerTransfurVariantSafe(player)
                        .map(form -> arePeacefulCompetitors(creature, form.getChangedEntity()))
                        .orElse(false));
    }

    /** True only for an actual hostile latex pairing, not diplomatic competition. */
    public static boolean areRivals(ChangedEntity first, ChangedEntity second) {
        if (first == second
                || !LatexSocialMemory.isSocialLatex(first)
                || !LatexSocialMemory.isSocialLatex(second)
                || areCompatriots(first, second)
                || arePeacefulCompetitors(first, second)) {
            return false;
        }
        LatexType firstType = LatexType.getEntityLatexType(first);
        LatexType secondType = LatexType.getEntityLatexType(second);
        if (firstType != null && secondType != null
                && (firstType.isHostileTo(secondType)
                        || secondType.isHostileTo(firstType))) {
            return true;
        }
        return false;
    }

    public static boolean isProtectedLowHealthBond(ChangedEntity creature) {
        return LatexSocialMemory.isSocialLatex(creature)
                && LatexSocialMemory.hasActiveBond(creature)
                && creature.getHealth() <= safetyHealth(creature) + HEALTH_EPSILON;
    }

    public static boolean isProtectedLowHealthNonRival(
            ChangedEntity attacker,
            ChangedEntity target) {
        return ChangedSynergyConfig.COMMON.nonRivalCombatProtection.get()
                && attacker != target
                && !areRivals(attacker, target)
                && LatexSocialMemory.isSocialLatex(attacker)
                && LatexSocialMemory.isSocialLatex(target)
                && target.getHealth() <= nonRivalSafetyHealth(target) + HEALTH_EPSILON;
    }

    public static boolean isAddonPacified(ChangedEntity creature) {
        if (!ChangedSynergyConfig.COMMON.respectPacifiedLatexes.get()
                || creature.getPersistentData().getBoolean("ChangedSynergyArmed")) {
            return false;
        }
        return net.parkabird.changedsynergy.compat.ChangedAddonCompat.pacifiedEffect()
                .map(creature::hasEffect)
                .orElse(false);
    }

    /** True when the player has calmed/truced or pacified this creature and it is not actively hostile to them. */
    public static boolean isPacifiedForPlayer(
            ChangedEntity target,
            @javax.annotation.Nullable ServerPlayer player) {
        if (player == null || !LatexSocialMemory.isSocialLatex(target)) {
            return false;
        }
        if (LatexSocialMemory.isProvoked(target, player)) {
            return false;
        }
        LivingEntity body = TrueTransfurCompat.interactionBody(player);
        if (target.getTarget() == player || target.getTarget() == body) {
            return false;
        }
        return LatexSocialMemory.isTruced(target, player) || isAddonPacified(target);
    }

    public static boolean isPacifiedOrTrucedWithOwner(
            ChangedEntity attacker,
            ChangedEntity target) {
        if (attacker.getServer() == null) {
            return false;
        }
        for (UUID playerId : companionOwners(attacker)) {
            ServerPlayer owner = attacker.getServer().getPlayerList().getPlayer(playerId);
            if (isPacifiedForPlayer(target, owner)) {
                return true;
            }
        }
        return false;
    }

    /** Calls off nearby allied, friend, or bonded latexes after the player calms/pats a creature. */
    public static void disengageAlliesFor(ServerPlayer player, ChangedEntity calmed) {
        if (player == null || calmed == null || !(calmed.level() instanceof ServerLevel level)) {
            return;
        }
        clearHurtMemory(player, calmed);
        LivingEntity body = TrueTransfurCompat.interactionBody(player);
        if (body != player) {
            clearHurtMemory(body, calmed);
        }
        for (ChangedEntity ally : level.getEntitiesOfClass(
                ChangedEntity.class,
                calmed.getBoundingBox().inflate(32.0D),
                other -> other != calmed && other.isAlive())) {
            boolean targetingCalmed = ally.getTarget() == calmed
                    || ally.getLastHurtByMob() == calmed
                    || ally.getLastHurtMob() == calmed;
            if (!targetingCalmed) {
                continue;
            }
            boolean alliedToPlayer = companionOwners(ally).contains(player.getUUID())
                    || FactionReputation.isAllied(ally, player)
                    || net.parkabird.changedsynergy.origin.NativeOriginService.protectedMember(ally, player);
            if (alliedToPlayer) {
                disengage(ally, calmed);
            }
        }
    }

    public static boolean mustRejectTarget(Mob attacker, ChangedEntity target) {
        if (attacker == target) {
            return true;
        }
        if (TrueTransfurCompat.isAbandonedPlayerBody(target)) {
            return false;
        }
        if (isProtectedLowHealthBond(target)) {
            return true;
        }
        if (!(attacker instanceof ChangedEntity changed)) {
            return false;
        }
        if (isFriendlyPlayerBodyPair(changed, target)) return true;
        if (LatexFusionIntent.mayInitiateMobFusion(changed, target)) {
            return false;
        }
        if (areCompatriots(changed, target)) {
            return true;
        }
        if (LatexSocialMemory.recognizesTrailcloth(changed, target)
                && !BondedOwnerDefenseGoal.hasRecentConflict(changed, null, target)
                && !LatexSocialMemory.isPetDefenseAuthorized(changed, target)) {
            // Wild visitors have no player trust record. A player-controlled body retains its own standing.
            ServerPlayer visitor = TrueTransfurCompat.bodyOwner(target);
            if (visitor == null || !FactionReputation.isHostile(changed, visitor)
                    && !LatexSocialMemory.isProvoked(changed, visitor)
                    && !CreatureCacheGuardService.isDefendingAgainst(changed, visitor)) return true;
        }
        if (sharePlayerAlliance(changed, target)) {
            return true;
        }
        if (isProtectedLowHealthNonRival(changed, target)
                || isProtectedLowHealthNonRival(target, changed)) {
            return true;
        }
        if (isPacifiedOrTrucedWithOwner(changed, target)) {
            return true;
        }
        if (rejectsPeacefulCompetitorTarget(changed, target)) {
            return true;
        }
        if (!isBondedCompanion(changed)) {
            return false;
        }

        ServerPlayer owner = LatexSocialMemory.getPetOwner(changed);
        return owner == null
                || !BondedOwnerDefenseGoal.allowsConfiguredDefense(
                        changed, owner, target);
    }

    /** A real recent conflict can override neutrality; merely selecting a target cannot. */
    public static boolean rejectsPeacefulCompetitorTarget(ChangedEntity attacker, LivingEntity candidate) {
        if (candidate instanceof ServerPlayer player) {
            if (!TrueTransfurCompat.isInstinctBody(attacker)
                    || !arePeacefulCompetitors(attacker, player)) return false;
            ServerPlayer owner = TrueTransfurCompat.bodyOwner(attacker);
            return owner == null || !BondedOwnerDefenseGoal.hasRecentConflict(attacker, owner, player);
        }
        if (!(candidate instanceof ChangedEntity target)) return false;
        if (!arePeacefulCompetitors(attacker, target)) return false;
        boolean attackerBody = TrueTransfurCompat.isInstinctBody(attacker);
        boolean targetBody = TrueTransfurCompat.isInstinctBody(target);
        ServerPlayer attackerOwner = attackerBody ? TrueTransfurCompat.bodyOwner(attacker) : null;
        ServerPlayer targetOwner = targetBody ? TrueTransfurCompat.bodyOwner(target) : null;
        if (attackerBody && attackerOwner == null || targetBody && targetOwner == null) return true;
        if (!attackerBody && !LatexSocialMemory.isSocialLatex(attacker)
                || !targetBody && !LatexSocialMemory.isSocialLatex(target)) return false;
        if (attackerBody != targetBody) {
            ChangedEntity npc = attackerBody ? target : attacker;
            ChangedEntity body = attackerBody ? attacker : target;
            ServerPlayer player = attackerBody ? attackerOwner : targetOwner;
            // Do not ask whether the technical player is targetable. Its visible
            // body carries the real player's existing reputation and grievances.
            if (LatexSocialMemory.isProvoked(npc, player)
                    || FactionReputation.isHostile(npc, player)
                    || CreatureCacheGuardService.isDefendingAgainst(npc, player)
                    || LatexSocialMemory.isPetDefenseAuthorized(npc, body)
                    || LatexSocialMemory.isPetDefenseAuthorized(npc, player)) return false;
        }
        if (!attackerBody && !targetBody
                && BondedSuitService.getSuitController(target) instanceof ServerPlayer wrappedOwner
                && isHostileToWrappedOwner(attacker, target, wrappedOwner)) {
            return false;
        }
        if (!attackerBody && !targetBody
                && BondedSuitService.getSuitController(attacker) instanceof ServerPlayer wrappedOwner
                && isHostileToWrappedOwner(target, attacker, wrappedOwner)) {
            return false;
        }
        ServerPlayer owner = attackerBody ? attackerOwner : LatexSocialMemory.getPetOwner(attacker);
        return !BondedOwnerDefenseGoal.hasRecentConflict(attacker, owner, target);
    }

    private static boolean isHostileToWrappedOwner(
            ChangedEntity threat,
            ChangedEntity shelter,
            ServerPlayer wrappedOwner) {
        return LatexSocialMemory.isProvoked(threat, wrappedOwner)
                || FactionReputation.isHostile(threat, wrappedOwner)
                || CreatureCacheGuardService.isDefendingAgainst(threat, wrappedOwner)
                || FactionPursuitService.isPursuing(threat, wrappedOwner)
                || LatexSocialMemory.isPetDefenseAuthorized(threat, shelter)
                || LatexSocialMemory.isPetDefenseAuthorized(threat, wrappedOwner);
    }

    /** An INSTINCT body retains its player's alliances without acquiring NPC memories. */
    public static boolean isFriendlyPlayerBodyPair(ChangedEntity first, ChangedEntity second) {
        ServerPlayer firstOwner = net.parkabird.changedsynergy.compat.TrueTransfurCompat.bodyOwner(first);
        ServerPlayer secondOwner = net.parkabird.changedsynergy.compat.TrueTransfurCompat.bodyOwner(second);
        if (firstOwner != null && secondOwner != null)
            return firstOwner == secondOwner || !firstOwner.server.isPvpAllowed() || !firstOwner.canHarmPlayer(secondOwner);
        ServerPlayer owner = firstOwner != null ? firstOwner : secondOwner;
        ChangedEntity npc = firstOwner != null ? second : first;
        return owner != null && (LatexSocialMemory.isPetOwner(npc, owner)
                || net.parkabird.changedsynergy.origin.NativeOriginService.protectedMember(npc, owner)
                || CreaturePersonality.hasTrustedRelationship(npc, owner) && !LatexSocialMemory.isProvoked(npc, owner));
    }

    /** Keeps village civilians/protectors and Changed creatures out of mutual combat. */
    public static boolean mustRejectVillageTarget(
            Mob attacker,
            LivingEntity target) {
        if (!ChangedSynergyConfig.COMMON.peacefulVillageRelations.get()) {
            return false;
        }
        if (attacker instanceof ChangedEntity && isVillageEntity(target)) return true;
        if (!isVillageEntity(attacker)) return false;
        Player player = target instanceof Player direct ? direct
                : target instanceof ChangedEntity body ? TrueTransfurCompat.bodyOwner(body) : null;
        if (player != null && (target instanceof ChangedEntity || ProcessTransfur.isPlayerTransfurred(player)))
            return !hasVillageGrievance(attacker, target, player);
        return target instanceof ChangedEntity;
    }

    private static boolean hasVillageGrievance(Mob village, LivingEntity body, Player player) {
        if (village.getLastHurtByMob() == body || village.getLastHurtByMob() == player) return true;
        if (!(village instanceof IronGolem golem)) return false;
        UUID anger = golem.getPersistentAngerTarget();
        if (golem.getRemainingPersistentAngerTime() > 0
                && (player.getUUID().equals(anger) || body.getUUID().equals(anger))) return true;
        // Retain vanilla village defence after removing Changed's species-only reputation penalty.
        return village.level().getEntitiesOfClass(Villager.class, village.getBoundingBox().inflate(10, 8, 10))
                .stream().anyMatch(villager -> villager.getPlayerReputation(player) <= -100);
    }

    public static boolean isVillageEntity(LivingEntity entity) {
        return entity instanceof AbstractVillager
                || entity instanceof IronGolem
                || entity.getType().is(VILLAGE_CIVILIANS)
                || entity.getType().is(VILLAGE_PROTECTORS);
    }

    /**
     * Keeps monster damage from taking a bonded creature below its safety
     * threshold. A hit that reaches that threshold also ends combat on both
     * sides.
     */
    public static float limitDamageToBond(
            ChangedEntity target,
            Mob attacker,
            float damage) {
        if (damage <= 0.0F
                || !LatexSocialMemory.hasActiveBond(target)) {
            return damage;
        }

        float allowed = Math.max(0.0F, target.getHealth() - safetyHealth(target));
        if (damage + HEALTH_EPSILON < allowed) {
            return damage;
        }
        disengage(attacker, target);
        return Math.min(damage, allowed);
    }

    /** Incidental fights between non-rival latexes end before either can die. */
    public static float limitNonRivalDamage(
            ChangedEntity target, ChangedEntity attacker, float damage) {
        if (!ChangedSynergyConfig.COMMON.nonRivalCombatProtection.get()
                || damage <= 0.0F || areRivals(attacker, target)
                || !LatexSocialMemory.isSocialLatex(attacker)
                || !LatexSocialMemory.isSocialLatex(target)) return damage;
        float minimumHealth = nonRivalSafetyHealth(target);
        float allowed = Math.max(0.0F, target.getHealth() - minimumHealth);
        if (damage + HEALTH_EPSILON >= allowed) disengage(attacker, target);
        return Math.min(damage, allowed);
    }

    public static void disengage(LivingEntity first, LivingEntity second) {
        clearOneSide(first, second);
        clearOneSide(second, first);
        clearOwnerConflictMemory(first, second);
        clearOwnerConflictMemory(second, first);
        if (first.level() instanceof ServerLevel
                && second.level() == first.level()) {
            SafeEntityMutationQueue.queue(
                    first,
                    "combat_disengage:" + second.getUUID(),
                    () -> {
                        if (!first.isRemoved()
                                && !second.isRemoved()
                                && first.level() == second.level()) {
                            clearOneSide(first, second);
                            clearOneSide(second, first);
                        }
                    });
        }
    }

    private static void clearOwnerConflictMemory(LivingEntity creature, LivingEntity opponent) {
        if (!(creature instanceof ChangedEntity changed)
                || !(opponent instanceof ChangedEntity other)
                || changed.getServer() == null) {
            return;
        }
        for (UUID ownerId : companionOwners(changed)) {
            ServerPlayer owner = changed.getServer().getPlayerList().getPlayer(ownerId);
            if (owner == null) continue;
            LivingEntity body = TrueTransfurCompat.interactionBody(owner);
            if (other.getTarget() == owner || other.getTarget() == body) continue;
            clearHurtMemory(owner, other);
            if (body != owner) clearHurtMemory(body, other);
        }
    }

    private static void clearHurtMemory(LivingEntity entity, LivingEntity opponent) {
        if (entity.getLastHurtByMob() == opponent) {
            entity.setLastHurtByMob(null);
        }
        if (entity.getLastHurtMob() == opponent) {
            entity.setLastHurtMob(null);
        }
    }

    private static float safetyHealth(ChangedEntity creature) {
        return creature.getMaxHealth() * BONDED_SAFETY_HEALTH_RATIO;
    }

    public static float nonRivalSafetyHealth(ChangedEntity creature) {
        return Math.max(1.0F, creature.getMaxHealth() * 0.2F);
    }

    private static boolean isBondedCompanion(ChangedEntity creature) {
        if (TrueTransfurCompat.isInstinctBody(creature)) return false;
        return LatexSocialMemory.hasActiveBond(creature)
                || LatexSocialMemory.petOwnerUuid(creature).isPresent();
    }

    /** A player's bonded companion and trusted friends are always on one side. */
    public static boolean sharePlayerAlliance(
            ChangedEntity first,
            ChangedEntity second) {
        return companionLinksTo(first, second)
                || companionLinksTo(second, first);
    }

    private static boolean companionLinksTo(
            ChangedEntity companion,
            ChangedEntity other) {
        java.util.Set<UUID> owners = companionOwners(companion);
        java.util.Set<UUID> otherOwners = companionOwners(other);
        if (!owners.isEmpty() && !otherOwners.isEmpty()
                && companion.getServer() != null && !companion.getServer().isPvpAllowed()) return true;
        for (UUID playerId : owners) {
            if (isPersonalAlly(other, playerId)) {
                return true;
            }
            ServerPlayer player = companion.getServer() == null ? null : companion.getServer().getPlayerList().getPlayer(playerId);
            if (player == null) continue;
            for (UUID otherId : otherOwners) {
                ServerPlayer otherPlayer = player.server.getPlayerList().getPlayer(otherId);
                if (otherPlayer != null && (!player.server.isPvpAllowed() || player.isAlliedTo(otherPlayer) || PlayerFriendshipData.friends(player,otherPlayer))) return true;
            }
        }
        return false;
    }

    private static java.util.Set<UUID> companionOwners(ChangedEntity creature) {
        java.util.Set<UUID> owners = new java.util.HashSet<>();
        ServerPlayer bodyOwner = net.parkabird.changedsynergy.compat.TrueTransfurCompat.bodyOwner(creature);
        if (bodyOwner != null) owners.add(bodyOwner.getUUID());
        if (TrueTransfurCompat.isInstinctBody(creature)) return owners;
        if (LatexSocialMemory.hasActiveBond(creature)) owners.addAll(LatexSocialMemory.bondedPlayerUuids(creature));
        LatexSocialMemory.petOwnerUuid(creature).ifPresent(owners::add);
        CreaturePersonality.socialPartnerUuid(creature).ifPresent(owners::add);
        PlayerOutpostService.assignedOwner(creature).ifPresent(owners::add);
        return owners;
    }

    private static boolean isPersonalAlly(
            ChangedEntity creature,
            UUID playerId) {
        if (TrueTransfurCompat.isInstinctBody(creature)) {
            ServerPlayer owner = TrueTransfurCompat.bodyOwner(creature);
            return owner != null && playerId.equals(owner.getUUID());
        }
        return LatexSocialMemory.hasActiveBond(creature)
                        && LatexSocialMemory.bondedPlayerUuids(creature).contains(playerId)
                || LatexSocialMemory.petOwnerUuid(creature)
                        .filter(playerId::equals)
                        .isPresent()
                || CreaturePersonality.hasTrustedRelationship(creature, playerId);
    }

    private static void clearOneSide(LivingEntity entity, LivingEntity opponent) {
        boolean involved = entity.getLastHurtByMob() == opponent || entity.getLastHurtMob() == opponent;
        if (entity.getLastHurtByMob() == opponent) {
            entity.setLastHurtByMob(null);
        }
        if (entity.getLastHurtMob() == opponent) {
            entity.setLastHurtMob(null);
        }
        if (!(entity instanceof Mob mob)) {
            return;
        }
        if (mob.getTarget() == opponent) {
            involved = true;
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        if (involved && mob.getTarget() == null) {
            mob.setAggressive(false);
            mob.setSprinting(false);
        }
        if (mob instanceof ChangedEntity changed && !TrueTransfurCompat.isInstinctBody(changed)) {
            ServerPlayer player = opponent instanceof ServerPlayer direct ? direct
                    : opponent instanceof ChangedEntity body ? TrueTransfurCompat.bodyOwner(body) : null;
            if (player != null && HuntMemory.targets(changed, player)) HuntMemory.clear(changed);
            LatexSocialMemory.clearPetDefense(changed, opponent);
        }
    }

    private static TagKey<EntityType<?>> tag(String path) {
        return TagKey.create(Registries.ENTITY_TYPE,
                ResourceLocation.fromNamespaceAndPath("changed_synergy", path));
    }
}
