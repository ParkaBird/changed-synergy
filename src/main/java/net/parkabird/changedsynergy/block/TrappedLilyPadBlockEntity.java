package net.parkabird.changedsynergy.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.parkabird.changedsynergy.ai.BondedRevivalService;
import net.parkabird.changedsynergy.init.ChangedSynergyBlockEntities;

/** Zero-tick BlockEntity storing lily color (white/pink) and optional bonded revival payload. */
public final class TrappedLilyPadBlockEntity extends BlockEntity {
    private boolean pink;
    @Nullable
    private CompoundTag revivalRoot;

    public TrappedLilyPadBlockEntity(BlockPos pos, BlockState state) {
        super(ChangedSynergyBlockEntities.TRAPPED_LILY_PAD.get(), pos, state);
        if (state.hasProperty(TrappedLilyPadBlock.PINK)) {
            this.pink = state.getValue(TrappedLilyPadBlock.PINK);
        }
    }

    public boolean isPink() {
        return pink;
    }

    public void configure(boolean pink, @Nullable CompoundTag revivalRoot) {
        this.pink = pink;
        this.revivalRoot = revivalRoot != null && !revivalRoot.isEmpty()
                ? revivalRoot.copy()
                : null;
        setChanged();
    }

    @Nullable
    public CompoundTag copyRevivalRoot() {
        return revivalRoot != null ? revivalRoot.copy() : null;
    }

    public ItemStack toItemStack() {
        return TrappedLilyPadData.createStack(pink, revivalRoot);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean(TrappedLilyPadData.TAG_PINK, pink);
        if (revivalRoot != null && !revivalRoot.isEmpty()) {
            tag.put(BondedRevivalService.MASK_ROOT, revivalRoot.copy());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.pink = tag.getBoolean(TrappedLilyPadData.TAG_PINK);
        this.revivalRoot = tag.contains(BondedRevivalService.MASK_ROOT, Tag.TAG_COMPOUND)
                ? tag.getCompound(BondedRevivalService.MASK_ROOT).copy()
                : null;
    }
}
