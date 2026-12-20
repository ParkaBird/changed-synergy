package net.parkabird.changedsynergy.init;

import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.recipe.RevivalMaskRepairRecipe;
import net.parkabird.changedsynergy.recipe.TrappedLilyPadRecipe;
import net.parkabird.changedsynergy.recipe.TrappedPillowDyeRecipe;
import net.parkabird.changedsynergy.recipe.TrappedPillowRecipe;

public final class ChangedSynergyRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> REGISTRY =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ChangedSynergyMod.MOD_ID);

    public static final RegistryObject<RecipeSerializer<RevivalMaskRepairRecipe>>
            REVIVAL_MASK_REPAIR = REGISTRY.register(
                    "revival_mask_repair",
                    () -> new SimpleCraftingRecipeSerializer<>(RevivalMaskRepairRecipe::new));

    public static final RegistryObject<RecipeSerializer<TrappedPillowRecipe>>
            TRAPPED_PILLOW = REGISTRY.register(
                    "trapped_pillow",
                    () -> new SimpleCraftingRecipeSerializer<>(TrappedPillowRecipe::new));

    public static final RegistryObject<RecipeSerializer<TrappedPillowDyeRecipe>>
            TRAPPED_PILLOW_DYE = REGISTRY.register(
                    "trapped_pillow_dye",
                    () -> new SimpleCraftingRecipeSerializer<>(TrappedPillowDyeRecipe::new));

    public static final RegistryObject<RecipeSerializer<TrappedLilyPadRecipe>>
            TRAPPED_LILY_PAD = REGISTRY.register(
                    "trapped_lily_pad",
                    () -> new SimpleCraftingRecipeSerializer<>(TrappedLilyPadRecipe::new));

    private ChangedSynergyRecipeSerializers() {
    }
}
