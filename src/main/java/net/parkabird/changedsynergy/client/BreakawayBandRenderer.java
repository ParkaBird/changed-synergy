package net.parkabird.changedsynergy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ltxprogrammer.changed.client.renderer.accessory.AccessoryRenderer;
import net.ltxprogrammer.changed.client.renderer.layers.AccessoryLayer;
import net.ltxprogrammer.changed.client.renderer.model.AdvancedHumanoidModel;
import net.ltxprogrammer.changed.data.AccessorySlotContext;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;
import net.parkabird.changedsynergy.item.BreakawayBandItem;

@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BreakawayBandRenderer extends ClothingModelFit implements AccessoryRenderer {
    private static final ModelLayerLocation LAYER = layerLocation("breakaway_band");
    private final ModelPart band = bake(LAYER);
    private final ModelPart reference = bake(ModelLayers.PLAYER).getChild("right_arm");
    private final RenderType[] base = new RenderType[BreakawayBandItem.CAPACITY];
    private final RenderType[] lights = new RenderType[BreakawayBandItem.CAPACITY];

    public BreakawayBandRenderer() {
        for (int i = 0; i < base.length; i++) {
            String path = "textures/models/breakaway_band_wearable_" + i;
            base[i] = RenderType.entityCutout(id(path + ".png"));
            lights[i] = RenderType.eyes(id(path + "_emissive.png"));
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ChangedSynergyMod.MOD_ID, path);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            var item = ChangedSynergyItems.BREAKAWAY_BAND.get();
            AccessoryLayer.registerRenderer(item, BreakawayBandRenderer::new);
            ItemProperties.register(item, id("charge"), (stack, level, entity, seed) ->
                    BreakawayBandItem.lights(stack) / 4.0F);
        });
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER, BreakawayBandRenderer::create);
    }

    // BreakawayBandWhite.bbmodel, relative to RightWrist (0, 4, 0) on the reference right arm.
    private static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        var wrist = mesh.getRoot().addOrReplaceChild("RightWrist", CubeListBuilder.create(), PartPose.offset(-1, 7, 0));
        // Each panel faces local -Z before rotation. Bring its inner face from 2.125
        // to 1.96875, just inside the reference arm, and keep the display above the casing.
        float depth = 0.15625F;
        var panel = new CubeDeformation(0, 0, depth);
        var strap = CubeListBuilder.create().texOffs(0, 0)
                .addBox(-2.5F, -1.5F, -2.75F, 5, 3, 1, panel.extend(-0.375F));
        wrist.addOrReplaceChild("WebbingFront", strap, PartPose.ZERO);
        wrist.addOrReplaceChild("WebbingRear", strap, PartPose.rotation(0, (float)Math.PI, 0));
        wrist.addOrReplaceChild("Clasp", CubeListBuilder.create().texOffs(0, 4)
                .addBox(-2.5F, -1.5F, -3, 5, 3, 1, panel.extend(-0.125F)),
                PartPose.rotation(0, -(float)Math.PI / 2, 0));
        var inset = panel.extend(-0.25F);
        var trim = panel.extend(-0.0625F);
        wrist.addOrReplaceChild("ControlUnit", CubeListBuilder.create()
                .texOffs(0, 8).addBox(-2.5F, -1, -2.875F, 5, 2, 1, inset)
                .texOffs(12, 0).addBox(-3, -1, -2.875F, 1, 2, 1, inset)
                .texOffs(12, 0).addBox(2, -1, -2.875F, 1, 2, 1, inset)
                .texOffs(0, 11).addBox(-2.5F, -1.6875F, -3.0625F, 5, 1, 1, trim)
                .texOffs(0, 13).addBox(-2.5F, 0.6875F, -3.0625F, 5, 1, 1, trim)
                .texOffs(0, 15).addBox(-2, -0.5F, -2.640625F - depth, 4, 1, 0),
                PartPose.rotation(0, (float)Math.PI / 2, 0));
        return LayerDefinition.create(mesh, 16, 16);
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
            AccessorySlotContext<T> context, PoseStack pose, RenderLayerParent<T, M> parent,
            MultiBufferSource buffers, int light, float swing, float amount, float partial, float age, float yaw, float pitch) {
        pose.pushPose();
        if (parent.getModel() instanceof AdvancedHumanoidModel<?> advanced) advanced.scaleForBody(pose);
        draw(context, pose, parent.getModel(), buffers, light, null);
        pose.popPose();
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void renderFirstPersonOnArms(
            AccessorySlotContext<T> context, PoseStack pose, RenderLayerParent<T, M> parent,
            MultiBufferSource buffers, int light, HumanoidArm arm, PartPose armPose, float partial) {
        if (arm == HumanoidArm.RIGHT) draw(context, pose, parent.getModel(), buffers, light, armPose);
    }

    private void draw(AccessorySlotContext<?> context, PoseStack pose, EntityModel<?> model,
            MultiBufferSource buffers, int light, PartPose firstPerson) {
        var arm = part(model, "RightArm");
        int level = BreakawayBandItem.lights(context.stack());
        // Fit width and depth independently (Alex 3x4, Synergy 3x3). The band itself
        // clears the skin sleeve, so adding loose outfit padding would open a gap.
        renderPart(band, reference, arm, pose, buffers.getBuffer(base[level]), light, firstPerson, 0, 0);
        if (level > 0) renderPart(band, reference, arm, pose, buffers.getBuffer(lights[level]),
                LightTexture.FULL_BRIGHT, firstPerson, 0, 0);
    }
}
