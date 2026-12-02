package net.parkabird.changedsynergy.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Pure valuation and atomic deduction rules for minimum-reputation pursuit atonement.
 * Only unenchanted, unnamed valuable materials are accepted so player gear is never consumed.
 */
public final class AtonementTributeRules {
    public static final int REQUIRED_VALUE = 256;

    private static final Map<String, Integer> VALUES = Map.ofEntries(
            Map.entry("minecraft:netherite_ingot", 64),
            Map.entry("minecraft:netherite_scrap", 32),
            Map.entry("minecraft:diamond_block", 144),
            Map.entry("minecraft:emerald_block", 108),
            Map.entry("minecraft:gold_block", 54),
            Map.entry("minecraft:iron_block", 18),
            Map.entry("minecraft:diamond", 16),
            Map.entry("minecraft:emerald", 12),
            Map.entry("minecraft:gold_ingot", 6),
            Map.entry("minecraft:iron_ingot", 2),
            Map.entry("minecraft:amethyst_shard", 2),
            Map.entry("minecraft:lapis_lazuli", 2),
            Map.entry("minecraft:quartz", 2),
            Map.entry("minecraft:redstone", 1),
            Map.entry("changed:orange", 4),
            Map.entry("changed:dark_latex_crystal_fragment", 4)
    );

    private AtonementTributeRules() {
    }

    public record SlotItem(int slotIndex, int count, int unitValue) {
        public int totalValue() {
            return count * unitValue;
        }
    }

    public record Deduction(int slotIndex, int count) {
    }

    public static int unitValue(ResourceLocation itemId) {
        if (itemId == null) {
            return 0;
        }
        return VALUES.getOrDefault(itemId.toString(), 0);
    }

    public static int unitValue(String itemId) {
        if (itemId == null) {
            return 0;
        }
        return VALUES.getOrDefault(itemId, 0);
    }

    public static boolean isEligibleStack(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.isEnchanted() || stack.hasCustomHoverName()) {
            return false;
        }
        return unitValue(ForgeRegistries.ITEMS.getKey(stack.getItem())) > 0;
    }

    public static int totalValue(Inventory inventory) {
        if (inventory == null) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack stack = inventory.items.get(i);
            if (isEligibleStack(stack)) {
                total += stack.getCount() * unitValue(ForgeRegistries.ITEMS.getKey(stack.getItem()));
            }
        }
        return total;
    }

    public static boolean canAfford(Inventory inventory) {
        return totalValue(inventory) >= REQUIRED_VALUE;
    }

    /**
     * Plans an atomic deduction consuming lower-unit-value valuables first so rarer
     * items are preserved whenever cheaper materials can cover the tribute.
     */
    public static Optional<List<Deduction>> planDeduction(List<SlotItem> slots, int requiredValue) {
        if (requiredValue <= 0) {
            return Optional.of(List.of());
        }
        int total = 0;
        List<SlotItem> usable = new ArrayList<>();
        for (SlotItem slot : slots) {
            if (slot.count() > 0 && slot.unitValue() > 0) {
                usable.add(slot);
                total += slot.totalValue();
            }
        }
        if (total < requiredValue) {
            return Optional.empty();
        }
        usable.sort(Comparator.comparingInt(SlotItem::unitValue).thenComparingInt(SlotItem::slotIndex));
        int remaining = requiredValue;
        List<Deduction> deductions = new ArrayList<>();
        for (SlotItem slot : usable) {
            if (remaining <= 0) {
                break;
            }
            int needed = (remaining + slot.unitValue() - 1) / slot.unitValue();
            int take = Math.min(slot.count(), needed);
            if (take > 0) {
                deductions.add(new Deduction(slot.slotIndex(), take));
                remaining -= take * slot.unitValue();
            }
        }
        return remaining <= 0 ? Optional.of(List.copyOf(deductions)) : Optional.empty();
    }

    public static boolean deductTribute(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        Inventory inventory = player.getInventory();
        List<SlotItem> slots = new ArrayList<>();
        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack stack = inventory.items.get(i);
            if (isEligibleStack(stack)) {
                int value = unitValue(ForgeRegistries.ITEMS.getKey(stack.getItem()));
                slots.add(new SlotItem(i, stack.getCount(), value));
            }
        }
        Optional<List<Deduction>> plan = planDeduction(slots, REQUIRED_VALUE);
        if (plan.isEmpty()) {
            return false;
        }
        for (Deduction deduction : plan.get()) {
            inventory.items.get(deduction.slotIndex()).shrink(deduction.count());
        }
        inventory.setChanged();
        player.inventoryMenu.broadcastChanges();
        return true;
    }
}
