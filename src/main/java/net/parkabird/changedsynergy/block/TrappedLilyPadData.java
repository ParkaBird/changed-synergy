package net.parkabird.changedsynergy.block;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.parkabird.changedsynergy.ai.BondedRevivalService;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;

/** Pure NBT and geometry helpers shared by trapped lily pad block, item, recipe, and ability. */
public final class TrappedLilyPadData {
    public static final String TAG_PINK = "pink";
    private static final double PAD_MIN_XZ = 1.0D / 16.0D;
    private static final double PAD_MAX_XZ = 15.0D / 16.0D;
    private static final double UNDER_REACH = 0.08D;
    private static final double TOP_REACH = 0.12D;

    private TrappedLilyPadData() {}

    public static boolean isPink(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return false;
        }
        if (tag.contains(TAG_PINK, Tag.TAG_ANY_NUMERIC)) {
            return tag.getBoolean(TAG_PINK);
        }
        CompoundTag beTag = BlockItem.getBlockEntityData(stack);
        return beTag != null && beTag.getBoolean(TAG_PINK);
    }

    public static ItemStack createStack(boolean pink, @Nullable CompoundTag revivalRoot) {
        ItemStack stack = new ItemStack(ChangedSynergyItems.TRAPPED_LILY_PAD.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(TAG_PINK, pink);
        if (revivalRoot != null && !revivalRoot.isEmpty()) {
            tag.put(BondedRevivalService.MASK_ROOT, revivalRoot.copy());
        }
        return stack;
    }

    public static boolean isRevivalLilyPad(ItemStack stack) {
        return stack.is(ChangedSynergyItems.TRAPPED_LILY_PAD.get())
                && BondedRevivalService.hasRevivalToken(stack);
    }

    /**
     * Checks whether a swimming entity's bounding box bumps the underside of a lily pad at (bx, by, bz).
     * Minecraft stops upward collision right at y = by, outside entityInside's block bounds, so we probe
     * slightly below the lily pad's bottom plane within its 1..15/16 XZ footprint.
     */
    public static boolean isUnderneathContact(
            double minX, double minY, double minZ,
            double maxX, double maxY, double maxZ,
            int bx, int by, int bz) {
        return maxY >= by - UNDER_REACH
                && minY <= by + TOP_REACH
                && maxX > bx + PAD_MIN_XZ
                && minX < bx + PAD_MAX_XZ
                && maxZ > bz + PAD_MIN_XZ
                && minZ < bz + PAD_MAX_XZ;
    }
}
