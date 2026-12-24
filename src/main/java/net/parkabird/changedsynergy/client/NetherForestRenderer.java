package net.parkabird.changedsynergy.client;

import net.ltxprogrammer.changed.client.renderer.AdvancedHumanoidRenderer;
import net.ltxprogrammer.changed.client.renderer.layers.CustomEyesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.GasMaskLayer;
import net.ltxprogrammer.changed.client.renderer.layers.LatexParticlesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.TransfurCapeLayer;
import net.ltxprogrammer.changed.client.renderer.model.armor.ArmorLatexMaleWolfModel;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.client.model.NetherForestModel;
import net.parkabird.changedsynergy.client.model.SynergyFemaleArmor;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.ltxprogrammer.changed.client.renderer.model.armor.ArmorLatexMaleCatModel;

public final class NetherForestRenderer<T extends ChangedEntity>
        extends AdvancedHumanoidRenderer<T, NetherForestModel<T>> {
    private final ResourceLocation texture;

    public NetherForestRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, boolean female, boolean cat) {
        super(context, new NetherForestModel<>(context.bakeLayer(layer)),
                female ? SynergyFemaleArmor.SLIM : cat ? ArmorLatexMaleCatModel.MODEL_SET : ArmorLatexMaleWolfModel.MODEL_SET,
                0.5F);
        texture = ResourceLocation.fromNamespaceAndPath(ChangedSynergyMod.MOD_ID, "textures/" + layer.getModel().getPath() + ".png");
        addLayer(new LatexParticlesLayer<>(this, getModel()));
        addLayer(TransfurCapeLayer.normalCape(this, context.getModelSet()));
        addLayer(CustomEyesLayer.builder(this, context.getModelSet()).withSclera(Color3.fromInt(0x1B1B1B)).build());
        addLayer(GasMaskLayer.forSnouted(this, context.getModelSet()));
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
