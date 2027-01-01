package net.parkabird.changedsynergy.item;

import java.util.List;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.item.ClothingItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;

/** Uses Changed's hands tag and normal clothing equip path. Charge is independent of durability. */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class BreakawayBandItem extends ClothingItem {
    private static final String USED = "Discharges";
    public static final int CAPACITY = 5;

    public BreakawayBandItem() {
        super(new Properties().stacksTo(1));
    }

    // A dark display is still good for one last discharge.
    public static int lights(ItemStack stack) {
        int used = stack.hasTag() ? stack.getTag().getInt(USED) : 0;
        return CAPACITY - 1 - Math.min(CAPACITY - 1, Math.max(0, used));
    }

    public static void discharge(ItemStack stack) {
        int lights = lights(stack);
        if (lights == 0) stack.shrink(1);
        else stack.getOrCreateTag().putInt(USED, CAPACITY - lights);
    }

    // Match vanilla tool bars without exposing the battery to durability enchantments.
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return lights(stack) < CAPACITY - 1;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * (lights(stack) + 1) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb((lights(stack) + 1) / (3.0F * CAPACITY), 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable(getDescriptionId() + ".charges", lights(stack) + 1)
                .withStyle(lights(stack) == 0 ? ChatFormatting.GOLD : ChatFormatting.AQUA));
        lines.add(Component.translatable(getDescriptionId() + ".usage",
                Component.keybind("key.changed.use_ability")).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(getDescriptionId() + ".danger").withStyle(ChatFormatting.RED));
    }

    @SubscribeEvent
    public static void laboratoryLoot(LootTableLoadEvent event) {
        if (!event.getName().equals(ResourceLocation.fromNamespaceAndPath("changed", "chests/high_tier_lab"))) return;
        event.getTable().addPool(LootPool.lootPool().name("changed_synergy:breakaway_band")
                .when(LootItemRandomChanceCondition.randomChance(0.05F))
                .add(LootItem.lootTableItem(ChangedSynergyItems.BREAKAWAY_BAND.get())).build());
    }
}
