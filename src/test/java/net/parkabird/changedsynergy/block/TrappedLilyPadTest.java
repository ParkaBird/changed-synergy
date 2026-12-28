package net.parkabird.changedsynergy.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.parkabird.changedsynergy.ability.InfuseLilyPadAbility;
import net.parkabird.changedsynergy.recipe.TrappedLilyPadRecipe;
import net.parkabird.changedsynergy.recipe.TrappedLilyPadRecipe.LilyPadColor;
import org.junit.jupiter.api.Test;

class TrappedLilyPadTest {
    @Test
    void recipeColorMatchesMaleWhiteFemalePinkAndRejectsOtherForms() {
        assertEquals(
                LilyPadColor.WHITE,
                TrappedLilyPadRecipe.resolveColor(ResourceLocation.parse(TrappedLilyPadRecipe.MALE_FORM_ID)));
        assertEquals(
                LilyPadColor.PINK,
                TrappedLilyPadRecipe.resolveColor(ResourceLocation.parse(TrappedLilyPadRecipe.FEMALE_FORM_ID)));
        assertNull(TrappedLilyPadRecipe.resolveColor(ResourceLocation.parse("changed_synergy:form_latex_manul/male")));
        assertNull(TrappedLilyPadRecipe.resolveColor(null));
    }

    @Test
    void underneathContactDetectsHeadBumpInWaterAndIgnoresDeepSwimmers() {
        // Player swimming under lily pad at (10, 63, 20), head stopped at y = 63.0
        assertTrue(TrappedLilyPadData.isUnderneathContact(
                10.2, 61.2, 20.2, 10.8, 63.0, 20.8, 10, 63, 20));
        // Head 0.05 blocks below pad underside still counts as bumping from below
        assertTrue(TrappedLilyPadData.isUnderneathContact(
                10.2, 61.15, 20.2, 10.8, 62.95, 20.8, 10, 63, 20));
        // Deep swimmer well below the pad does not trigger
        assertFalse(TrappedLilyPadData.isUnderneathContact(
                10.2, 60.0, 20.2, 10.8, 62.5, 20.8, 10, 63, 20));
        // Swimmer outside the 1..15/16 XZ footprint does not trigger
        assertFalse(TrappedLilyPadData.isUnderneathContact(
                9.2, 61.2, 20.2, 10.05, 63.0, 20.8, 10, 63, 20));
    }

    @Test
    void infuseAbilityHungerGateRespectsCreativeAndMinimumHunger() {
        assertTrue(InfuseLilyPadAbility.hasEnoughHunger(false, 7.0F));
        assertFalse(InfuseLilyPadAbility.hasEnoughHunger(false, 6.0F));
        assertTrue(InfuseLilyPadAbility.hasEnoughHunger(true, 0.0F));
    }

    @Test
    void unifiedTrappedLilyPadAssetsDataAndAbilityIconAreConsistent() throws Exception {
        Path resources = Path.of("src/main/resources");
        Path assets = resources.resolve("assets/changed_synergy");
        Path data = resources.resolve("data/changed_synergy");

        for (String rel : List.of(
                "blockstates/trapped_lily_pad.json",
                "models/block/trapped_lily_pad.json",
                "models/block/trapped_lily_pad_pink.json",
                "models/block/trapped_lily_pad_lotus.obj",
                "models/block/trapped_lily_pad_lotus.mtl",
                "models/item/trapped_lily_pad.json",
                "textures/block/trapped_lily_pad_lotus.png",
                "textures/block/trapped_lily_pad_lotus_pink.png",
                "textures/abilities/infuse_lily_pad.png")) {
            assertTrue(Files.exists(assets.resolve(rel)), rel);
        }

        // Legacy separate pink blockstate/item/loot files must be cleaned up
        assertFalse(Files.exists(assets.resolve("blockstates/trapped_lily_pad_pink.json")));
        assertFalse(Files.exists(assets.resolve("models/item/trapped_lily_pad_pink.json")));
        assertFalse(Files.exists(data.resolve("loot_tables/blocks/trapped_lily_pad_pink.json")));

        String blockstate = Files.readString(assets.resolve("blockstates/trapped_lily_pad.json"));
        assertTrue(blockstate.contains("\"pink=false\""));
        assertTrue(blockstate.contains("\"pink=true\""));

        String itemModel = Files.readString(assets.resolve("models/item/trapped_lily_pad.json"));
        assertTrue(itemModel.contains("changed_synergy:pink"));
        assertTrue(itemModel.contains("changed_synergy:block/trapped_lily_pad_pink"));

        String loot = Files.readString(data.resolve("loot_tables/blocks/trapped_lily_pad.json"));
        assertTrue(loot.contains("minecraft:copy_nbt"));
        assertTrue(loot.contains("\"source\": \"pink\""));
        assertTrue(loot.contains("\"source\": \"ChangedSynergyBondRevival\""));
        assertTrue(loot.contains("\"target\": \"ChangedSynergyBondRevival\""));

        assertTrue(Files.readString(data.resolve("recipes/trapped_lily_pad.json"))
                .contains("changed_synergy:trapped_lily_pad"));
    }
}
