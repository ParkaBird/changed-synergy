package net.parkabird.changedsynergy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ltxprogrammer.changed.client.renderer.AdvancedHumanoidRenderer;
import net.ltxprogrammer.changed.client.renderer.layers.CustomEyesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.GasMaskLayer;
import net.ltxprogrammer.changed.client.renderer.layers.LatexParticlesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.TransfurCapeLayer;
import net.ltxprogrammer.changed.client.renderer.model.AdvancedHumanoidModel;
import net.ltxprogrammer.changed.client.renderer.model.armor.ArmorLatexMaleCatModel;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.client.model.LatexLilyCatModel;
import net.parkabird.changedsynergy.client.model.SynergyFemaleArmor;
import net.parkabird.changedsynergy.entity.AbstractLatexLilyCat;

/**
 * Renders Latex Lily Cat, switching seamlessly between the draped-leaf (above water)
 * and flat-leaf revealed-face (underwater) models, textures, and emissive glow overlays.
 */
public final class LatexLilyCatRenderer<T extends AbstractLatexLilyCat>
        extends AdvancedHumanoidRenderer<T, LatexLilyCatModel<T>> {
    private static final ResourceLocation MALE_COVERED_TEX = tex("textures/latex_lily_cat_male_covered.png");
    private static final ResourceLocation MALE_REVEALED_TEX = tex("textures/latex_lily_cat_male_revealed.png");
    private static final ResourceLocation MALE_COVERED_EMISSIVE = tex("textures/latex_lily_cat_male_covered_emissive.png");
    private static final ResourceLocation MALE_REVEALED_EMISSIVE = tex("textures/latex_lily_cat_male_revealed_emissive.png");

    private static final ResourceLocation FEMALE_COVERED_TEX = tex("textures/latex_lily_cat_female_covered.png");
    private static final ResourceLocation FEMALE_REVEALED_TEX = tex("textures/latex_lily_cat_female_revealed.png");
    private static final ResourceLocation FEMALE_COVERED_EMISSIVE = tex("textures/latex_lily_cat_female_covered_emissive.png");
    private static final ResourceLocation FEMALE_REVEALED_EMISSIVE = tex("textures/latex_lily_cat_female_revealed_emissive.png");

    private final boolean female;
    private final LatexLilyCatModel<T> coveredModel;
    private final LatexLilyCatModel<T> revealedModel;

    public LatexLilyCatRenderer(EntityRendererProvider.Context context, boolean female) {
        this(
                context,
                female,
                new LatexLilyCatModel<>(context.bakeLayer(
                        female ? LatexLilyCatModel.FEMALE_COVERED_LAYER : LatexLilyCatModel.MALE_COVERED_LAYER)),
                new LatexLilyCatModel<>(context.bakeLayer(
                        female ? LatexLilyCatModel.FEMALE_REVEALED_LAYER : LatexLilyCatModel.MALE_REVEALED_LAYER)));
    }

    private LatexLilyCatRenderer(
            EntityRendererProvider.Context context,
            boolean female,
            LatexLilyCatModel<T> coveredModel,
            LatexLilyCatModel<T> revealedModel) {
        super(
                context,
                coveredModel,
                female ? SynergyFemaleArmor.SLIM : ArmorLatexMaleCatModel.MODEL_SET,
                0.5F);
        this.female = female;
        this.coveredModel = coveredModel;
        this.revealedModel = revealedModel;
        addLayer(new LatexParticlesLayer<>(this, coveredModel).addModel(revealedModel));
        addLayer(new LilyCatEmissiveLayer<>(this));
        addLayer(TransfurCapeLayer.normalCape(this, context.getModelSet()));
        addLayer(CustomEyesLayer.builder(this, context.getModelSet())
                .withSclera(Color3.fromInt(0x1B1B1B))
                .withIris(CustomEyesLayer::glowingIrisColorLeft, CustomEyesLayer::glowingIrisColorRight)
                .build());
        addLayer(GasMaskLayer.forSnouted(this, context.getModelSet()));
    }

    private static ResourceLocation tex(String path) {
        return ResourceLocation.fromNamespaceAndPath(ChangedSynergyMod.MOD_ID, path);
    }

    @Override
    public AdvancedHumanoidModel<T> getModel(ChangedEntity entity) {
        return entity instanceof AbstractLatexLilyCat cat && cat.isFaceRevealed() ? revealedModel : coveredModel;
    }

    @Override
    public void render(
            T entity,
            float entityYaw,
            float partialTicks,
            PoseStack poseStack,
            MultiBufferSource buffers,
            int packedLight) {
        LatexLilyCatModel<T> previous = this.model;
        this.model = entity.isFaceRevealed() ? revealedModel : coveredModel;
        try {
            super.render(entity, entityYaw, partialTicks, poseStack, buffers, packedLight);
        } finally {
            this.model = previous;
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        boolean revealed = entity.isFaceRevealed();
        if (female) {
            return revealed ? FEMALE_REVEALED_TEX : FEMALE_COVERED_TEX;
        }
        return revealed ? MALE_REVEALED_TEX : MALE_COVERED_TEX;
    }

    ResourceLocation getEmissiveTexture(T entity) {
        boolean revealed = entity.isFaceRevealed();
        if (female) {
            return revealed ? FEMALE_REVEALED_EMISSIVE : FEMALE_COVERED_EMISSIVE;
        }
        return revealed ? MALE_REVEALED_EMISSIVE : MALE_COVERED_EMISSIVE;
    }

    private static final class LilyCatEmissiveLayer<T extends AbstractLatexLilyCat>
            extends RenderLayer<T, LatexLilyCatModel<T>> {
        private final LatexLilyCatRenderer<T> renderer;

        LilyCatEmissiveLayer(LatexLilyCatRenderer<T> renderer) {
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
            var consumer = buffers.getBuffer(RenderType.eyes(renderer.getEmissiveTexture(entity)));
            getParentModel().renderToBuffer(
                    poseStack, consumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
