package net.parkabird.changedsynergy.client;

import net.ltxprogrammer.changed.client.renderer.AdvancedHumanoidRenderer;
import net.ltxprogrammer.changed.client.renderer.layers.AdditionalEyesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.CustomEyesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.GasMaskLayer;
import net.ltxprogrammer.changed.client.renderer.layers.LatexParticlesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.TaurChestPackLayer;
import net.ltxprogrammer.changed.client.renderer.layers.TransfurCapeLayer;
import net.ltxprogrammer.changed.client.renderer.model.armor.ArmorLatexCentaurLowerModel;
import net.ltxprogrammer.changed.client.renderer.model.armor.ArmorLatexFemaleTaurUpperModel;
import net.ltxprogrammer.changed.client.renderer.model.armor.ArmorLatexMaleTaurUpperModel;
import net.ltxprogrammer.changed.client.renderer.model.armor.ArmorModelPicker;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.SaddleLayer;
import net.minecraft.resources.ResourceLocation;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.client.model.LatexCervineFusionTaurModel;
import net.parkabird.changedsynergy.entity.LatexCervineFusionTaur;

public final class LatexCervineFusionTaurRenderer
        extends AdvancedHumanoidRenderer<LatexCervineFusionTaur, LatexCervineFusionTaurModel> {
    public static final ResourceLocation MALE_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ChangedSynergyMod.MOD_ID, "textures/latex_cervine_fusion_taur_male.png");
    public static final ResourceLocation FEMALE_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ChangedSynergyMod.MOD_ID, "textures/latex_cervine_fusion_taur_female.png");
    private static final ResourceLocation SADDLE_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ChangedSynergyMod.MOD_ID, "textures/latex_cervine_fusion_taur_saddle.png");

    private final ResourceLocation texture;

    public LatexCervineFusionTaurRenderer(
            EntityRendererProvider.Context context,
            boolean female) {
        super(
                context,
                new LatexCervineFusionTaurModel(context.bakeLayer(
                        female ? LatexCervineFusionTaurModel.FEMALE_LAYER
                                : LatexCervineFusionTaurModel.MALE_LAYER)),
                ArmorModelPicker.centaur(
                        context.getModelSet(),
                        female ? ArmorLatexFemaleTaurUpperModel.MODEL_SET
                                : ArmorLatexMaleTaurUpperModel.MODEL_SET,
                        ArmorLatexCentaurLowerModel.MODEL_SET_WITH_TORSO),
                0.7F);
        this.texture = female ? FEMALE_TEXTURE : MALE_TEXTURE;
        addLayer(new LatexParticlesLayer<>(this, getModel()));
        addLayer(new CustomEyesLayer<>(this, context.getModelSet()));
        addLayer(new AdditionalEyesLayer<>(
                this,
                context.getModelSet(),
                ResourceLocation.fromNamespaceAndPath("changed", "white_latex_knight_fusion")));
        addLayer(new SaddleLayer<>(this, getModel(), SADDLE_TEXTURE));
        addLayer(new TaurChestPackLayer<>(this, context.getModelSet()));
        addLayer(TransfurCapeLayer.shortCape(this, context.getModelSet()));
        addLayer(GasMaskLayer.forSnouted(this, context.getModelSet()));
    }

    @Override
    public ResourceLocation getTextureLocation(LatexCervineFusionTaur entity) {
        return texture;
    }
}
