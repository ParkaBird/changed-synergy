package net.parkabird.changedsynergy.recipe;

import javax.annotation.Nullable;
import net.ltxprogrammer.changed.init.ChangedBlocks;
import net.ltxprogrammer.changed.init.ChangedItems;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.parkabird.changedsynergy.ai.BondedRevivalService;
import net.parkabird.changedsynergy.block.TrappedLilyPadData;
import net.parkabird.changedsynergy.block.TrappedPillowTagRules;
import net.parkabird.changedsynergy.init.ChangedSynergyRecipeSerializers;

/**
 * Shapeless recipe: 1 vanilla Lily Pad + 1 Male/Female Latex Lily Cat Flask
 * -> 1 unified Trapped Lily Pad (White for male, Pink for female), carrying over any bonded
 * revival identity from a deceased lily cat sample flask and returning the empty Erlenmeyer Flask.
 */
public final class TrappedLilyPadRecipe extends CustomRecipe {
    public static final String MALE_FORM_ID = "changed_synergy:form_latex_lily_cat/male";
    public static final String FEMALE_FORM_ID = "changed_synergy:form_latex_lily_cat/female";

    public enum LilyPadColor {
        WHITE,
        PINK
    }

    public TrappedLilyPadRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    /** Pure form-ID mapping kept separate from item registries for headless unit testing. */
    @Nullable
    public static LilyPadColor resolveColor(@Nullable ResourceLocation formId) {
        if (formId == null) {
            return null;
        }
        String canonical = TrappedPillowTagRules.canonicalFormId(formId.toString());
        if (MALE_FORM_ID.equals(canonical)) {
            return LilyPadColor.WHITE;
        }
        if (FEMALE_FORM_ID.equals(canonical)) {
            return LilyPadColor.PINK;
        }
        return null;
    }

    @Nullable
    private static MatchResult analyze(CraftingContainer container) {
        boolean hasLilyPad = false;
        LilyPadColor color = null;
        ItemStack flask = ItemStack.EMPTY;
        int flaskSlot = -1;

        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(Items.LILY_PAD)) {
                if (hasLilyPad) {
                    return null;
                }
                hasLilyPad = true;
            } else if (stack.is(ChangedItems.LATEX_FLASK.get())) {
                if (color != null) {
                    return null;
                }
                color = resolveColor(TrappedPillowTagRules.validFormId(stack.getTag()));
                if (color == null) {
                    return null;
                }
                flask = stack;
                flaskSlot = slot;
            } else {
                return null;
            }
        }

        if (!hasLilyPad || color == null) {
            return null;
        }
        return new MatchResult(color, flask, flaskSlot);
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
        CompoundTag revivalRoot = BondedRevivalService.copyRevivalRoot(match.flask());
        return TrappedLilyPadData.createStack(match.color() == LilyPadColor.PINK, revivalRoot);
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
        return ChangedSynergyRecipeSerializers.TRAPPED_LILY_PAD.get();
    }

    private record MatchResult(LilyPadColor color, ItemStack flask, int flaskSlot) {}
}
