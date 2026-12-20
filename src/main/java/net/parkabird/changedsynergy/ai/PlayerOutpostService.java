package net.parkabird.changedsynergy.ai;

import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.ai.PlayerOutpostData.Member;
import net.parkabird.changedsynergy.ai.PlayerOutpostData.Outpost;
import net.parkabird.changedsynergy.ai.PlayerOutpostData.Role;
import net.parkabird.changedsynergy.world.inventory.PlayerOutpostMenu;

@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerOutpostService {
    private static final String OUTPOST_OWNER = "ChangedSynergyPlayerOutpostOwner";
    private static final java.util.Map<Goal, Integer> STROLL_PRIORITIES = new java.util.WeakHashMap<>();
    private PlayerOutpostService() {
    }

    public static boolean enabled(net.minecraft.world.level.Level level) {
        return ChangedSynergyConfig.COMMON.playerOutposts.get()
                && net.parkabird.changedsynergy.init.ChangedSynergyGameRules.enabled(level,
                        net.parkabird.changedsynergy.init.ChangedSynergyGameRules.CREATURE_LIFE);
    }

    /** Disabled relationship rules pause assignments instead of treating members as strangers. */
    public static boolean operational(ChangedEntity mob) {
        if (!enabled(mob.level())) return false;
        if (!mob.getPersistentData().hasUUID(OUTPOST_OWNER)) return true;
        java.util.UUID owner = mob.getPersistentData().getUUID(OUTPOST_OWNER);
        boolean bonded = LatexSocialMemory.bondedPlayerUuids(mob).contains(owner)
                || mob instanceof net.ltxprogrammer.changed.entity.TamableLatexEntity pet
                        && pet.isTame() && owner.equals(pet.getOwnerUUID());
        return net.parkabird.changedsynergy.init.ChangedSynergyGameRules.enabled(mob.level(), bonded
                ? net.parkabird.changedsynergy.init.ChangedSynergyGameRules.BOND_SYSTEM
                : net.parkabird.changedsynergy.init.ChangedSynergyGameRules.FRIENDSHIP_SYSTEM);
    }

    public static boolean assigned(ChangedEntity mob) {
        return operational(mob) && hasAssignment(mob);
    }

    /** Ownership persists while camp features are paused. */
    public static boolean hasAssignment(ChangedEntity mob) {
        return mob.getPersistentData().hasUUID(OUTPOST_OWNER);
    }

    public static java.util.Optional<java.util.UUID> assignedOwner(ChangedEntity mob) {
        return assigned(mob) ? java.util.Optional.of(mob.getPersistentData().getUUID(OUTPOST_OWNER))
                : java.util.Optional.empty();
    }

    /** Production and its saved delivery batches take priority over spontaneous social actions. */
    public static boolean isWorking(ChangedEntity mob) {
        if (!assigned(mob) || !(mob.level() instanceof ServerLevel level)) return false;
        Member member = PlayerOutpostData.get(level.getServer()).byMember(mob.getUUID())
                .map(home -> home.members.get(mob.getUUID())).orElse(null);
        return member != null && (member.role == Role.SUPPLY
                && (PlayerOutpostGoal.hasCargo(mob) || PlayerOutpostWorkGoal.hasCargo(mob)
                        || mob.goalSelector.getRunningGoals().anyMatch(wrapped ->
                                wrapped.getGoal() instanceof PlayerOutpostGoal
                                        || wrapped.getGoal() instanceof PlayerOutpostWorkGoal))
                || mob.goalSelector.getRunningGoals().anyMatch(wrapped ->
                        wrapped.getGoal() instanceof PlayerOutpostCrewGatherGoal));
    }

    /** Camp duties override companion attack policies; hunting remains part of the work goal. */
    public static boolean mayAttackTarget(ChangedEntity mob, LivingEntity target) {
        if (target == null || !assigned(mob) || !(mob.level() instanceof ServerLevel level)) return true;
        Member member = PlayerOutpostData.get(level.getServer()).byMember(mob.getUUID())
                .map(home -> home.members.get(mob.getUUID())).orElse(null);
        return member == null || member.role == Role.GUARD
                || member.role == Role.CREW && member.crewJob == PlayerOutpostData.CrewJob.COMBAT
                || mob.getLastHurtByMob() == target
                        && mob.tickCount - mob.getLastHurtByMobTimestamp() < 600;
    }

    /** Guard duty protects its camp independently of the owner's companion attack settings. */
    public static boolean isGuardDefenseTarget(ChangedEntity guard, LivingEntity target) {
        if (!(target instanceof Monster) || target instanceof ChangedEntity
                || target instanceof Creeper || target instanceof Ghast || !target.isAlive()
                || target.isRemoved() || target.level() != guard.level() || guard.isAlliedTo(target)
                || !assigned(guard) || !(guard.level() instanceof ServerLevel level)) return false;
        var home = PlayerOutpostData.get(level.getServer()).byMember(guard.getUUID()).orElse(null);
        if (home == null || home.members.get(guard.getUUID()).role != Role.GUARD
                || !home.active(level) || !home.contains(guard.blockPosition()) || !home.contains(target.blockPosition())) return false;
        var owner = level.getServer().getPlayerList().getPlayer(home.owner);
        return (owner == null || !target.isAlliedTo(owner)) && BondedPetSettings.isHostileMonster(target, owner);
    }

    private static void tickGuard(ChangedEntity mob, ServerLevel level) {
        if (!assigned(mob) || mob.getTarget() != null) return;
        var home = PlayerOutpostData.get(level.getServer()).byMember(mob.getUUID()).orElse(null);
        if (home == null || home.members.get(mob.getUUID()).role != Role.GUARD
                || !home.active(level) || !home.contains(mob.blockPosition())) return;
        CreatureRoleService.acquireGuardTarget(mob, level.getServer().getPlayerList().getPlayer(home.owner),
                monster -> home.contains(monster.blockPosition()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCombatTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof ChangedEntity mob && !mob.level().isClientSide
                && !mayAttackTarget(mob, event.getNewTarget())) {
            // Reject a proposed fight without stopping an unrelated work/rest route.
            event.setCanceled(true);
        }
    }

    public static boolean authorized(ChangedEntity mob, ServerPlayer owner) {
        return CreatureSocialProfile.allowsPersonalRelationship(mob)
                && LatexSocialMemory.petOwnerUuid(mob).filter(id -> !id.equals(owner.getUUID())).isEmpty()
                && (!LatexSocialMemory.hasActiveBond(mob) || LatexSocialMemory.isBonded(mob, owner))
                && CreaturePersonality.socialPartnerUuid(mob)
                        .filter(id -> !id.equals(owner.getUUID())).isEmpty()
                && (LatexSocialMemory.isPetOwner(mob, owner)
                        || LatexSocialMemory.isBonded(mob, owner)
                        || CreaturePersonality.hasTrustedRelationship(mob, owner)
                                && CreaturePersonality.canFriendFollow(mob, owner));
    }

    public static boolean canInvite(ChangedEntity mob, ServerPlayer owner) {
        return enabled(owner.level()) && authorized(mob, owner)
                && CreaturePersonality.familiarity(mob, owner) >= 28;
    }

    public static void applyRole(ChangedEntity mob, ServerPlayer owner, Role role) {
        applyRole(mob, owner, role, true);
    }

    private static void applyRole(ChangedEntity mob, ServerPlayer owner, Role role, boolean playerCommand) {
        if (playerCommand) CompanionSeatingService.newCommand(mob, owner);
        CreatureTaskNavigation.clearFailure(mob);
        CreatureCacheGuardService.finish(mob, false);
        SocialAudienceGoal.end(mob, owner);
        // An interrupted wild delivery cannot run while this camp owns the MOVE task.
        // Keep its items recoverable rather than letting the wild-cargo gate block every order.
        transferWildCargo(mob);
        PlayerOutpostMealGoal.cleanup(mob);
        PlayerOutpostRestGoal.cleanup(mob);
        if (role == Role.CREW || role == Role.HOLD || role == Role.RETURN || role == Role.RETREAT) {
            if (mob.getPersistentData().hasUUID("ChangedSynergyRestOwner")) SharedRestGoal.cancel(mob);
            if (!CompanionSeatingService.commandedSeat(mob)) CreatureComfortGoal.endSeatedActivity(mob);
            if (mob.isSleeping()) mob.stopSleeping();
        }
        mob.getPersistentData().putUUID(OUTPOST_OWNER, owner.getUUID());
        if (LatexSocialMemory.isPetOwner(mob, owner)) {
            LatexSocialMemory.setFollowingOwner(mob, role == Role.CREW);
        } else {
            CreaturePersonality.setSocialFollowing(mob, owner, role == Role.CREW);
        }
        mob.getNavigation().stop();
        if (role != Role.CREW) mob.setTarget(null);
        ensureGoal(mob);
    }

    private static void transferWildCargo(ChangedEntity mob) {
        if (CreatureSettlementService.hasCargo(mob)) {
            ItemStack remainder = PlayerOutpostWorkGoal.acceptCargo(mob, CreatureSettlementService.takeCargo(mob));
            if (!remainder.isEmpty()) mob.spawnAtLocation(remainder);
        }
    }

    public static void clearAssignment(ChangedEntity mob) {
        restoreCompanionGoals(mob);
        PlayerOutpostMealGoal.cleanup(mob);
        PlayerOutpostRestGoal.cleanup(mob);
        boolean assigned = mob.getPersistentData().hasUUID(OUTPOST_OWNER);
        if (assigned && mob.isSleeping()) mob.stopSleeping();
        if (assigned) {
            java.util.UUID owner = mob.getPersistentData().getUUID(OUTPOST_OWNER);
            CreaturePersonality.clearSocialFollowing(mob, owner);
            if (LatexSocialMemory.petOwnerUuid(mob).filter(owner::equals).isPresent()) {
                LatexSocialMemory.setFollowingOwner(mob, false);
            }
            mob.getPersistentData().remove(OUTPOST_OWNER);
        }
        releaseCargo(mob);
        if (assigned) mob.getNavigation().stop();
    }

    public static void releaseCargo(ChangedEntity mob) {
        PlayerOutpostWorkGoal.releaseCargo(mob);
        ItemStack cargo = PlayerOutpostGoal.takeCargo(mob);
        if (!cargo.isEmpty() && mob.level() instanceof ServerLevel level) {
            level.addFreshEntity(new ItemEntity(level, mob.getX(), mob.getY(), mob.getZ(), cargo));
        }
    }

    public static void ensureGoal(ChangedEntity mob) {
        Member member = mob.level() instanceof ServerLevel level
                ? PlayerOutpostData.get(level.getServer()).byMember(mob.getUUID())
                        .map(home -> home.members.get(mob.getUUID())).orElse(null) : null;
        int gatherPriority = member == null || member.work == PlayerOutpostData.Work.GATHER ? 1 : 2;
        if (member != null && member.role == Role.CREW) gatherPriority = 2;
        if (member != null && (member.role == Role.RETURN || member.role == Role.RETREAT
                || member.role == Role.HOLD)) gatherPriority = 0;
        int workPriority = gatherPriority == 1 ? 2 : 1;
        if (member != null && operational(mob)) {
            for (var wrapped : java.util.List.copyOf(mob.goalSelector.getAvailableGoals())) {
                if (nativeCompanionTask(wrapped.getGoal())) {
                    // Addon's sleeping goals have no MOVE flag and otherwise overwrite camp navigation.
                    mob.goalSelector.removeGoal(wrapped.getGoal());
                    mob.goalSelector.addGoal(wrapped.getPriority(), new CampYieldGoal(mob, wrapped.getGoal()));
                }
                if (wrapped.getGoal() instanceof RandomStrollGoal && wrapped.getPriority() < 5) {
                    STROLL_PRIORITIES.putIfAbsent(wrapped.getGoal(), wrapped.getPriority());
                    mob.goalSelector.removeGoal(wrapped.getGoal());
                    mob.goalSelector.addGoal(5, wrapped.getGoal());
                }
            }
        }
        // Replace old priorities on already loaded residents as well as freshly loaded ones.
        for (var wrapped : java.util.List.copyOf(mob.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof PlayerOutpostGoal && wrapped.getPriority() != gatherPriority
                    || wrapped.getGoal() instanceof PlayerOutpostWorkGoal && wrapped.getPriority() != workPriority
                    || wrapped.getGoal() instanceof PlayerOutpostRestGoal && wrapped.getPriority() != 3) {
                mob.goalSelector.removeGoal(wrapped.getGoal());
            }
        }
        CreatureNavigationSafety.applySafetyMaluses(mob);
        NaturalCampService.ensureDoorNavigation(mob);
        NaturalCampService.ensureFireEscape(mob);
        if (mob.goalSelector.getAvailableGoals().stream()
                .noneMatch(wrapped -> wrapped.getGoal() instanceof PlayerOutpostMealGoal)) {
            mob.goalSelector.addGoal(0, new PlayerOutpostMealGoal(mob));
        }
        if (mob.goalSelector.getAvailableGoals().stream()
                .noneMatch(wrapped -> wrapped.getGoal() instanceof PlayerOutpostCrewGatherGoal)) {
            mob.goalSelector.addGoal(1, new PlayerOutpostCrewGatherGoal(mob));
        }
        if (mob.goalSelector.getAvailableGoals().stream()
                .noneMatch(wrapped -> wrapped.getGoal() instanceof PlayerOutpostWorkGoal)) {
            mob.goalSelector.addGoal(workPriority, new PlayerOutpostWorkGoal(mob));
        }
        if (mob.goalSelector.getAvailableGoals().stream()
                .noneMatch(wrapped -> wrapped.getGoal() instanceof PlayerOutpostGoal)) {
            mob.goalSelector.addGoal(gatherPriority, new PlayerOutpostGoal(mob));
        }
        if (mob.goalSelector.getAvailableGoals().stream()
                .noneMatch(wrapped -> wrapped.getGoal() instanceof PlayerOutpostRestGoal)) {
            mob.goalSelector.addGoal(3, new PlayerOutpostRestGoal(mob));
        }
        if (mob.goalSelector.getAvailableGoals().stream()
                .noneMatch(wrapped -> wrapped.getGoal() instanceof PlayerOutpostGoal.Idle)) {
            mob.goalSelector.addGoal(4, new PlayerOutpostGoal.Idle(mob));
        }
    }

    private static void restoreCompanionGoals(ChangedEntity mob) {
        for (var wrapped : java.util.List.copyOf(mob.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof CampYieldGoal paused && !nativeCompanionWork(paused.original)) {
                mob.goalSelector.removeGoal(paused);
                mob.goalSelector.addGoal(wrapped.getPriority(), paused.original);
            }
            Integer original = STROLL_PRIORITIES.remove(wrapped.getGoal());
            if (original != null && mob.isAlive()) {
                mob.goalSelector.removeGoal(wrapped.getGoal());
                mob.goalSelector.addGoal(original, wrapped.getGoal());
            }
        }
    }

    private static boolean nativeCompanionTask(Goal goal) {
        for (Class<?> type = goal.getClass(); type != null; type = type.getSuperclass()) {
            if (!type.getName().startsWith("net.ltxprogrammer.changed.")
                    && !type.getName().startsWith("net.foxyas.changedaddon.")) continue;
            switch (type.getSimpleName()) {
                case "DarkLatexFishingGoal", "DarkLatexCaveHarvestGoal", "DarkLatexCaveTorchingGoal",
                     "DarkLatexSuitOwnerGoal", "LatexFollowOwnerGoal", "LatexFishingGoal", "LatexCaveHarvestGoal",
                     "LatexCaveTorchingGoal", "LatexSuitOwnerGoal", "SleepingWithOwnerGoal", "BipedSleepGoal",
                     "AlphaSleepGoal" -> { return true; }
            }
        }
        return false;
    }

    private static boolean nativeCompanionWork(Goal goal) {
        String name = goal.getClass().getName();
        return (name.startsWith("net.ltxprogrammer.changed.") || name.startsWith("net.foxyas.changedaddon."))
                && (name.endsWith("FishingGoal") || name.endsWith("CaveHarvestGoal") || name.endsWith("CaveTorchingGoal"));
    }

    public static Goal underlyingCompanionTask(Goal goal) {
        return goal instanceof CampYieldGoal wrapper ? wrapper.original : goal;
    }

    /** The same goal guard controls camp assignment and optional native companion work. */
    public static void ensureCompanionWorkControls(ChangedEntity mob) {
        for (var wrapped : java.util.List.copyOf(mob.goalSelector.getAvailableGoals())) {
            if (!nativeCompanionWork(wrapped.getGoal())) continue;
            mob.goalSelector.removeGoal(wrapped.getGoal());
            mob.goalSelector.addGoal(wrapped.getPriority(), new CampYieldGoal(mob, wrapped.getGoal()));
        }
    }

    /** Retain the original goal in the selector; leaving the camp/config-off restores its behavior. */
    private static final class CampYieldGoal extends Goal {
        private final ChangedEntity mob;
        private final Goal original;
        private CampYieldGoal(ChangedEntity mob, Goal original) {
            this.mob = mob;
            this.original = original;
            setFlags(original.getFlags());
        }
        private boolean enabled() {
            return !assigned(mob) && (!nativeCompanionWork(original)
                    || net.parkabird.changedsynergy.performance.SynergyPerformanceTracker.featureEnabled(
                            net.parkabird.changedsynergy.performance.SynergyPerformanceTracker.Feature.COMPANION_WORK)
                            && CreatureLifeMemory.enabled(mob)
                            && net.parkabird.changedsynergy.init.ChangedSynergyGameRules.enabled(mob.level(),
                                    net.parkabird.changedsynergy.init.ChangedSynergyGameRules.BOND_SYSTEM));
        }
        @Override public boolean canUse() { return enabled() && original.canUse(); }
        @Override public boolean canContinueToUse() { return enabled() && original.canContinueToUse(); }
        @Override public void start() { original.start(); }
        @Override public void tick() { original.tick(); }
        @Override public void stop() { original.stop(); }
        @Override public boolean isInterruptable() { return original.isInterruptable(); }
        @Override public boolean requiresUpdateEveryTick() { return original.requiresUpdateEveryTick(); }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof ChangedEntity mob)
                || !(event.getLevel() instanceof ServerLevel level)) return;
        PlayerOutpostData data = PlayerOutpostData.get(level.getServer());
        PlayerOutpostMealGoal.cleanupStale(mob);
        PlayerOutpostRestGoal.cleanupStale(mob);
        Outpost outpost = data.byMember(mob.getUUID()).orElse(null);
        if (outpost == null) {
            if (NaturalCampService.member(mob) && !mob.getPersistentData().hasUUID(OUTPOST_OWNER)) {
                restoreCompanionGoals(mob);
                return;
            }
            clearAssignment(mob);
            return;
        }
        if (mob.isSleeping()) mob.stopSleeping();
        mob.getPersistentData().putUUID(OUTPOST_OWNER, outpost.owner);
        if (!operational(mob)) {
            releaseCargo(mob);
            suspendFollow(mob, outpost.owner);
            return;
        }
        ensureGoal(mob);
        CreatureCommunityData.detach(mob);
        transferWildCargo(mob);
        mob.setPersistenceRequired();
        mob.getPersistentData().putUUID(OUTPOST_OWNER, outpost.owner);
        data.updateSupplyType(outpost.members.get(mob.getUUID()), PlayerOutpostSupplyType.of(mob));
        // Saved travelling cargo belongs to the member; recall/rejoin must not drop it.
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(outpost.owner);
        if (owner != null) {
            if (!authorized(mob, owner)) {
                data.remove(outpost, mob.getUUID());
                clearAssignment(mob);
            } else applyRole(mob, owner, outpost.members.get(mob.getUUID()).role, false);
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof ChangedEntity mob)
                || !(mob.level() instanceof ServerLevel level)) return;
        if (!mayAttackTarget(mob, mob.getTarget())) {
            mob.setTarget(null);
            mob.setAggressive(false);
        }
        if (mob.tickCount % 20 == Math.floorMod(mob.getId(), 20)) tickGuard(mob, level);
        if (mob.tickCount % 100 != 0) return;
        PlayerOutpostRestGoal.cleanupStale(mob);
        PlayerOutpostMealGoal.cleanupStale(mob);
        if (!mob.getPersistentData().hasUUID(OUTPOST_OWNER)) return;
        PlayerOutpostData data = PlayerOutpostData.get(level.getServer());
        Outpost outpost = data.byMember(mob.getUUID()).orElse(null);
        if (outpost == null) { clearAssignment(mob); return; }
        transferWildCargo(mob);
        Member member = outpost.members.get(mob.getUUID());
        if (level.isDay() ? !ChangedSynergyConfig.COMMON.playerOutpostIdleRest.get()
                : !ChangedSynergyConfig.COMMON.playerOutpostRest.get()) PlayerOutpostRestGoal.cleanup(mob);
        data.updateLocation(member, level, mob.blockPosition(), mob.getDisplayName().getString());
        data.updateSupplyType(member, PlayerOutpostSupplyType.of(mob));
        if (!operational(mob)) {
            PlayerOutpostMealGoal.cleanup(mob);
            PlayerOutpostRestGoal.cleanup(mob);
            releaseCargo(mob);
            restoreCompanionGoals(mob);
            suspendFollow(mob, outpost.owner);
            return;
        }
        if (mob.isSleeping() && (level.isDay() || member.role == Role.CREW
                || member.role == Role.HOLD || member.role == Role.RETURN
                || member.role == Role.RETREAT || !outpost.active(level))) mob.stopSleeping();
        ensureGoal(mob);
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(outpost.owner);
        if (owner != null && owner.level() == mob.level()) {
            if (!authorized(mob, owner)) {
                data.remove(outpost, member.id);
                clearAssignment(mob);
                return;
            } else {
                if (!LatexSocialMemory.isBonded(mob, owner)
                        || LatexSocialMemory.isPetOwner(mob, owner)) {
                    boolean shouldFollow = member.role == Role.CREW;
                    boolean following = LatexSocialMemory.isPetOwner(mob, owner)
                            ? LatexSocialMemory.isFollowingOwner(mob)
                            : CreaturePersonality.isSocialFollowing(mob, owner);
                    if (shouldFollow != following) applyRole(mob, owner, member.role, false);
                }
            }
        }
    }

    private static void suspendFollow(ChangedEntity mob, java.util.UUID owner) {
        CreaturePersonality.clearSocialFollowing(mob, owner);
        if (LatexSocialMemory.petOwnerUuid(mob).filter(owner::equals).isPresent()
                && LatexSocialMemory.isFollowingOwner(mob)) {
            LatexSocialMemory.setFollowingOwner(mob, false);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ChangedEntity mob)
                || !(mob.level() instanceof ServerLevel level)) return;
        // Bonded companions revive through BondedRevivalService and transfer their outpost slot on completion.
        if (!LatexSocialMemory.bondedPlayerUuids(mob).isEmpty()) return;
        PlayerOutpostData data = PlayerOutpostData.get(level.getServer());
        data.byMember(mob.getUUID()).ifPresent(outpost -> scheduleRevival(data, outpost, mob, level));
    }

    /** Curios and clothing drop during this event. Keep only stacks still worn on the body. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ChangedEntity mob)
                || !(mob.level() instanceof ServerLevel level)) return;
        PlayerOutpostData data = PlayerOutpostData.get(level.getServer());
        data.byMember(mob.getUUID()).ifPresent(outpost -> {
            Member member = outpost.members.get(mob.getUUID());
            if (member == null || member.revival == null) return;
            CompoundTag fresh = new CompoundTag();
            mob.saveWithoutId(fresh);
            BondedRevivalService.copyWornEquipment(member.revival, fresh);
            data.setDirty();
        });
    }

    /** Ordinary camp residents return after {@link net.parkabird.changedsynergy.npc.StoryNpcService#CAMP_MEMBER_DELAY}. */
    private static void scheduleRevival(PlayerOutpostData data, Outpost outpost, ChangedEntity mob, ServerLevel level) {
        Member member = outpost.members.get(mob.getUUID());
        if (member == null || member.reviveAt != 0L) return;
        PlayerOutpostMealGoal.cleanup(mob);
        CompoundTag saved = new CompoundTag();
        mob.saveWithoutId(saved);
        saved.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString());
        member.revival = saved;
        member.reviveAt = level.getServer().overworld().getGameTime()
                + net.parkabird.changedsynergy.npc.StoryNpcService.CAMP_MEMBER_DELAY;
        data.setDirty();
    }

    @SubscribeEvent
    public static void reviveMembers(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var server = event.getServer();
        long now = server.overworld().getGameTime();
        if (now % 20L != 0L) return;
        PlayerOutpostData data = PlayerOutpostData.get(server);
        for (Outpost outpost : data.all()) {
            for (Member member : java.util.List.copyOf(outpost.members.values())) {
                if (member.reviveAt == 0L) continue;
                if (livingMember(server, member.id) != null) {
                    member.reviveAt = 0L;
                    member.revival = null;
                    data.setDirty();
                    continue;
                }
                if (member.revival == null || member.reviveAt > now) continue;
                revive(server, data, outpost, member);
            }
        }
    }

    private static ChangedEntity livingMember(net.minecraft.server.MinecraftServer server, java.util.UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof ChangedEntity mob && mob.isAlive()) return mob;
        }
        return null;
    }

    private static void revive(net.minecraft.server.MinecraftServer server, PlayerOutpostData data,
                               Outpost outpost, Member member) {
        var dimension = net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.DIMENSION,
                net.minecraft.resources.ResourceLocation.parse(outpost.dimension));
        ServerLevel level = server.getLevel(dimension);
        if (level == null
                || level.getChunkSource().getChunkNow(outpost.marker.getX() >> 4, outpost.marker.getZ() >> 4) == null
                || !level.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(outpost.marker).toLong())) return;
        CompoundTag tag = member.revival.copy();
        java.util.UUID id = java.util.UUID.randomUUID();
        sanitizeRevivalTag(tag, id);
        var entity = EntityType.loadEntityRecursive(tag, level, loaded -> loaded);
        if (!(entity instanceof ChangedEntity mob)) return;
        mob.setHealth(mob.getMaxHealth());
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        mob.clearFire();
        mob.fallDistance = 0;
        mob.setAirSupply(mob.getMaxAirSupply());
        mob.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        mob.setPortalCooldown(0);
        net.minecraft.world.phys.Vec3 spot = reviveSpot(level, outpost.marker);
        mob.setPos(spot.x, spot.y, spot.z);
        mob.setPersistenceRequired();
        if (data.stageRevival(member.id, mob, net.minecraft.core.BlockPos.containing(spot)) == null) return;
        if (!level.addFreshEntity(mob)) {
            data.abortRevival(id);
            return;
        }
        data.commitRevival(member.id);
        ServerPlayer owner = server.getPlayerList().getPlayer(outpost.owner);
        if (owner != null) applyRole(mob, owner, member.role, false);
    }

    static void sanitizeRevivalTag(CompoundTag tag, java.util.UUID newId) {
        BondedRevivalService.sanitizeSnapshot(tag);
        for (String field : java.util.List.of("SleepingX", "SleepingY", "SleepingZ", "TicksFrozen")) {
            tag.remove(field);
        }
        tag.putUUID("UUID", newId);
        tag.putShort("DeathTime", (short)0);
        tag.putShort("HurtTime", (short)0);
        tag.putBoolean("NoAI", false);
        tag.putBoolean("NoGravity", false);
    }

    private static net.minecraft.world.phys.Vec3 reviveSpot(ServerLevel level, net.minecraft.core.BlockPos marker) {
        for (int radius = 0; radius <= 2; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    var floor = marker.offset(dx, 0, dz);
                    var above = floor.above();
                    var head = above.above();
                    if (!level.getFluidState(above).isEmpty() || !level.getFluidState(head).isEmpty()) continue;
                    if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) continue;
                    if (!level.getBlockState(head).getCollisionShape(level, head).isEmpty()) continue;
                    if (level.getBlockState(floor).getCollisionShape(level, floor).isEmpty()) continue;
                    return new net.minecraft.world.phys.Vec3(floor.getX() + 0.5D, above.getY(), floor.getZ() + 0.5D);
                }
            }
        }
        return new net.minecraft.world.phys.Vec3(marker.getX() + 0.5D, marker.getY() + 1.0D, marker.getZ() + 0.5D);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMealDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ChangedEntity mob && mob.level() instanceof ServerLevel)
            PlayerOutpostMealGoal.cleanup(mob);
    }

    @SubscribeEvent
    public static void onOwnerHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer owner)
                || !(owner.level() instanceof ServerLevel level)
                || !enabled(level)
                || !(event.getSource().getEntity() instanceof net.minecraft.world.entity.LivingEntity attacker)) return;
        Outpost outpost = PlayerOutpostData.get(level.getServer()).byOwner(owner.getUUID()).orElse(null);
        if (outpost == null || !outpost.active(level) || !outpost.contains(owner.blockPosition())
                || !outpost.contains(attacker.blockPosition())) return;
        if (attacker instanceof ServerPlayer other
                && (!ChangedSynergyConfig.COMMON.playerOutpostGuardPvp.get()
                        || !owner.canHarmPlayer(other))) return;
        if (!(attacker instanceof net.minecraft.world.entity.monster.Monster)
                && !(attacker instanceof ServerPlayer)) return;
        if (attacker instanceof Creeper || attacker instanceof Ghast || attacker.isAlliedTo(owner)) return;
        for (Member member : outpost.members.values()) {
            if (member.role != Role.GUARD) continue;
            Entity entity = level.getEntity(member.id);
            if (entity instanceof ChangedEntity guard && operational(guard) && guard.isAlive()
                    && outpost.contains(guard.blockPosition()) && guard.getTarget() == null
                    && guard.canAttack(attacker)
                    && (!LatexSocialMemory.isPetOwner(guard, owner)
                            || BondedOwnerDefenseGoal.allowsConfiguredDefense(guard, owner, attacker))
                    && (!(attacker instanceof ChangedEntity other)
                            || !LatexCreatureCombatRules.mustRejectTarget(guard, other))) {
                guard.setTarget(attacker);
            }
        }
    }

    @SubscribeEvent
    public static void onMarkerUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || event.getHand() != InteractionHand.MAIN_HAND
                || !player.isShiftKeyDown()
                || !enabled(player.level())) return;
        Outpost outpost = PlayerOutpostData.get(player.server).byOwner(player.getUUID()).orElse(null);
        if (outpost == null || !outpost.active(player.serverLevel())
                || !outpost.marker.equals(event.getPos())) return;
        PlayerOutpostMenu.open(player, 0);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) return;
        PlayerOutpostData.get(level.getServer()).removeDestroyedMarker(level, event.getPos());
    }
}
