package net.parkabird.changedsynergy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.parkabird.changedsynergy.block.TrappedPillowBlock;
import net.parkabird.changedsynergy.block.TrappedPillowBlockEntity;
import net.parkabird.changedsynergy.init.ChangedSynergyBlocks;

/** Item renderer for {@link TrappedPillowBlock} items matching normal pillow cloth colors. */
public final class TrappedPillowItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static TrappedPillowItemRenderer instance;

    private final BlockEntityRenderDispatcher blockEntityRenderDispatcher;
    private TrappedPillowBlockEntity cachedEntity;

    private TrappedPillowItemRenderer(
            BlockEntityRenderDispatcher blockEntityRenderDispatcher,
            EntityModelSet entityModelSet) {
        super(blockEntityRenderDispatcher, entityModelSet);
        this.blockEntityRenderDispatcher = blockEntityRenderDispatcher;
    }

    public static TrappedPillowItemRenderer getInstance() {
        if (instance == null) {
            Minecraft mc = Minecraft.getInstance();
            instance = new TrappedPillowItemRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
        }
        return instance;
    }

    @Override
    public void renderByItem(
            ItemStack stack,
            ItemDisplayContext displayContext,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            int packedOverlay) {
        if (!(stack.getItem() instanceof BlockItem blockItem)
                || !(blockItem.getBlock() instanceof TrappedPillowBlock pillow)) {
            return;
        }
        if (cachedEntity == null) {
            cachedEntity = new TrappedPillowBlockEntity(
                    BlockPos.ZERO,
                    ChangedSynergyBlocks.TRAPPED_PILLOWS.get(DyeColor.WHITE).get().defaultBlockState());
        }
        cachedEntity.setColor(pillow.getColor());
        blockEntityRenderDispatcher.renderItem(cachedEntity, poseStack, buffer, packedLight, packedOverlay);
    }
}
