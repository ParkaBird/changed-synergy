package net.parkabird.changedsynergy.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import net.parkabird.changedsynergy.ai.AtonementTributeRules.Deduction;
import net.parkabird.changedsynergy.ai.AtonementTributeRules.SlotItem;

class AtonementTributeRulesTest {
    @Test
    void returnsEmptyWhenTotalValueIsInsufficient() {
        var slots = List.of(
                new SlotItem(0, 2, AtonementTributeRules.unitValue("minecraft:diamond")),
                new SlotItem(1, 5, AtonementTributeRules.unitValue("minecraft:iron_ingot")));
        assertTrue(AtonementTributeRules.planDeduction(slots, AtonementTributeRules.REQUIRED_VALUE).isEmpty());
    }

    @Test
    void consumesLowerValueMaterialsBeforeDiamonds() {
        var slots = List.of(
                new SlotItem(0, 16, AtonementTributeRules.unitValue("minecraft:diamond")),
                new SlotItem(1, 20, AtonementTributeRules.unitValue("minecraft:iron_ingot")));
        var plan = AtonementTributeRules.planDeduction(slots, AtonementTributeRules.REQUIRED_VALUE);
        assertTrue(plan.isPresent());
        // 20 iron ingots = 40 value, leaving 216 -> 14 diamonds (224 value) instead of 16 diamonds.
        assertEquals(List.of(new Deduction(1, 20), new Deduction(0, 14)), plan.get());
    }

    @Test
    void exactNetheriteIngotsSatisfyTribute() {
        var slots = List.of(new SlotItem(3, 5, AtonementTributeRules.unitValue("minecraft:netherite_ingot")));
        var plan = AtonementTributeRules.planDeduction(slots, AtonementTributeRules.REQUIRED_VALUE);
        assertTrue(plan.isPresent());
        assertEquals(List.of(new Deduction(3, 4)), plan.get());
    }

    @Test
    void handlesZeroRequirementInvalidEntriesAndDeterministicSlotTieBreak() {
        assertEquals(List.of(), AtonementTributeRules.planDeduction(List.of(), 0).orElseThrow());
        var slots = List.of(
                new SlotItem(7, 0, 16),
                new SlotItem(8, -2, 64),
                new SlotItem(9, 10, 0),
                new SlotItem(5, 10, 16),
                new SlotItem(2, 10, 16));
        var plan = AtonementTributeRules.planDeduction(slots, AtonementTributeRules.REQUIRED_VALUE);
        assertTrue(plan.isPresent());
        assertEquals(List.of(new Deduction(2, 10), new Deduction(5, 6)), plan.get());
    }
}
