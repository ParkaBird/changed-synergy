package net.parkabird.changedsynergy.block;

import javax.annotation.Nullable;
import net.ltxprogrammer.changed.block.Pillow;
import net.ltxprogrammer.changed.block.entity.PillowBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.parkabird.changedsynergy.init.ChangedSynergyBlockEntities;

/**
 * Latex-soaked pillow matching Changed's 16 pillow colors.
 * Created directly in-world by right-clicking a normal Changed pillow with a filled Latex Flask.
 * Looks and behaves like a normal pillow until a human or humanoid sits on it, continuously dealing
 * transfur progress (and reviving a fallen bonded partner when soaked with a bonded revival flask)
 * before reverting into a normal pillow.
 */
public final class TrappedPillowBlock extends Pillow {
    public TrappedPillowBlock(DyeColor color) {
        super(color);
    }

    public static boolean isSafePillow(@Nullable Block block) {
        return block instanceof Pillow && !(block instanceof TrappedPillowBlock);
    }

    public static boolean isSafePillowEntity(@Nullable BlockEntity entity) {
        return entity instanceof PillowBlockEntity && !(entity instanceof TrappedPillowBlockEntity);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrappedPillowBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(
            Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TrappedPillowBlockEntity trapped) {
            CompoundTag revival = TrappedPillowData.readRevivalRoot(stack);
            if (revival != null && !trapped.hasRevivalToken()) {
                trapped.setRevivalRoot(revival);
                trapped.setChanged();
                level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
            }
        }
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ChangedSynergyBlockEntities.TRAPPED_PILLOW.get(), TrappedPillowBlockEntity::tick);
    }

    @Override
    public ItemStack getCloneItemStack(
            BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof TrappedPillowBlockEntity trapped) {
            return trapped.toItemStack();
        }
        return TrappedPillowData.createDefaultCreativeStack(asItem());
    }

    static BlockState copyPillowProperties(BlockState source, BlockState target) {
        if (source.hasProperty(Pillow.ROTATION) && target.hasProperty(Pillow.ROTATION)) {
            target = target.setValue(Pillow.ROTATION, source.getValue(Pillow.ROTATION));
        }
        if (source.hasProperty(Pillow.FACING) && target.hasProperty(Pillow.FACING)) {
            target = target.setValue(Pillow.FACING, source.getValue(Pillow.FACING));
        }
        if (source.hasProperty(Pillow.WATERLOGGED) && target.hasProperty(Pillow.WATERLOGGED)) {
            target = target.setValue(Pillow.WATERLOGGED, source.getValue(Pillow.WATERLOGGED));
        }
        if (target.hasProperty(Pillow.OCCUPIED)) {
            target = target.setValue(Pillow.OCCUPIED, false);
        }
        return target;
    }
}
