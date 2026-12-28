package net.parkabird.changedsynergy.recipe;

import javax.annotation.Nullable;
import net.ltxprogrammer.changed.block.Pillow;
import net.ltxprogrammer.changed.init.ChangedBlocks;
import net.ltxprogrammer.changed.init.ChangedItems;
import net.minecraft.core.NonNullList;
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
import net.minecraftforge.common.Tags;
import net.parkabird.changedsynergy.ai.BondedRevivalService;
import net.parkabird.changedsynergy.block.TrappedPillowBlock;
import net.parkabird.changedsynergy.block.TrappedPillowData;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.init.ChangedSynergyRecipeSerializers;

/**
 * Crafts a {@link TrappedPillowBlock} from either:
 * 1) 1 normal Changed Pillow + 1 filled Latex Flask -> 1 matching-color Trapped Pillow (preserves
 *    bonded revival payloads cleanly), or
 * 2) 2 same-color Wool + 2 String + 1 ordinary filled Latex Flask -> 2 matching-color Trapped Pillows
 *    (disallowed for bonded revival flasks so one revival token never splits into two pillows).
 * Returns the emptied glass Erlenmeyer Flask cleanly in the crafting grid.
 */
public final class TrappedPillowRecipe extends CustomRecipe {
    public TrappedPillowRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Nullable
    private static MatchResult analyze(CraftingContainer container) {
        ItemStack flask = ItemStack.EMPTY;
        int flaskSlot = -1;
        Pillow normalPillow = null;
        DyeColor woolColor = null;
        int woolCount = 0;
        int stringCount = 0;

        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ChangedItems.LATEX_FLASK.get())) {
                if (!flask.isEmpty() || TrappedPillowData.extractFlaskEntityTag(stack) == null) {
                    return null;
                }
                flask = stack;
                flaskSlot = slot;
            } else if (stack.getItem() instanceof BlockItem blockItem
                    && blockItem.getBlock() instanceof Pillow pillow
                    && !(pillow instanceof TrappedPillowBlock)) {
                if (normalPillow != null || woolCount > 0 || stringCount > 0) {
                    return null;
                }
                normalPillow = pillow;
            } else {
                DyeColor detectedWool = TrappedPillowData.woolColor(stack);
                if (detectedWool != null) {
                    if (normalPillow != null || woolCount >= 2 || (woolColor != null && woolColor != detectedWool)) {
                        return null;
                    }
                    woolColor = detectedWool;
                    woolCount++;
                } else if (stack.is(Tags.Items.STRING)) {
                    if (normalPillow != null || stringCount >= 2) {
                        return null;
                    }
                    stringCount++;
                } else {
                    return null;
                }
            }
        }

        if (flask.isEmpty()) {
            return null;
        }
        if (normalPillow != null && woolCount == 0 && stringCount == 0) {
            return new MatchResult(normalPillow.getColor(), 1, flask, flaskSlot);
        }
        if (normalPillow == null && woolColor != null && woolCount == 2 && stringCount == 2
                && !BondedRevivalService.hasRevivalToken(flask)) {
            return new MatchResult(woolColor, 2, flask, flaskSlot);
        }
        return null;
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return analyze(container) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registries) {
        MatchResult match = analyze(container);
        if (match == null) {
            return ItemStack.EMPTY;
        }
        CompoundTag beTag = TrappedPillowData.extractFlaskEntityTag(match.flask());
        if (beTag == null) {
            return ItemStack.EMPTY;
        }
        ItemStack out = new ItemStack(
                ChangedSynergyItems.TRAPPED_PILLOWS.get(match.color()).get(),
                match.count());
        return TrappedPillowData.applyBlockEntityTag(out, beTag);
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer container) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(container);
        MatchResult match = analyze(container);
        if (match != null && match.flaskSlot() >= 0 && match.flaskSlot() < remaining.size()
                && remaining.get(match.flaskSlot()).isEmpty()) {
            remaining.set(match.flaskSlot(), new ItemStack(ChangedBlocks.ERLENMEYER_FLASK.get()));
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ChangedSynergyRecipeSerializers.TRAPPED_PILLOW.get();
    }

    private record MatchResult(DyeColor color, int count, ItemStack flask, int flaskSlot) {}
}
