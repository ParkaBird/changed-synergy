package net.parkabird.changedsynergy.block;

import javax.annotation.Nullable;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.entity.TransfurContext;
import net.ltxprogrammer.changed.entity.ai.LatexAssimilationDecision;
import net.ltxprogrammer.changed.entity.variant.TransfurVariant;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.ltxprogrammer.changed.util.LevelUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WaterlilyBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.ai.BondedRevivalService;
import net.parkabird.changedsynergy.init.ChangedSynergyBlocks;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.init.ChangedSynergyTransfurVariants;

/**
 * Unified white/pink water-surface lily pad trap aligned with Changed's White Latex Puddle:
 * uses SLIME_BLOCK sounds and 0.1F strength, triggers 6.0 LATEX_PUDDLE transfur damage when stepped on
 * or bumped from underwater, supports bonded revival from deceased lily-cat sample flasks, vanishes
 * once a victim completes transfur, and resists being broken by boats.
 */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class TrappedLilyPadBlock extends WaterlilyBlock implements EntityBlock {
    public static final float TRANSFUR_DAMAGE = 6.0F;
    public static final BooleanProperty PINK = BooleanProperty.create("pink");

    public TrappedLilyPadBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT)
                .strength(0.1F)
                .sound(SoundType.SLIME_BLOCK)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY));
        registerDefaultState(stateDefinition.any().setValue(PINK, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PINK);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(PINK, TrappedLilyPadData.isPink(context.getItemInHand()));
    }

    @Override
    public void setPlacedBy(
            Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        boolean pink = TrappedLilyPadData.isPink(stack);
        if (state.getValue(PINK) != pink) {
            level.setBlock(pos, state.setValue(PINK, pink), Block.UPDATE_ALL);
        }
        if (level.getBlockEntity(pos) instanceof TrappedLilyPadBlockEntity be) {
            be.configure(pink, BondedRevivalService.copyRevivalRoot(stack));
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrappedLilyPadBlockEntity(pos, state);
    }

    @Override
    public ItemStack getCloneItemStack(
            BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof TrappedLilyPadBlockEntity be) {
            return be.toItemStack();
        }
        return TrappedLilyPadData.createStack(state.getValue(PINK), null);
    }

    public static TransfurVariant<?> variantFor(boolean pink) {
        return pink
                ? ChangedSynergyTransfurVariants.LATEX_LILY_CAT_FEMALE.get()
                : ChangedSynergyTransfurVariants.LATEX_LILY_CAT_MALE.get();
    }

    private void assimilate(BlockState state, Level level, BlockPos pos, LivingEntity living) {
        if (level.isClientSide || !living.isAlive()) {
            return;
        }
        TransfurVariant<?> target = variantFor(state.getValue(PINK));
        if (target == null) {
            return;
        }
        CompoundTag revivalRoot = level.getBlockEntity(pos) instanceof TrappedLilyPadBlockEntity be
                ? be.copyRevivalRoot()
                : null;
        LatexAssimilationDecision<?> decision = LatexAssimilationDecision.fromBlockOrItem(
                target,
                TransfurContext.hazard(TransfurCause.LATEX_PUDDLE),
                TRANSFUR_DAMAGE);
        if (revivalRoot != null) {
            decision = decision.appendTransfurListener(result ->
                    BondedRevivalService.onMediaTransfurCompleted(result, revivalRoot, null));
        }
        if (ProcessTransfur.progressTransfur(living, decision)) {
            level.removeBlock(pos, false);
        }
    }

    private void tryTouchAssimilate(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) {
            return;
        }
        if (!LevelUtil.isTouchingBlockCollision(level, pos, state, living)) {
            return;
        }
        assimilate(state, level, pos, living);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        // Intentionally omit super.entityInside so passing boats do not shatter the trap.
        tryTouchAssimilate(state, level, pos, entity);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        super.stepOn(level, pos, state, entity);
        tryTouchAssimilate(state, level, pos, entity);
    }

    /** Detects swimming entities bumping their head on the underside of a TrappedLilyPadBlock. */
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity living = event.getEntity();
        Level level = living.level();
        if (level.isClientSide || !living.isAlive() || !living.isInWater()) {
            return;
        }
        AABB box = living.getBoundingBox();
        int probeY = Mth.floor(box.maxY + 0.08D);
        int minX = Mth.floor(box.minX + 0.01D);
        int maxX = Mth.floor(box.maxX - 0.01D);
        int minZ = Mth.floor(box.minZ + 0.01D);
        int maxZ = Mth.floor(box.maxZ - 0.01D);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                cursor.set(x, probeY, z);
                BlockState state = level.getBlockState(cursor);
                if (state.getBlock() instanceof TrappedLilyPadBlock pad
                        && TrappedLilyPadData.isUnderneathContact(
                                box.minX, box.minY, box.minZ,
                                box.maxX, box.maxY, box.maxZ,
                                x, probeY, z)) {
                    pad.assimilate(state, level, cursor.immutable(), living);
                    return;
                }
            }
        }
    }

    @SubscribeEvent
    public static void remapLegacyPinkId(MissingMappingsEvent event) {
        for (var mapping : event.getMappings(ForgeRegistries.Keys.BLOCKS, ChangedSynergyMod.MOD_ID)) {
            if ("trapped_lily_pad_pink".equals(mapping.getKey().getPath())) {
                mapping.remap(ChangedSynergyBlocks.TRAPPED_LILY_PAD.get());
            }
        }
        for (var mapping : event.getMappings(ForgeRegistries.Keys.ITEMS, ChangedSynergyMod.MOD_ID)) {
            if ("trapped_lily_pad_pink".equals(mapping.getKey().getPath())) {
                mapping.remap(ChangedSynergyItems.TRAPPED_LILY_PAD.get());
            }
        }
    }
}
