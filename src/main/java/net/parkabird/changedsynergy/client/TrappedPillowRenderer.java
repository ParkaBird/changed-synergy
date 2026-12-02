package net.parkabird.changedsynergy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.ltxprogrammer.changed.block.Pillow;
import net.ltxprogrammer.changed.client.renderer.blockentity.PillowRenderer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.block.TrappedPillowBlockEntity;
import net.parkabird.changedsynergy.init.ChangedSynergyBlockEntities;

/** Renders {@link TrappedPillowBlockEntity} identically to Changed's normal {@link PillowRenderer}. */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TrappedPillowRenderer implements BlockEntityRenderer<TrappedPillowBlockEntity> {
    private final ModelPart pillow;

    public TrappedPillowRenderer(BlockEntityRendererProvider.Context context) {
        this.pillow = context.bakeLayer(PillowRenderer.LAYER_LOCATION);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ChangedSynergyBlockEntities.TRAPPED_PILLOW.get(), TrappedPillowRenderer::new);
    }

    @Override
    public void render(
            TrappedPillowBlockEntity entity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffers,
            int packedLight,
            int packedOverlay) {
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.0D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Pillow.getRot16ForState(entity.getBlockState()) * 22.5F));
        poseStack.translate(-0.40625D, 0.0D, -0.40625D);
        VertexConsumer consumer = buffers.getBuffer(
                PillowRenderer.RENDER_TYPES[entity.getColor().getId()]);
        pillow.render(poseStack, consumer, packedLight, packedOverlay);
        poseStack.popPose();
    }
}
