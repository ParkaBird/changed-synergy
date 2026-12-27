package net.parkabird.changedsynergy.client;

import net.ltxprogrammer.changed.client.RecipeCategories;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.ai.FishingVisualEffects;
import net.parkabird.changedsynergy.init.ChangedSynergyMenus;
import net.parkabird.changedsynergy.init.ChangedSynergyTransfurVariants;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ChangedSynergyScreens {
    private ChangedSynergyScreens() {
    }

    public static void registerConfigScreen(ModLoadingContext context) {
        context.registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                        ChangedSynergyConfigScreen::new));
    }

    @SubscribeEvent
    public static void onInfuserCategories(RecipeCategories.GatherVariantCategoriesEvent event) {
        // Category gathering can run before the common-setup gender pairs are available.
        for (var form : ChangedSynergyTransfurVariants.REGISTRY.getEntries()) {
            String path = form.getId().getPath();
            if (path.endsWith("/male") || path.endsWith("/female")) event.addGendered(form);
        }
        event.addWhiteLatex(ChangedSynergyTransfurVariants.PURE_WHITE_LATEX_WOLF_PARTIAL);
        event.addAquatic(ChangedSynergyTransfurVariants.LATEX_SWORDFISH);
        event.addAquatic(ChangedSynergyTransfurVariants.LATEX_LILY_CAT_MALE);
        event.addAquatic(ChangedSynergyTransfurVariants.LATEX_LILY_CAT_FEMALE);
        event.addAquatic(ChangedSynergyTransfurVariants.LATEX_DUCK_MALE);
        event.addAquatic(ChangedSynergyTransfurVariants.LATEX_DUCK_FEMALE);
        event.addAerial(ChangedSynergyTransfurVariants.LATEX_EAGLE_OWL);
        event.addAerial(ChangedSynergyTransfurVariants.LATEX_SILK_MOTH_MALE);
        event.addAerial(ChangedSynergyTransfurVariants.LATEX_SILK_MOTH_FEMALE);
        event.addAerial(ChangedSynergyTransfurVariants.LATEX_FIREFLY_MALE);
        event.addAerial(ChangedSynergyTransfurVariants.LATEX_FIREFLY_FEMALE);
        event.addAerial(ChangedSynergyTransfurVariants.LATEX_DRAGONFLY_MALE);
        event.addAerial(ChangedSynergyTransfurVariants.LATEX_DRAGONFLY_FEMALE);
        event.addAerial(ChangedSynergyTransfurVariants.LATEX_DUCK_MALE);
        event.addAerial(ChangedSynergyTransfurVariants.LATEX_DUCK_FEMALE);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(
                    Items.FISHING_ROD,
                    ResourceLocation.fromNamespaceAndPath("minecraft", "cast"),
                    (stack, level, holder, seed) -> {
                        if (FishingVisualEffects.usesCastRodModel(stack)) {
                            return 1.0F;
                        }
                        if (holder == null) {
                            return 0.0F;
                        }
                        boolean mainHand = holder.getMainHandItem() == stack;
                        boolean offHand = holder.getOffhandItem() == stack;
                        if (holder.getMainHandItem().getItem()
                                instanceof FishingRodItem) {
                            offHand = false;
                        }
                        return (mainHand || offHand)
                                && holder instanceof Player player
                                && player.fishing != null
                                ? 1.0F : 0.0F;
                    });
            MenuScreens.register(
                    ChangedSynergyMenus.BONDED_LATEX.get(), BondedLatexScreen::new);
            MenuScreens.register(
                    ChangedSynergyMenus.BONDED_CREATURE_INVENTORY.get(),
                    BondedCreatureInventoryScreen::new);
            MenuScreens.register(
                    ChangedSynergyMenus.SOCIAL_INTERACTION.get(),
                    SocialInteractionScreen::new);
            MenuScreens.register(
                    ChangedSynergyMenus.PLAYER_RELATIONSHIPS.get(),
                    PlayerRelationshipScreen::new);
            MenuScreens.register(
                    ChangedSynergyMenus.PLAYER_OUTPOST.get(),
                    PlayerOutpostScreen::new);
            MenuScreens.register(
                    ChangedSynergyMenus.CENTAUR_MOUNT_CONFIG.get(),
                    CentaurMountConfigScreen::new);
        });
    }
}
