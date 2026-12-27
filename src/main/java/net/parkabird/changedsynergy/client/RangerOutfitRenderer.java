package net.parkabird.changedsynergy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ltxprogrammer.changed.client.renderer.accessory.AccessoryRenderer;
import net.ltxprogrammer.changed.client.renderer.layers.AccessoryLayer;
import net.ltxprogrammer.changed.client.renderer.model.AdvancedHumanoidModel;
import net.ltxprogrammer.changed.client.renderer.model.MilkPuddingModel;
import net.ltxprogrammer.changed.data.AccessorySlotContext;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.client.model.LatexGrizzlyModel;
import net.parkabird.changedsynergy.client.model.OutfitReferenceLayers;
import net.parkabird.changedsynergy.client.model.RangerOutfitLayer;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.item.EagleOwlAviatorItem;
import net.parkabird.changedsynergy.item.HoneyVestOutfitItem;
import net.parkabird.changedsynergy.item.HyenaTrailclothItem;
import net.parkabird.changedsynergy.item.RangerOutfitItem;

@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RangerOutfitRenderer extends ClothingModelFit implements AccessoryRenderer {
    private static final ModelLayerLocation LAYER = layerLocation("ranger_outfit");
    private final ModelPart outfit = bake(LAYER);
    private final ModelPart reference = bake(OutfitReferenceLayers.BIPEDAL);
    private final ModelPart human = bake(ModelLayers.PLAYER);

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER, RangerOutfitLayer::create);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> AccessoryLayer.registerRenderer(ChangedSynergyItems.RANGER_OUTFIT.get(), RangerOutfitRenderer::new));
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
            AccessorySlotContext<T> context, PoseStack pose, RenderLayerParent<T, M> parent,
            MultiBufferSource buffers, int light, float swing, float amount, float partial, float age, float yaw, float pitch) {
        LivingEntity wearer = context.wearer();
        if (!RangerOutfitItem.fits(wearer)) return;

        EntityModel<?> model = parent.getModel();
        boolean young = EagleOwlAviatorItem.juvenile(wearer);
        boolean trousers = HoneyVestOutfitItem.hasLowerSection(wearer);
        float padding = outfitPadding(context);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(RangerOutfitItem.TEXTURE));
        ModelPart head = outfit.getChild("Head");
        ModelPart torso = outfit.getChild("Torso");
        torso.getChild("Outfit_DutyBelt").visible = trousers;
        fitJacket(torso, part(model, "Torso"));
        if (model instanceof MilkPuddingModel pudding) {
            renderMilkPudding(pudding, torso, reference.getChild("Torso"), head, reference.getChild("Head"),
                    pose, buffer, light, padding, !young);
            return;
        }

        pose.pushPose();
        if (model instanceof AdvancedHumanoidModel<?> advanced) advanced.scaleForBody(pose);
        renderPart(head, reference.getChild("Head"), part(model, "Head"), pose, buffer, light, null, 0, padding);
        if (!young) {
            // The two female meshes have different chest and waist deformations.
            float ease = HyenaTrailclothItem.synergyFemale(wearer) ? 0.15F : HyenaTrailclothItem.female(wearer) ? 0.09F : 0;
            renderPart(torso, reference.getChild("Torso"), part(model, "Torso"), pose, buffer, light, null, 0, padding + ease);
            renderSleeve(model, "LeftArm", pose, buffer, light, null, padding);
            renderSleeve(model, "RightArm", pose, buffer, light, null, padding);
            renderExtraArms(model, outfit.getChild("LeftArm"), reference.getChild("LeftArm"),
                    outfit.getChild("RightArm"), reference.getChild("RightArm"), pose, buffer, light, padding);
            if (trousers) {
                renderLeg(model, "Left", pose, buffer, light, padding);
                renderLeg(model, "Right", pose, buffer, light, padding);
            }
        }
        pose.popPose();
    }

    // Some models add a separate chest or fur tuft, which the structural torso bounds exclude.
    // Extend only the yoke and scarf forward. The back and waist keep their original fit.
    private void fitJacket(ModelPart torso, ModelPart target) {
        float depth = 0;
        if (target != null) {
            ModelPart front = target.hasChild("Plantoids") ? target.getChild("Plantoids")
                    : target.hasChild("ChestFur") ? target.getChild("ChestFur") : null;
            if (front != null) {
                float[] box = bounds(front);
                if (box != null) depth = Math.max(0, Math.min(1.7F, -front.getInitialPose().z - box[2] - 2.05F));
            }
        }
        ModelPart yoke = torso.getChild("JacketYoke");
        yoke.getChild("Lining").visible = depth > 0;
        yoke.zScale = 1 + depth / 4.65F;
        yoke.z = -depth * 0.5F;
        yoke.yScale = depth > 0 ? 1.54F : 1;
        yoke.xScale = depth > 0 ? 1.055F : 1;
        ModelPart scarf = torso.getChild("Outfit_Neckerchief");
        scarf.zScale = 1 + depth / 4.91F;
        scarf.z = -depth * 0.5F;
        ModelPart strap = torso.getChild("Outfit_MapCase").getChild("Ranger_ShoulderStrap_r1");
        strap.z = strap.getInitialPose().z - depth * 1.12F;
        strap.xRot = depth * 0.065F;
    }

    private void renderLeg(EntityModel<?> model, String side, PoseStack pose, VertexConsumer buffer, int light, float padding) {
        String name = side + "Leg";
        String lower = side + "LowerLeg";
        ModelPart leg = part(model, name);
        if (leg == null) return;
        if (!leg.hasChild(lower)) {
            renderPart(outfit.getChild(side + "Straight"), humanLegReference(human, name), leg,
                    pose, buffer, light, null, 0, padding);
            return;
        }
        ModelPart ref = reference.getChild(name);
        ModelPart cloth = outfit.getChild(name);
        ModelPart thigh = cloth.getChild("Outfit_Thigh" + side.charAt(0));
        if (model instanceof LatexGrizzlyModel<?>) {
            // Both bears share the muntjac knee pivot, but their thigh cube starts two pixels below the hip.
            thigh.loadPose(leg.storePose());
            thigh.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        } else {
            renderPart(thigh, ref, leg, pose, buffer, light, null, 0, padding);
        }
        pose.pushPose();
        leg.translateAndRotate(pose);
        renderPart(cloth.getChild(lower), ref.getChild(lower), leg.getChild(lower), pose, buffer, light, null, 0, padding);
        pose.popPose();
    }

    private void renderSleeve(EntityModel<?> model, String name, PoseStack pose, VertexConsumer buffer, int light,
                              PartPose firstPerson, float padding) {
        renderPart(outfit.getChild(name), reference.getChild(name), part(model, name),
                pose, buffer, light, firstPerson, 0, padding);
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void renderFirstPersonOnArms(
            AccessorySlotContext<T> context, PoseStack pose, RenderLayerParent<T, M> parent,
            MultiBufferSource buffers, int light, HumanoidArm arm, PartPose armPose, float partial) {
        if (!RangerOutfitItem.fits(context.wearer()) || EagleOwlAviatorItem.juvenile(context.wearer())) return;
        renderSleeve(parent.getModel(), arm == HumanoidArm.LEFT ? "LeftArm" : "RightArm", pose,
                buffers.getBuffer(RenderType.entityCutoutNoCull(RangerOutfitItem.TEXTURE)), light, armPose, outfitPadding(context));
    }
}
