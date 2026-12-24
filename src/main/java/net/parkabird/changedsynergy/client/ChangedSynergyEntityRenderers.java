package net.parkabird.changedsynergy.client;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.parkabird.changedsynergy.client.model.NetherForestModelLayers;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.init.ChangedSynergyEntities;
import net.parkabird.changedsynergy.client.model.LatexSilkMothModel;
import net.parkabird.changedsynergy.client.model.SilkMothModelLayers;
import net.parkabird.changedsynergy.client.model.LatexSwordfishModel;
import net.parkabird.changedsynergy.client.model.LatexMuntjacModel;
import net.parkabird.changedsynergy.client.model.LatexMuntjacFemaleModel;
import net.parkabird.changedsynergy.client.model.CervineFusionTaurModelLayers;
import net.parkabird.changedsynergy.client.model.LatexCervineFusionTaurModel;
import net.parkabird.changedsynergy.client.model.LatexSpottedHyenaModel;
import net.parkabird.changedsynergy.client.model.SpottedHyenaModelLayers;
import net.parkabird.changedsynergy.client.model.LatexSpidtaurModel;

/** Client-only entity renderer registration. */
@Mod.EventBusSubscriber(
        modid = ChangedSynergyMod.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT)
public final class ChangedSynergyEntityRenderers {
    private static final ModelLayerLocation LATEX_CRIMSON_CAT_MALE =
            new ModelLayerLocation(ChangedSynergyEntities.LATEX_CRIMSON_CAT_MALE.getId(), "main");
    private static final ModelLayerLocation LATEX_CRIMSON_CAT_FEMALE =
            new ModelLayerLocation(ChangedSynergyEntities.LATEX_CRIMSON_CAT_FEMALE.getId(), "main");
    private static final ModelLayerLocation LATEX_WARPED_FOX_MALE =
            new ModelLayerLocation(ChangedSynergyEntities.LATEX_WARPED_FOX_MALE.getId(), "main");
    private static final ModelLayerLocation LATEX_WARPED_FOX_FEMALE =
            new ModelLayerLocation(ChangedSynergyEntities.LATEX_WARPED_FOX_FEMALE.getId(), "main");

    private ChangedSynergyEntityRenderers() {
    }

