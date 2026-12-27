package net.parkabird.changedsynergy.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.parkabird.changedsynergy.entity.LatexBrownBear;
import net.parkabird.changedsynergy.npc.StoryNpcService;

public final class BrownBearHoneyGoal extends IdleApproachGoal<LatexBrownBear> {
    private static final String NEXT_MEAL = "ChangedSynergyNextHoneyMeal";
    private BeehiveBlockEntity hive;
    private BlockPos skip;
    private long skipUntil;

    public BrownBearHoneyGoal(LatexBrownBear bear) {
        super(bear);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override protected int searchDelay() { return 100 + mob.getRandom().nextInt(101); }

    @Override protected boolean interruptedByDamage() {
        // Poison deals magic damage every 25 ticks, faster than a meal can finish.
        return super.interruptedByDamage() && !(mob.hasEffect(MobEffects.POISON)
                && mob.getLastDamageSource() == mob.damageSources().magic());
    }

    public static boolean wild(LatexBrownBear bear) {
        return bear.getUnderlyingPlayer() == null && !bear.getPersistentData().contains(StructureResidentGoal.DATA)
                && !StoryNpcService.isNpc(bear) && !PlayerOutpostService.hasAssignment(bear)
                && !CreatureCommunityData.isPlayerCompanion(bear)
                && CreaturePersonality.establishedRelationshipPlayerUuids(bear).isEmpty();
    }

    @Override protected boolean idle() {
        return mob.getPersistentData().getLong(NEXT_MEAL) <= mob.level().getGameTime() && super.idle() && wild(mob);
    }
    private static boolean full(BlockState state) {
        return (state.is(Blocks.BEE_NEST) || state.is(Blocks.BEEHIVE))
                && state.getValue(BeehiveBlock.HONEY_LEVEL) == 5;
    }

    private void skipBriefly(BlockPos pos) {
        skip = pos;
        skipUntil = mob.level().getGameTime() + 400;
    }

    @Override protected boolean findSite() {
        var level = (ServerLevel) mob.level();
        if (!ForgeEventFactory.getMobGriefingEvent(level, mob)) return false;
        var origin = mob.blockPosition();
        var targets = new ArrayList<BlockPos>();
        for (var pos : BlockPos.betweenClosed(origin.offset(-8,-3,-8), origin.offset(8,3,8))) {
            if (pos.equals(skip) && level.getGameTime() < skipUntil) continue;
            if (level.hasChunkAt(pos) && full(level.getBlockState(pos))) targets.add(pos.immutable());
        }
        targets.sort(Comparator.comparingDouble(origin::distSqr));
        for (int i = 0; i < Math.min(4, targets.size()); i++) {
            var pos = targets.get(i);
            if (!(level.getBlockEntity(pos) instanceof BeehiveBlockEntity box)) continue;
            var stands = new HashSet<BlockPos>();
            for (var side : Direction.Plane.HORIZONTAL) {
                for (int down = 0; down <= 2; down++) {
                    var feet = pos.relative(side).below(down);
                    if (safeStand(feet) && visible(Vec3.atBottomCenterOf(feet).add(0, mob.getEyeHeight(), 0), pos))
                        stands.add(feet);
                }
            }
            if (!stands.isEmpty() && acceptRoute(mob.getNavigation().createPath(stands, 0))) {
                hive = box;
                return true;
            }
            skipBriefly(pos);
        }
        return false;
    }

    private boolean visible(Vec3 from, BlockPos pos) {
        var hit = mob.level().clip(new ClipContext(from, Vec3.atCenterOf(pos),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos);
    }

    @Override protected boolean siteValid() {
        if (hive == null || hive.isRemoved()) return false;
        var pos = hive.getBlockPos();
        return mob.level().hasChunkAt(pos) && mob.level().getBlockEntity(pos) == hive
                && full(mob.level().getBlockState(pos));
    }

    @Override protected boolean stay(int ticks) {
        var level = (ServerLevel) mob.level();
        var pos = hive.getBlockPos();
        var center = Vec3.atCenterOf(pos);
        if (mob.position().subtract(center).horizontalDistanceSqr() > 2.56 || !visible(mob.getEyePosition(), pos)) return false;
        mob.getLookControl().setLookAt(center.x, center.y, center.z, 35, 35);
        if (ticks % 10 == 1) {
            mob.playSound(SoundEvents.GENERIC_EAT, 0.35F, 0.85F);
            var bite = center.lerp(mob.getEyePosition(), 0.55);
            level.sendParticles(ParticleTypes.FALLING_HONEY, bite.x, bite.y, bite.z, 3, 0.08, 0.08, 0.08, 0.01);
        }
        if (ticks < 40) return true;
        // Only the level changes. Leave the occupants and their release timers alone.
        if (!ForgeEventFactory.getMobGriefingEvent(level, mob) || !canContinueToUse()) return false;
        var empty = level.getBlockState(pos).setValue(BeehiveBlock.HONEY_LEVEL, 0);
        if (level.setBlock(pos, empty, Block.UPDATE_ALL)) {
            mob.getPersistentData().putLong(NEXT_MEAL, level.getGameTime() + 12000);
            mob.heal(6.0F);
            mob.removeEffect(MobEffects.POISON);
            hive = null;
        }
        return false;
    }

    @Override public void stop() {
        if (hive != null) skipBriefly(hive.getBlockPos());
        hive = null;
        super.stop();
    }
}
