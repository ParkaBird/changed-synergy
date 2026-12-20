package net.parkabird.changedsynergy.client;

import net.ltxprogrammer.changed.client.renderer.AdvancedHumanoidRenderer;
import net.ltxprogrammer.changed.client.renderer.layers.CustomEyesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.GasMaskLayer;
import net.ltxprogrammer.changed.client.renderer.layers.LatexParticlesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.TransfurCapeLayer;
import net.ltxprogrammer.changed.client.renderer.model.armor.ArmorLatexMaleCatModel;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.client.model.LatexCattailModel;
import net.parkabird.changedsynergy.client.model.SynergyFemaleArmor;
import net.parkabird.changedsynergy.entity.AbstractLatexCattail;

/** Renders Latex Cattail with locked dark ink-green sclera and customizable iris colors. */
public final class LatexCattailRenderer<T extends AbstractLatexCattail>
        extends AdvancedHumanoidRenderer<T, LatexCattailModel<T>> {
    private static final ResourceLocation MALE_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ChangedSynergyMod.MOD_ID, "textures/latex_cattail_male.png");
    private static final ResourceLocation FEMALE_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ChangedSynergyMod.MOD_ID, "textures/latex_cattail_female.png");

    private final boolean female;

    public LatexCattailRenderer(EntityRendererProvider.Context context, boolean female) {
        super(
                context,
                new LatexCattailModel<>(context.bakeLayer(
                        female ? LatexCattailModel.FEMALE_LAYER : LatexCattailModel.MALE_LAYER)),
                female ? SynergyFemaleArmor.SLIM : ArmorLatexMaleCatModel.MODEL_SET,
                0.5F);
        this.female = female;
        addLayer(new LatexParticlesLayer<>(this, getModel()));
        addLayer(TransfurCapeLayer.normalCape(this, context.getModelSet()));
        addLayer(CustomEyesLayer.builder(this, context.getModelSet())
                .withSclera(Color3.fromInt(AbstractLatexCattail.SCLERA_COLOR))
                .build());
        addLayer(GasMaskLayer.forSnouted(this, context.getModelSet()));
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return female ? FEMALE_TEXTURE : MALE_TEXTURE;
    }
}
