package net.parkabird.changedsynergy.ai;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.LinkedHashSet;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.ability.GrabEntityAbility;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.ai.PlayerOutpostData.Member;
import net.parkabird.changedsynergy.ai.PlayerOutpostData.Outpost;
import net.parkabird.changedsynergy.ai.PlayerOutpostData.Role;
import net.parkabird.changedsynergy.ai.PlayerOutpostData.Work;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.ai.CreatureSettlementService.FishingSite;
import net.parkabird.changedsynergy.ai.CreatureSettlementService.GlowBerrySite;
import net.parkabird.changedsynergy.world.inventory.PlayerOutpostCargoInventory;

/** Follows the owner's job order and delivers real foraged resources to the linked chest. */
public final class PlayerOutpostGoal extends Goal {
    private static final double SPEED = 0.35D;
    private static final String NEXT_NECTAR = "ChangedSynergyPlayerOutpostNextNectar";
    private enum Harvest { ORANGE, ORE, GLOW_BERRIES, SWEET_BERRIES, FISH, SEA_FISH, NECTAR }
    private final ChangedEntity mob;
    private final CompanionFollowNavigation crewNavigation;
    private Outpost outpost;
    private Member member;
    private Role startedRole;
    private Harvest harvest;
    private BlockPos harvestBlock;
    private FishingSite fishingSite;
    private AbstractFish fish;
    private BlockState openedIce;
    private int harvestTicks;
    private float miningProgress;
    private BlockPos destination;
    private Path homePath;
    private long nextHomeSearch;
    private ServerPlayer crewOwner;
    private LivingEntity crewTarget;
    private int repath;
    private int remainingTicks;
    private long nextAttemptTick;
    private long nextSupplyScan;
    private long nextIdleOrderScan;
    private boolean supplyScanInitialized;
    private float oldWaterCost;
    private long nextCrewTeleport;

