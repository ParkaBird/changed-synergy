package net.parkabird.changedsynergy.gametest;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.ltxprogrammer.changed.init.ChangedEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.ai.BondedSuitDimensionTransfer;
import net.parkabird.changedsynergy.ai.BondedSuitService;
import net.parkabird.changedsynergy.ai.CompanionOpenDoorGoal;
import net.parkabird.changedsynergy.ai.CreatureGrabService;
import net.parkabird.changedsynergy.ai.LatexSocialMemory;
import net.parkabird.changedsynergy.init.ChangedSynergyEntities;

@GameTestHolder(ChangedSynergyMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class InteractionRegressionGameTests {
    private InteractionRegressionGameTests() {}

    private static BlockPos floor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (!(level.getServer() instanceof net.minecraft.gametest.framework.GameTestServer))
            throw new IllegalStateException("Run in isolated GameTestServer only");
        BlockPos base = helper.absolutePos(new BlockPos(3, 12, 3));
        for (int x = -2; x <= 2; x++) for (int z = -1; z <= 7; z++)
            level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        return base;
    }

    @GameTest(template = "hyena_camp_open", batch = "owl_hold", timeoutTicks = 60)
    public static void removedPreyReleasesOwl(GameTestHelper helper) {
        var level = helper.getLevel();
        var base = floor(helper);
        var owl = ChangedSynergyEntities.LATEX_EAGLE_OWL.get().create(level);
        var prey = EntityType.VILLAGER.create(level);
        owl.moveTo(base, 0, 0);
        prey.moveTo(base.south(), 0, 0);
        level.addFreshEntity(owl);
        level.addFreshEntity(prey);
        var grab = CreatureGrabService.ensureAbility(owl);
        helper.assertTrue(grab.grabEntity(prey), "Owl did not grab humanoid");
        prey.discard();
        helper.runAfterDelay(4, () -> {
            helper.assertFalse(CreatureGrabService.isGrabberBusy(owl), "Removed humanoid still held");
            helper.assertFalse(grab.suited || grab.grabbedHasControl || owl.noPhysics, "Stale hold physics");
            owl.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "hyena_camp_open", batch = "wrap_logout", timeoutTicks = 60)
    public static void logoutKeepsOriginalBond(GameTestHelper helper) {
        var level = helper.getLevel();
        var base = floor(helper);
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "WrapTest"));
        owner.moveTo(base, 0, 0);
        var pet = ChangedSynergyEntities.LATEX_GRIZZLY.get().create(level);
        pet.moveTo(base.south(), 0, 0);
        level.addFreshEntity(pet);
        LatexSocialMemory.addBond(pet, owner);
        helper.assertTrue(BondedSuitService.suitOwner(pet, owner, BondedSuitService.SuitReason.MANUAL),
                "Could not establish friendly suit");
        BondedSuitService.tickFriendlySuit(owner);
        var logout = new PlayerEvent.PlayerLoggedOutEvent(owner);
        BondedSuitDimensionTransfer.onLogout(logout);
        BondedSuitDimensionTransfer.onLogout(logout);
        helper.assertFalse(net.ltxprogrammer.changed.process.ProcessTransfur.isPlayerTransfurred(owner),
                "Player still has temporary suit after logout");
        helper.assertFalse(CreatureGrabService.isGrabberBusy(pet) || pet.noPhysics || pet.isInvisible()
                || LatexSocialMemory.isFriendlySuitActive(pet, owner), "Orphaned carrier after logout");
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(level.getEntity(pet.getUUID()) == pet && pet.isAlive()
                    && pet.getY() >= base.getY() && LatexSocialMemory.isBonded(pet, owner), "Lost bond or body");
            pet.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "hyena_camp_open", batch = "hostile_hold", timeoutTicks = 60)
    public static void ordinaryHostileCanGrabHuman(GameTestHelper helper) {
        var level = helper.getLevel();
        var base = floor(helper);
        var human = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "GrabTest"));
        human.moveTo(base, 0, 0);
        var wolf = ChangedEntities.DARK_LATEX_WOLF_MALE.get().create(level);
        wolf.moveTo(base, 0, 0);
        level.addFreshEntity(wolf);
        LatexSocialMemory.markProvoked(wolf, human);
        wolf.setTarget(human);
        var chance = ChangedSynergyConfig.COMMON.hostileGrabAttemptChance;
        double previous = chance.get();
        try {
            chance.set(1.0);
            var goal = wolf.goalSelector.getAvailableGoals().stream().map(g -> g.getGoal())
                    .filter(g -> g instanceof net.parkabird.changedsynergy.ai.HostileArmGrabGoal
                            || g.getClass().getSimpleName().equals("SocialMayGrabTargetGoal")).findFirst().orElseThrow();
            // Check protection before a successful grab can put the goal on cooldown.
            human.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            helper.assertTrue(human.isCreative(), "Expected a creative target");
            helper.assertFalse(goal.canUse(), "Creative player was eligible for a hostile grab");
            human.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            LatexSocialMemory.markProvoked(wolf, human);
            wolf.setTarget(human);
            helper.assertTrue(goal.canUse(), "Provoked adult did not attempt a contact grab");
            goal.start();
            var hold = CreatureGrabService.ability(wolf);
            helper.assertTrue(hold != null && hold.grabbedEntity == human, "Rejected hostile player grab");
            hold.releaseEntity(false);
        } finally {
            chance.set(previous);
            wolf.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "hyena_camp_open", batch = "passage_close", timeoutTicks = 150)
    public static void walkerClosesGateAndHatch(GameTestHelper helper) {
        var level = helper.getLevel();
        var base = floor(helper);
        for (int z = 0; z <= 7; z++) for (int x : new int[]{-1, 1})
            for (int y = 0; y <= 2; y++) level.setBlockAndUpdate(base.offset(x, y, z), Blocks.STONE.defaultBlockState());
        var gate = base.south(2);
        var hatch = base.south(5).above();
        level.setBlockAndUpdate(gate, Blocks.OAK_FENCE_GATE.defaultBlockState());
        level.setBlockAndUpdate(hatch, Blocks.OAK_TRAPDOOR.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
                .setValue(BlockStateProperties.HALF, Half.BOTTOM));
        var wolf = ChangedEntities.DARK_LATEX_WOLF_MALE.get().create(level);
        wolf.moveTo(base, 0, 0);
        level.addFreshEntity(wolf);
        wolf.goalSelector.removeAllGoals(goal -> !(goal instanceof CompanionOpenDoorGoal));
        wolf.targetSelector.removeAllGoals(goal -> true);
        var open = BlockStateProperties.OPEN;
        boolean[] seen = new boolean[2];
        helper.runAfterDelay(3, () -> helper.assertTrue(wolf.getNavigation().moveTo(
                base.getX() + .5, base.getY(), base.getZ() + 7.5, .65), "No passage path"));
        helper.onEachTick(() -> {
            seen[0] |= level.getBlockState(gate).getValue(open);
            seen[1] |= level.getBlockState(hatch).getValue(open);
            if (helper.getTick() < 120) return;
            helper.assertTrue(seen[0] && seen[1] && wolf.getZ() > base.getZ() + 6,
                    "Traversal failed: gate=" + seen[0] + ", hatch=" + seen[1] + ", z=" + (wolf.getZ() - base.getZ())
                            + ", path=" + wolf.getNavigation().getPath() + ", gateOpen=" + level.getBlockState(gate).getValue(open));
            helper.assertFalse(level.getBlockState(gate).getValue(open) || level.getBlockState(hatch).getValue(open),
                    "Passage left open");
            wolf.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "hyena_camp_open", batch = "passage_close", timeoutTicks = 20)
    public static void ladderTopHatchIsOpenable(GameTestHelper helper) {
        var level = helper.getLevel();
        var base = floor(helper);
        var ladder = base.above();
        level.setBlockAndUpdate(ladder, Blocks.LADDER.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        var hatch = ladder.above();
        level.setBlockAndUpdate(hatch, Blocks.OAK_TRAPDOOR.defaultBlockState()
                .setValue(BlockStateProperties.HALF, Half.TOP)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        var wolf = ChangedEntities.DARK_LATEX_WOLF_MALE.get().create(level);
        wolf.moveTo(base.getX() + .5, base.getY(), base.getZ() + .5, 0, 0);
        level.addFreshEntity(wolf);
        helper.assertTrue(CompanionOpenDoorGoal.openablePassage(level, hatch, level.getBlockState(hatch), wolf),
                "Ladder-top hatch should be a valid vertical passage");
        wolf.discard();
        helper.succeed();
    }
}
