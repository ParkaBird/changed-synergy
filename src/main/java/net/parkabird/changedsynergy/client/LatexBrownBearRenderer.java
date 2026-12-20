package net.parkabird.changedsynergy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ltxprogrammer.changed.client.renderer.AdvancedHumanoidRenderer;
import net.ltxprogrammer.changed.client.renderer.layers.CustomEyesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.GasMaskLayer;
import net.ltxprogrammer.changed.client.renderer.layers.LatexParticlesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.TransfurCapeLayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.client.model.GrizzlyArmor;
import net.parkabird.changedsynergy.client.model.LatexGrizzlyModel;
import net.parkabird.changedsynergy.entity.LatexBrownBear;

/** Both Blockbench bears use the same 96 x 96 UV layout, rig and claws. */
public final class LatexBrownBearRenderer
        extends AdvancedHumanoidRenderer<LatexBrownBear, LatexGrizzlyModel<LatexBrownBear>> {
    public static final float PROPORTIONAL_SCALE = LatexGrizzlyRenderer.PROPORTIONAL_SCALE;
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ChangedSynergyMod.MOD_ID, "textures/latex_brown_bear.png");
    public LatexBrownBearRenderer(EntityRendererProvider.Context context) {
        super(context, new LatexGrizzlyModel<>(context.bakeLayer(LatexGrizzlyModel.LAYER_LOCATION)),
                GrizzlyArmor.SET, 0.62F);
        addLayer(new LatexParticlesLayer<>(this, getModel()));
        addLayer(TransfurCapeLayer.normalCape(this, context.getModelSet()));
        addLayer(new CustomEyesLayer<>(this, context.getModelSet()));
        addLayer(GasMaskLayer.forSnouted(this, context.getModelSet()));
    }
    @Override protected void scale(LatexBrownBear entity, PoseStack pose, float partialTicks) {
        pose.scale(PROPORTIONAL_SCALE, PROPORTIONAL_SCALE, PROPORTIONAL_SCALE);
    }
    @Override public ResourceLocation getTextureLocation(LatexBrownBear entity) { return TEXTURE; }
}