    @SubscribeEvent
    public static void registerRenderers(
            EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_JERBOA.get(),LatexJerboaRenderer::new);
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_EAGLE_OWL.get(),LatexEagleOwlRenderer::new);
        event.registerEntityRenderer(
                ChangedSynergyEntities.CREATURE_FISHING_HOOK.get(),
                CreatureFishingHookRenderer::new);
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_SILK_MOTH_MALE.get(), context -> new LatexSilkMothRenderer(context, false));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_SILK_MOTH_FEMALE.get(), context -> new LatexSilkMothRenderer(context, true));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_SWORDFISH.get(), LatexSwordfishRenderer::new);
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_MUNTJAC_MALE.get(), LatexMuntjacRenderer::new);
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_MUNTJAC_FEMALE.get(), LatexMuntjacFemaleRenderer::new);
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_CERVINE_FUSION_TAUR_MALE.get(), context -> new LatexCervineFusionTaurRenderer(context, false));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_CERVINE_FUSION_TAUR_FEMALE.get(), context -> new LatexCervineFusionTaurRenderer(context, true));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_SPOTTED_HYENA_MALE.get(), context -> new LatexSpottedHyenaRenderer(context, false));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_SPOTTED_HYENA_FEMALE.get(), context -> new LatexSpottedHyenaRenderer(context, true));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_SPIDTAUR.get(), LatexSpidtaurRenderer::new);
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_GRIZZLY.get(), LatexGrizzlyRenderer::new);
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_BROWN_BEAR.get(), LatexBrownBearRenderer::new);
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_MANUL_MALE.get(), context -> new LatexManulRenderer<>(context, false));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_MANUL_FEMALE.get(), context -> new LatexManulRenderer<>(context, true));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_GRAY_FOX_MALE.get(), context -> new LatexGrayFoxRenderer<>(context, false));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_GRAY_FOX_FEMALE.get(), context -> new LatexGrayFoxRenderer<>(context, true));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_LILY_CAT_MALE.get(), context -> new LatexLilyCatRenderer<>(context, false));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_LILY_CAT_FEMALE.get(), context -> new LatexLilyCatRenderer<>(context, true));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_CATTAIL_MALE.get(), context -> new LatexCattailRenderer<>(context, false));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_CATTAIL_FEMALE.get(), context -> new LatexCattailRenderer<>(context, true));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_CRIMSON_CAT_MALE.get(),
                context -> new NetherForestRenderer<>(context, LATEX_CRIMSON_CAT_MALE, false, true));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_CRIMSON_CAT_FEMALE.get(),
                context -> new NetherForestRenderer<>(context, LATEX_CRIMSON_CAT_FEMALE, true, true));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_WARPED_FOX_MALE.get(),
                context -> new NetherForestRenderer<>(context, LATEX_WARPED_FOX_MALE, false, false));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_WARPED_FOX_FEMALE.get(),
                context -> new NetherForestRenderer<>(context, LATEX_WARPED_FOX_FEMALE, true, false));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_DUCK_MALE.get(), context -> new LatexDuckRenderer(context, false));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_DUCK_FEMALE.get(), context -> new LatexDuckRenderer(context, true));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_DRAGONFLY_MALE.get(), context -> new LatexDragonflyRenderer<>(context, false));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_DRAGONFLY_FEMALE.get(), context -> new LatexDragonflyRenderer<>(context, true));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_FIREFLY_MALE.get(), context -> new LatexFireflyRenderer<>(context, false));
        event.registerEntityRenderer(ChangedSynergyEntities.LATEX_FIREFLY_FEMALE.get(), context -> new LatexFireflyRenderer<>(context, true));
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        net.parkabird.changedsynergy.client.model.JerboaArmor.SET.registerDefinitions(event::registerLayerDefinition);
        net.parkabird.changedsynergy.client.model.EagleOwlArmor.SET.registerDefinitions(event::registerLayerDefinition);
        event.registerLayerDefinition(net.parkabird.changedsynergy.client.model.LatexJerboaModel.LAYER,net.parkabird.changedsynergy.client.model.JerboaModelLayers::body);
        net.parkabird.changedsynergy.client.model.SynergyFemaleArmor.SLIM.registerDefinitions(event::registerLayerDefinition);
        net.parkabird.changedsynergy.client.model.SynergyFemaleArmor.SLIM_ORCA.registerDefinitions(event::registerLayerDefinition);
        net.parkabird.changedsynergy.client.model.SynergyFemaleArmor.REGULAR.registerDefinitions(event::registerLayerDefinition);
        net.parkabird.changedsynergy.client.model.SynergyFemaleArmor.HYENA.registerDefinitions(event::registerLayerDefinition);
        net.parkabird.changedsynergy.client.model.SynergyFemaleArmor.DOUBLE_ARM.registerDefinitions(event::registerLayerDefinition);
        event.registerLayerDefinition(net.parkabird.changedsynergy.client.model.LatexEagleOwlModel.LAYER,net.parkabird.changedsynergy.client.model.EagleOwlModelLayers::body);
        event.registerLayerDefinition(LatexSilkMothModel.MALE_LAYER, SilkMothModelLayers::male);
        event.registerLayerDefinition(LatexSilkMothModel.FEMALE_LAYER, SilkMothModelLayers::female);
        event.registerLayerDefinition(LatexSwordfishModel.LAYER_LOCATION, LatexSwordfishModel::createBodyLayer);
        event.registerLayerDefinition(LatexMuntjacModel.LAYER_LOCATION, LatexMuntjacModel::createBodyLayer);
        event.registerLayerDefinition(LatexMuntjacFemaleModel.LAYER_LOCATION, LatexMuntjacFemaleModel::createBodyLayer);
        event.registerLayerDefinition(LatexCervineFusionTaurModel.MALE_LAYER, CervineFusionTaurModelLayers::male);
        event.registerLayerDefinition(LatexCervineFusionTaurModel.FEMALE_LAYER, CervineFusionTaurModelLayers::female);
        event.registerLayerDefinition(LatexSpottedHyenaModel.MALE_LAYER, SpottedHyenaModelLayers::male);
        event.registerLayerDefinition(LatexSpottedHyenaModel.FEMALE_LAYER, SpottedHyenaModelLayers::female);
        event.registerLayerDefinition(LatexSpidtaurModel.LAYER_LOCATION, LatexSpidtaurModel::createBodyLayer);
        net.parkabird.changedsynergy.client.model.SpidtaurArmor.UPPER_SET.registerDefinitions(event::registerLayerDefinition);
        net.parkabird.changedsynergy.client.model.SpidtaurArmor.LOWER_SET.registerDefinitions(event::registerLayerDefinition);
        net.parkabird.changedsynergy.client.model.GrizzlyArmor.SET.registerDefinitions(event::registerLayerDefinition);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexGrizzlyModel.LAYER_LOCATION,
                net.parkabird.changedsynergy.client.model.LatexGrizzlyModel::createBodyLayer);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexManulModel.MALE_LAYER,
                net.parkabird.changedsynergy.client.model.ManulModelLayers::male);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexManulModel.FEMALE_LAYER,
                net.parkabird.changedsynergy.client.model.ManulModelLayers::female);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexGrayFoxModel.MALE_LAYER,
                net.parkabird.changedsynergy.client.model.GrayFoxModelLayers::male);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexGrayFoxModel.FEMALE_LAYER,
                net.parkabird.changedsynergy.client.model.GrayFoxModelLayers::female);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexLilyCatModel.MALE_REVEALED_LAYER,
                net.parkabird.changedsynergy.client.model.LilyCatModelLayers::maleRevealed);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexLilyCatModel.MALE_COVERED_LAYER,
                net.parkabird.changedsynergy.client.model.LilyCatModelLayers::maleCovered);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexLilyCatModel.FEMALE_REVEALED_LAYER,
                net.parkabird.changedsynergy.client.model.LilyCatModelLayers::femaleRevealed);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexLilyCatModel.FEMALE_COVERED_LAYER,
                net.parkabird.changedsynergy.client.model.LilyCatModelLayers::femaleCovered);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexCattailModel.MALE_LAYER,
                net.parkabird.changedsynergy.client.model.CattailModelLayers::male);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexCattailModel.FEMALE_LAYER,
                net.parkabird.changedsynergy.client.model.CattailModelLayers::female);
        event.registerLayerDefinition(LATEX_CRIMSON_CAT_MALE, NetherForestModelLayers::crimsonCatMale);
        event.registerLayerDefinition(LATEX_CRIMSON_CAT_FEMALE, NetherForestModelLayers::crimsonCatFemale);
        event.registerLayerDefinition(LATEX_WARPED_FOX_MALE, NetherForestModelLayers::warpedFoxMale);
        event.registerLayerDefinition(LATEX_WARPED_FOX_FEMALE, NetherForestModelLayers::warpedFoxFemale);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexDuckModel.MALE_LAYER,
                net.parkabird.changedsynergy.client.model.DuckModelLayers::male);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexDuckModel.FEMALE_LAYER,
                net.parkabird.changedsynergy.client.model.DuckModelLayers::female);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexDragonflyModel.MALE_LAYER,
                net.parkabird.changedsynergy.client.model.DragonflyModelLayers::male);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexDragonflyModel.FEMALE_LAYER,
                net.parkabird.changedsynergy.client.model.DragonflyModelLayers::female);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexFireflyModel.MALE_LAYER,
                net.parkabird.changedsynergy.client.model.FireflyModelLayers::male);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.LatexFireflyModel.FEMALE_LAYER,
                net.parkabird.changedsynergy.client.model.FireflyModelLayers::female);
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.WhiteLatexWolfPartialModel.LAYER_LOCATION_HUMAN,
                () -> net.parkabird.changedsynergy.client.model.WhiteLatexWolfPartialModel.createHumanLayer(false));
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.WhiteLatexWolfPartialModel.LAYER_LOCATION_HUMAN_SLIM,
                () -> net.parkabird.changedsynergy.client.model.WhiteLatexWolfPartialModel.createHumanLayer(true));
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.WhiteLatexWolfPartialModel.LAYER_LOCATION_LATEX,
                () -> net.parkabird.changedsynergy.client.model.WhiteLatexWolfPartialModel.createLatexLayer(false));
        event.registerLayerDefinition(
                net.parkabird.changedsynergy.client.model.WhiteLatexWolfPartialModel.LAYER_LOCATION_LATEX_SLIM,
                () -> net.parkabird.changedsynergy.client.model.WhiteLatexWolfPartialModel.createLatexLayer(true));
    }
}