    public PlayerOutpostGoal(ChangedEntity mob) {
        this.mob = mob;
        this.crewNavigation = new CompanionFollowNavigation(mob);
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!(mob.level() instanceof ServerLevel level)) return false;
        outpost = PlayerOutpostData.get(level.getServer()).byMember(mob.getUUID()).orElse(null);
        if (outpost == null) return false;
        member = outpost.members.get(mob.getUUID());
        if (member == null || !available()) return false;
        int interval = member.role == Role.SUPPLY
                ? Math.max(20, ChangedSynergyConfig.COMMON.playerOutpostWorkScanInterval.get()) : 20;
        if (member.role == Role.SUPPLY) {
            if (!supplyScanInitialized) {
                supplyScanInitialized = true;
                nextSupplyScan = level.getGameTime() + Math.floorMod(mob.getId(), interval);
            }
            if (level.getGameTime() < nextSupplyScan) return false;
            nextSupplyScan = level.getGameTime() + interval;
        } else if (member.role == Role.RESIDENT || member.role == Role.GUARD) {
            if (level.getGameTime() < nextIdleOrderScan) return false;
            nextIdleOrderScan = level.getGameTime() + interval;
        }
        if (member.role == Role.SUPPLY && (!PlayerOutpostWorkGoal.canWork(mob, outpost)
                || PlayerOutpostWorkGoal.hasCargo(mob)
                || !PlayerOutpostWorkGoal.allowsGather(member))) return false;
        if (member.role == Role.SUPPLY && level.getGameTime() < nextAttemptTick) return false;
        startedRole = member.role;
        homePath = null;
        crewOwner = null;
        crewTarget = null;
        if (member.role == Role.CREW) {
            crewOwner = level.getServer().getPlayerList().getPlayer(outpost.owner);
            crewTarget = crewBody();
            if (crewTarget == null) return false;
            destination = crewTarget.blockPosition();
            boolean follow = mob.distanceToSqr(crewTarget) > (member.crewJob == PlayerOutpostData.CrewJob.COMBAT ? 16.0D : 64.0D);
            if (follow) member.workStatus = "following";
            else if (member.workStatus.equals("following") || member.workStatus.equals("travelling")) member.workStatus = "waiting";
            return follow;
        }
        if (!outpost.active(level)) return false;
        clearHarvest();
        destination = null;
        if (member.role == Role.SUPPLY && ChangedSynergyConfig.COMMON.playerOutpostSupplyWork.get()
                && validStorage(level) && (!mob.isPassenger() || PlayerOutpostRestGoal.isResting(mob))) {
            if (hasCargo(mob)) destination = findBestStorage(level, mob, outpost, cargo(mob));
            if (destination == null && (level.isDay() || !outpost.contains(mob.blockPosition()))) {
                if (!outpost.hasGatherArea() && outpost.marker.distSqr(mob.blockPosition()) > 18 * 18) {
                    destination = homeStand(level);
                } else if (ChangedSynergyConfig.COMMON.playerOutpostHarvesting.get()) chooseHarvest(level);
            }
        }
        if (destination == null) {
            if (member.role == Role.HOLD && member.holdPosition != null) destination = member.holdPosition;
            else if (needsHomeStand()) destination = homeStand(level);
        }
        if (member.role == Role.SUPPLY) member.workStatus = harvest != null ? "harvesting" : hasCargo(mob) ? "returning" : "idle";
        if (destination == null) {
            if (member.role == Role.SUPPLY) nextAttemptTick = level.getGameTime() + 100L;
            return false;
        }
        if (member.role == Role.RETURN && reachedDestination()) {
            PlayerOutpostData.get(level.getServer()).role(outpost, member.id, Role.RESIDENT, mob.blockPosition());
            return false;
        }
        return !reachedDestination()
                || harvest != null
                || hasCargo(mob);
    }

    private boolean needsHomeStand() {
        return switch (member.role) {
            case RETURN, RETREAT, GUARD -> true;
            case SUPPLY -> !outpost.workContains(mob.blockPosition());
            case RESIDENT -> !outpost.contains(mob.blockPosition())
                    || (Math.abs(mob.getY() - outpost.marker.getY()) > 2.5D
                    && !PlayerOutpostRestGoal.sleepTime(mob) && !PlayerOutpostRestGoal.isResting(mob)
                    && !PlayerOutpostMealGoal.wantsMeal(mob));
            default -> false;
        };
    }

    private boolean reachedDestination() {
        return homePath != null ? CreatureTaskNavigation.atPlace(mob, destination, 2.25D)
                : mob.distanceToSqr(Vec3.atCenterOf(destination)) <= 5.0D;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = member != null && member.role == Role.CREW ? crewBody() : null;
        return available() && member != null && outpost != null && member.role == startedRole
                && outpost.members.get(mob.getUUID()) == member
                && (member.role != Role.SUPPLY || PlayerOutpostWorkGoal.canWork(mob, outpost)
                        && PlayerOutpostWorkGoal.allowsGather(member)
                        && !PlayerOutpostWorkGoal.hasCargo(mob))
                && (harvest == null || ChangedSynergyConfig.COMMON.playerOutpostHarvesting.get())
                && (member.role != Role.SUPPLY || ChangedSynergyConfig.COMMON.playerOutpostSupplyWork.get()
                        || harvest == null && !hasCargo(mob))
                && (member.role == Role.CREW || remainingTicks > 0)
                && destination != null && mob.level() instanceof ServerLevel level
                && (member.role == Role.CREW
                        ? target != null && mob.distanceToSqr(target) > (member.crewJob == PlayerOutpostData.CrewJob.COMBAT ? 4.0D : 36.0D)
                        : outpost.active(level))
                && (harvestBlock == null || outpost.gatherContains(harvestBlock))
                && (fishingSite == null || outpost.gatherContains(fishingSite.water()))
                && (fish == null || fish.isAlive() && outpost.gatherContains(fish.blockPosition()))
                && (member.role == Role.CREW || member.role == Role.RETURN
                        || !reachedDestination()
                        || harvest != null || hasCargo(mob));
    }

    @Override
    public void start() {
        PlayerOutpostRestGoal.cleanup(mob);
        repath = 0;
        remainingTicks = 400;
        harvestTicks = 0;
        miningProgress = 0;
        if (startedRole == Role.CREW) {
            crewNavigation.reset();
            oldWaterCost = mob.getPathfindingMalus(BlockPathTypes.WATER);
            mob.setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
        }
        if (!net.parkabird.changedsynergy.compat.ChangedVanillaCompat.equipmentChangeRebuildsGoals(mob)) {
            if (harvest == Harvest.FISH) GatheringToolPresentation.show(mob, CompanionToolEffects.gatheringRod(mob).stack());
            else if (harvest == Harvest.ORE) GatheringToolPresentation.show(mob,
                    CompanionToolEffects.gatheringPickaxe(mob, mob.level().getBlockState(harvestBlock)).stack());
        }
        mob.getNavigation().stop();
        if (homePath != null) mob.getNavigation().moveTo(homePath, SPEED);
    }

    @Override
    public void tick() {
        if (!(mob.level() instanceof ServerLevel level) || destination == null) return;
        GatheringToolPresentation.heartbeat(mob);
        // A new owner order interrupts the old harvest before the selector's next pass.
        if (member == null || member.role != startedRole || outpost.members.get(mob.getUUID()) != member) {
            remainingTicks = 0;
            mob.getNavigation().stop();
            return;
        }
        if (member.role != Role.CREW) remainingTicks--;
        if (member.role == Role.CREW) {
            LivingEntity body = crewBody();
            if (body == null) { mob.getNavigation().stop(); remainingTicks = 0; return; }
            if (body != crewTarget) { mob.getNavigation().stop(); crewNavigation.reset(); repath = 0; crewTarget = body; }
            destination = body.blockPosition();
            double distance = mob.distanceToSqr(body);
            double stopDistance = member.crewJob == PlayerOutpostData.CrewJob.COMBAT ? 4 : 36;
            crewNavigation.tickProgress(distance > stopDistance);
            if (distance <= stopDistance) { mob.getNavigation().stop(); repath = 0; return; }
            mob.getLookControl().setLookAt(body, 30, 30);
            if (--repath <= 0) {
                repath = 10;
                if ((distance > 24 * 24 || crewNavigation.isStalled() && distance >= 8 * 8)
                        && level.getGameTime() >= nextCrewTeleport) {
                    if (BondedTeleportSafety.teleportNearOwner(level, mob, crewOwner)) {
                        crewNavigation.reset(); return;
                    }
                    nextCrewTeleport = level.getGameTime() + 60;
                }
                boolean routed = crewNavigation.moveToward(body, SPEED);
                member.workStatus = routed ? "following" : "unreachable";
            }
            return;
        }
        if (fish != null) destination = fish.blockPosition();
        if (harvest != null && mob.distanceToSqr(Vec3.atCenterOf(destination)) < 8.0D) {
            if (++harvestTicks == 5) mob.swing(InteractionHand.MAIN_HAND);
            boolean ready;
            if (harvest == Harvest.ORE) {
                BlockState state = level.getBlockState(harvestBlock);
                float hardness = state.getDestroySpeed(level, harvestBlock);
                ItemStack tool = CompanionToolEffects.gatheringPickaxe(mob, state).stack();
                if (!state.is(net.minecraftforge.common.Tags.Blocks.ORES) || hardness < 0 || !tool.isCorrectToolForDrops(state)) {
                    remainingTicks = 0;
                    return;
                }
                miningProgress += hardness == 0 ? 1 : CompanionToolEffects.miningSpeed(mob, tool, state)
                        / hardness / adjustedTickDelay(30);
                level.destroyBlockProgress(mob.getId(), harvestBlock, Math.min(9, (int)(miningProgress * 10)));
                if (harvestTicks % 8 == 1) mob.swing(InteractionHand.MAIN_HAND);
                ready = miningProgress >= 1;
            } else ready = harvestTicks >= (harvest == Harvest.FISH
                    ? adjustedTickDelay(CompanionToolEffects.fishingWaitTicks(CompanionToolEffects.gatheringRod(mob).stack())) : 12);
            if (ready) {
                boolean gathered = harvest(level);
                if (fish != null) CreatureSettlementService.releaseSeaFishClaim(mob, fish);
                clearHarvest();
                if (!gathered) {
                    remainingTicks = 0;
                    return;
                }
                if (!hasCargo(mob)) {
                    setCargo(mob, CreatureSettlementService.takeCargo(mob));
                }
                destination = findBestStorage(level, mob, outpost, cargo(mob));
                if (destination == null) {
                    remainingTicks = 0;
                    return;
                }
                remainingTicks = Math.max(remainingTicks, 300);
                repath = 0;
            }
        }
        if (member.role == Role.SUPPLY && hasCargo(mob) && destination != null
                && outpost.dimension.equals(level.dimension().location().toString())
                && level.hasChunkAt(destination)
                && mob.distanceToSqr(Vec3.atCenterOf(destination)) < 7.0D) {
            Container container = PlayerOutpostData.container(level, destination);
            if (container != null) {
                ItemStack source = cargo(mob);
                ItemStack remainder = insert(container, source);
                if (remainder.getCount() < source.getCount()) {
                    PlayerOutpostStorageAccess.touch(mob, destination);
                    ServerPlayer owner = level.getServer().getPlayerList().getPlayer(outpost.owner);
                    if (owner != null) net.parkabird.changedsynergy.advancement.SynergyAdvancements.grant(owner,
                            net.parkabird.changedsynergy.advancement.SynergyAdvancements.CAMP_DELIVERY);
                }
                setCargo(mob, remainder);
                if (!remainder.isEmpty()) {
                    destination = findBestStorage(level, mob, outpost, remainder);
                    if (destination != null) { remainingTicks = Math.max(remainingTicks, 300); repath = 0; }
                    else { member.workStatus = "full_storage"; destination = null; nextAttemptTick = level.getGameTime() + 200L; mob.getNavigation().stop(); }
                    return;
                }
            }
            destination = homeStand(level);
            nextAttemptTick = level.getGameTime() + 100L;
        }
        if (destination == null) { mob.getNavigation().stop(); return; }
        if (member.role == Role.RETURN && reachedDestination()) {
            PlayerOutpostData.get(level.getServer()).role(outpost, member.id, Role.RESIDENT, mob.blockPosition());
            return;
        }
        if (--repath <= 0) {
            repath = 10;
            if (homePath != null) {
                if (!CreatureTaskNavigation.moveToCamp(mob, destination, 0, SPEED)) remainingTicks = 0;
            } else walkTo(mob, destination, destination.getY(), SPEED);
        }
    }

    @Override
    public void stop() {
        if (remainingTicks <= 0 && mob.level() instanceof ServerLevel level) {
            nextAttemptTick = level.getGameTime() + 200L;
        }
        mob.getNavigation().stop();
        if (startedRole == Role.CREW) mob.setPathfindingMalus(BlockPathTypes.WATER, oldWaterCost);
        crewNavigation.reset();
        if (fish != null) CreatureSettlementService.releaseSeaFishClaim(mob, fish);
        if (openedIce != null && mob.level() instanceof ServerLevel level) {
            CreatureSettlementService.restoreIceFishingHole(level, fishingSite, openedIce);
        }
        clearHarvest();
        destination = null;
        homePath = null;
        crewOwner = null;
        crewTarget = null;
        startedRole = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() { return startedRole == Role.CREW; }

    private LivingEntity crewBody() {
        if (crewOwner == null || !crewOwner.isAlive() || crewOwner.isSpectator()
                || crewOwner.server.getPlayerList().getPlayer(crewOwner.getUUID()) != crewOwner
                || !PlayerOutpostService.authorized(mob, crewOwner)) return null;
        LivingEntity body = TrueTransfurCompat.interactionBody(crewOwner);
        // A new backend with no valid physical body must not lead the crew to its hidden shell.
        return body.isAlive() && !body.isRemoved() && body.level() == mob.level()
                && !(body == crewOwner && TrueTransfurCompat.isInstinctShell(crewOwner)) ? body : null;
    }

    private boolean available() {
        return PlayerOutpostService.operational(mob) && mob.isAlive()
                && !mob.isNoAi()
                && (mob.getTarget() == null || member != null && member.role == Role.RETREAT)
                && !mob.isSleeping() && (!mob.isPassenger() || PlayerOutpostRestGoal.isResting(mob))
                && !mob.isVehicle() && !TakeoverService.carrying(mob) && !CreatureGrabService.isGrabberBusy(mob)
                && GrabEntityAbility.getGrabber(mob) == null
                && !SocialAudienceGoal.isActive(mob) && HypnosisQteService.getActiveVictim(mob) == null
                && !mob.getPersistentData().hasUUID("ChangedSynergyRestOwner")
                && !onCampfire(mob)
                && !mob.isLeashed() && !CreatureSettlementService.hasCargo(mob);
    }

    private boolean validStorage(ServerLevel level) {
        PlayerOutpostData.get(level.getServer()).refreshStorages(level, outpost);
        if (PlayerOutpostData.container(level, outpost.storage) != null) return true;
        for (BlockPos pos : outpost.storages) {
            if (outpost.contains(pos) && level.hasChunkAt(pos) && PlayerOutpostData.container(level, pos) != null) return true;
        }
        return false;
    }

    private void clearHarvest() {
        if (harvest == Harvest.ORE && harvestBlock != null && mob.level() instanceof ServerLevel level)
            level.destroyBlockProgress(mob.getId(), harvestBlock, -1);
        GatheringToolPresentation.restore(mob);
        miningProgress = 0;
        harvest = null;
        harvestBlock = null;
        fishingSite = null;
        fish = null;
        harvestTicks = 0;
    }

    private void chooseHarvest(ServerLevel level) {
        if (!ForgeEventFactory.getMobGriefingEvent(level, mob)) { member.workStatus = "protected"; return; }
        PlayerOutpostSupplyType type = PlayerOutpostSupplyType.of(mob);
        if (type == PlayerOutpostSupplyType.CAVE) {
            if (mob.getRandom().nextInt(5) != 0
                    && setHarvest(CreatureSettlementService.findExposedOre(mob, 8, 4, outpost::gatherContains)
                            .orElse(null), Harvest.ORE, null)) return;
            GlowBerrySite berries = CreatureSettlementService.findGlowBerrySite(mob, 8, 6, 4, outpost::gatherContains)
                    .orElse(null);
            if (berries != null && setHarvest(berries.berries(), Harvest.GLOW_BERRIES,
                    berries.stand())) return;
            setHarvest(CreatureSettlementService.findExposedOre(mob, 8, 4, outpost::gatherContains)
                    .orElse(null), Harvest.ORE, null);
        } else if (type == PlayerOutpostSupplyType.BERRIES) {
            setHarvest(CreatureSettlementService.findSweetBerryBush(mob, 10, 4, outpost::gatherContains)
                    .orElse(null), Harvest.SWEET_BERRIES, null);
        } else if (type == PlayerOutpostSupplyType.FISH) {
            if (CreatureSettlementService.usesOpenOceanHarvest(mob)) {
                fish = CreatureSettlementService.findSeaFish(mob, 12.0D, outpost::gatherContains).orElse(null);
                if (fish != null && outpost.gatherContains(fish.blockPosition())) {
                    harvest = Harvest.SEA_FISH;
                    destination = fish.blockPosition();
                    return;
                }
                CreatureSettlementService.releaseSeaFishClaim(mob, fish);
                fish = null;
            }
            FishingSite site = CreatureSettlementService.findFishingSite(mob, 12, 4, outpost::gatherContains)
                    .orElse(null);
            if (site != null && outpost.gatherContains(site.water())
                    && outpost.workContains(site.stand())) {
                fishingSite = site;
                harvest = Harvest.FISH;
                destination = BlockPos.containing(CreatureSettlementService.fishingApproach(mob, site));
            }
        } else if (type == PlayerOutpostSupplyType.NECTAR) {
            if (level.getGameTime() < mob.getPersistentData().getLong(NEXT_NECTAR)) return;
            BlockPos origin = mob.blockPosition();
            BlockPos nearest = null;
            double best = Double.MAX_VALUE;
            for (BlockPos cursor : BlockPos.betweenClosed(origin.offset(-8, -3, -8),
                    origin.offset(8, 3, 8))) {
                if (level.hasChunkAt(cursor) && outpost.gatherContains(cursor)
                        && level.getBlockState(cursor).is(BlockTags.FLOWERS)
                        && cursor.distSqr(origin) < best) {
                    nearest = cursor.immutable();
                    best = cursor.distSqr(origin);
                }
            }
            setHarvest(nearest, Harvest.NECTAR, null);
        } else if (type == PlayerOutpostSupplyType.FORAGE) {
            if (setHarvest(CreatureSettlementService.findSweetBerryBush(mob, 10, 4, outpost::gatherContains)
                    .orElse(null), Harvest.SWEET_BERRIES, null)) return;
            setHarvest(CreatureSettlementService.findOrangeLeaves(mob, 10, 4, outpost::gatherContains)
                    .orElse(null), Harvest.ORANGE, null);
        } else {
            setHarvest(CreatureSettlementService.findOrangeLeaves(mob, 10, 4, outpost::gatherContains)
                    .orElse(null), Harvest.ORANGE, null);
        }
    }

    private boolean setHarvest(BlockPos block, Harvest action, BlockPos stand) {
        if (block == null || !outpost.gatherContains(block)) return false;
        BlockPos center = stand == null ? block : stand;
        BlockPos[] approaches = stand != null ? new BlockPos[]{center}
                : new BlockPos[]{center, center.below(), center.north(), center.south(),
                        center.east(), center.west(), center.above()};
        for (BlockPos approach : approaches) {
            if (!outpost.workContains(approach)) continue;
            if (mob.distanceToSqr(Vec3.atCenterOf(approach)) > 8.0D) {
                var path = mob.getNavigation().createPath(approach, 1);
                if (!workRoute(mob, approach, path)) continue;
            }
            harvest = action;
            harvestBlock = block;
            destination = approach;
            return true;
        }
        return false;
    }

    private boolean harvest(ServerLevel level) {
        if (!ForgeEventFactory.getMobGriefingEvent(level, mob)) return false;
        if (harvest == Harvest.SEA_FISH) return fish != null
                && outpost.gatherContains(fish.blockPosition())
                && CreatureSettlementService.captureSeaFish(mob, fish);
        if (harvest == Harvest.FISH) {
            if (fishingSite == null || !outpost.gatherContains(fishingSite.water())) return false;
            if (fishingSite.iceCovered()) {
                openedIce = CreatureSettlementService.openIceFishingHole(level, fishingSite);
                if (openedIce == null) return false;
            }
            boolean caught = CreatureSettlementService.catchFish(mob, fishingSite.water());
            CreatureSettlementService.restoreIceFishingHole(level, fishingSite, openedIce);
            openedIce = null;
            return caught;
        }
        if (harvestBlock == null || !outpost.gatherContains(harvestBlock)) return false;
        return switch (harvest) {
            case ORANGE -> CreatureSettlementService.harvestOrangeLeaves(mob, harvestBlock);
            case ORE -> CreatureSettlementService.mineOre(mob, harvestBlock);
            case GLOW_BERRIES -> CreatureSettlementService.harvestGlowBerries(mob, harvestBlock);
            case SWEET_BERRIES -> CreatureSettlementService.harvestSweetBerries(mob, harvestBlock);
            case NECTAR -> {
                if (!level.getBlockState(harvestBlock).is(BlockTags.FLOWERS)) yield false;
                mob.getPersistentData().putLong(NEXT_NECTAR, level.getGameTime() + 2400L);
                level.playSound(null, harvestBlock, SoundEvents.BEE_POLLINATE,
                        SoundSource.NEUTRAL, 0.7F, 1.0F);
                level.sendParticles(ParticleTypes.COMPOSTER, harvestBlock.getX() + 0.5D,
                        harvestBlock.getY() + 0.5D, harvestBlock.getZ() + 0.5D,
                        5, 0.2D, 0.2D, 0.2D, 0.02D);
                setCargo(mob, new ItemStack(Items.HONEYCOMB));
                yield true;
            }
            default -> false;
        };
    }

    private BlockPos homeStand(ServerLevel level) {
        if (level.getGameTime() < nextHomeSearch || !canNavigate(mob)) return null;
        BlockPos marker = outpost.marker;
        var sameFloor = new LinkedHashSet<BlockPos>();
        var steps = new LinkedHashSet<BlockPos>();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    BlockPos pos = marker.offset(dx, dy, dz);
                    if (!NaturalCampService.walkableSurface(level, mob, pos)
                            || Idle.unsafe(level.getBlockState(pos.below()))) continue;
                    (dy == 0 ? sameFloor : steps).add(pos);
                }
            }
        }
        homePath = CreatureTaskNavigation.campPath(mob, sameFloor, 0);
        if (homePath == null) homePath = CreatureTaskNavigation.campPath(mob, steps, 0);
        if (homePath != null) return homePath.getTarget();
        nextHomeSearch = level.getGameTime() + 60L + Math.floorMod(mob.getId(), 20);
        return null;
    }

    /** Distant camp tasks can be approached in native pathfinding-sized segments. */
    static boolean workRoute(ChangedEntity mob, BlockPos destination, Path path) {
        if (path == null) return false;
        if (path.canReach()) return true;
        double range = Math.max(4.0D, mob.getAttributeValue(Attributes.FOLLOW_RANGE));
        if (mob.distanceToSqr(Vec3.atBottomCenterOf(destination)) <= range * range
                || path.getNodeCount() < 2 || path.getEndNode() == null) return false;
        BlockPos end = path.getEndNode().asBlockPos();
        return mob.level().hasChunkAt(end)
                && end.distSqr(destination) + 4.0D < mob.blockPosition().distSqr(destination);
    }

    /** Preserve usable routes; ground navigation cannot rebuild them mid-jump. */
    static boolean walkTo(ChangedEntity mob, BlockPos destination, double y, double speed) {
        // These are standing/seat positions, not blocks to interact with from a neighbouring node.
        return CreatureTaskNavigation.moveTo(mob, BlockPos.containing(destination.getX() + 0.5D,
                y, destination.getZ() + 0.5D), 0, speed);
    }

    static boolean canNavigate(ChangedEntity mob) {
        return !(mob.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation)
                || mob.onGround() || mob.isInWaterOrBubble() || mob.isInLava();
    }

    public static boolean onCampfire(ChangedEntity mob) {
        return onCampfire(mob.level(), mob.getBoundingBox().inflate(0.02D, 0.1D, 0.02D));
    }

    public static boolean onCampfire(net.minecraft.world.level.Level level, AABB body) {
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(body.minX, body.minY, body.minZ),
                BlockPos.containing(body.maxX, body.maxY, body.maxZ))) {
            if (!level.hasChunkAt(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof net.minecraft.world.level.block.CampfireBlock
                    && state.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)
                    && new AABB(pos).intersects(body)) return true;
        }
        return false;
    }

    /** A bounded, ordinary-speed exit from a hot campfire; never teleport or boost attributes. */
    public static final class FireEscape extends Goal {
        private static final double ESCAPE_SPEED = 0.45D;
        private final ChangedEntity mob;
        private BlockPos destination;
        private boolean directStep;
        private int remaining;
        private int repath;
        public FireEscape(ChangedEntity mob) { this.mob = mob; setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            if (!(mob.level() instanceof ServerLevel level) || !mob.isAlive() || mob.isNoAi()
                    || !CreatureNavigationSafety.isManagedResidentOrCompanion(mob)
                    || !onCampfire(mob) || mob.isLeashed()
                    || mob.isPassenger() && !PlayerOutpostRestGoal.isResting(mob) && !PlayerOutpostMealGoal.ownsSeat(mob)
                        && !(mob.getVehicle() instanceof net.ltxprogrammer.changed.entity.SeatEntity)
                    || mob.isVehicle() || TakeoverService.carrying(mob) || CreatureGrabService.isGrabberBusy(mob)
                    || GrabEntityAbility.getGrabber(mob) != null) return false;
            BlockPos origin = mob.blockPosition();
            java.util.List<BlockPos> choices = new java.util.ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-3, -1, -3), origin.offset(3, 1, 3))) {
                if (!level.hasChunkAt(pos) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                        || Idle.unsafe(level.getBlockState(pos)) || Idle.unsafe(level.getBlockState(pos.below()))) continue;
                AABB body = mob.getBoundingBox().move(Vec3.atBottomCenterOf(pos).subtract(mob.position()));
                if (!onCampfire(level, body.inflate(0.25D, 0.1D, 0.25D)) && level.noCollision(mob, body)
                        && level.getBlockState(pos).getFluidState().isEmpty()) choices.add(pos.immutable());
            }
            choices.sort(Comparator.comparingDouble(pos -> mob.distanceToSqr(Vec3.atBottomCenterOf(pos))));
            directStep = false;
            for (BlockPos pos : choices.stream().limit(8).toList()) {
                var path = mob.getNavigation().createPath(pos, 0);
                if (path != null && path.canReach()) { destination = pos; return true; }
            }
            // Starting inside a DAMAGE_FIRE=-1 block can make A* return null; step directly to the nearest safe cell.
            if (!choices.isEmpty()) {
                destination = choices.get(0);
                directStep = true;
                return true;
            }
            return false;
        }
        @Override public void start() {
            CreatureTaskNavigation.clearFailure(mob);
            PlayerOutpostMealGoal.cleanup(mob);
            PlayerOutpostRestGoal.cleanup(mob);
            CreatureComfortGoal.endSeatedActivity(mob);
            if (mob.isPassenger() && mob.getVehicle() instanceof net.ltxprogrammer.changed.entity.SeatEntity) {
                mob.stopRiding();
            }
            if (mob.isSleeping()) mob.stopSleeping();
            remaining = 100; repath = 0;
        }
        @Override public boolean canContinueToUse() {
            return remaining > 0 && destination != null && mob.isAlive()
                    && (onCampfire(mob) || mob.distanceToSqr(Vec3.atBottomCenterOf(destination)) > 1.0D);
        }
        @Override public void tick() {
            remaining--;
            double tx = destination.getX() + 0.5D;
            double ty = destination.getY();
            double tz = destination.getZ() + 0.5D;
            if (--repath <= 0) {
                repath = 8;
                boolean routed = !directStep && mob.getNavigation().moveTo(tx, ty, tz, ESCAPE_SPEED);
                if (!routed) {
                    mob.getMoveControl().setWantedPosition(tx, ty, tz, ESCAPE_SPEED);
                }
            } else if (directStep || (onCampfire(mob) && mob.getNavigation().isDone())) {
                mob.getMoveControl().setWantedPosition(tx, ty, tz, ESCAPE_SPEED);
            }
        }
        @Override public void stop() { mob.getNavigation().stop(); destination = null; directStep = false; }
    }

    public static boolean acceptsAny(Container container, ItemStack source) {
        if (container == null || source.isEmpty()) return false;
        if (container instanceof PlayerOutpostItemStorage storage) return storage.acceptsAny(source);
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (!container.canPlaceItem(i, source)) continue;
            var old = container.getItem(i);
            if (old.isEmpty() || (ItemStack.isSameItemSameTags(old, source) && old.getCount() < Math.min(container.getMaxStackSize(), source.getMaxStackSize()))) return true;
        }
        return false;
    }

    public static BlockPos findBestStorage(ServerLevel level, ChangedEntity mob, Outpost outpost, ItemStack stack) {
        return findBestStorage(level, mob, outpost, stack.isEmpty() ? List.of() : List.of(stack));
    }

    public static BlockPos findBestStorage(ServerLevel level, ChangedEntity mob, Outpost outpost, List<ItemStack> items) {
        if (level == null || mob == null || outpost == null) return null;
        PlayerOutpostData.get(level.getServer()).refreshStorages(level, outpost);
        List<ItemStack> nonNullItems = items.stream().filter(s -> !s.isEmpty()).toList();
        Set<BlockPos> candidates = new LinkedHashSet<>(outpost.storages);
        if (outpost.storage != null) candidates.add(outpost.storage);
        if (candidates.isEmpty()) return null;
        if (nonNullItems.isEmpty()) return outpost.storage != null ? outpost.storage : candidates.iterator().next();

        BlockPos bestPos = null;
        int bestScore = Integer.MIN_VALUE;

        for (BlockPos pos : candidates) {
            if (!outpost.contains(pos) || !level.hasChunkAt(pos)) continue;
            Container chest = PlayerOutpostData.container(level, pos);
            if (chest == null) continue;
            boolean canAccept = false;
            for (ItemStack item : nonNullItems) {
                if (acceptsAny(chest, item)) { canAccept = true; break; }
            }
            if (!canAccept) continue;
            int score = scoreContainer(chest, nonNullItems, pos.equals(outpost.storage), mob.distanceToSqr(Vec3.atCenterOf(pos)));
            if (bestPos == null || score > bestScore) {
                bestScore = score;
                bestPos = pos;
            }
        }
        return bestPos;
    }

    public static int scoreContainer(Container chest, List<ItemStack> items, boolean isPrimary, double distSqr) {
        int totalSlots = chest.getContainerSize();
        int emptySlots = 0, exactMatches = 0, sameCategory = 0, differentCategory = 0;
        Set<StorageCategory> targetCategories = EnumSet.noneOf(StorageCategory.class);
        for (ItemStack item : items) {
            StorageCategory cat = StorageCategory.of(item);
            if (cat != StorageCategory.OTHER) targetCategories.add(cat);
        }

        for (int i = 0; i < totalSlots; i++) {
            ItemStack stored = chest.getItem(i);
            if (stored.isEmpty()) { emptySlots++; continue; }
            for (ItemStack item : items) {
                if (ItemStack.isSameItemSameTags(stored, item)) { exactMatches++; break; }
            }
            StorageCategory storedCategory = StorageCategory.of(stored);
            if (storedCategory != StorageCategory.OTHER) {
                if (targetCategories.contains(storedCategory)) sameCategory++;
                else if (!targetCategories.isEmpty()) differentCategory++;
            }
        }

        int score = 0;
        if (exactMatches > 0) score += 1000 + exactMatches * 50;
        if (sameCategory > 0) score += 300 + sameCategory * 20;
        if (differentCategory > 0) score -= 600 * differentCategory;
        if (emptySlots == totalSlots) score += 100;
        if (isPrimary) score += 5;
        score -= (int)Math.min(10.0, distSqr / 64.0);
        return score;
    }

    public enum StorageCategory {
        FISH, FARM, MEAT, MINERAL, FORAGE, OTHER;
        public static StorageCategory of(ItemStack stack) {
            if (stack == null || stack.isEmpty()) return OTHER;
            if (isFishItem(stack)) return FISH;
            if (isFarmItem(stack)) return FARM;
            if (isMeatItem(stack)) return MEAT;
            if (isMineralItem(stack)) return MINERAL;
            if (isForageItem(stack)) return FORAGE;
            return OTHER;
        }
    }

    public static boolean isFishItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.getItem() instanceof FishingRodItem) return true;
        if (stack.is(ItemTags.FISHES)) return true;
        return stack.is(Items.COD) || stack.is(Items.SALMON) || stack.is(Items.TROPICAL_FISH) || stack.is(Items.PUFFERFISH)
                || stack.is(Items.COOKED_COD) || stack.is(Items.COOKED_SALMON) || stack.is(Items.INK_SAC)
                || stack.is(Items.GLOW_INK_SAC) || stack.is(Items.NAUTILUS_SHELL) || stack.is(Items.PRISMARINE_SHARD)
                || stack.is(Items.PRISMARINE_CRYSTALS) || stack.is(Items.DRIED_KELP);
    }

    public static boolean isFarmItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.getItem() instanceof BlockItem bi) {
            var b = bi.getBlock();
            if (b instanceof CropBlock || b instanceof StemBlock || b instanceof SweetBerryBushBlock) return true;
        }
        if (stack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS)) return true;
        return stack.is(Items.WHEAT) || stack.is(Items.CARROT) || stack.is(Items.POTATO) || stack.is(Items.BEETROOT)
                || stack.is(Items.NETHER_WART) || stack.is(Items.COCOA_BEANS) || stack.is(Items.WHEAT_SEEDS)
                || stack.is(Items.PUMPKIN_SEEDS) || stack.is(Items.MELON_SEEDS) || stack.is(Items.BEETROOT_SEEDS)
                || stack.is(Items.TORCHFLOWER_SEEDS) || stack.is(Items.PITCHER_POD) || stack.is(Items.PUMPKIN)
                || stack.is(Items.MELON) || stack.is(Items.MELON_SLICE) || stack.is(Items.BONE_MEAL)
                || stack.is(Items.SUGAR_CANE) || stack.is(Items.BAMBOO) || stack.is(Items.CACTUS) || stack.is(Items.HAY_BLOCK);
    }

    public static boolean isMeatItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(Items.BEEF) || stack.is(Items.COOKED_BEEF) || stack.is(Items.PORKCHOP) || stack.is(Items.COOKED_PORKCHOP)
                || stack.is(Items.MUTTON) || stack.is(Items.COOKED_MUTTON) || stack.is(Items.CHICKEN) || stack.is(Items.COOKED_CHICKEN)
                || stack.is(Items.RABBIT) || stack.is(Items.COOKED_RABBIT) || stack.is(Items.LEATHER) || stack.is(Items.FEATHER)
                || stack.is(Items.BONE) || stack.is(Items.ROTTEN_FLESH);
    }

    public static boolean isMineralItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(Items.COAL) || stack.is(Items.CHARCOAL) || stack.is(Items.RAW_IRON) || stack.is(Items.RAW_GOLD)
                || stack.is(Items.RAW_COPPER) || stack.is(Items.IRON_INGOT) || stack.is(Items.GOLD_INGOT) || stack.is(Items.COPPER_INGOT)
                || stack.is(Items.DIAMOND) || stack.is(Items.EMERALD) || stack.is(Items.LAPIS_LAZULI) || stack.is(Items.REDSTONE)
                || stack.is(Items.QUARTZ) || stack.is(Items.AMETHYST_SHARD) || stack.is(Items.COBBLESTONE) || stack.is(Items.COBBLED_DEEPSLATE)
                || stack.is(Items.DIRT) || stack.is(Items.GRAVEL) || stack.is(Items.SAND) || stack.is(Items.FLINT);
    }

    public static boolean isForageItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(Items.SWEET_BERRIES) || stack.is(Items.GLOW_BERRIES) || stack.is(Items.APPLE)
                || RelationshipFavorService.isOrange(stack) || stack.is(Items.HONEYCOMB) || stack.is(Items.HONEY_BOTTLE);
    }

    public static boolean acceptsAll(Container container,ItemStack source){
        if(container instanceof PlayerOutpostItemStorage storage)return storage.acceptsAll(source);
        int remaining=source.getCount();for(int i=0;i<container.getContainerSize();i++){var old=container.getItem(i);if(container.canPlaceItem(i,source)&&(old.isEmpty()||ItemStack.isSameItemSameTags(old,source)))remaining-=Math.max(0,Math.min(container.getMaxStackSize(),source.getMaxStackSize())-old.getCount());}return remaining<=0;
    }
    public static int freeSpace(Container container, ItemStack source, int limit) {
        if (source == null || source.isEmpty() || limit <= 0) return 0;
        if (container instanceof PlayerOutpostItemStorage storage) return storage.freeSpace(source, limit);
        int free = 0;
        int maxSlot = Math.min(container.getMaxStackSize(), source.getMaxStackSize());
        for (int i = 0; i < container.getContainerSize() && free < limit; i++) {
            var old = container.getItem(i);
            if (container.canPlaceItem(i, source)
                    && (old.isEmpty() || ItemStack.isSameItemSameTags(old, source))) {
                free += Math.max(0, maxSlot - old.getCount());
            }
        }
        return Math.min(free, limit);
    }
    public static ItemStack insert(Container container, ItemStack source) {
        if (container instanceof PlayerOutpostItemStorage storage) return storage.insert(source);
        ItemStack remainder = source.copy();
        for (int pass = 0; pass < 2 && !remainder.isEmpty(); pass++) {
            for (int slot = 0; slot < container.getContainerSize() && !remainder.isEmpty(); slot++) {
                ItemStack stored = container.getItem(slot);
                if (!container.canPlaceItem(slot, remainder)
                        || pass == 0 && (stored.isEmpty() || !ItemStack.isSameItemSameTags(stored, remainder))
                        || pass == 1 && !stored.isEmpty()) continue;
                int free = Math.min(container.getMaxStackSize(), remainder.getMaxStackSize()) - stored.getCount();
                if (free <= 0) continue;
                int added = Math.min(free, remainder.getCount());
                if (stored.isEmpty()) container.setItem(slot, remainder.copyWithCount(added));
                else stored.grow(added);
                remainder.shrink(added);
            }
        }
        if (remainder.getCount() != source.getCount()) container.setChanged();
        return remainder;
    }

    public static ItemStack cargo(ChangedEntity mob) {
        return PlayerOutpostCargoInventory.inventory(mob).getItem(PlayerOutpostCargoInventory.GATHER_SLOT).copy();
    }

    public static void setCargo(ChangedEntity mob, ItemStack stack) {
        PlayerOutpostCargoInventory.inventory(mob).setItem(PlayerOutpostCargoInventory.GATHER_SLOT, stack);
    }

    public static ItemStack takeCargo(ChangedEntity mob) {
        ItemStack stack = cargo(mob);
        setCargo(mob, ItemStack.EMPTY);
        return stack;
    }

    public static boolean hasCargo(ChangedEntity mob) {
        return PlayerOutpostCargoInventory.hasGatherItem(mob);
    }

    public static AABB workArea(Outpost camp, Member member) {
        if (member.work == Work.HAUL && camp.hasHaulArea()) return camp.haulBounds();
        if (member.work == Work.GATHER && camp.hasGatherArea())
            return new AABB(camp.gatherStart).minmax(new AABB(camp.gatherEnd)).inflate(0, 3, 0);
        if (member.work == Work.FARM && camp.farmStart != null && camp.farmEnd != null)
            return new AABB(camp.farmStart).minmax(new AABB(camp.farmEnd)).inflate(3, 3, 3);
        if (member.work == Work.HUNT && camp.huntStart != null && camp.huntEnd != null)
            return new AABB(camp.huntStart).minmax(new AABB(camp.huntEnd)).inflate(3, 3, 3);
        BlockPos anchor = switch (member.work) {
            case COOK -> camp.cooking;
            case GATHER, HAUL -> camp.storage;
            default -> camp.marker;
        };
        return new AABB(anchor == null ? camp.marker : anchor).inflate(5, 3, 5);
    }

    /** Lower than work, beds and meals, but higher than a camp member's random stroll. */
    public static final class Idle extends Goal {
        private final ChangedEntity mob;
        private Outpost camp;
        private Member member;
        private Work work;
        private BlockPos destination;
        private AABB lastArea;
        private long nextMove;
        private long nextAttempt;
        private int repath;

        public Idle(ChangedEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override public boolean canUse() {
            if (!(mob.level() instanceof ServerLevel level) || level.getGameTime() < nextAttempt) return false;
            camp = PlayerOutpostData.get(level.getServer()).byMember(mob.getUUID()).orElse(null);
            member = camp == null ? null : camp.members.get(mob.getUUID());
            if (!available(level)) return false;
            work = member.work;
            lastArea = area();
            destination = safeStand(level, lastArea, true);
            if (destination == null) destination = safeStand(level, new AABB(camp.marker).inflate(4, 3, 4), false);
            if (destination == null) nextAttempt = level.getGameTime() + 100L;
            return destination != null;
        }

        @Override public boolean canContinueToUse() {
            return destination != null && mob.level() instanceof ServerLevel level
                    && available(level) && member.work == work;
        }

        @Override public void start() {
            mob.getNavigation().stop();
            nextMove = mob.level().getGameTime() + 100L;
            repath = 0;
        }

        @Override public void tick() {
            if (!(mob.level() instanceof ServerLevel level) || !available(level) || member.work != work) return;
            AABB region = area();
            if (level.getGameTime() >= nextMove || destination == null
                    || !region.equals(lastArea)) {
                lastArea = region;
                destination = safeStand(level, region, true);
                if (destination == null) destination = safeStand(level, new AABB(camp.marker).inflate(4, 3, 4), false);
                nextMove = level.getGameTime() + 100L + mob.getRandom().nextInt(101);
                repath = 0;
            }
            if (destination == null) {
                nextAttempt = level.getGameTime() + 100L;
                mob.getNavigation().stop();
                return;
            }
            if (mob.distanceToSqr(Vec3.atBottomCenterOf(destination)) < 1.5D) {
                mob.getNavigation().stop();
            } else if (--repath <= 0) {
                repath = 20;
                walkTo(mob, destination, destination.getY(), SPEED);
            }
        }

        @Override public void stop() { mob.getNavigation().stop(); destination = null; }

        private boolean available(ServerLevel level) {
            return PlayerOutpostService.operational(mob) && camp != null && member != null
                    && camp.active(level) && camp.members.get(mob.getUUID()) == member && member.role == Role.SUPPLY
                    && mob.isAlive() && !mob.isNoAi() && !mob.isSleeping() && !mob.isPassenger()
                    && !mob.isVehicle() && !mob.isLeashed() && mob.getTarget() == null
                    && !TakeoverService.carrying(mob) && !CreatureGrabService.isGrabberBusy(mob)
                    && GrabEntityAbility.getGrabber(mob) == null && !wrapping()
                    && !SocialAudienceGoal.isActive(mob) && HypnosisQteService.getActiveVictim(mob) == null
                    && !mob.getPersistentData().hasUUID("ChangedSynergyRestOwner")
                    && !PlayerOutpostWorkGoal.hasCargo(mob)
                    && !PlayerOutpostMealGoal.wantsMeal(mob) && !onCampfire(mob);
        }

        private boolean wrapping() {
            var ability = BondedSuitService.ability(mob);
            return ability != null && ability.grabbedEntity != null;
        }

        private AABB area() { return workArea(camp, member); }

        private BlockPos safeStand(ServerLevel level, AABB region, boolean smallStep) {
            int x = net.minecraft.util.Mth.clamp(mob.blockPosition().getX(), (int)Math.ceil(region.minX), (int)Math.floor(region.maxX) - 1);
            int y = net.minecraft.util.Mth.clamp(mob.blockPosition().getY(), (int)Math.ceil(region.minY), (int)Math.floor(region.maxY) - 1);
            int z = net.minecraft.util.Mth.clamp(mob.blockPosition().getZ(), (int)Math.ceil(region.minZ), (int)Math.floor(region.maxZ) - 1);
            if (smallStep && region.contains(mob.position())) {
                x = net.minecraft.util.Mth.clamp(x + mob.getRandom().nextInt(5) - 2, (int)Math.ceil(region.minX), (int)Math.floor(region.maxX) - 1);
                z = net.minecraft.util.Mth.clamp(z + mob.getRandom().nextInt(5) - 2, (int)Math.ceil(region.minZ), (int)Math.floor(region.maxZ) - 1);
            }
            BlockPos origin = new BlockPos(x, y, z);
            int probes = 0;
            for (int radius = 0; radius <= 3; radius++) {
                for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    for (int dy : FLOOR_ORDER) {
                        BlockPos point = origin.offset(dx, dy, dz);
                        if (!region.contains(Vec3.atCenterOf(point)) || !camp.workContains(point) || !level.hasChunkAt(point)
                                || !level.getFluidState(point).isEmpty()
                                || !level.getBlockState(point.below()).isFaceSturdy(level, point.below(), Direction.UP)
                                || unsafe(level.getBlockState(point)) || unsafe(level.getBlockState(point.below()))) continue;
                        AABB body = mob.getBoundingBox().move(Vec3.atBottomCenterOf(point).subtract(mob.position()));
                        if (!level.noCollision(mob, body)) continue;
                        if (mob.distanceToSqr(Vec3.atBottomCenterOf(point)) < 1.5D) return point;
                        if (++probes > 8) return null;
                        var path = mob.getNavigation().createPath(point, 0);
                        if (workRoute(mob, point, path)) return point;
                    }
                }
            }
            return null;
        }

        private static final int[] FLOOR_ORDER = {0, 1, -1, 2, -2};

        static boolean unsafe(BlockState state) {
            return state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS) || state.is(Blocks.SWEET_BERRY_BUSH)
                    || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.POWDER_SNOW)
                    || state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES);
        }
    }
}
