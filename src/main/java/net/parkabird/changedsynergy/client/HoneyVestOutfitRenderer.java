package net.parkabird.changedsynergy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ltxprogrammer.changed.client.renderer.accessory.AccessoryRenderer;
import net.ltxprogrammer.changed.client.renderer.layers.AccessoryLayer;
import net.ltxprogrammer.changed.client.renderer.model.AdvancedHumanoidModel;
import net.ltxprogrammer.changed.client.renderer.model.DoubleArmedModel;
import net.ltxprogrammer.changed.client.renderer.model.MilkPuddingModel;
import net.ltxprogrammer.changed.client.renderer.model.TripleArmedModel;
import net.ltxprogrammer.changed.data.AccessorySlotContext;
import net.ltxprogrammer.changed.entity.beast.LatexBee;
import net.ltxprogrammer.changed.init.ChangedAccessorySlots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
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
import net.parkabird.changedsynergy.client.model.HoneyVestOutfitLayers;
import net.parkabird.changedsynergy.client.model.OutfitReferenceLayers;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.item.EagleOwlAviatorItem;
import net.parkabird.changedsynergy.item.HoneyVestOutfitItem;
import net.parkabird.changedsynergy.item.HyenaTrailclothItem;

/**
 * Fits the Honey Vest Outfit across Latex Bee, bipedal, Synergy female, Changed female, multi-armed,
 * taur, legless/tail-legged, Milk Pudding, armor stand, and juvenile wearers.
 */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HoneyVestOutfitRenderer extends ClothingModelFit implements AccessoryRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ChangedSynergyMod.MOD_ID, "textures/models/honey_vest_outfit.png");

    private final ModelPart latexBee = bake(layer("latex_bee"));
    private final ModelPart bipedMale = bake(layer("biped_male"));
    private final ModelPart synergyFemale = bake(layer("synergy_female"));
    private final ModelPart changedFemale = bake(layer("changed_female"));

    private final ModelPart latexBeeReference = bake(layer("latex_bee_ref"));
    private final ModelPart bipedMaleReference = bake(OutfitReferenceLayers.BIPEDAL);
    private final ModelPart synergyFemaleReference = bake(layer("synergy_female_ref"));
    private final ModelPart changedFemaleReference = bake(OutfitReferenceLayers.CHANGED_FEMALE);

    public HoneyVestOutfitRenderer() {}

    private static ModelLayerLocation layer(String name) {
        return layerLocation("honey_vest/" + name);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(layer("latex_bee"), HoneyVestOutfitLayers::latexBee);
        event.registerLayerDefinition(layer("biped_male"), HoneyVestOutfitLayers::bipedMale);
        event.registerLayerDefinition(layer("synergy_female"), HoneyVestOutfitLayers::synergyFemale);
        event.registerLayerDefinition(layer("changed_female"), HoneyVestOutfitLayers::changedFemale);
        event.registerLayerDefinition(layer("latex_bee_ref"), HoneyVestOutfitLayers::latexBeeReference);
        event.registerLayerDefinition(layer("synergy_female_ref"), HoneyVestOutfitLayers::synergyFemaleReference);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> AccessoryLayer.registerRenderer(
                ChangedSynergyItems.HONEY_VEST_OUTFIT.get(), HoneyVestOutfitRenderer::new));
    }

    private enum Cut { LATEX_BEE, BIPED_MALE, SYNERGY_FEMALE, CHANGED_FEMALE }

    private static Cut cut(LivingEntity wearer) {
        if (HyenaTrailclothItem.body(wearer) instanceof LatexBee) return Cut.LATEX_BEE;
        if (HyenaTrailclothItem.synergyFemale(wearer)) return Cut.SYNERGY_FEMALE;
        if (HyenaTrailclothItem.female(wearer)) return Cut.CHANGED_FEMALE;
        return Cut.BIPED_MALE;
    }

    private ModelPart modelFor(Cut cut) {
        return switch (cut) {
            case LATEX_BEE -> latexBee;
            case SYNERGY_FEMALE -> synergyFemale;
            case CHANGED_FEMALE -> changedFemale;
            case BIPED_MALE -> bipedMale;
        };
    }

    private ModelPart referenceFor(Cut cut) {
        return switch (cut) {
            case LATEX_BEE -> latexBeeReference;
            case SYNERGY_FEMALE -> synergyFemaleReference;
            case CHANGED_FEMALE -> changedFemaleReference;
            case BIPED_MALE -> bipedMaleReference;
        };
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
            AccessorySlotContext<T> context, PoseStack pose, RenderLayerParent<T, M> parent,
            MultiBufferSource buffers, int light, float swing, float amount, float partial, float age, float yaw, float pitch) {
        LivingEntity wearer = context.wearer();
        if (!HoneyVestOutfitItem.fits(wearer)) return;

        boolean young = EagleOwlAviatorItem.juvenile(wearer);
        float padding = outfitPadding(context);
        EntityModel<?> model = parent.getModel();
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        if (model instanceof MilkPuddingModel pudding) {
            bipedMale.getAllParts().forEach(ModelPart::resetPose);
            ModelPart torso = bipedMale.getChild("Torso");
            if (torso.hasChild("Outfit_HexBelt")) torso.getChild("Outfit_HexBelt").visible = false;
            renderMilkPudding(pudding, torso, bipedMaleReference.getChild("Torso"),
                    bipedMale.getChild("Head"), bipedMaleReference.getChild("Head"),
                    pose, buffer, light, padding, !young);
            return;
        }

        Cut cut = cut(wearer);
        ModelPart active = modelFor(cut);
        ModelPart ref = referenceFor(cut);
        active.getAllParts().forEach(ModelPart::resetPose);

        pose.pushPose();
        if (model instanceof AdvancedHumanoidModel<?> advanced) advanced.scaleForBody(pose);

        renderPart(active.getChild("Head"), ref.getChild("Head"), part(model, "Head"), pose, buffer, light, null, 0, padding);

        if (!young) {
            ModelPart torso = active.getChild("Torso");
            if (torso.hasChild("Outfit_HexBelt")) {
                torso.getChild("Outfit_HexBelt").visible = HoneyVestOutfitItem.hasLowerSection(wearer);
            }
            renderPart(torso, ref.getChild("Torso"), part(model, "Torso"), pose, buffer, light, null, 0, padding);

            if (cut == Cut.LATEX_BEE) {
                // LatexBeeModel.getArm() returns upper arms (Arm2) and getOtherArm() returns lower arms (Arm).
                renderPart(active.getChild("LeftArm2"), ref.getChild("LeftArm2"), part(model, "LeftArm"), pose, buffer, light, null, 0, padding);
                renderPart(active.getChild("RightArm2"), ref.getChild("RightArm2"), part(model, "RightArm"), pose, buffer, light, null, 0, padding);
                if (model instanceof DoubleArmedModel<?> dbl) {
                    renderPart(active.getChild("LeftArm"), ref.getChild("LeftArm"), dbl.getOtherArm(HumanoidArm.LEFT), pose, buffer, light, null, 0, padding);
                    renderPart(active.getChild("RightArm"), ref.getChild("RightArm"), dbl.getOtherArm(HumanoidArm.RIGHT), pose, buffer, light, null, 0, padding);
                }
            } else {
                renderPart(active.getChild("LeftArm"), ref.getChild("LeftArm"), part(model, "LeftArm"), pose, buffer, light, null, 0, padding);
                renderPart(active.getChild("RightArm"), ref.getChild("RightArm"), part(model, "RightArm"), pose, buffer, light, null, 0, padding);
                renderExtraArms(model, active.getChild("LeftArm"), ref.getChild("LeftArm"),
                        active.getChild("RightArm"), ref.getChild("RightArm"), pose, buffer, light, padding);
            }
        }

        pose.popPose();
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void renderFirstPersonOnArms(
            AccessorySlotContext<T> context, PoseStack pose, RenderLayerParent<T, M> parent,
            MultiBufferSource buffers, int light, HumanoidArm arm, PartPose armPose, float partial) {
        LivingEntity wearer = context.wearer();
        if (!HoneyVestOutfitItem.fits(wearer) || EagleOwlAviatorItem.juvenile(wearer)) return;

        Cut cut = cut(wearer);
        ModelPart active = modelFor(cut);
        ModelPart ref = referenceFor(cut);
        active.getAllParts().forEach(ModelPart::resetPose);

        String targetArmName = arm == HumanoidArm.LEFT ? "LeftArm" : "RightArm";
        String modelArmName = cut == Cut.LATEX_BEE
                ? (arm == HumanoidArm.LEFT ? "LeftArm2" : "RightArm2")
                : targetArmName;
        renderPart(active.getChild(modelArmName), ref.getChild(modelArmName), part(parent.getModel(), targetArmName),
                pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, armPose, 0, outfitPadding(context));
    }
}
