package net.parkabird.changedsynergy.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.awt.Color;
import java.io.IOException;
import java.util.LinkedHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.entity.AbstractLatexDragonfly;

/** One cache per renderer. Reuse texture names across evictions and resource reloads. */
final class DragonflyTextures {
    record Skin(ResourceLocation body, ResourceLocation wings, ResourceLocation glow) {}
    private static final int LIMIT = 48;
    private final LinkedHashMap<Integer, Skin> skins = new LinkedHashMap<>(16, 0.75F, true);
    private final String name;
    private final ResourceLocation opaque;
    private final ResourceLocation membrane;

    DragonflyTextures(boolean female) {
        name = female ? "latex_dragonfly_female" : "latex_dragonfly_male";
        opaque = id("textures/" + name + "_opaque.png");
        membrane = id("textures/" + name + "_translucent.png");
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ChangedSynergyMod.MOD_ID, path);
    }

    Skin get(int rgb) {
        Skin skin = skins.get(rgb);
        if (skin != null) return skin;
        if (skins.size() >= LIMIT) {
            skin = skins.remove(skins.keySet().iterator().next());
        } else {
            String slot = "dynamic/" + name + "/" + skins.size();
            skin = new Skin(id(slot + "_body"), id(slot + "_wings"), id(slot + "_glow"));
        }
        var mc = Minecraft.getInstance();
        var manager = mc.getResourceManager();
        try (var bodyStream = manager.open(opaque); var wingStream = manager.open(membrane);
                var source = NativeImage.read(bodyStream); var film = NativeImage.read(wingStream)) {
            var body = new NativeImage(source.getWidth(), source.getHeight(), true);
            var wings = new NativeImage(film.getWidth(), film.getHeight(), true);
            var glow = new NativeImage(source.getWidth(), source.getHeight(), true);
            float[] theme = hsb(rgb);
            tint(source, body, glow, theme, rgb);
            tint(film, wings, null, theme, rgb);
            mc.getTextureManager().register(skin.body, new DynamicTexture(body));
            mc.getTextureManager().register(skin.wings, new DynamicTexture(wings));
            mc.getTextureManager().register(skin.glow, new DynamicTexture(glow));
        } catch (IOException failure) {
            LogUtils.getLogger().warn("Unable to read dragonfly textures", failure);
            return new Skin(opaque, membrane, null);
        }
        skins.put(rgb, skin);
        return skin;
    }

    private static void tint(NativeImage source, NativeImage dest, NativeImage glow, float[] theme, int rgb) {
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int abgr = source.getPixelRGBA(x, y);
                if ((abgr >>> 24) == 0) continue;
                int original = Integer.reverseBytes(abgr) >>> 8;
                int pixel = rgb == AbstractLatexDragonfly.SECONDARY_COLOR ? abgr
                        : (abgr & 0xFF000000) | (Integer.reverseBytes(recolor(original, theme)) >>> 8);
                dest.setPixelRGBA(x, y, pixel);
                if (glow != null && reflective(original)) glow.setPixelRGBA(x, y, pixel);
            }
        }
    }

    // Resolve the original apple-green ramp before tinting. Olive claws and wing veins stay shaded.
    static boolean reflective(int rgb) {
        return switch (rgb) {
            case 0x376027, 0x558D28, 0x68A72E, 0x6EAE31, 0x72B332, 0x7AC037, 0x88D53F, 0x94E44C,
                    0xA5F863, 0xC9FF93, 0xEDFFCF -> true;
            default -> false;
        };
    }

    private static float[] hsb(int rgb) {
        return Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
    }

    private static final float[] BASE = hsb(AbstractLatexDragonfly.SECONDARY_COLOR);

    static int recolor(int rgb, float[] theme) {
        int g = rgb >> 8 & 255;
        if (g <= (rgb >> 16 & 255) || g <= (rgb & 255)) return rgb;
        float[] original = hsb(rgb);
        float hue = theme[0] + (original[0] - BASE[0]) * 0.58F;
        float saturation = Math.min(1, original[1] * theme[1] / BASE[1]);
        // Preserve contrast at both ends, even with near-black hair or a white theme.
        float mid = Math.max(0.34F, Math.min(0.90F, theme[2]));
        float value = original[2] <= BASE[2] ? original[2] * mid / BASE[2]
                : mid + (original[2] - BASE[2]) * (1 - mid) / (1 - BASE[2]);
        return Color.HSBtoRGB(hue, saturation, value) & 0xFFFFFF;
    }
}
