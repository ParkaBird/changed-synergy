package net.parkabird.changedsynergy.client;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.block.TrappedLilyPadData;
import net.parkabird.changedsynergy.init.ChangedSynergyBlocks;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;

/**
 * Matches vanilla minecraft:lily_pad leaf tinting (tintindex 0) while leaving the 3D lotus untinted,
 * and registers the "pink" item model predicate so the unified item renders white or pink cleanly.
 */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TrappedLilyPadClientColors {
    private static final int WORLD_LILY_PAD_TINT = 2129968;
    private static final int ITEM_LILY_PAD_TINT = 7455580;

    private TrappedLilyPadClientColors() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(
                ChangedSynergyItems.TRAPPED_LILY_PAD.get(),
                ResourceLocation.fromNamespaceAndPath(ChangedSynergyMod.MOD_ID, "pink"),
                (stack, level, entity, seed) -> TrappedLilyPadData.isPink(stack) ? 1.0F : 0.0F));
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register(
                (state, level, pos, tintIndex) -> tintIndex == 0
                        ? (level != null && pos != null ? WORLD_LILY_PAD_TINT : ITEM_LILY_PAD_TINT)
                        : -1,
                ChangedSynergyBlocks.TRAPPED_LILY_PAD.get());
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(
                (stack, tintIndex) -> tintIndex == 0 ? ITEM_LILY_PAD_TINT : -1,
                ChangedSynergyItems.TRAPPED_LILY_PAD.get());
    }
}
