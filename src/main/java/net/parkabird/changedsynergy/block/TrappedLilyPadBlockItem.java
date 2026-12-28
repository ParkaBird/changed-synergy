package net.parkabird.changedsynergy.block;

import java.util.List;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.entity.variant.TransfurVariant;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.parkabird.changedsynergy.ai.BondedRevivalService;

/** Water-placement BlockItem for unified {@link TrappedLilyPadBlock} with gender & bonded revival tooltips. */
public final class TrappedLilyPadBlockItem extends PlaceOnWaterBlockItem {
    public TrappedLilyPadBlockItem(TrappedLilyPadBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return super.isFoil(stack) || BondedRevivalService.hasRevivalToken(stack);
    }

    @Override
    public void appendHoverText(
            ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        TransfurVariant<?> variant = TrappedLilyPadBlock.variantFor(TrappedLilyPadData.isPink(stack));
        if (variant != null) {
            tooltip.add(Component.translatable(
                    "tooltip.changed_synergy.trapped_lily_pad.species",
                    variant.getEntityType().getDescription()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.changed_synergy.trapped_lily_pad.infuse")
                .withStyle(ChatFormatting.DARK_GRAY));
        if (BondedRevivalService.hasRevivalToken(stack)) {
            tooltip.add(Component.translatable(
                    "tooltip.changed_synergy.revival_mask.bond",
                    BondedRevivalService.bondName(stack)).withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("tooltip.changed_synergy.trapped_lily_pad.revival_hint")
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.changed_synergy.trapped_lily_pad.hint")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
