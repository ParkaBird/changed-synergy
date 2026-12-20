package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.parkabird.changedsynergy.client.InventoryFormRenderState;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(InventoryScreen.class)
public abstract class InventoryFormPoseMixin {
    @WrapMethod(method = {"renderEntityInInventory", "m_280432_"}, remap = false, require = 1)
    private static void changedSynergy$wrapPreview(
            GuiGraphics graphics, int x, int y, int scale,
            Quaternionf rotation, Quaternionf camera, LivingEntity entity,
            Operation<Void> original) {
        InventoryFormRenderState.entity = entity;
        try {
            original.call(graphics, x, y, scale, rotation, camera, entity);
        } finally {
            InventoryFormRenderState.entity = null;
        }
    }
}
