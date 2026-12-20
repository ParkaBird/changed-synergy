package net.parkabird.changedsynergy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ltxprogrammer.changed.client.renderer.accessory.AccessoryRenderer;
import net.ltxprogrammer.changed.client.renderer.layers.AccessoryLayer;
import net.ltxprogrammer.changed.client.renderer.model.AdvancedHumanoidModel;
import net.ltxprogrammer.changed.data.AccessorySlotContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.client.model.HyenaTrailclothLayers;
import net.parkabird.changedsynergy.client.model.LatexSpottedHyenaModel;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.item.HyenaTrailclothItem;

/** Bind clothing directly to the wearer's final pose, including social holds and extra body scaling. */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HyenaTrailclothRenderer extends ClothingModelFit implements AccessoryRenderer {
    public static final ModelLayerLocation MALE_UPPER = layer("male_upper"), MALE_LOWER = layer("male_lower"),
            FEMALE_UPPER = layer("female_upper"), FEMALE_LOWER = layer("female_lower"),
            SYNERGY_UPPER = layer("synergy_upper"), HYENA_UPPER = layer("hyena_upper");
    private final ModelPart synergyUpper, hyenaUpper;
    private final ModelPart maleUpper, maleLower, femaleUpper, femaleLower, maleBody, femaleBody, humanBody;

    public HyenaTrailclothRenderer() {
        maleUpper = bake(MALE_UPPER); maleLower = bake(MALE_LOWER);
        femaleUpper = bake(FEMALE_UPPER); femaleLower = bake(FEMALE_LOWER);
        synergyUpper = bake(SYNERGY_UPPER); hyenaUpper = bake(HYENA_UPPER);
        maleBody = bake(LatexSpottedHyenaModel.MALE_LAYER);
        femaleBody = bake(LatexSpottedHyenaModel.FEMALE_LAYER);
        humanBody = bake(ModelLayers.PLAYER);
    }

    private static ModelLayerLocation layer(String section) {
        return layerLocation("hyena_trailcloth/" + section);
    }

    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SYNERGY_UPPER, net.parkabird.changedsynergy.client.model.SynergyFemaleOutfitLayers::trailclothUpper);
        event.registerLayerDefinition(HYENA_UPPER, net.parkabird.changedsynergy.client.model.SynergyFemaleOutfitLayers::hyenaTrailclothUpper);
        event.registerLayerDefinition(MALE_UPPER, HyenaTrailclothLayers::maleUpper);
        event.registerLayerDefinition(MALE_LOWER, HyenaTrailclothLayers::maleLower);
        event.registerLayerDefinition(FEMALE_UPPER, HyenaTrailclothLayers::femaleUpper);
        event.registerLayerDefinition(FEMALE_LOWER, HyenaTrailclothLayers::femaleLower);
    }

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> AccessoryLayer.registerRenderer(ChangedSynergyItems.HYENA_TRAILCLOTH_OUTFIT.get(), HyenaTrailclothRenderer::new));
    }

    private ModelPart upper(LivingEntity wearer) {
        if (HyenaTrailclothItem.synergyFemale(wearer)) return HyenaTrailclothItem.body(wearer) instanceof net.parkabird.changedsynergy.entity.LatexSpottedHyena ? hyenaUpper : synergyUpper;
        return HyenaTrailclothItem.female(wearer) ? femaleUpper : maleUpper;
    }
    private ModelPart lower(LivingEntity wearer) {
        return (HyenaTrailclothItem.synergyFemale(wearer) || HyenaTrailclothItem.female(wearer)) ? femaleLower : maleLower;
    }

    @Override public <T extends LivingEntity, M extends EntityModel<T>> void render(AccessorySlotContext<T> context,
            PoseStack pose, RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light,
            float swing, float amount, float partial, float age, float yaw, float pitch) {
        if (!HyenaTrailclothItem.fits(context.wearer())) return;
        boolean female = HyenaTrailclothItem.female(context.wearer());
        var upper = upper(context.wearer()); var lower = lower(context.wearer());
        var reference = female ? femaleBody : maleBody;
        upper.getAllParts().forEach(ModelPart::resetPose); lower.getAllParts().forEach(ModelPart::resetPose);
        boolean human = humanBody(context.wearer());
        float padding = outfitPadding(context);
        if (human) for (var side : new String[]{"Left", "Right"})
            lower.getChild(side + "Leg").getChild("Trailcloth_" + side + "SplitWrap_r1").xRot = 0;
        var item = ChangedSynergyItems.HYENA_TRAILCLOTH_OUTFIT.get();
        var buffer = ItemRenderer.getArmorFoilBuffer(buffers, RenderType.entityCutoutNoCull(item.getTexture(context.stack(), context.wearer())), false, context.stack().hasFoil());
        pose.pushPose();
        if (parent.getModel() instanceof AdvancedHumanoidModel<?> advanced) advanced.scaleForBody(pose);
        for (var name : new String[]{"Torso", "LeftArm", "RightArm"})
            renderPart(upper.getChild(name), reference.getChild(name), part(parent.getModel(), name), pose, buffer, light, null, 0, padding);
        if (HyenaTrailclothItem.hasLowerSection(context.wearer())) for (var name : new String[]{"Torso", "LeftLeg", "RightLeg"})
            renderPart(lower.getChild(name), human && !name.equals("Torso") ? humanLegReference(humanBody, name) : reference.getChild(name), part(parent.getModel(), name), pose, buffer, light, null,
                    name.equals("Torso") ? waistOffset(parent.getModel(), reference) : 0, padding);
        pose.popPose();
    }

    @Override public <T extends LivingEntity, M extends EntityModel<T>> void renderFirstPersonOnArms(AccessorySlotContext<T> context,
            PoseStack pose, RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light, HumanoidArm arm, PartPose armPose, float partial) {
        if (!HyenaTrailclothItem.fits(context.wearer())) return;
        boolean female = HyenaTrailclothItem.female(context.wearer());
        var upper = upper(context.wearer()); var reference = female ? femaleBody : maleBody;
        String name = arm == HumanoidArm.LEFT ? "LeftArm" : "RightArm";
        var item = ChangedSynergyItems.HYENA_TRAILCLOTH_OUTFIT.get();
        var buffer = ItemRenderer.getArmorFoilBuffer(buffers, RenderType.entityCutoutNoCull(item.getTexture(context.stack(), context.wearer())), false, context.stack().hasFoil());
        // Human skin jackets, sleeves and trousers have an outer layer beyond the base limb.
        renderPart(upper.getChild(name), reference.getChild(name), part(parent.getModel(), name), pose, buffer, light, armPose, 0, outfitPadding(context));
    }
}
