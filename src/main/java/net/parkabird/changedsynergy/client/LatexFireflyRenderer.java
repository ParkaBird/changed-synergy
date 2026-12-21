package net.parkabird.changedsynergy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ltxprogrammer.changed.client.renderer.AdvancedHumanoidRenderer;
import net.ltxprogrammer.changed.client.renderer.layers.CustomEyesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.DoubleItemInHandLayer;
import net.ltxprogrammer.changed.client.renderer.layers.FirstPersonLayer;
import net.ltxprogrammer.changed.client.renderer.layers.GasMaskLayer;
import net.ltxprogrammer.changed.client.renderer.layers.LatexParticlesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.TransfurCapeLayer;
import net.ltxprogrammer.changed.client.renderer.model.armor.ArmorLatexBeeModel;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.client.model.geom.ModelPart;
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
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.client.model.LatexFireflyModel;
import net.parkabird.changedsynergy.client.model.SynergyFemaleArmor;
import net.parkabird.changedsynergy.entity.AbstractLatexFirefly;

/**
 * Renders Male & Female Latex Firefly with:
 * - Unlit darkened base coat (showing dimmed organs when glow is OFF or at blink troughs),
 * - Translucent wings layer,
 * - Dynamically modulated full-bright emissive bioluminescence layer (OFF / BLINK / STEADY),
 * - Locked black sclera with independent customizable glowing irises.
 */
public final class LatexFireflyRenderer<T extends AbstractLatexFirefly>
        extends AdvancedHumanoidRenderer<T, LatexFireflyModel<T>> {
    private static final ResourceLocation MALE_UNLIT = tex("textures/latex_firefly_male_unlit.png");
    private static final ResourceLocation MALE_TRANSLUCENT = tex("textures/latex_firefly_male_translucent.png");
    private static final ResourceLocation MALE_EMISSIVE = tex("textures/latex_firefly_male_emissive.png");

    private static final ResourceLocation FEMALE_UNLIT = tex("textures/latex_firefly_female_unlit.png");
    private static final ResourceLocation FEMALE_TRANSLUCENT = tex("textures/latex_firefly_female_translucent.png");
    private static final ResourceLocation FEMALE_EMISSIVE = tex("textures/latex_firefly_female_emissive.png");

    private final boolean female;

    public LatexFireflyRenderer(EntityRendererProvider.Context context, boolean female) {
        super(
                context,
                new LatexFireflyModel<>(context.bakeLayer(
                        female ? LatexFireflyModel.FEMALE_LAYER : LatexFireflyModel.MALE_LAYER)),
                female ? SynergyFemaleArmor.DOUBLE_ARM : ArmorLatexBeeModel.MODEL_SET,
                0.5F);
        this.female = female;
        addLayer(new DoubleItemInHandLayer<>(this, context.getItemInHandRenderer()));
        addLayer(new FireflyEmissiveLayer<>(this));
        addLayer(new FireflyTranslucentWingsLayer<>(this));
        addLayer(new LatexParticlesLayer<>(this, getModel()));
        addLayer(TransfurCapeLayer.normalCape(this, context.getModelSet()));
        addLayer(CustomEyesLayer.builder(this, context.getModelSet())
                .withSclera(Color3.fromInt(AbstractLatexFirefly.SCLERA_COLOR))
                .withIris(CustomEyesLayer::glowingIrisColorLeft, CustomEyesLayer::glowingIrisColorRight)
                .build());
        addLayer(GasMaskLayer.forNormal(this, context.getModelSet()));
    }

    private static ResourceLocation tex(String path) {
        return ResourceLocation.fromNamespaceAndPath(ChangedSynergyMod.MOD_ID, path);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return female ? FEMALE_UNLIT : MALE_UNLIT;
    }

    @Override
    protected RenderType getRenderType(T entity, boolean visible, boolean translucent, boolean glowing) {
        // The coat is binary alpha. Let it write depth before the two translucent
        // layers so shader packs cannot sort it over the glowing pixels.
        if (visible && !translucent) return RenderType.entityCutoutNoCull(getTextureLocation(entity));
        return super.getRenderType(entity, visible, translucent, glowing);
    }

    ResourceLocation getTranslucentTexture() {
        return female ? FEMALE_TRANSLUCENT : MALE_TRANSLUCENT;
    }

    ResourceLocation getEmissiveTexture() {
        return female ? FEMALE_EMISSIVE : MALE_EMISSIVE;
    }

    private static final class FireflyTranslucentWingsLayer<T extends AbstractLatexFirefly>
            extends RenderLayer<T, LatexFireflyModel<T>> {
        private final LatexFireflyRenderer<T> renderer;

        FireflyTranslucentWingsLayer(LatexFireflyRenderer<T> renderer) {
            super(renderer);
            this.renderer = renderer;
        }

        @Override
        public void render(
                PoseStack poseStack,
                MultiBufferSource buffers,
                int packedLight,
                T entity,
                float limbSwing,
                float limbSwingAmount,
                float partialTicks,
                float ageInTicks,
                float netHeadYaw,
                float headPitch) {
            if (entity.isInvisible()) return;
            var consumer = buffers.getBuffer(RenderType.entityTranslucent(renderer.getTranslucentTexture()));
            getParentModel().renderToBuffer(
                    poseStack, consumer, packedLight, LivingEntityRenderer.getOverlayCoords(entity, 0.0F),
                    1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static final class FireflyEmissiveLayer<T extends AbstractLatexFirefly>
            extends RenderLayer<T, LatexFireflyModel<T>> implements FirstPersonLayer<T> {
        private final RenderType glow;

        FireflyEmissiveLayer(LatexFireflyRenderer<T> renderer) {
            super(renderer);
            // Some shader packs discard the additive eyes pass on a solid coat.
            // Use the same emissive pass for the whole body and first-person arms.
            glow = RenderType.entityTranslucentEmissive(renderer.getEmissiveTexture());
        }

        @Override
        public void render(
                PoseStack poseStack,
                MultiBufferSource buffers,
                int packedLight,
                T entity,
                float limbSwing,
                float limbSwingAmount,
                float partialTicks,
                float ageInTicks,
                float netHeadYaw,
                float headPitch) {
            if (entity.isInvisible()) return;
            float intensity = FireflyGlowStateClient.intensity(entity, partialTicks);
            if (intensity <= 0.01F) return;
            getParentModel().renderToBuffer(poseStack, buffers.getBuffer(glow),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, intensity);
        }

        @Override
        public void renderFirstPersonOnArms(
                PoseStack poseStack,
                MultiBufferSource buffers,
                int packedLight,
                T entity,
                HumanoidArm arm,
                PartPose armPose,
                float partialTicks) {
            if (entity.isInvisible()) return;
            float intensity = FireflyGlowStateClient.intensity(entity, partialTicks);
            if (intensity <= 0.01F) return;
            ModelPart part = getParentModel().getArm(arm);
            PartPose saved = part.storePose();
            try {
                part.loadPose(armPose);
                var consumer = buffers.getBuffer(glow);
                part.render(poseStack, consumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                        1.0F, 1.0F, 1.0F, intensity);
            } finally {
                part.loadPose(saved);
            }
        }
    }
}
