package net.parkabird.changedsynergy.block;

import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.entity.variant.TransfurVariant;
import net.ltxprogrammer.changed.init.ChangedRegistry;
import net.ltxprogrammer.changed.init.ChangedTransfurVariants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.parkabird.changedsynergy.client.TrappedPillowItemRenderer;

/** BlockItem for {@link TrappedPillowBlock} with BEWLR rendering and species tooltip support. */
public final class TrappedPillowBlockItem extends BlockItem {
    public TrappedPillowBlockItem(TrappedPillowBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return super.isFoil(stack) || TrappedPillowData.hasRevivalToken(stack);
    }

    @Override
    public void appendHoverText(
            ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        CompoundTag data = BlockItem.getBlockEntityData(stack);
        ResourceLocation formId = TrappedPillowData.readFormId(data);
        TransfurVariant<?> variant = formId != null
                ? ChangedRegistry.TRANSFUR_VARIANT.get().getValue(formId)
                : ChangedTransfurVariants.FALLBACK_VARIANT.get();
        if (variant != null) {
            tooltip.add(Component.translatable(
                    "tooltip.changed_synergy.trapped_pillow.species",
                    variant.getEntityType().getDescription()).withStyle(ChatFormatting.GRAY));
        }
        if (TrappedPillowData.hasRevivalToken(stack)) {
            tooltip.add(Component.translatable(
                    "tooltip.changed_synergy.revival_mask.bond",
                    TrappedPillowData.bondName(stack)).withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("tooltip.changed_synergy.trapped_pillow.revival_hint")
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.changed_synergy.trapped_pillow.hint")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        super.initializeClient(consumer);
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return TrappedPillowItemRenderer.getInstance();
            }
        });
    }
}
