package net.parkabird.changedsynergy.block;

import javax.annotation.Nullable;
import net.ltxprogrammer.changed.entity.variant.TransfurVariant;
import net.ltxprogrammer.changed.init.ChangedRegistry;
import net.ltxprogrammer.changed.init.ChangedTransfurVariants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.parkabird.changedsynergy.ai.BondedRevivalService;
import net.parkabird.changedsynergy.init.ChangedSynergyBlockEntities;

/** Block/item helpers shared by trapped pillow blocks, items, and flask interactions. */
public final class TrappedPillowData {
    public static final String TAG_FORM = "form";
    public static final String TAG_SAFE = "safe";
    public static final String TAG_OWNER = "owner";

    private TrappedPillowData() {}

    @Nullable
    public static ResourceLocation readFormId(@Nullable CompoundTag tag) {
        return TrappedPillowTagRules.validFormId(tag);
    }

    public static void writeVariantTag(
            CompoundTag target,
            ResourceLocation formId,
            boolean hasSafe,
            boolean safe,
            @Nullable java.util.UUID owner,
            @Nullable CompoundTag revivalRoot) {
        target.putString(TAG_FORM, formId.toString());
        if (hasSafe) {
            target.putBoolean(TAG_SAFE, safe);
        } else {
            target.remove(TAG_SAFE);
        }
        if (owner != null) {
            target.putUUID(TAG_OWNER, owner);
        } else {
            target.remove(TAG_OWNER);
        }
        CompoundTag validatedRevival = TrappedPillowTagRules.validatedRevivalCopy(revivalRoot);
        if (validatedRevival != null) {
            target.put(BondedRevivalService.MASK_ROOT, validatedRevival);
        } else {
            target.remove(BondedRevivalService.MASK_ROOT);
        }
    }

    /** Extracts a copyable BlockEntityTag payload from a filled LatexFlask stack, or null if invalid. */
    @Nullable
    public static CompoundTag extractFlaskEntityTag(ItemStack flask) {
        CompoundTag payload = TrappedPillowTagRules.copyFlaskPayload(flask.getTag());
        ResourceLocation formId = TrappedPillowTagRules.validFormId(payload);
        if (formId == null || ChangedRegistry.TRANSFUR_VARIANT.get().getValue(formId) == null) {
            return null;
        }
        return payload;
    }

    public static ItemStack applyBlockEntityTag(ItemStack pillowStack, CompoundTag sourceData) {
        if (sourceData != null && !sourceData.isEmpty()) {
            CompoundTag copy = sourceData.copy();
            BlockItem.setBlockEntityData(pillowStack, ChangedSynergyBlockEntities.TRAPPED_PILLOW.get(), copy);
            CompoundTag revival = TrappedPillowTagRules.copyRevivalRoot(copy);
            if (revival != null) {
                pillowStack.getOrCreateTag().put(BondedRevivalService.MASK_ROOT, revival);
            } else if (pillowStack.hasTag()) {
                pillowStack.getTag().remove(BondedRevivalService.MASK_ROOT);
            }
        }
        return pillowStack;
    }

    @Nullable
    public static CompoundTag readRevivalRoot(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        CompoundTag top = BondedRevivalService.copyRevivalRoot(stack);
        if (top != null) {
            return top;
        }
        return TrappedPillowTagRules.copyRevivalRoot(BlockItem.getBlockEntityData(stack));
    }

    public static boolean hasRevivalToken(ItemStack stack) {
        return readRevivalRoot(stack) != null;
    }

    public static boolean isRevivalPillow(ItemStack stack) {
        return stack.getItem() instanceof TrappedPillowBlockItem && hasRevivalToken(stack);
    }

    public static String bondName(ItemStack stack) {
        return BondedRevivalService.bondName(readRevivalRoot(stack));
    }

    public static ItemStack createDefaultCreativeStack(Item item) {
        ItemStack stack = new ItemStack(item);
        TransfurVariant<?> fallback = ChangedTransfurVariants.FALLBACK_VARIANT.get();
        if (fallback != null && fallback.getFormId() != null) {
            CompoundTag tag = new CompoundTag();
            tag.putString(TAG_FORM, fallback.getFormId().toString());
            BlockItem.setBlockEntityData(stack, ChangedSynergyBlockEntities.TRAPPED_PILLOW.get(), tag);
        }
        return stack;
    }

    @Nullable
    public static DyeColor woolColor(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Block block = Block.byItem(stack.getItem());
        if (block == Blocks.WHITE_WOOL) return DyeColor.WHITE;
        if (block == Blocks.ORANGE_WOOL) return DyeColor.ORANGE;
        if (block == Blocks.MAGENTA_WOOL) return DyeColor.MAGENTA;
        if (block == Blocks.LIGHT_BLUE_WOOL) return DyeColor.LIGHT_BLUE;
        if (block == Blocks.YELLOW_WOOL) return DyeColor.YELLOW;
        if (block == Blocks.LIME_WOOL) return DyeColor.LIME;
        if (block == Blocks.PINK_WOOL) return DyeColor.PINK;
        if (block == Blocks.GRAY_WOOL) return DyeColor.GRAY;
        if (block == Blocks.LIGHT_GRAY_WOOL) return DyeColor.LIGHT_GRAY;
        if (block == Blocks.CYAN_WOOL) return DyeColor.CYAN;
        if (block == Blocks.PURPLE_WOOL) return DyeColor.PURPLE;
        if (block == Blocks.BLUE_WOOL) return DyeColor.BLUE;
        if (block == Blocks.BROWN_WOOL) return DyeColor.BROWN;
        if (block == Blocks.GREEN_WOOL) return DyeColor.GREEN;
        if (block == Blocks.RED_WOOL) return DyeColor.RED;
        if (block == Blocks.BLACK_WOOL) return DyeColor.BLACK;
        return null;
    }
}
