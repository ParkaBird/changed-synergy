package net.parkabird.changedsynergy.init;

import java.util.EnumMap;
import net.ltxprogrammer.changed.init.ChangedTabs;
import net.minecraft.Util;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.parkabird.changedsynergy.block.DarkLatexMaskBlock;
import net.parkabird.changedsynergy.block.PerchBlock;
import net.parkabird.changedsynergy.block.SurveillanceCameraBlock;
import net.parkabird.changedsynergy.block.TrappedLilyPadBlock;
import net.parkabird.changedsynergy.block.TrappedLilyPadData;
import net.parkabird.changedsynergy.block.TrappedPillowBlock;
import net.parkabird.changedsynergy.block.TrappedPillowData;

@Mod.EventBusSubscriber(modid="changed_synergy",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class ChangedSynergyBlocks {
    public static final DeferredRegister<Block> REGISTRY=DeferredRegister.create(ForgeRegistries.BLOCKS,"changed_synergy");
    public static final RegistryObject<PerchBlock> EAGLE_OWL_PERCH_STAND=REGISTRY.register("eagle_owl_perch_stand",()->new PerchBlock(true));
    public static final RegistryObject<PerchBlock> EAGLE_OWL_PERCH_RAIL=REGISTRY.register("eagle_owl_perch_rail",()->new PerchBlock(false));
    public static final RegistryObject<SurveillanceCameraBlock> SURVEILLANCE_CAMERA =
            REGISTRY.register("surveillance_camera", SurveillanceCameraBlock::new);
    public static final RegistryObject<DarkLatexMaskBlock> DARK_LATEX_MASK =
            REGISTRY.register("dark_latex_mask", DarkLatexMaskBlock::new);
    public static final RegistryObject<TrappedLilyPadBlock> TRAPPED_LILY_PAD =
            REGISTRY.register("trapped_lily_pad", TrappedLilyPadBlock::new);
    public static final EnumMap<DyeColor, RegistryObject<TrappedPillowBlock>> TRAPPED_PILLOWS = Util.make(
            new EnumMap<>(DyeColor.class),
            map -> {
                for (DyeColor color : DyeColor.values()) {
                    map.put(color, REGISTRY.register(
                            color.getSerializedName() + "_trapped_pillow",
                            () -> new TrappedPillowBlock(color)));
                }
            });

    @SubscribeEvent
    public static void creative(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            e.accept(ChangedSynergyItems.EAGLE_OWL_PERCH_STAND);
            e.accept(ChangedSynergyItems.EAGLE_OWL_PERCH_RAIL);
            e.accept(ChangedSynergyItems.SURVEILLANCE_CAMERA);
            e.accept(TrappedLilyPadData.createStack(false, null));
            e.accept(TrappedLilyPadData.createStack(true, null));
            for (DyeColor color : DyeColor.values()) {
                e.accept(TrappedPillowData.createDefaultCreativeStack(
                        ChangedSynergyItems.TRAPPED_PILLOWS.get(color).get()));
            }
        }
        if (e.getTabKey().location().equals(ChangedTabs.TAB_CHANGED_BLOCKS.getId())) {
            e.accept(TrappedLilyPadData.createStack(false, null));
            e.accept(TrappedLilyPadData.createStack(true, null));
            for (DyeColor color : DyeColor.values()) {
                e.accept(TrappedPillowData.createDefaultCreativeStack(
                        ChangedSynergyItems.TRAPPED_PILLOWS.get(color).get()));
            }
        }
    }
}
