package net.parkabird.changedsynergy.recipe;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.parkabird.changedsynergy.block.TrappedPillowBlock;
import net.parkabird.changedsynergy.block.TrappedPillowBlockItem;
import net.parkabird.changedsynergy.block.TrappedPillowData;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.init.ChangedSynergyRecipeSerializers;

/** Dyes any {@link TrappedPillowBlock} into another wool color while preserving its latex NBT. */
public final class TrappedPillowDyeRecipe extends CustomRecipe {
    public TrappedPillowDyeRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        ItemStack pillow = ItemStack.EMPTY;
        DyeColor dye = null;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof TrappedPillowBlockItem) {
                if (!pillow.isEmpty()) {
                    return false;
                }
                pillow = stack;
            } else {
                DyeColor candidate = DyeColor.getColor(stack);
                if (candidate == null || dye != null) {
                    return false;
                }
                dye = candidate;
            }
        }
        return !pillow.isEmpty() && dye != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registries) {
        ItemStack pillow = ItemStack.EMPTY;
        DyeColor dye = null;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof TrappedPillowBlockItem) {
                pillow = stack;
            } else {
                dye = DyeColor.getColor(stack);
            }
        }
        if (pillow.isEmpty() || dye == null) {
            return ItemStack.EMPTY;
        }
        ItemStack out = new ItemStack(ChangedSynergyItems.TRAPPED_PILLOWS.get(dye).get());
        CompoundTag beData = BlockItem.getBlockEntityData(pillow);
        CompoundTag copy = beData != null ? beData.copy() : new CompoundTag();
        CompoundTag revival = TrappedPillowData.readRevivalRoot(pillow);
        if (revival != null && !copy.contains(net.parkabird.changedsynergy.ai.BondedRevivalService.MASK_ROOT)) {
            copy.put(net.parkabird.changedsynergy.ai.BondedRevivalService.MASK_ROOT, revival);
        }
        if (!copy.isEmpty()) {
            TrappedPillowData.applyBlockEntityTag(out, copy);
        }
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ChangedSynergyRecipeSerializers.TRAPPED_PILLOW_DYE.get();
    }
}
