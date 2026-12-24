package net.parkabird.changedsynergy;

import com.mojang.logging.LogUtils;
import net.parkabird.changedsynergy.client.ChangedSynergyScreens;
import net.parkabird.changedsynergy.compat.ChangedAddonCompat;
import net.parkabird.changedsynergy.compat.ChangedExtrasCompat;
import net.parkabird.changedsynergy.compat.ChangedVanillaCompat;
import net.parkabird.changedsynergy.compat.FirearmCompat;
import net.parkabird.changedsynergy.init.ChangedSynergyGameRules;
import net.parkabird.changedsynergy.init.ChangedSynergyEntities;
import net.parkabird.changedsynergy.init.ChangedSynergyMenus;
import net.parkabird.changedsynergy.init.ChangedSynergyMobEffects;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.init.ChangedSynergyRecipeSerializers;
import net.parkabird.changedsynergy.init.ChangedSynergySoundEvents;
import net.parkabird.changedsynergy.init.ChangedSynergyTransfurVariants;
import net.parkabird.changedsynergy.network.ChangedSynergyNetwork;
import net.parkabird.changedsynergy.world.LatexTerritoryBiomes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(ChangedSynergyMod.MOD_ID)
public final class ChangedSynergyMod {
    public static final String MOD_ID = "changed_synergy";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ChangedSynergyMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ChangedSynergyConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ChangedSynergyClientConfig.SPEC);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ChangedSynergyScreens.registerConfigScreen(
                        ModLoadingContext.get()));
        ChangedSynergyGameRules.bootstrap();
        ChangedSynergyNetwork.register();
        ChangedAddonCompat.registerOptionalEvents();
        ChangedExtrasCompat.logIntegration();
        ChangedVanillaCompat.logIntegration();
        FirearmCompat.registerOptionalEvents();

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(ChangedSynergyMod::onCommonSetup);
        ChangedSynergyEntities.REGISTRY.register(modBus);
        modBus.addListener(ChangedSynergyEntities::registerAliases);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(ChangedSynergyEntities::remapOldEntities);
        net.parkabird.changedsynergy.init.ChangedSynergyBlocks.REGISTRY.register(modBus);
        net.parkabird.changedsynergy.init.ChangedSynergyBlockEntities.REGISTRY.register(modBus);
        net.parkabird.changedsynergy.init.ChangedSynergyAbilities.REGISTRY.register(modBus);
        ChangedSynergyTransfurVariants.REGISTRY.register(modBus);
        modBus.addListener(ChangedSynergyTransfurVariants::registerAliases);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(ChangedSynergyTransfurVariants::remapOldForms);
        ChangedSynergyItems.REGISTRY.register(modBus);
        ChangedSynergyMenus.REGISTRY.register(modBus);
        ChangedSynergyMobEffects.REGISTRY.register(modBus);
        ChangedSynergyRecipeSerializers.REGISTRY.register(modBus);
        ChangedSynergySoundEvents.REGISTRY.register(modBus);
        net.parkabird.changedsynergy.world.ResearchLabStructure.TYPES.register(modBus);
        net.parkabird.changedsynergy.world.ResearchLabStructure.PIECES.register(modBus);
        net.parkabird.changedsynergy.world.NearbyObservatoryMapFunction.TYPES.register(modBus);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(net.parkabird.changedsynergy.compat.curios.CuriosCompat::registerClothing);
        event.enqueueWork(LatexTerritoryBiomes::register);
        event.enqueueWork(() -> net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.registerPair(
                ChangedSynergyTransfurVariants.LATEX_SILK_MOTH_MALE, ChangedSynergyTransfurVariants.LATEX_SILK_MOTH_FEMALE));
        event.enqueueWork(() -> net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.registerPair(
                ChangedSynergyTransfurVariants.LATEX_MUNTJAC_MALE, ChangedSynergyTransfurVariants.LATEX_MUNTJAC_FEMALE));
        event.enqueueWork(() -> net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.registerPair(
                ChangedSynergyTransfurVariants.LATEX_CERVINE_FUSION_TAUR_MALE,
                ChangedSynergyTransfurVariants.LATEX_CERVINE_FUSION_TAUR_FEMALE));
        event.enqueueWork(() -> net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.registerPair(
                ChangedSynergyTransfurVariants.LATEX_SPOTTED_HYENA_MALE, ChangedSynergyTransfurVariants.LATEX_SPOTTED_HYENA_FEMALE));
        event.enqueueWork(() -> net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.registerPair(
                ChangedSynergyTransfurVariants.LATEX_MANUL_MALE, ChangedSynergyTransfurVariants.LATEX_MANUL_FEMALE));
        event.enqueueWork(() -> net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.registerPair(
                ChangedSynergyTransfurVariants.LATEX_GRAY_FOX_MALE, ChangedSynergyTransfurVariants.LATEX_GRAY_FOX_FEMALE));
        event.enqueueWork(() -> net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.registerPair(
                ChangedSynergyTransfurVariants.LATEX_LILY_CAT_MALE, ChangedSynergyTransfurVariants.LATEX_LILY_CAT_FEMALE));
        event.enqueueWork(() -> net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.registerPair(
                ChangedSynergyTransfurVariants.LATEX_CATTAIL_MALE, ChangedSynergyTransfurVariants.LATEX_CATTAIL_FEMALE));
        event.enqueueWork(() -> net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.registerPair(
                ChangedSynergyTransfurVariants.LATEX_CRIMSON_CAT_MALE, ChangedSynergyTransfurVariants.LATEX_CRIMSON_CAT_FEMALE));
        event.enqueueWork(() -> net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.registerPair(
                ChangedSynergyTransfurVariants.LATEX_WARPED_FOX_MALE, ChangedSynergyTransfurVariants.LATEX_WARPED_FOX_FEMALE));
        event.enqueueWork(() -> net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.registerPair(
                ChangedSynergyTransfurVariants.LATEX_DUCK_MALE, ChangedSynergyTransfurVariants.LATEX_DUCK_FEMALE));
        event.enqueueWork(() -> net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.registerPair(
                ChangedSynergyTransfurVariants.LATEX_DRAGONFLY_MALE, ChangedSynergyTransfurVariants.LATEX_DRAGONFLY_FEMALE));
        event.enqueueWork(() -> net.ltxprogrammer.changed.init.ChangedTransfurVariants.Gendered.registerPair(
                ChangedSynergyTransfurVariants.LATEX_FIREFLY_MALE, ChangedSynergyTransfurVariants.LATEX_FIREFLY_FEMALE));
    }
}
