package net.parkabird.changedsynergy.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.LinkedHashMap;
import net.ltxprogrammer.changed.client.renderer.AdvancedHumanoidRenderer;
import net.ltxprogrammer.changed.client.renderer.layers.CustomEyesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.GasMaskLayer;
import net.ltxprogrammer.changed.client.renderer.layers.LatexParticlesLayer;
import net.ltxprogrammer.changed.client.renderer.layers.TransfurCapeLayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.parkabird.changedsynergy.client.model.EagleOwlArmor;
import net.parkabird.changedsynergy.client.model.LatexDuckModel;
import net.parkabird.changedsynergy.entity.LatexDuck;

public final class LatexDuckRenderer extends AdvancedHumanoidRenderer<LatexDuck, LatexDuckModel> {
    private final ResourceLocation original;
    private final LinkedHashMap<Integer, ResourceLocation> skins = new LinkedHashMap<>(16, 0.75F, true);

    public LatexDuckRenderer(EntityRendererProvider.Context context, boolean female) {
        super(context, new LatexDuckModel(context.bakeLayer(
                female ? LatexDuckModel.FEMALE_LAYER : LatexDuckModel.MALE_LAYER)), EagleOwlArmor.SET, 0.5F);
        original = ResourceLocation.parse(female ? "changed_synergy:textures/latex_duck_female.png"
                : "changed_synergy:textures/latex_duck_male.png");
        addLayer(new LatexParticlesLayer<>(this, getModel()));
        addLayer(TransfurCapeLayer.normalCape(this, context.getModelSet()));
        addLayer(new CustomEyesLayer<>(this, context.getModelSet()));
        addLayer(GasMaskLayer.forLargeSnouted(this, context.getModelSet()));
    }

    @Override
    public ResourceLocation getTextureLocation(LatexDuck entity) {
        if (entity.getUnderlyingPlayer() == null) return original;
        int rgb = entity.getBasicPlayerInfo().getHairColor().toInt() & 0xFFFFFF;
        var cached = skins.get(rgb);
        if (cached != null) return cached;
        var client = Minecraft.getInstance();
        try (var stream = client.getResourceManager().open(original)) {
            var image = NativeImage.read(stream);
            // Only the two Hair cubes occupy this band. The green head below them stays untouched.
            for (int y = 0; y < image.getHeight() * 19 / 96; y++) {
                for (int x = image.getWidth() / 3; x < image.getWidth(); x++) {
                    int pixel = image.getPixelRGBA(x, y);
                    if ((pixel >>> 24) != 0) image.setPixelRGBA(x, y, tintHair(pixel, rgb));
                }
            }
            var id = skins.size() < 32
                    ? ResourceLocation.fromNamespaceAndPath(original.getNamespace(), "dynamic/" + original.getPath() + "/" + skins.size())
                    : skins.remove(skins.keySet().iterator().next());
            client.getTextureManager().register(id, new DynamicTexture(image));
            skins.put(rgb, id);
            return id;
        } catch (IOException failure) {
            LogUtils.getLogger().warn("Cannot load duck hair texture {}", original, failure);
            return original;
        }
    }

    static int tintHair(int abgr, int rgb) {
        // The brightest green channel in the authored hair is 75. Retain each strand's shade.
        int shade = Math.min(75, abgr >> 8 & 255);
        int red = (rgb >> 16 & 255) * shade / 75;
        int green = (rgb >> 8 & 255) * shade / 75;
        int blue = (rgb & 255) * shade / 75;
        return (abgr & 0xFF000000) | blue << 16 | green << 8 | red;
    }
}
