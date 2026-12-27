package net.parkabird.changedsynergy.item;

import java.util.List;
import net.ltxprogrammer.changed.data.AccessorySlots;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;
import net.parkabird.changedsynergy.ChangedSynergyMod;

import static net.parkabird.changedsynergy.init.ChangedSynergyItems.CAVE_MINER_OUTFIT;

/** Changed resolves the underlying player and Curios-backed slots here, including juvenile headgear. */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class OutfitPerks {
    private OutfitPerks() {}

    public static void appendDescription(List<Component> lines, String key) {
        lines.add(Component.translatable(key + ".desc").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(key + ".perk").withStyle(ChatFormatting.AQUA));
    }

    public static boolean wears(LivingEntity wearer, RegistryObject<? extends Item> outfit) {
        return outfit.isPresent() && AccessorySlots.isWearing(wearer, stack -> stack.is(outfit.get()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        var player = event.getEntity();
        event.setNewSpeed(miningSpeed(player, player.getMainHandItem(), event.getState(), event.getNewSpeed()));
    }

    public static float miningSpeed(LivingEntity wearer, ItemStack tool, BlockState state, float speed) {
        if (speed <= 0 || tool.isEmpty() || !tool.isCorrectToolForDrops(state)) return speed;
        boolean rock = state.is(Tags.Blocks.ORES) || state.is(Tags.Blocks.STONE)
                || state.is(Tags.Blocks.COBBLESTONE) || state.is(Tags.Blocks.END_STONES)
                || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER);
        return rock && wears(wearer, CAVE_MINER_OUTFIT) ? speed * 1.08F : speed;
    }
}
