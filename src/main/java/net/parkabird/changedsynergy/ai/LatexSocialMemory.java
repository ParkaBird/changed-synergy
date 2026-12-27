package net.parkabird.changedsynergy.ai;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.TamableLatexEntity;
import net.ltxprogrammer.changed.entity.beast.AbstractDarkLatexEntity;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.ltxprogrammer.changed.init.ChangedTags;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.advancement.SynergyAdvancements;
import net.parkabird.changedsynergy.init.ChangedSynergyGameRules;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.item.OutfitPerks;
import net.parkabird.changedsynergy.npc.CampLifeService;
import net.parkabird.changedsynergy.compat.ChangedAddonCompat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.player.Player;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;

/** Persistent per-creature bonds, provocations and short pat truces. */
public final class LatexSocialMemory {
    private static final String ROOT = "ChangedSynergySocial";
    private static final String BONDS = "BondedPlayers";
    private static final String PROVOKED = "ProvokedPlayers";
    private static final String PILLAR_ALERT_HOSTILITY = "PillarAlertHostility";
    private static final String FRIENDLY_HITS = "FriendlyHitWarnings";
    private static final String PET_OWNER = "PetOwner";
    private static final String FOLLOW_OWNER = "FollowOwner";
    private static final String SHORE_WAIT = "ShoreWait";
    private static final String PET_DEFENSE_PLAYER = "PetDefensePlayer";
    private static final String PET_DEFENSE_UNTIL = "PetDefenseUntil";
    private static final String PET_DEFENSE_FORCED = "PetDefenseForced";
    private static final String GRAB_BLOCKED_PLAYER = "GrabBlockedPlayer";
    private static final String GRAB_BLOCKED_UNTIL = "GrabBlockedUntil";
    private static final String TRUCE_PLAYER = "PatTrucePlayer";
    private static final String TRUCE_UNTIL = "PatTruceUntil";
    private static final String TRUCE_FROM_PAT = "TruceFromPat";
    private static final String PAT_TRUCE_BETRAYALS = "PatTruceBetrayals";
    private static final String RELATIONSHIP_BETRAYALS = "RelationshipBetrayals";
    private static final String WARNING_PLAYER = "FriendlyWarningPlayer";
    private static final String WARNING_UNTIL = "FriendlyWarningUntil";
    private static final String SECONDARY_GRAB_PLAYER = "SecondaryGrabPlayer";
    private static final String SECONDARY_TRANSFUR_SETTLED =
            "SecondaryTransfurSettledPlayers";
    private static final String FRIENDLY_HUG_PLAYER = "FriendlyHugPlayer";
    private static final String FRIENDLY_HUG_UNTIL = "FriendlyHugUntil";
    private static final String ORGANIC_EVACUATION_PLAYER = "OrganicEvacuationPlayer";
    private static final String ORGANIC_EVACUATION_UNTIL = "OrganicEvacuationUntil";
    private static final String ORGANIC_RESCUE_MODE = "OrganicRescueMode";
    private static final String FRIENDLY_SUIT_PLAYER = "FriendlySuitPlayer";
    private static final String FRIENDLY_SUIT_EMERGENCY = "FriendlySuitEmergency";
    private static final String FRIENDLY_SUIT_COMBAT = "FriendlySuitCombat";
    private static final String FRIENDLY_SUIT_STARTED = "FriendlySuitStarted";
    private static final String FRIENDLY_SUIT_RELEASE_REQUESTS_REQUIRED =
            "FriendlySuitReleaseRequestsRequired";
    private static final String FRIENDLY_SUIT_RELEASE_REQUESTS_ACCEPTED =
            "FriendlySuitReleaseRequestsAccepted";
    private static final String FRIENDLY_SUIT_NEXT_RELEASE_REQUEST =
            "FriendlySuitNextReleaseRequest";
    private static final String FRIENDLY_SUIT_HOLD_ANNOUNCED =
            "FriendlySuitHoldAnnounced";
    private static final String FRIENDLY_SUIT_CONCERN_RECORDED =
            "FriendlySuitConcernRecorded";
    private static final String EMERGENCY_RESCUE_COOLDOWN = "EmergencyRescueCooldown";
    private static final String JEALOUS_FORMS = "JealousOwnerForms";
    private static final String PLAYER_BONDS = "ChangedSynergyBondedCreatures";
    private static final String PLAYER_BONDS_SCANNED = "ChangedSynergyBondRegistryScanned";
    private static final long FRIENDLY_HIT_WINDOW = 600L;
    private static final long PROVOCATION_DURATION = 1200L;
    private static final double ESCORT_RADIUS = 16.0;
    private static final double FOLLOW_COMBAT_LEASH_SQR = 24.0D * 24.0D;
    private static final Map<UUID, List<SuppressedMovementGoal>>
            SUPPRESSED_MOVEMENT_GOALS = new HashMap<>();
    private static final Map<UUID, EscortSnapshot>
            ESCORT_SCAN_CACHE = new HashMap<>();
    private record EscortSnapshot(
            long gameTime,
            net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,
            double x,
            double y,
            double z,
            List<ChangedEntity> nearbySocial) {
    }
    private static final ClassValue<Boolean> NATIVE_PET_MENU = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> current = type; current != null && current != ChangedEntity.class;
                    current = current.getSuperclass()) {
                // Reflection resolves every method's parameter types, including
                // client-only GUI classes on some Addon entities. Read the native
                // class signatures without loading those referenced classes.
                String resource = "/" + current.getName().replace('.', '/') + ".class";
                try (var stream = current.getResourceAsStream(resource)) {
                    if (stream == null) continue;
                    ClassNode node = new ClassNode();
                    new ClassReader(stream).accept(node,
                            ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    if (node.methods.stream().anyMatch(method ->
                            method.name.equals("tamedInteract")
                                    && Type.getArgumentTypes(method.desc).length == 2)) {
                        return true;
                    }
                } catch (IOException exception) {
                    ChangedSynergyMod.LOGGER.warn(
                            "Could not inspect native pet interaction for {}", current.getName(), exception);
                }
            }
            return false;
        }
    };

    private LatexSocialMemory() {
    }

    public static boolean isSocialLatex(ChangedEntity mob) {
        return mob.getUnderlyingPlayer() == null
                && CreatureSocialProfile.allowsSynergySystems(mob)
                && (mob.getType().is(ChangedTags.EntityTypes.LATEX)
                        || HunterFaction.isOrganicType(mob.getType()));
    }

    /**
     * Organic Changed creatures use physical assimilation rather than latex wrapping.
     * Matches {@link HunterFaction#isOrganicType}: Addon biosynth organics are often
     * named {@code *_organic} but omitted from {@code changed:organic_latex}.
     */
    public static boolean isOrganic(ChangedEntity mob) {
        return HunterFaction.isOrganicType(mob.getType());
    }

    /** Unprovoked humans are neutral to organic creatures and are not valid assimilation targets. */
    public static boolean isNeutralOrganicHumanContact(
            ChangedEntity mob,
            ServerPlayer player) {
        return isOrganic(mob)
                && !ProcessTransfur.isPlayerTransfurred(player)
                && !isProvoked(mob, player)
                && !FactionReputation.isHostile(mob, player)
                && !isPetDefenseAuthorized(mob, player);
    }

    public static void addBond(ChangedEntity mob, ServerPlayer player) {
        if (net.parkabird.changedsynergy.npc.StoryNpcService.isNpc(mob)) return;
        if (!CreatureSocialProfile.allowsPersonalRelationship(mob)) {
            return;
        }
        if (!bondEnabled(mob)) {
            // Keep the two relationship layers independent: with bonds disabled,
            // an assimilation may still become an ordinary friendship.
            CreaturePersonality.establishRelationship(mob, player);
            return;
        }
        CompoundTag social = data(mob);
        boolean newBond = !isBonded(mob, player);
        boolean reunion = newBond && CreaturePersonality.recognizesBond(mob, player);
        boolean newRelationship =
                CreaturePersonality.establishRelationship(mob, player);
        child(mob, BONDS).putBoolean(player.getUUID().toString(), true);
        BondTokenService.completed(mob, player);
        if (!social.hasUUID(PET_OWNER)) {
            UUID nativeOwner = mob instanceof TamableLatexEntity nativePet
                    ? nativePet.getOwnerUUID() : null;
            social.putUUID(PET_OWNER, nativeOwner != null ? nativeOwner : player.getUUID());
            social.putBoolean(FOLLOW_OWNER, true);
        }
        child(mob, PROVOKED).remove(player.getUUID().toString());
        child(mob, FRIENDLY_HITS).remove(player.getUUID().toString());
        child(mob, RELATIONSHIP_BETRAYALS).remove(player.getUUID().toString());
        clearTruce(mob, player);
        clearHostilityToward(mob, player);
        suppressBondedAvoidanceGoals(mob);
        if (isPetOwner(mob, player)) {
            promoteNativePet(mob, player);
        }
        playerBondData(player).putBoolean(mob.getUUID().toString(), true);
        PlayerRelationshipSettings.rememberContact(player, mob, true);
        BondedCreatureDeathData.get(player.server)
                .clear(player.getUUID(), mob.getUUID());
        BondedCreatureReleaseData.get(player.server)
                .clear(player.getUUID(), mob.getUUID());
        CreatureIdentity.ensure(mob);
        BondedCreatureLifecycle.track(mob);
        if (newBond) {
            initializeBondedCombatCondition(mob);
            // Establishing a relationship already contributes 12 reputation.
            // Keep a new bond's total reward at the original value of 15.
            FactionReputation.adjustFromInteraction(
                    mob, player, newRelationship ? 3 : 15);
            SynergyAdvancements.grant(
                    player, SynergyAdvancements.FIRST_CONTACT);
            SynergyAdvancements.grant(
                    player, SynergyAdvancements.BONDED_COMPANION);
            if (reunion) SynergyAdvancements.grant(player, SynergyAdvancements.REUNITED_COMPANION);
        }
    }

    private static void initializeBondedCombatCondition(ChangedEntity mob) {
        if (mob instanceof AbstractDarkLatexEntity darkLatex) {
            for (int index = 0;
                    index < 3 && darkLatex.getAttackCondition().ordinal() != 2;
                    index++) {
                darkLatex.setAttackCondition(
                        darkLatex.getAttackCondition().cycle());
            }
            darkLatex.setTarget(null);
            return;
        }
        if (BondedPetSettings.usesFallbackBackend(mob)) {
            BondedPetSettings.initialize(mob);
        } else {
            ChangedAddonCompat.initializeBondedCombatCondition(mob);
        }
    }

    public static boolean isBonded(ChangedEntity mob, ServerPlayer player) {
        if (!CreatureSocialProfile.allowsPersonalRelationship(mob) || !bondEnabled(mob)) {
            return false;
        }
        CompoundTag bonds = existingChild(mob, BONDS);
        return bonds != null && bonds.getBoolean(player.getUUID().toString());
    }

    /** Active behavior check; the raw UUID set remains available for lifecycle cleanup. */
    public static boolean hasActiveBond(ChangedEntity mob) {
        return CreatureSocialProfile.allowsPersonalRelationship(mob)
                && bondEnabled(mob) && !bondedPlayerUuids(mob).isEmpty();
    }

    public static boolean isPetOwner(ChangedEntity mob, ServerPlayer player) {
        if (!bondEnabled(mob)) {
            return false;
        }
        CompoundTag social = existingData(mob);
        if (social != null && social.hasUUID(PET_OWNER)) {
            return player.getUUID().equals(social.getUUID(PET_OWNER));
        }
        // A juvenile may form Changed's native pet relationship without being
        // eligible for Synergy's adult personal-relationship layer.
        return mob instanceof TamableLatexEntity nativePet
                && nativePet.isTame()
                && player.getUUID().equals(nativePet.getOwnerUUID());
    }

    /** Authoritative ownership check across Synergy bonds, pet ownership, and native Changed taming. */
    public static boolean isOwnedOrBonded(ChangedEntity mob, ServerPlayer player) {
        return isBonded(mob, player)
                || isPetOwner(mob, player)
                || (mob instanceof TamableLatexEntity nativePet
                        && nativePet.isTame()
                        && player.getUUID().equals(nativePet.getOwnerUUID()));
    }

    public static Optional<UUID> petOwnerUuid(ChangedEntity mob) {
        if (!bondEnabled(mob)) {
            return Optional.empty();
        }
        CompoundTag social = existingData(mob);
        if (social != null && social.hasUUID(PET_OWNER)) {
            return Optional.of(social.getUUID(PET_OWNER));
        }
        if (mob instanceof TamableLatexEntity nativePet
                && nativePet.isTame()
                && nativePet.getOwnerUUID() != null) {
            return Optional.of(nativePet.getOwnerUUID());
        }
        return Optional.empty();
    }

    /** Updates the companion owner used by optional pet-system integrations. */
    public static void setPetOwnerUuid(ChangedEntity mob, @Nullable UUID ownerUuid) {
        if (ownerUuid != null && net.parkabird.changedsynergy.npc.StoryNpcService.isNpc(mob)) return;
        if (!bondEnabled(mob)) {
            return;
        }
        CompoundTag social = data(mob);
        if (ownerUuid == null) {
            social.remove(PET_OWNER);
            social.remove(FOLLOW_OWNER);
        } else {
            social.putUUID(PET_OWNER, ownerUuid);
            social.putBoolean(FOLLOW_OWNER, true);
        }
        if (mob instanceof TamableLatexEntity nativePet) {
            try {
                invokeMethod(mob, "setOwnerUUID", new Class<?>[]{UUID.class}, ownerUuid);
                invokeMethod(mob, "setTame", new Class<?>[]{boolean.class}, ownerUuid != null);
                nativePet.setFollowOwner(ownerUuid != null);
            } catch (ReflectiveOperationException | RuntimeException exception) {
                ChangedSynergyMod.LOGGER.warn(
                        "Could not update native pet ownership for {}", mob.getType(), exception);
            }
        }
        mob.setTarget(null);
        mob.getNavigation().stop();
    }

    public static ServerPlayer getPetOwner(ChangedEntity mob) {
        if (!(mob.level() instanceof net.minecraft.server.level.ServerLevel level)) {
            return null;
        }
        return petOwnerUuid(mob)
                .map(uuid -> level.getServer().getPlayerList().getPlayer(uuid))
                .filter(player -> player.level() == mob.level())
                .orElse(null);
    }

    public static boolean isFollowingOwner(ChangedEntity mob) {
        CompoundTag social = data(mob);
        if (social.contains(FOLLOW_OWNER)) {
            boolean following = social.getBoolean(FOLLOW_OWNER);
            // The Synergy wheel is authoritative. Changed and Addon may rewrite
            // their own pet bit while loading inventories or reassessing goals.
            if (!mob.level().isClientSide
                    && mob instanceof TamableLatexEntity nativePet
                    && nativePet.isFollowingOwner() != following) {
                nativePet.setFollowOwner(following);
            }
            return following;
        }
        return mob instanceof TamableLatexEntity nativePet && nativePet.isTame()
                ? nativePet.isFollowingOwner()
                : true;
    }

    /**
     * Owner defense respects wait orders and local awareness. Ordinary combat
     * while following also stays near the host.
     */
    public static boolean rejectsFollowingCombatTarget(
            ChangedEntity pet,
            LivingEntity target) {
        ServerPlayer owner = getPetOwner(pet);
        if (owner == null || target == null) {
            return false;
        }
        if (target == owner) {
            return isFollowingOwner(pet);
        }
        if (PlayerOutpostService.isGuardDefenseTarget(pet, target)) return false;
        boolean ownerConflict = isPetDefenseAuthorized(pet, target)
                || owner.getLastHurtByMob() == target || owner.getLastHurtMob() == target;
        if (ownerConflict && pet.getLastHurtByMob() != target
                && !BondedOwnerDefenseGoal.canProtectOwner(pet, owner)) {
            return true;
        }
        if (!isFollowingOwner(pet)) return false;
        return !target.isAlive()
                || target.isRemoved()
                || target.level() != owner.level()
                || target.distanceToSqr(owner) > FOLLOW_COMBAT_LEASH_SQR;
    }

    /** Drops only the stale/remote target, leaving unrelated combat untouched. */
    public static void clearRejectedFollowingTarget(
            ChangedEntity pet,
            LivingEntity target) {
        if (pet.getTarget() == target) {
            pet.setTarget(null);
        }
        if (pet.getLastHurtByMob() == target) {
            pet.setLastHurtByMob(null);
        }
        if (target instanceof ServerPlayer player
                && HuntMemory.targets(pet, player)) {
            HuntMemory.clear(pet);
        }
        clearPetDefense(pet, target);
        pet.setAggressive(false);
        pet.setSprinting(false);
        pet.getNavigation().stop();
    }

    public static void setFollowingOwner(ChangedEntity mob, boolean following) {
        CreaturePeerInteractionService.cancel(mob);
        if (following) {
            if (mob.getPersistentData().hasUUID("ChangedSynergyRestOwner")) SharedRestGoal.cancel(mob);
            if (!CompanionSeatingService.commandedSeat(mob)) CreatureComfortGoal.endSeatedActivity(mob);
            if (mob.isSleeping()) mob.stopSleeping();
        }
        data(mob).putBoolean(SHORE_WAIT, false);
        data(mob).putBoolean(FOLLOW_OWNER, following);
        if (mob instanceof TamableLatexEntity nativePet) {
            nativePet.setFollowOwner(following);
        }
        mob.getNavigation().stop();
        if (!following) {
            mob.setTarget(null);
        }
    }

    public static boolean isWaitingOnShore(ChangedEntity mob) {
        return mob instanceof net.ltxprogrammer.changed.entity.beast.AbstractAquaticEntity
                && data(mob).getBoolean(SHORE_WAIT)
                && hasActiveBond(mob);
    }

    public static void setWaitingOnShore(ChangedEntity mob, ServerPlayer owner) {
        if (!(mob instanceof net.ltxprogrammer.changed.entity.beast.AbstractAquaticEntity)
                || !isPetOwner(mob, owner)) {
            return;
        }
        setFollowingOwner(mob, false);
        data(mob).putBoolean(SHORE_WAIT, true);
        if (mob.isInWater() && !owner.isInWater()
                && mob.level() instanceof net.minecraft.server.level.ServerLevel level) {
            BondedTeleportSafety.teleportNearOwner(level, mob, owner);
        }
        mob.getNavigation().stop();
    }

    public static boolean hasSamePetOwner(ChangedEntity first, ChangedEntity second) {
        Optional<UUID> owner = petOwnerUuid(first);
        return owner.isPresent() && owner.equals(petOwnerUuid(second));
    }

    public static void authorizePetDefense(
            ChangedEntity pet,
            LivingEntity target,
            long durationTicks) {
        CompoundTag social = data(pet);
        social.putUUID(PET_DEFENSE_PLAYER, target.getUUID());
        social.putLong(PET_DEFENSE_UNTIL,
                pet.level().getGameTime() + Math.max(1L, durationTicks));
    }

    public static boolean isPetDefenseAuthorized(ChangedEntity pet, LivingEntity target) {
        CompoundTag social = data(pet);
        if (!social.hasUUID(PET_DEFENSE_PLAYER)
                || !target.getUUID().equals(social.getUUID(PET_DEFENSE_PLAYER))) {
            return false;
        }
        if (social.getLong(PET_DEFENSE_UNTIL) > pet.level().getGameTime()) {
            return true;
        }
        social.remove(PET_DEFENSE_PLAYER);
        social.remove(PET_DEFENSE_UNTIL);
        social.remove(PET_DEFENSE_FORCED);
        return false;
    }

    public static void clearPetDefense(ChangedEntity pet, LivingEntity target) {
        CompoundTag social = data(pet);
        if (target == null || social.hasUUID(PET_DEFENSE_PLAYER)
                && target.getUUID().equals(social.getUUID(PET_DEFENSE_PLAYER))) {
            social.remove(PET_DEFENSE_PLAYER);
            social.remove(PET_DEFENSE_UNTIL);
            social.remove(PET_DEFENSE_FORCED);
        }
    }

    /** Promote Changed/Addon entities with a native taming API to a real native pet. */
    public static void promoteNativePet(ChangedEntity mob, ServerPlayer player) {
        if (!(mob instanceof TamableLatexEntity nativePet)) {
            return;
        }

        boolean followOwner = isFollowingOwner(mob);
        LivingEntity currentOwner = nativePet.getOwner();
        UUID currentOwnerUuid = nativePet.getOwnerUUID();
        if (currentOwnerUuid != null && !currentOwnerUuid.equals(player.getUUID())) {
            return;
        }
        clearHostilityToward(mob, player);
        suppressBondedAvoidanceGoals(mob);
        if (nativePet.isTame() && currentOwner == player) {
            nativePet.setFollowOwner(followOwner);
            return;
        }

        try {
            boolean tamed = invokePlayerMethod(mob, "tameEntityForPlayer", player)
                    || invokePlayerMethod(mob, "tame", player);
            if (!tamed) {
                invokeMethod(mob, "setOwnerUUID", new Class<?>[]{UUID.class}, player.getUUID());
                invokeMethod(mob, "setTame", new Class<?>[]{boolean.class}, true);
            }
            nativePet.setFollowOwner(followOwner);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            ChangedSynergyMod.LOGGER.warn(
                    "Could not promote bonded {} to its native pet implementation",
                    mob.getType(), exception);
        }
    }

    private static List<ChangedEntity> nearbySocialForEscort(ServerPlayer player) {
        long now = player.level().getGameTime();
        var dim = player.level().dimension();
        EscortSnapshot cached = ESCORT_SCAN_CACHE.get(player.getUUID());
        if (cached != null
                && cached.gameTime() == now
                && cached.dimension().equals(dim)) {
            double dx = player.getX() - cached.x();
            double dy = player.getY() - cached.y();
            double dz = player.getZ() - cached.z();
            if (dx * dx + dy * dy + dz * dz <= 0.25D) {
                return cached.nearbySocial();
            }
        }
        List<ChangedEntity> nearby = player.level().getEntitiesOfClass(
                ChangedEntity.class,
                player.getBoundingBox().inflate(ESCORT_RADIUS),
                candidate -> candidate.isAlive() && isSocialLatex(candidate));
        if (ESCORT_SCAN_CACHE.size() > 128) {
            ESCORT_SCAN_CACHE.entrySet().removeIf(entry -> entry.getValue().gameTime() != now);
        }
        ESCORT_SCAN_CACHE.put(player.getUUID(), new EscortSnapshot(
                now, dim, player.getX(), player.getY(), player.getZ(), nearby));
        return nearby;
    }

    private static boolean hasNoIndexedBonds(ServerPlayer player) {
        return PlayerPersistentData.get(player).getBoolean(PLAYER_BONDS_SCANNED)
                && bondedCreatureUuids(player).isEmpty();
    }

    /**
     * A reverted player is vouched for only while one of this creature's
     * same-category bonded escorts is physically nearby.
     */
    public static boolean hasBondedEscortFor(ChangedEntity mob, ServerPlayer player) {
        if (hasNoIndexedBonds(player)) {
            return false;
        }
        for (ChangedEntity escort : nearbySocialForEscort(player)) {
            if (escort.isAlive()
                    && escort != mob
                    && isBonded(escort, player)
                    && LatexSocialRelation.sameCategory(mob, escort)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A trusted friend can introduce a human to its own category while it is
     * physically present. Bonds and pets use the stronger escort rule above.
     */
    public static boolean hasTrustedEscortFor(
            ChangedEntity mob,
            ServerPlayer player) {
        for (ChangedEntity escort : nearbySocialForEscort(player)) {
            if (escort.isAlive()
                    && escort != mob
                    && !isOwnedOrBonded(escort, player)
                    && !isProvoked(escort, player)
                    && CreaturePersonality.hasTrustedRelationship(escort, player)
                    && LatexSocialRelation.sameCategory(mob, escort)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasNearbyBondedCreature(ServerPlayer player) {
        if (hasNoIndexedBonds(player)) {
            return false;
        }
        for (ChangedEntity candidate : nearbySocialForEscort(player)) {
            if (candidate.isAlive() && isBonded(candidate, player)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Changed Addon mixes the taming interface into every Changed creature.  Only
     * classes that actually declare the native pet interaction method have the
     * corresponding native goals/menu; the rest use Synergy's complete bridge.
     */
    public static boolean usesNativePetMenu(ChangedEntity mob) {
        return NATIVE_PET_MENU.get(mob.getClass());
    }

    /** Returns every currently loaded creature that still carries this player's bond. */
    public static List<ChangedEntity> loadedBondedCreatures(ServerPlayer player) {
        List<ChangedEntity> bonded = new ArrayList<>();
        if (PlayerPersistentData.get(player).getBoolean(PLAYER_BONDS_SCANNED)) {
            for (UUID creatureUuid : bondedCreatureUuids(player)) {
                ChangedEntity candidate = findLoadedBondedCreature(player, creatureUuid);
                if (candidate != null && isBonded(candidate, player)) {
                    bonded.add(candidate);
                }
            }
            return bonded;
        }
        for (net.minecraft.server.level.ServerLevel level : player.server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof ChangedEntity candidate
                        && candidate.isAlive()
                        && isSocialLatex(candidate)
                        && isBonded(candidate, player)) {
                    bonded.add(candidate);
                    playerBondData(player).putBoolean(candidate.getUUID().toString(), true);
                }
            }
        }
        PlayerPersistentData.get(player).putBoolean(PLAYER_BONDS_SCANNED, true);
        return bonded;
    }

    /** Returns the persistent UUID registry used by the player bond command. */
    public static Set<UUID> bondedCreatureUuids(ServerPlayer player) {
        applyPendingBondDeaths(player);
        if (!PlayerPersistentData.get(player).getBoolean(PLAYER_BONDS_SCANNED)) {
            loadedBondedCreatures(player);
        }

        CompoundTag bonds = playerBondData(player);
        Set<UUID> creatures = new LinkedHashSet<>();
        for (String key : Set.copyOf(bonds.getAllKeys())) {
            try {
                creatures.add(UUID.fromString(key));
            } catch (IllegalArgumentException ignored) {
                bonds.remove(key);
            }
        }
        return creatures;
    }

    /** Finds a registered creature in any currently loaded server dimension. */
    public static ChangedEntity findLoadedBondedCreature(
            ServerPlayer player,
            UUID creatureUuid) {
        for (net.minecraft.server.level.ServerLevel level : player.server.getAllLevels()) {
            Entity entity = level.getEntity(creatureUuid);
            if (entity instanceof ChangedEntity candidate
                    && candidate.isAlive()
                    && isSocialLatex(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * Immediately removes the player-side reference and records the creature
     * cleanup for the next time its chunk is loaded.
     */
    public static void queueManualRelease(ServerPlayer player, UUID creatureUuid) {
        playerBondData(player).remove(creatureUuid.toString());
        BondedCreatureLifecycle.forget(player, creatureUuid);
        BondedCreatureDeathData.get(player.server)
                .clear(player.getUUID(), creatureUuid);
        BondedCreatureReleaseData.get(player.server)
                .markReleased(player.getUUID(), creatureUuid);
    }

    /**
     * The player-side UUID list also remembers bonded pets in unloaded chunks, so
     * a second creature cannot create a competing friendly faction just because
     * the original companion is momentarily outside simulation distance.
     */
    public static boolean hasOtherBondedCreature(ServerPlayer player, ChangedEntity excluded) {
        applyPendingBondDeaths(player);
        String excludedKey = excluded == null ? "" : excluded.getUUID().toString();
        if (playerBondData(player).getAllKeys().stream()
                .anyMatch(key -> !key.equals(excludedKey))) {
            return true;
        }
        if (!PlayerPersistentData.get(player).getBoolean(PLAYER_BONDS_SCANNED)) {
            loadedBondedCreatures(player);
        }
        return playerBondData(player).getAllKeys().stream()
                .anyMatch(key -> !key.equals(excludedKey));
    }

    public static void unregisterBond(ChangedEntity mob, ServerPlayer player) {
        removeCreatureBondState(mob, player.getUUID());
        playerBondData(player).remove(mob.getUUID().toString());
        BondedCreatureLifecycle.forget(player, mob.getUUID());
        BondedCreatureReleaseData.get(player.server)
                .clear(player.getUUID(), mob.getUUID());
        if (bondedPlayerUuids(mob).isEmpty()) {
            BondedCreatureLifecycle.untrack(mob);
        clearSuppressedMovementGoals(mob);
        }
    }

    /**
     * Applies manual releases made while this creature was unloaded.  This must
     * run before native pet promotion in the entity-join event.
     */
    public static boolean applyPendingManualReleases(ChangedEntity mob) {
        if (!(mob.level() instanceof net.minecraft.server.level.ServerLevel level)) {
            return false;
        }
        Set<UUID> owners = BondedCreatureReleaseData.get(level.getServer())
                .consume(mob.getUUID());
        for (UUID ownerUuid : owners) {
            ServerPlayer online = level.getServer().getPlayerList().getPlayer(ownerUuid);
            if (online != null) {
                BondReleaseService.finishLoaded(mob, online);
            } else removeCreatureBondState(mob, ownerUuid);
        }
        if (bondedPlayerUuids(mob).isEmpty()) {
            BondedCreatureLifecycle.untrack(mob);
        clearSuppressedMovementGoals(mob);
        }
        return !owners.isEmpty();
    }

    /** Returns every player UUID whose bond is stored on this creature. */
    public static Set<UUID> bondedPlayerUuids(ChangedEntity mob) {
        Set<UUID> players = new LinkedHashSet<>();
        CompoundTag bonds = existingChild(mob, BONDS);
        if (bonds == null) {
            return players;
        }
        for (String key : bonds.getAllKeys()) {
            try {
                players.add(UUID.fromString(key));
            } catch (IllegalArgumentException ignored) {
                // Malformed old keys are discarded when the creature dies.
            }
        }
        return players;
    }

    /**
     * Permanently ends every bond held by a dying creature.  Online owners are
     * cleaned immediately; offline owners receive a persistent tombstone that
     * is consumed on their next login.
     */
    public static void breakBondsOnDeath(ChangedEntity mob) {
        if (!(mob.level() instanceof net.minecraft.server.level.ServerLevel level)) {
            return;
        }
        Set<UUID> bondedPlayers = bondedPlayerUuids(mob);
        if (bondedPlayers.isEmpty()) {
            return;
        }

        BondedCreatureLifecycle.untrack(mob);
        clearSuppressedMovementGoals(mob);
        BondedCreatureDeathData deaths = BondedCreatureDeathData.get(level.getServer());
        CompoundTag notice = new CompoundTag();
        notice.putString("Name", mob.getDisplayName().getString());
        notice.putString("Dimension", level.dimension().location().toString());
        notice.putLong("Position", mob.blockPosition().asLong());
        for (UUID playerUuid : bondedPlayers) {
            ServerPlayer online = level.getServer().getPlayerList().getPlayer(playerUuid);
            if (online != null) {
                notice.putBoolean("Notified", true);
                sendBondDeathLocation(online, notice);
                playerBondData(online).remove(mob.getUUID().toString());
                BondedCreatureLifecycle.forget(online, mob.getUUID());
                PlayerRelationshipSettings.forgetContact(online, mob.getUUID());
            } else {
                notice.putBoolean("Notified", false);
                deaths.markDead(playerUuid, mob.getUUID(), notice);
            }
        }

        CompoundTag social = data(mob);
        social.remove(BONDS);
        social.remove(PET_OWNER);
        social.remove(FOLLOW_OWNER);
        social.remove(PET_DEFENSE_PLAYER);
        social.remove(PET_DEFENSE_UNTIL);
        social.remove(PET_DEFENSE_FORCED);
        clearFriendlySuitState(social);
        social.remove(ORGANIC_EVACUATION_PLAYER);
        social.remove(ORGANIC_EVACUATION_UNTIL);
    }

    /** Applies death records that accumulated while this player was offline. */
    public static void applyPendingBondDeaths(ServerPlayer player) {
        for (var entry : BondedCreatureDeathData.get(player.server)
                .consume(player.getUUID()).entrySet()) {
            UUID creature = entry.getKey();
            if (!entry.getValue().getBoolean("Notified")) sendBondDeathLocation(player, entry.getValue());
            playerBondData(player).remove(creature.toString());
            BondedCreatureLifecycle.forget(player, creature);
            PlayerRelationshipSettings.forgetContact(player, creature);
        }
    }

    private static void sendBondDeathLocation(ServerPlayer player, CompoundTag notice) {
        if (!notice.contains("Position", Tag.TAG_LONG) || notice.getString("Dimension").isEmpty()) return;
        var pos = net.minecraft.core.BlockPos.of(notice.getLong("Position"));
        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                "message.changed_synergy.bond.death_location", notice.getString("Name"),
                notice.getString("Dimension"), pos.getX(), pos.getY(), pos.getZ()));
    }

    /** Removes a player-side bond after its forced chunk has repeatedly loaded without the entity. */
    public static void forgetMissingBond(ServerPlayer player, UUID creatureUuid) {
        playerBondData(player).remove(creatureUuid.toString());
        BondedCreatureDeathData.get(player.server).clear(player.getUUID(), creatureUuid);
        BondedCreatureReleaseData.get(player.server).clear(player.getUUID(), creatureUuid);
    }

    /** Explicitly preserves the bond registry when Minecraft replaces a player on death. */
    public static void copyPlayerBondData(ServerPlayer original, ServerPlayer clone) {
        CompoundTag source = PlayerPersistentData.get(original);
        CompoundTag target = PlayerPersistentData.get(clone);
        if (source.contains(PLAYER_BONDS, Tag.TAG_COMPOUND)) {
            target.put(PLAYER_BONDS, source.getCompound(PLAYER_BONDS).copy());
        }
        if (source.contains(PLAYER_BONDS_SCANNED, Tag.TAG_BYTE)) {
            target.putBoolean(PLAYER_BONDS_SCANNED, source.getBoolean(PLAYER_BONDS_SCANNED));
        }
    }

    /** Re-keys only an existing player-side bond; ordinary friend cards are handled separately. */
    public static void replacePlayerBondReference(
            ServerPlayer player,
            UUID previousId,
            UUID replacementId) {
        if (previousId.equals(replacementId)) {
            return;
        }
        CompoundTag bonds = playerBondData(player);
        String previousKey = previousId.toString();
        if (bonds.getBoolean(previousKey)) {
            bonds.remove(previousKey);
            bonds.putBoolean(replacementId.toString(), true);
        }
        BondedCreatureDeathData.get(player.server)
                .clear(player.getUUID(), previousId);
        BondedCreatureReleaseData.get(player.server)
                .clear(player.getUUID(), previousId);
    }

    /** Restores the player-side half of a bond after a mask rebuilds its creature. */
    public static void restorePlayerBondReference(
            ServerPlayer player,
            UUID previousId,
            ChangedEntity replacement) {
        restorePlayerBondReference(
                player, previousId, replacement, replacement.getUUID());
    }

    /** Also works while the rebuilt entity's chunk is unloaded. */
    public static void restorePlayerBondReference(
            ServerPlayer player,
            UUID previousId,
            @Nullable ChangedEntity replacement,
            UUID replacementId) {
        CompoundTag bonds = playerBondData(player);
        bonds.remove(previousId.toString());
        bonds.putBoolean(replacementId.toString(), true);
        BondedCreatureDeathData deaths = BondedCreatureDeathData.get(player.server);
        deaths.clear(player.getUUID(), previousId);
        deaths.clear(player.getUUID(), replacementId);
        BondedCreatureReleaseData releases = BondedCreatureReleaseData.get(player.server);
        releases.clear(player.getUUID(), previousId);
        releases.clear(player.getUUID(), replacementId);
        BondedCreatureLifecycle.replaceReference(
                player, previousId, replacementId);
        if (replacement != null) {
            PlayerRelationshipSettings.rememberContact(player, replacement, true);
        }
    }

    private static void removeCreatureBondState(ChangedEntity mob, UUID ownerUuid) {
        CompoundTag social = data(mob);
        CompoundTag bonds = child(mob, BONDS);
        boolean hadBondRecord = bonds.contains(ownerUuid.toString());
        boolean wasPetOwner = social.hasUUID(PET_OWNER)
                && ownerUuid.equals(social.getUUID(PET_OWNER));
        if (hadBondRecord || wasPetOwner) {
            CreaturePersonality.recognizeBond(mob, ownerUuid);
        }
        bonds.remove(ownerUuid.toString());
        child(mob, PROVOKED).remove(ownerUuid.toString());
        child(mob, FRIENDLY_HITS).remove(ownerUuid.toString());
        child(mob, JEALOUS_FORMS).remove(ownerUuid.toString());

        if (wasPetOwner) {
            social.remove(PET_OWNER);
            social.remove(FOLLOW_OWNER);
            social.remove(PET_DEFENSE_PLAYER);
            social.remove(PET_DEFENSE_UNTIL);
        }
        if (social.hasUUID(FRIENDLY_SUIT_PLAYER)
                && ownerUuid.equals(social.getUUID(FRIENDLY_SUIT_PLAYER))) {
            clearFriendlySuitState(social);
        }
        if (social.hasUUID(SECONDARY_GRAB_PLAYER)
                && ownerUuid.equals(social.getUUID(SECONDARY_GRAB_PLAYER))) {
            social.remove(SECONDARY_GRAB_PLAYER);
        }
        if (social.hasUUID(ORGANIC_EVACUATION_PLAYER)
                && ownerUuid.equals(social.getUUID(ORGANIC_EVACUATION_PLAYER))) {
            social.remove(ORGANIC_EVACUATION_PLAYER);
            social.remove(ORGANIC_EVACUATION_UNTIL);
        }
        if (wasPetOwner || mob instanceof TamableLatexEntity nativePet
                && ownerUuid.equals(nativePet.getOwnerUUID())) {
            demoteNativePet(mob, ownerUuid);
        }
        if (child(mob, BONDS).getAllKeys().isEmpty() && !social.hasUUID(PET_OWNER)) {
            restoreSuppressedMovementGoals(mob);
        }
    }

    /** Removes Changed's or Changed Addon's native taming state as well. */
    private static void demoteNativePet(ChangedEntity mob, UUID ownerUuid) {
        if (!(mob instanceof TamableLatexEntity nativePet)
                || !ownerUuid.equals(nativePet.getOwnerUUID())) {
            return;
        }
        try {
            nativePet.setFollowOwner(false);
            invokeMethod(mob, "setTame", new Class<?>[]{boolean.class}, false);
            invokeMethod(mob, "setOwnerUUID", new Class<?>[]{UUID.class}, (Object) null);
            mob.getNavigation().stop();
            mob.setTarget(null);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            ChangedSynergyMod.LOGGER.warn(
                    "Could not remove native pet state from released {}",
                    mob.getType(), exception);
        }
    }

    /** True when the bonded owner now wears a permanent form other than this pet's form. */
    public static boolean isBondedOwnerInOtherForm(ChangedEntity mob, ServerPlayer player) {
        if (!isBonded(mob, player) || mob.getSelfVariant() == null) {
            return false;
        }
        var playerVariant = ProcessTransfur.getPlayerTransfurVariant(player);
        return playerVariant != null
                && !playerVariant.isTemporaryFromSuit()
                && playerVariant.getParent() != mob.getSelfVariant();
    }

    /** Claims the one-time jealous greeting for each distinct new owner form. */
    public static boolean claimJealousFormGreeting(ChangedEntity mob, ServerPlayer player) {
        CompoundTag forms = child(mob, JEALOUS_FORMS);
        String playerKey = player.getUUID().toString();
        if (!isBondedOwnerInOtherForm(mob, player)) {
            forms.remove(playerKey);
            return false;
        }
        String form = ProcessTransfur.getPlayerTransfurVariant(player).getParent().getFormId().toString();
        if (form.equals(forms.getString(playerKey))) {
            return false;
        }
        forms.putString(playerKey, form);
        return true;
    }

    public static void beginFriendlySuit(
            ChangedEntity mob,
            ServerPlayer player,
            boolean emergency,
            boolean combat) {
        CompoundTag social = data(mob);
        boolean continuing = social.hasUUID(FRIENDLY_SUIT_PLAYER)
                && player.getUUID().equals(social.getUUID(FRIENDLY_SUIT_PLAYER));
        social.putUUID(FRIENDLY_SUIT_PLAYER, player.getUUID());
        social.putBoolean(FRIENDLY_SUIT_EMERGENCY,
                emergency || continuing && social.getBoolean(FRIENDLY_SUIT_EMERGENCY));
        social.putBoolean(FRIENDLY_SUIT_COMBAT,
                combat || continuing && social.getBoolean(FRIENDLY_SUIT_COMBAT));
        if (!continuing) {
            social.putLong(FRIENDLY_SUIT_STARTED, mob.level().getGameTime());
            social.putInt(FRIENDLY_SUIT_RELEASE_REQUESTS_REQUIRED, 1);
            social.putInt(FRIENDLY_SUIT_RELEASE_REQUESTS_ACCEPTED, 0);
            social.remove(FRIENDLY_SUIT_NEXT_RELEASE_REQUEST);
            social.putBoolean(FRIENDLY_SUIT_HOLD_ANNOUNCED, false);
            social.putBoolean(FRIENDLY_SUIT_CONCERN_RECORDED, false);
        }
    }

    public static boolean isFriendlySuitActive(ChangedEntity mob, ServerPlayer player) {
        CompoundTag social = data(mob);
        return social.hasUUID(FRIENDLY_SUIT_PLAYER)
                && player.getUUID().equals(social.getUUID(FRIENDLY_SUIT_PLAYER));
    }

    public static boolean isEmergencySuitActive(ChangedEntity mob, ServerPlayer player) {
        return isFriendlySuitActive(mob, player)
                && data(mob).getBoolean(FRIENDLY_SUIT_EMERGENCY);
    }

    public static boolean isCombatSuitActive(ChangedEntity mob, ServerPlayer player) {
        return isFriendlySuitActive(mob, player)
                && data(mob).getBoolean(FRIENDLY_SUIT_COMBAT);
    }

    public static long friendlySuitStarted(ChangedEntity mob) {
        return data(mob).getLong(FRIENDLY_SUIT_STARTED);
    }

    public static void configureFriendlySuitReleaseRequests(
            ChangedEntity mob,
            ServerPlayer player,
            int required) {
        if (!isFriendlySuitActive(mob, player)) {
            return;
        }
        CompoundTag social = data(mob);
        social.putInt(FRIENDLY_SUIT_RELEASE_REQUESTS_REQUIRED,
                Mth.clamp(required, 1, 3));
        social.putInt(FRIENDLY_SUIT_RELEASE_REQUESTS_ACCEPTED, 0);
        social.remove(FRIENDLY_SUIT_NEXT_RELEASE_REQUEST);
        social.putBoolean(FRIENDLY_SUIT_HOLD_ANNOUNCED, false);
    }

    public static int friendlySuitReleaseRequestsRequired(
            ChangedEntity mob,
            ServerPlayer player) {
        if (!isFriendlySuitActive(mob, player)) {
            return 1;
        }
        return Mth.clamp(data(mob).getInt(
                FRIENDLY_SUIT_RELEASE_REQUESTS_REQUIRED), 1, 3);
    }

    /** Returns the new accepted count, or -1 while the short click debounce is active. */
    public static int acceptFriendlySuitReleaseRequest(
            ChangedEntity mob,
            ServerPlayer player,
            long debounceTicks) {
        if (!isFriendlySuitActive(mob, player)) {
            return -1;
        }
        CompoundTag social = data(mob);
        long now = mob.level().getGameTime();
        if (social.getLong(FRIENDLY_SUIT_NEXT_RELEASE_REQUEST) > now) {
            return -1;
        }
        int accepted = Math.min(3,
                social.getInt(FRIENDLY_SUIT_RELEASE_REQUESTS_ACCEPTED) + 1);
        social.putInt(FRIENDLY_SUIT_RELEASE_REQUESTS_ACCEPTED, accepted);
        social.putLong(FRIENDLY_SUIT_NEXT_RELEASE_REQUEST,
                now + Math.max(1L, debounceTicks));
        return accepted;
    }

    /** Claims the single ready-to-release line for this wrapping session. */
    public static boolean claimFriendlySuitHoldAnnouncement(
            ChangedEntity mob,
            ServerPlayer player) {
        if (!isFriendlySuitActive(mob, player)) {
            return false;
        }
        CompoundTag social = data(mob);
        if (social.getBoolean(FRIENDLY_SUIT_HOLD_ANNOUNCED)) {
            return false;
        }
        social.putBoolean(FRIENDLY_SUIT_HOLD_ANNOUNCED, true);
        return true;
    }

    /** Prevents one rescue session from increasing concern more than once. */
    public static boolean claimFriendlySuitConcernRecord(
            ChangedEntity mob,
            ServerPlayer player) {
        if (!isFriendlySuitActive(mob, player)) {
            return false;
        }
        CompoundTag social = data(mob);
        if (social.getBoolean(FRIENDLY_SUIT_CONCERN_RECORDED)) {
            return false;
        }
        social.putBoolean(FRIENDLY_SUIT_CONCERN_RECORDED, true);
        return true;
    }

    public static void endFriendlySuit(ChangedEntity mob, ServerPlayer player) {
        CompoundTag social = data(mob);
        if (social.hasUUID(FRIENDLY_SUIT_PLAYER)
                && player.getUUID().equals(social.getUUID(FRIENDLY_SUIT_PLAYER))) {
            clearFriendlySuitState(social);
        }
    }

    private static void clearFriendlySuitState(CompoundTag social) {
        social.remove(FRIENDLY_SUIT_PLAYER);
        social.remove(FRIENDLY_SUIT_EMERGENCY);
        social.remove(FRIENDLY_SUIT_COMBAT);
        social.remove(FRIENDLY_SUIT_STARTED);
        social.remove(FRIENDLY_SUIT_RELEASE_REQUESTS_REQUIRED);
        social.remove(FRIENDLY_SUIT_RELEASE_REQUESTS_ACCEPTED);
        social.remove(FRIENDLY_SUIT_NEXT_RELEASE_REQUEST);
        social.remove(FRIENDLY_SUIT_HOLD_ANNOUNCED);
        social.remove(FRIENDLY_SUIT_CONCERN_RECORDED);
    }

    public static boolean canStartEmergencyRescue(ChangedEntity mob) {
        return data(mob).getLong(EMERGENCY_RESCUE_COOLDOWN) <= mob.level().getGameTime();
    }

    public static void delayEmergencyRescue(ChangedEntity mob, long ticks) {
        data(mob).putLong(EMERGENCY_RESCUE_COOLDOWN,
                mob.level().getGameTime() + Math.max(1L, ticks));
    }

    /** @return true only for the first attack remembered from this player. */
    public static boolean markProvoked(ChangedEntity mob, ServerPlayer player) {
        clearSecondaryTransfurSettlement(mob, player);
        if (isBonded(mob, player)) {
            return false;
        }
        CompoundTag provoked = child(mob, PROVOKED);
        String key = player.getUUID().toString();
        boolean first = !isProvoked(mob, player);
        provoked.putLong(key, mob.level().getGameTime() + PROVOCATION_DURATION);
        // Commit before spreading to Chiefs so revisiting the same resident cannot recurse.
        if (first) net.parkabird.changedsynergy.npc.CampMembershipService.breakChiefPeace(mob, player);
        return first;
    }

    public static boolean isProvoked(ChangedEntity mob, ServerPlayer player) {
        if (hasRelationshipBetrayal(mob, player)) {
            return true;
        }
        CompoundTag provoked = existingChild(mob, PROVOKED);
        if (provoked == null) {
            return false;
        }
        String key = player.getUUID().toString();
        if (provoked.contains(key, Tag.TAG_BYTE)) {
            if (!provoked.getBoolean(key)) {
                provoked.remove(key);
                return false;
            }
            // Version 1 stored permanent booleans. Give an old active grudge a
            // short final combat window, then let social disposition take over.
            provoked.putLong(key, mob.level().getGameTime() + PROVOCATION_DURATION / 2L);
        }
        if (!provoked.contains(key, Tag.TAG_LONG)) {
            return false;
        }
        if (provoked.getLong(key) > mob.level().getGameTime()) {
            return true;
        }
        provoked.remove(key);
        CompoundTag friendlyHits = existingChild(mob, FRIENDLY_HITS);
        if (friendlyHits != null) {
            friendlyHits.remove(key);
        }
        return false;
    }

    public static void refreshProvocation(ChangedEntity mob, ServerPlayer player) {
        if (isProvoked(mob, player)) {
            child(mob, PROVOKED).putLong(
                    player.getUUID().toString(),
                    mob.level().getGameTime() + PROVOCATION_DURATION);
        }
    }

    public static void clearProvocation(ChangedEntity mob, ServerPlayer player) {
        if (hasRelationshipBetrayal(mob, player)) {
            return;
        }
        child(mob, PROVOKED).remove(player.getUUID().toString());
        child(mob, FRIENDLY_HITS).remove(player.getUUID().toString());
        clearPillarAlertHostility(mob, player);
    }

    /** Temporarily suspends stranger polite neutrality during a White Latex Pillar capture alert. */
    public static void markPillarAlertHostility(ChangedEntity mob, ServerPlayer player, long durationTicks) {
        if (isBonded(mob, player) || isOrganic(mob)) {
            return;
        }
        long until = mob.level().getGameTime() + Math.max(1L, durationTicks);
        CompoundTag entries = child(mob, PILLAR_ALERT_HOSTILITY);
        String key = player.getUUID().toString();
        long current = entries.contains(key, Tag.TAG_LONG) ? entries.getLong(key) : 0L;
        if (until > current) {
            entries.putLong(key, until);
        }
    }

    public static boolean hasPillarAlertHostility(ChangedEntity mob, ServerPlayer player) {
        CompoundTag entries = existingChild(mob, PILLAR_ALERT_HOSTILITY);
        if (entries == null) {
            return false;
        }
        String key = player.getUUID().toString();
        if (!entries.contains(key, Tag.TAG_LONG)) {
            return false;
        }
        if (entries.getLong(key) > mob.level().getGameTime()) {
            return true;
        }
        entries.remove(key);
        return false;
    }

    public static void clearPillarAlertHostility(ChangedEntity mob, ServerPlayer player) {
        CompoundTag entries = existingChild(mob, PILLAR_ALERT_HOSTILITY);
        if (entries != null) {
            entries.remove(player.getUUID().toString());
        }
    }

    public static boolean hasHostilityToward(ChangedEntity mob, ServerPlayer player) {
        return representsPlayer(mob.getTarget(), player)
                || representsPlayer(mob.getLastHurtByMob(), player)
                || representsPlayer(mob.getKillCredit(), player)
                || representsPlayer(mob.getLastHurtMob(), player)
                || mob instanceof NeutralMob neutral
                        && player.getUUID().equals(neutral.getPersistentAngerTarget())
                || HuntMemory.targets(mob, player);
    }

    private static boolean representsPlayer(@Nullable Entity entity, ServerPlayer player) {
        if (entity instanceof Player candidate) return player.getUUID().equals(candidate.getUUID());
        if (entity instanceof ChangedEntity body
                && net.parkabird.changedsynergy.compat.TrueTransfurCompat.isInstinctBody(body)) {
            ServerPlayer owner = net.parkabird.changedsynergy.compat.TrueTransfurCompat.bodyOwner(body);
            return owner != null && player.getUUID().equals(owner.getUUID());
        }
        return false;
    }

    public static void clearHostilityToward(ChangedEntity mob, ServerPlayer player) {
        clearHostilityToward(mob, player, true);
    }

    /**
     * Clears a companion's stale owner target without destroying a valid
     * owner-follow path that another goal has already calculated this tick.
     */
    public static void clearOwnerHostility(ChangedEntity mob, ServerPlayer player) {
        clearHostilityToward(mob, player, false);
    }

    private static void clearHostilityToward(
            ChangedEntity mob,
            ServerPlayer player,
            boolean stopNavigation) {
        if (hasRelationshipBetrayal(mob, player) && !shouldRemainNeutral(mob, player)) {
            return;
        }
        boolean wasHostile = hasHostilityToward(mob, player)
                || CreatureCacheGuardService.isDefendingAgainst(mob, player);
        clearPillarAlertHostility(mob, player);
        CreatureCacheGuardService.standDownTowards(mob, player);
        if (representsPlayer(mob.getTarget(), player)) {
            mob.setTarget(null);
        }
        clearRevengeMemoryToward(mob, player);
        net.parkabird.changedsynergy.event.LatexSocialEvents.clearPendingCombatReactions(mob, player);
        if (wasHostile && mob.getTarget() == null) {
            mob.setAggressive(false);
            mob.setSprinting(false);
            if (stopNavigation) mob.getNavigation().stop();
        }
    }

    public static void clearRevengeMemoryToward(ChangedEntity mob, ServerPlayer player) {
        if (representsPlayer(mob.getLastHurtByMob(), player)) {
            mob.setLastHurtByMob(null);
        }
        if (representsPlayer(mob.getKillCredit(), player)) {
            mob.setLastHurtByPlayer(null);
        }
        if (representsPlayer(mob.getLastHurtMob(), player)) {
            mob.setLastHurtMob(null);
        }
        if (mob instanceof NeutralMob neutral
                && player.getUUID().equals(neutral.getPersistentAngerTarget())) {
            neutral.stopBeingAngry();
        }
        if (HuntMemory.targets(mob, player)) {
            HuntMemory.clear(mob);
        }
    }

    /**
     * A bonded companion must not retain panic or avoidance goals that make it
     * deliberately flee its host. Ordinary wandering remains installed so the
     * wheel's wander mode still works; the high-priority Synergy follow goal
     * takes MOVE control whenever follow mode requires it.
     *
     * Goal selectors are iterated during the entity tick. Queueing the mutation
     * until the end of the server tick prevents ConcurrentModificationException
     * when a bond is added or audited from inside that tick.
     */
    public static void suppressBondedAvoidanceGoals(ChangedEntity mob) {
        queueGoalMutation(
                mob,
                bondEnabled(mob)
                        ? GoalMutation.SUPPRESS
                        : GoalMutation.RESTORE);
    }

    private static void applyBondedGoalSuppression(ChangedEntity mob) {
        if (mob instanceof net.ltxprogrammer.changed.entity.beast.AbstractAquaticEntity
                && mob.goalSelector.getAvailableGoals().stream()
                        .noneMatch(wrapped -> wrapped.getGoal() instanceof BondedShoreWaitGoal)) {
            mob.goalSelector.addGoal(-2, new BondedShoreWaitGoal(mob));
        }
        if (mob.goalSelector.getAvailableGoals().stream()
                .noneMatch(wrapped -> wrapped.getGoal() instanceof BondedFollowGoal)) {
            // Some native/Add-on tame-state refreshes rebuild their goal list
            // after EntityJoinLevelEvent. Restore Synergy's authoritative
            // follow goal at the safe end-of-tick mutation point.
            mob.goalSelector.addGoal(
                    BondedFollowGoal.PRIORITY,
                    new BondedFollowGoal(mob));
        }
        List<SuppressedMovementGoal> incompatible = mob.goalSelector.getAvailableGoals().stream()
                .filter(wrapped -> isBondIncompatibleMovementGoal(wrapped.getGoal()))
                .map(wrapped -> new SuppressedMovementGoal(
                        wrapped.getPriority(), wrapped.getGoal()))
                .toList();
        if (incompatible.isEmpty()) {
            return;
        }
        List<SuppressedMovementGoal> stored = SUPPRESSED_MOVEMENT_GOALS
                .computeIfAbsent(mob.getUUID(), ignored -> new ArrayList<>());
        for (SuppressedMovementGoal entry : incompatible) {
            if (stored.stream().noneMatch(existing -> existing.goal() == entry.goal())) {
                stored.add(entry);
            }
        }
        incompatible.stream()
                .map(SuppressedMovementGoal::goal)
                .forEach(mob.goalSelector::removeGoal);
    }

    private static void restoreSuppressedMovementGoals(ChangedEntity mob) {
        queueGoalMutation(mob, GoalMutation.RESTORE);
    }

    public static void clearSuppressedMovementGoals(ChangedEntity mob) {
        if (mob != null) {
            SUPPRESSED_MOVEMENT_GOALS.remove(mob.getUUID());
        }
    }

    public static void clearServerCaches() {
        SUPPRESSED_MOVEMENT_GOALS.clear();
        ESCORT_SCAN_CACHE.clear();
    }

    private static void applySuppressedGoalRestoration(ChangedEntity mob) {
        List<SuppressedMovementGoal> suppressed = SUPPRESSED_MOVEMENT_GOALS.remove(mob.getUUID());
        if (suppressed == null) {
            return;
        }
        suppressed.forEach(entry ->
                mob.goalSelector.addGoal(entry.priority(), entry.goal()));
    }

    private static void queueGoalMutation(ChangedEntity mob, GoalMutation mutation) {
        SafeEntityMutationQueue.queue(mob, "social_goal_mutation", () -> {
            if (!(mob.level() instanceof ServerLevel)) {
                return;
            }
            boolean stillCompanion = bondEnabled(mob)
                    && (!bondedPlayerUuids(mob).isEmpty()
                            || petOwnerUuid(mob).isPresent());
            if (mutation == GoalMutation.SUPPRESS && stillCompanion) {
                applyBondedGoalSuppression(mob);
            } else if (mutation == GoalMutation.RESTORE && !stillCompanion) {
                applySuppressedGoalRestoration(mob);
            }
        });
    }

    private record SuppressedMovementGoal(int priority, Goal goal) {
    }

    private enum GoalMutation {
        SUPPRESS,
        RESTORE
    }

    private static boolean isBondIncompatibleMovementGoal(Goal goal) {
        if (goal instanceof AvoidEntityGoal<?> || goal instanceof PanicGoal) {
            return true;
        }
        String name = goal.getClass().getSimpleName();
        return name.equals("LatexFollowOwnerGoal")
                || name.equals("AvoidCatlikeOrCatGoal")
                || name.contains("Avoid")
                || name.contains("Flee")
                || name.contains("Retreat")
                || name.contains("Panic")
                || name.contains("RunAway")
                || name.contains("LowHealth") && name.endsWith("Goal");
    }

    /** Builds from confusion to a warning, then hostility after abuse or a major blow. */
    public static FriendlyHitStage recordFriendlyHit(
            ChangedEntity mob,
            ServerPlayer player,
            float damage) {
        if (isProvoked(mob, player)) {
            return FriendlyHitStage.HOSTILE;
        }

        CompoundTag warnings = child(mob, FRIENDLY_HITS);
        String key = player.getUUID().toString();
        CompoundTag warning = warnings.contains(key, Tag.TAG_COMPOUND)
                ? warnings.getCompound(key)
                : new CompoundTag();
        long now = mob.level().getGameTime();
        if (now - warning.getLong("LastHit") > FRIENDLY_HIT_WINDOW) {
            warning = new CompoundTag();
        }

        int count = warning.getInt("Count") + 1;
        float totalDamage = warning.getFloat("Damage") + Math.max(0.0F, damage);
        warning.putInt("Count", count);
        warning.putFloat("Damage", totalDamage);
        warning.putLong("LastHit", now);
        warnings.put(key, warning);

        double tolerance = CreaturePersonality.damageToleranceMultiplier(mob, player);
        float majorBlow = (float)(Math.max(6.0F, mob.getMaxHealth() * 0.28F) * tolerance);
        float accumulatedLimit =
                (float)(Math.max(10.0F, mob.getMaxHealth() * 0.5F) * tolerance);
        int hitLimit = CreaturePersonality.friendlyHitLimit(mob, player);
        if (count >= hitLimit || damage >= majorBlow || totalDamage >= accumulatedLimit) {
            markProvoked(mob, player);
            warnings.remove(key);
            return FriendlyHitStage.HOSTILE;
        }
        return count == 1 ? FriendlyHitStage.CONFUSED : FriendlyHitStage.WARNING;
    }

    /**
     * Keeps revenge/attack goals quiet long enough for the confusion or final-warning
     * reaction to finish. A later hit is still counted normally and refreshes this grace.
     */
    public static void beginWarningGrace(ChangedEntity mob, ServerPlayer player, long durationTicks) {
        CompoundTag social = data(mob);
        social.putUUID(WARNING_PLAYER, player.getUUID());
        social.putLong(WARNING_UNTIL, mob.level().getGameTime() + Math.max(1L, durationTicks));
    }

    public static boolean isWarningGraceActive(ChangedEntity mob, ServerPlayer player) {
        CompoundTag social = data(mob);
        if (!social.hasUUID(WARNING_PLAYER)
                || !player.getUUID().equals(social.getUUID(WARNING_PLAYER))) {
            return false;
        }
        if (social.getLong(WARNING_UNTIL) > mob.level().getGameTime()) {
            return true;
        }
        social.remove(WARNING_PLAYER);
        social.remove(WARNING_UNTIL);
        return false;
    }

    public static void clearWarningGrace(ChangedEntity mob, ServerPlayer player) {
        CompoundTag social = data(mob);
        if (social.hasUUID(WARNING_PLAYER)
                && player.getUUID().equals(social.getUUID(WARNING_PLAYER))) {
            social.remove(WARNING_PLAYER);
            social.remove(WARNING_UNTIL);
        }
    }

    /** Marks the target whose secondary-transfur hold must not be broken by combat AI. */
    public static void beginSecondaryGrab(ChangedEntity mob, ServerPlayer player) {
        data(mob).putUUID(SECONDARY_GRAB_PLAYER, player.getUUID());
    }

    public static boolean isSecondaryGrabActive(ChangedEntity mob, ServerPlayer player) {
        CompoundTag social = data(mob);
        return social.hasUUID(SECONDARY_GRAB_PLAYER)
                && player.getUUID().equals(social.getUUID(SECONDARY_GRAB_PLAYER));
    }

    public static void endSecondaryGrab(ChangedEntity mob, ServerPlayer player) {
        CompoundTag social = data(mob);
        if (social.hasUUID(SECONDARY_GRAB_PLAYER)
                && player.getUUID().equals(social.getUUID(SECONDARY_GRAB_PLAYER))) {
            social.remove(SECONDARY_GRAB_PLAYER);
        }
    }

    /**
     * Treats a completed punitive secondary transfur as the end of the current
     * fight. Long-term familiarity and faction reputation are intentionally
     * retained, but this individual cannot immediately reacquire or re-grab
     * the player until the player starts a new aggressive incident.
     */
    public static void settleAfterSecondaryTransfur(
            ChangedEntity mob,
            ServerPlayer player) {
        settleCurrentConflict(mob, player);
    }

    /**
     * A negotiated release is also a concluded incident.  Keep the same
     * durable cease-fire used after a punitive second transfur so native and
     * Addon target goals cannot immediately acquire the just-released player.
     * A later player attack clears this marker and starts a new incident.
     */
    public static void settleAfterNegotiatedRelease(
            ChangedEntity mob,
            ServerPlayer player) {
        settleConflictAfterCommandRelease(mob, player);
        CreaturePersonality.setFamiliarity(mob, player,
                Math.max(0, CreaturePersonality.familiarity(mob, player)));
        CreaturePersonality.establishRelationship(mob, player);
    }

    /** Clears combat hostility and recent betrayal flags without creating free friendship. */
    public static void settleConflictAfterCommandRelease(
            ChangedEntity mob,
            ServerPlayer player) {
        settleCurrentConflict(mob, player);
        TakeoverConflictMemory.clear(mob, player);
        child(mob, PAT_TRUCE_BETRAYALS).remove(player.getStringUUID());
        child(mob, RELATIONSHIP_BETRAYALS).remove(player.getStringUUID());
    }

    private static void settleCurrentConflict(
            ChangedEntity mob,
            ServerPlayer player) {
        String key = player.getStringUUID();
        child(mob, SECONDARY_TRANSFUR_SETTLED).putBoolean(key, true);
        child(mob, PROVOKED).remove(key);
        child(mob, FRIENDLY_HITS).remove(key);
        clearWarningGrace(mob, player);
        clearTruce(mob, player);
        endSecondaryGrab(mob, player);

        clearHostilityToward(mob, player);
    }

    public static boolean isSettledAfterSecondaryTransfur(
            ChangedEntity mob,
            ServerPlayer player) {
        return child(mob, SECONDARY_TRANSFUR_SETTLED)
                .getBoolean(player.getStringUUID());
    }

    public static void clearSecondaryTransfurSettlement(
            ChangedEntity mob,
            ServerPlayer player) {
        child(mob, SECONDARY_TRANSFUR_SETTLED)
                .remove(player.getStringUUID());
    }

    /**
     * Marks a short, consensual social-wheel hug. The optional Addon bridge
     * uses this marker to distinguish it from hostile arm-grabs before calling
     * Changed's otherwise shared grab entry point.
     */
    public static void beginFriendlySocialHug(
            ChangedEntity mob,
            ServerPlayer player,
            long durationTicks) {
        CompoundTag social = data(mob);
        social.putUUID(FRIENDLY_HUG_PLAYER, player.getUUID());
        social.putLong(
                FRIENDLY_HUG_UNTIL,
                mob.level().getGameTime() + Math.max(1L, durationTicks));
    }

    public static boolean hasFriendlySocialHug(ChangedEntity mob) {
        return data(mob).hasUUID(FRIENDLY_HUG_PLAYER);
    }

    public static ServerPlayer friendlySocialHugPlayer(ChangedEntity mob) {
        CompoundTag social = data(mob);
        return social.hasUUID(FRIENDLY_HUG_PLAYER) && mob.getServer() != null
                ? mob.getServer().getPlayerList().getPlayer(social.getUUID(FRIENDLY_HUG_PLAYER))
                : null;
    }

    /**
     * Checks ownership of the friendly-hug marker without applying its timer.
     * Release cleanup uses this form so hostile QTE and damage code cannot take
     * over during the single tick in which an expired hug is being released.
     */
    public static boolean isFriendlySocialHugTarget(
            ChangedEntity mob,
            LivingEntity target) {
        CompoundTag social = data(mob);
        return social.hasUUID(FRIENDLY_HUG_PLAYER)
                && target.getUUID().equals(social.getUUID(FRIENDLY_HUG_PLAYER));
    }

    public static boolean isFriendlySocialHugActive(
            ChangedEntity mob,
            LivingEntity target) {
        return isFriendlySocialHugTarget(mob, target)
                && data(mob).getLong(FRIENDLY_HUG_UNTIL)
                        > mob.level().getGameTime();
    }

    public static long friendlySocialHugUntil(ChangedEntity mob) {
        return data(mob).getLong(FRIENDLY_HUG_UNTIL);
    }

    public static void endFriendlySocialHug(ChangedEntity mob) {
        CompoundTag social = data(mob);
        social.remove(FRIENDLY_HUG_PLAYER);
        social.remove(FRIENDLY_HUG_UNTIL);
    }

    /** Configurable low-health extraction used only by organic bonded creatures. */
    public static OrganicRescueMode organicRescueMode(ChangedEntity mob) {
        if (!isOrganic(mob)) {
            return OrganicRescueMode.OFF;
        }
        CompoundTag social = data(mob);
        if (!social.contains(ORGANIC_RESCUE_MODE, Tag.TAG_INT)) {
            social.putInt(
                    ORGANIC_RESCUE_MODE,
                    OrganicRescueMode.OFF.ordinal());
        }
        int ordinal = social.getInt(ORGANIC_RESCUE_MODE);
        OrganicRescueMode[] values = OrganicRescueMode.values();
        return ordinal >= 0 && ordinal < values.length
                ? values[ordinal]
                : OrganicRescueMode.OFF;
    }

    public static OrganicRescueMode cycleOrganicRescueMode(ChangedEntity mob) {
        OrganicRescueMode[] values = OrganicRescueMode.values();
        OrganicRescueMode current = organicRescueMode(mob);
        OrganicRescueMode next = values[(current.ordinal() + 1) % values.length];
        data(mob).putInt(ORGANIC_RESCUE_MODE, next.ordinal());
        return next;
    }

    public static void beginOrganicEvacuation(
            ChangedEntity mob,
            ServerPlayer player,
            long durationTicks) {
        CompoundTag social = data(mob);
        social.putUUID(ORGANIC_EVACUATION_PLAYER, player.getUUID());
        social.putLong(
                ORGANIC_EVACUATION_UNTIL,
                mob.level().getGameTime() + Math.max(1L, durationTicks));
    }

    public static boolean hasOrganicEvacuation(ChangedEntity mob) {
        return data(mob).hasUUID(ORGANIC_EVACUATION_PLAYER);
    }

    public static boolean isOrganicEvacuationTarget(
            ChangedEntity mob,
            LivingEntity target) {
        if (target == null) return false;
        CompoundTag social = data(mob);
        ServerPlayer owner = target instanceof ChangedEntity body
                ? net.parkabird.changedsynergy.compat.TrueTransfurCompat.bodyOwner(body) : null;
        return social.hasUUID(ORGANIC_EVACUATION_PLAYER)
                && (target.getUUID().equals(social.getUUID(ORGANIC_EVACUATION_PLAYER))
                    || owner != null && owner.getUUID().equals(social.getUUID(ORGANIC_EVACUATION_PLAYER)));
    }

    public static boolean isOrganicEvacuationActive(
            ChangedEntity mob,
            LivingEntity target) {
        return isOrganicEvacuationTarget(mob, target)
                && data(mob).getLong(ORGANIC_EVACUATION_UNTIL)
                        > mob.level().getGameTime();
    }

    public static void endOrganicEvacuation(ChangedEntity mob) {
        CompoundTag social = data(mob);
        social.remove(ORGANIC_EVACUATION_PLAYER);
        social.remove(ORGANIC_EVACUATION_UNTIL);
    }

    /** Safe scripted holds retain escape QTE while bypassing transfur damage. */
    public static boolean isFriendlyArmHoldTarget(
            ChangedEntity mob,
            LivingEntity target) {
        return isFriendlySocialHugTarget(mob, target)
                || CreaturePeerInteractionService.isPlayHold(mob, target)
                || SharedRestGoal.isCarryTarget(mob, target)
                || isOrganicEvacuationTarget(mob, target)
                || InvoluntaryTransfurNegotiation.isReleaseHoldTarget(
                        mob, target);
    }

    public static boolean isFriendlyArmHoldActive(
            ChangedEntity mob,
            LivingEntity target) {
        return isFriendlySocialHugActive(mob, target)
                || CreaturePeerInteractionService.isPlayHold(mob, target)
                || SharedRestGoal.isCarryTarget(mob, target)
                || isOrganicEvacuationActive(mob, target)
                || InvoluntaryTransfurNegotiation.isReleaseHoldActive(
                        mob, target);
    }

    /** Prevents an attacker from immediately re-grabbing an owner after a rescue hit. */
    public static void blockGrabAgainst(
            ChangedEntity mob,
            ServerPlayer player,
            long durationTicks) {
        CompoundTag social = data(mob);
        social.putUUID(GRAB_BLOCKED_PLAYER, player.getUUID());
        social.putLong(
                GRAB_BLOCKED_UNTIL,
                mob.level().getGameTime() + Math.max(1L, durationTicks));
    }

    public static boolean isGrabTemporarilyBlocked(
            ChangedEntity mob,
            ServerPlayer player) {
        CompoundTag social = data(mob);
        if (!social.hasUUID(GRAB_BLOCKED_PLAYER)
                || !player.getUUID().equals(social.getUUID(GRAB_BLOCKED_PLAYER))) {
            return false;
        }
        if (social.getLong(GRAB_BLOCKED_UNTIL) > mob.level().getGameTime()) {
            return true;
        }
        social.remove(GRAB_BLOCKED_PLAYER);
        social.remove(GRAB_BLOCKED_UNTIL);
        return false;
    }

    /** Native bodies cannot be re-transfurred, even while their form is being restored. */
    public static boolean allowsHostilePlayerTransfur(ServerPlayer player) {
        return !net.parkabird.changedsynergy.compat.TrueTransfurCompat.isInstinctShell(player)
                && !net.parkabird.changedsynergy.origin.NativeOriginService.isNative(player)
                && (ChangedSynergyConfig.COMMON.allowSecondaryTransfur.get()
                        || !ProcessTransfur.isPlayerTransfurred(player));
    }

    /** Single authoritative gate for hostile NPC-to-player grab attempts. */
    public static boolean mayInitiateHostileGrab(
            ChangedEntity mob,
            ServerPlayer player) {
        return !CreatureSocialProfile.isGrabMechanicExcluded(mob)
                && net.parkabird.changedsynergy.compat.FirearmCompat.ridingSuperbVehicle(player) == null
                && allowsHostilePlayerTransfur(player)
                && !LatexFusionIntent.nativeFusionAvailable(mob, player)
                && player.isAlive()
                && !player.isCreative()
                && !player.isSpectator()
                && !isGrabTemporarilyBlocked(mob, player)
                && !shouldRemainNeutral(mob, player);
    }

    /**
     * Applies one start roll to an otherwise valid hostile grab. A miss creates
     * a short per-target pause so a ticking ability cannot reroll immediately.
     */
    public static boolean passHostileGrabAttemptRoll(
            ChangedEntity mob,
            ServerPlayer player) {
        double chance = isOrganic(mob)
                ? ChangedSynergyConfig.COMMON.organicHostileGrabAttemptChance.get()
                : ChangedSynergyConfig.COMMON.hostileGrabAttemptChance.get();
        if (chance > 0 && HumanBoundaryService.isChallenged(mob, player)) chance = Math.min(1.0D, chance * 1.35D);
        if (chance >= 1.0D || mob.getRandom().nextDouble() < chance) {
            return true;
        }
        blockGrabAgainst(mob, player, 30L + mob.getRandom().nextInt(21));
        return false;
    }

    public static void beginTruce(ChangedEntity mob, ServerPlayer player, long durationTicks) {
        beginTruce(mob, player, durationTicks, false);
    }

    /** Starts the specific ceasefire granted by a player's pat. */
    public static void beginPatTruce(
            ChangedEntity mob,
            ServerPlayer player,
            long durationTicks) {
        beginTruce(mob, player, durationTicks, true);
    }

    private static void beginTruce(
            ChangedEntity mob,
            ServerPlayer player,
            long durationTicks,
            boolean fromPat) {
        if (hasRelationshipBetrayal(mob, player)) {
            return;
        }
        TakeoverConflictMemory.clear(mob, player);
        CompoundTag data = data(mob);
        data.putUUID(TRUCE_PLAYER, player.getUUID());
        data.putLong(TRUCE_UNTIL, mob.level().getGameTime() + Math.max(1L, durationTicks));
        data.putBoolean(TRUCE_FROM_PAT, fromPat);
        clearHostilityToward(mob, player);
        LatexCreatureCombatRules.disengageAlliesFor(player, mob);
    }

    public static boolean isPatTruced(ChangedEntity mob, ServerPlayer player) {
        return isTruced(mob, player) && data(mob).getBoolean(TRUCE_FROM_PAT);
    }

    public static boolean isTruced(ChangedEntity mob, ServerPlayer player) {
        CompoundTag data = data(mob);
        if (!data.hasUUID(TRUCE_PLAYER) || !player.getUUID().equals(data.getUUID(TRUCE_PLAYER))) {
            return false;
        }
        if (data.getLong(TRUCE_UNTIL) > mob.level().getGameTime()) {
            if (data.getBoolean(TRUCE_FROM_PAT)
                    && !ChangedSynergyConfig.COMMON.patPacification.get()) {
                data.remove(TRUCE_PLAYER);
                data.remove(TRUCE_UNTIL);
                data.remove(TRUCE_FROM_PAT);
                return false;
            }
            return true;
        }
        data.remove(TRUCE_PLAYER);
        data.remove(TRUCE_UNTIL);
        data.remove(TRUCE_FROM_PAT);
        return false;
    }

    public static boolean clearTruce(ChangedEntity mob, ServerPlayer player) {
        CompoundTag data = data(mob);
        if (!data.hasUUID(TRUCE_PLAYER) || !player.getUUID().equals(data.getUUID(TRUCE_PLAYER))) {
            return false;
        }
        data.remove(TRUCE_PLAYER);
        data.remove(TRUCE_UNTIL);
        data.remove(TRUCE_FROM_PAT);
        return true;
    }

    /** Remembers that this player attacked while a pat ceasefire was active. */
    public static void markPatTruceBetrayal(ChangedEntity mob, ServerPlayer player) {
        net.parkabird.changedsynergy.npc.CampMembershipService.breakChiefPeace(mob, player);
        clearSecondaryTransfurSettlement(mob, player);
        child(mob, PAT_TRUCE_BETRAYALS).putBoolean(player.getStringUUID(), true);
    }

    public static boolean hasBetrayedPatTruce(
            ChangedEntity mob,
            ServerPlayer player) {
        return child(mob, PAT_TRUCE_BETRAYALS).getBoolean(player.getStringUUID());
    }

    public static void markRelationshipBetrayal(
            ChangedEntity mob,
            ServerPlayer player) {
        if (!ChangedSynergyGameRules.enabled(
                mob.level(), ChangedSynergyGameRules.FRIENDSHIP_SYSTEM)) {
            return;
        }
        net.parkabird.changedsynergy.npc.CampMembershipService.breakChiefPeace(mob, player);
        clearSecondaryTransfurSettlement(mob, player);
        child(mob, RELATIONSHIP_BETRAYALS).putBoolean(player.getStringUUID(), true);
        child(mob, PROVOKED).remove(player.getStringUUID());
        child(mob, FRIENDLY_HITS).remove(player.getStringUUID());
        clearTruce(mob, player);
        clearWarningGrace(mob, player);
        CreaturePersonality.setSocialFollowing(mob, player, false);
    }

    public static boolean hasRelationshipBetrayal(
            ChangedEntity mob,
            ServerPlayer player) {
        return hasRelationshipBetrayal(mob, player.getUUID());
    }

    public static boolean hasRelationshipBetrayal(
            ChangedEntity mob,
            UUID playerId) {
        CompoundTag betrayals = existingChild(mob, RELATIONSHIP_BETRAYALS);
        return betrayals != null && ChangedSynergyGameRules.enabled(
                        mob.level(), ChangedSynergyGameRules.FRIENDSHIP_SYSTEM)
                && betrayals.getBoolean(playerId.toString());

    }

    /** Operator repair hook for testing or resolving an intentionally broken friendship. */
    public static void reconcileRelationship(
            ChangedEntity mob,
            ServerPlayer player) {
        String key = player.getStringUUID();
        child(mob, RELATIONSHIP_BETRAYALS).remove(key);
        child(mob, PAT_TRUCE_BETRAYALS).remove(key);
        child(mob, PROVOKED).remove(key);
        child(mob, FRIENDLY_HITS).remove(key);
        child(mob, SECONDARY_TRANSFUR_SETTLED).remove(key);
        clearWarningGrace(mob, player);
        clearTruce(mob, player);
        clearHostilityToward(mob, player);
    }

    static boolean recognizesTrailcloth(ChangedEntity resident, LivingEntity visitor) {
        return NaturalCampService.member(resident)
                && CampTemplateCatalog.isHyenaCamp(CampLifeService.template(resident))
                && OutfitPerks.wears(visitor, ChangedSynergyItems.HYENA_TRAILCLOTH_OUTFIT);
    }

    public static boolean shouldRemainNeutral(ChangedEntity mob, ServerPlayer player) {
        if ((net.parkabird.changedsynergy.npc.AreaZeroSubject.isSubject(mob)
                || net.parkabird.changedsynergy.npc.NetherEncounterService.isNetherResident(mob))
                && !isProvoked(mob, player) && !hasBetrayedPatTruce(mob, player)) return true;
        if (net.parkabird.changedsynergy.compat.TrueTransfurCompat.isInstinctShell(player)) return true;
        if (net.parkabird.changedsynergy.origin.NativeOriginService.pending(player)
                || net.parkabird.changedsynergy.origin.NativeOriginService.protectedMember(mob, player)
                || net.parkabird.changedsynergy.npc.CampMembershipService.protectedMember(mob,player)
                || net.parkabird.changedsynergy.npc.CampMembershipService.hasChiefPeace(mob, player)) return true;
        if (PlayfulFriendTransfurGoal.active(mob, player)) return false;
        if (isBonded(mob, player) || isPetOwner(mob, player)
                || mob instanceof TamableLatexEntity nativePet
                        && nativePet.isTame()
                        && player.getUUID().equals(nativePet.getOwnerUUID())) {
            return true;
        }
        if (FactionHostilityGrace.active(mob, player)) {
            return true;
        }
        if (HumanBoundaryService.isBackingOff(mob, player)) return true;
        if (InvoluntaryTransfurNegotiation.canNegotiate(player, mob)) {
            // The responsible individual has agreed to hear the player out.
            // Reacquiring them here would make the negotiation impossible.
            return true;
        }
        if (isSettledAfterSecondaryTransfur(mob, player)) {
            return true;
        }
        if (hasRelationshipBetrayal(mob, player)) {
            return false;
        }
        if (isTruced(mob, player) || isWarningGraceActive(mob, player)) {
            return true;
        }
        if (isPetDefenseAuthorized(mob, player)) {
            return false;
        }
        LatexSocialRelation relation = LatexSocialRelation.between(mob, player);
        if (CreaturePersonality.hasTrustedRelationship(mob, player)
                && !isProvoked(mob, player)
                && relation != LatexSocialRelation.RIVAL) {
            return true;
        }
        if (FactionReputation.isHostile(mob, player)) {
            return false;
        }
        // Local hostility and betrayal have already taken priority. This confers no actual standing.
        if ((FactionReputation.isRecognized(mob, player) || recognizesTrailcloth(mob, player))
                && !isProvoked(mob, player)) {
            return true;
        }
        if (hasPillarAlertHostility(mob, player)) {
            return false;
        }
        if (PoliteHumanInteraction.shouldWithholdHostility(mob, player)) {
            return true;
        }
        return relation.isNormallyNeutral() && !isProvoked(mob, player);
    }

    @Nullable
    private static CompoundTag existingData(ChangedEntity mob) {
        CompoundTag persistent = mob.getPersistentData();
        return persistent.contains(ROOT, Tag.TAG_COMPOUND)
                ? persistent.getCompound(ROOT)
                : null;
    }

    @Nullable
    private static CompoundTag existingChild(ChangedEntity mob, String key) {
        CompoundTag root = existingData(mob);
        return root != null && root.contains(key, Tag.TAG_COMPOUND)
                ? root.getCompound(key)
                : null;
    }

    private static CompoundTag child(ChangedEntity mob, String key) {
        CompoundTag root = data(mob);
        if (!root.contains(key, Tag.TAG_COMPOUND)) {
            root.put(key, new CompoundTag());
        }
        return root.getCompound(key);
    }

    private static boolean bondEnabled(ChangedEntity mob) {
        return CreatureSocialProfile.allowsSynergySystems(mob)
                && ChangedSynergyGameRules.enabled(
                mob.level(), ChangedSynergyGameRules.BOND_SYSTEM);
    }

    private static CompoundTag data(ChangedEntity mob) {
        CompoundTag persistent = mob.getPersistentData();
        if (!persistent.contains(ROOT, Tag.TAG_COMPOUND)) {
            persistent.put(ROOT, new CompoundTag());
        }
        return persistent.getCompound(ROOT);
    }

    private static CompoundTag playerBondData(ServerPlayer player) {
        CompoundTag persisted = PlayerPersistentData.get(player);
        if (!persisted.contains(PLAYER_BONDS, Tag.TAG_COMPOUND)) {
            persisted.put(PLAYER_BONDS, new CompoundTag());
        }
        return persisted.getCompound(PLAYER_BONDS);
    }

    private static boolean invokePlayerMethod(ChangedEntity mob, String name, Player player)
            throws ReflectiveOperationException {
        try {
            Method method = mob.getClass().getMethod(name, Player.class);
            method.invoke(mob, player);
            return true;
        } catch (NoSuchMethodException ignored) {
            return false;
        } catch (InvocationTargetException exception) {
            throw new ReflectiveOperationException(exception.getCause());
        }
    }

    private static boolean invokeMethod(
            ChangedEntity mob,
            String name,
            Class<?>[] parameterTypes,
            Object... arguments) throws ReflectiveOperationException {
        try {
            Method method = mob.getClass().getMethod(name, parameterTypes);
            method.invoke(mob, arguments);
            return true;
        } catch (NoSuchMethodException ignored) {
            return false;
        } catch (InvocationTargetException exception) {
            throw new ReflectiveOperationException(exception.getCause());
        }
    }

    public enum FriendlyHitStage {
        CONFUSED,
        WARNING,
        HOSTILE
    }

    public enum OrganicRescueMode {
        OFF(0.0F),
        CRITICAL(0.22F),
        LOW_HEALTH(0.38F);

        private final float healthRatio;

        OrganicRescueMode(float healthRatio) {
            this.healthRatio = healthRatio;
        }

        public boolean shouldRescue(ServerPlayer player) {
            return this != OFF
                    && player.getHealth()
                            <= player.getMaxHealth() * healthRatio;
        }

        public String translationKey() {
            return "menu.changed_synergy.bonded_latex.organic_rescue."
                    + name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
