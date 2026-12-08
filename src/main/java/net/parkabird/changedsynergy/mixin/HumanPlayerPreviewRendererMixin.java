package net.parkabird.changedsynergy.mixin;

import java.util.Optional;
import net.ltxprogrammer.changed.client.RendererOverride;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.parkabird.changedsynergy.client.HumanPlayerPreviewRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps Changed 0.16's RendererOverride from replacing the negotiation human preview with the active form. */
@Mixin(value = RendererOverride.class, remap = false)
public abstract class HumanPlayerPreviewRendererMixin {
    @Inject(
            method = "getRenderer",
            at = @At("HEAD"),
            cancellable = true,
            remap = false)
    private static <T extends Entity> void changedSynergy$bypassFormRendererOverride(
            T entity,
            EntityRenderer<? super T> baseRenderer,
            CallbackInfoReturnable<Optional<EntityRenderer<? super T>>> callback) {
        if (HumanPlayerPreviewRenderState.isActive()
                && entity == Minecraft.getInstance().player) {
            callback.setReturnValue(Optional.empty());
        }
    }
}
