package net.parkabird.changedsynergy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ltxprogrammer.changed.client.renderer.AdvancedHumanoidRenderer;
import net.ltxprogrammer.changed.client.renderer.layers.FirstPersonLayer;
import net.ltxprogrammer.changed.client.renderer.layers.GasMaskLayer;
import net.ltxprogrammer.changed.client.renderer.layers.LatexParticlesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.TransfurCapeLayer;
import net.ltxprogrammer.changed.client.renderer.model.armor.ArmorLatexMaleWolfModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.parkabird.changedsynergy.client.model.LatexDragonflyModel;
import net.parkabird.changedsynergy.client.model.SynergyFemaleArmor;
import net.parkabird.changedsynergy.entity.AbstractLatexDragonfly;

public final class LatexDragonflyRenderer<T extends AbstractLatexDragonfly>
        extends AdvancedHumanoidRenderer<T, LatexDragonflyModel<T>> {
    private final DragonflyTextures textures;

    public LatexDragonflyRenderer(EntityRendererProvider.Context context, boolean female) {
        super(
                context,
                new LatexDragonflyModel<>(context.bakeLayer(
                        female ? LatexDragonflyModel.FEMALE_LAYER : LatexDragonflyModel.MALE_LAYER)),
                female ? SynergyFemaleArmor.SLIM : ArmorLatexMaleWolfModel.MODEL_SET,
                0.5F);
        textures = new DragonflyTextures(female);
        addLayer(new SurfaceLayer<>(this));
        addLayer(new LatexParticlesLayer<>(this, getModel()));
        addLayer(TransfurCapeLayer.normalCape(this, context.getModelSet()));
        addLayer(new ManulEyesLayer<>(this, true));
        addLayer(GasMaskLayer.forSnouted(this, context.getModelSet()));
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return textures.get(entity.themeColor()).body();
    }

    private static final class SurfaceLayer<T extends AbstractLatexDragonfly>
            extends RenderLayer<T, LatexDragonflyModel<T>> implements FirstPersonLayer<T> {
        private final DragonflyTextures textures;

        SurfaceLayer(LatexDragonflyRenderer<T> renderer) {
            super(renderer);
            textures = renderer.textures;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity,
                float swing, float amount, float partial, float age, float yaw, float pitch) {
            if (entity.isInvisible()) return;
            var skin = textures.get(entity.themeColor());
            int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
            if (skin.glow() != null) {
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(skin.glow())),
                        LightTexture.FULL_BRIGHT, overlay, 1, 1, 1, 1);
            }
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(skin.wings())),
                    light, overlay, 1, 1, 1, 1);
        }

        @Override
        public void renderFirstPersonOnArms(PoseStack pose, MultiBufferSource buffers, int light, T entity,
                HumanoidArm arm, PartPose armPose, float partial) {
            if (entity.isInvisible()) return;
            var glow = textures.get(entity.themeColor()).glow();
            if (glow == null) return;
            var part = getParentModel().getArm(arm);
            var saved = part.storePose();
            try {
                part.loadPose(armPose);
                part.render(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(glow)),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            } finally {
                part.loadPose(saved);
            }
        }
    }
}
