package net.parkabird.changedsynergy.block;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrappedPillowTagRulesTest {

    @Test
    void rejectsEmptyInvalidAndSpecialLatexForms() {
        assertNull(TrappedPillowTagRules.validFormId(null));
        assertNull(TrappedPillowTagRules.validFormId(new CompoundTag()));

        CompoundTag empty = new CompoundTag();
        empty.putString(TrappedPillowData.TAG_FORM, "");
        assertNull(TrappedPillowTagRules.validFormId(empty));

        CompoundTag invalid = new CompoundTag();
        invalid.putString(TrappedPillowData.TAG_FORM, "not valid!!!");
        assertNull(TrappedPillowTagRules.validFormId(invalid));

        CompoundTag special = new CompoundTag();
        special.putString(TrappedPillowData.TAG_FORM, "changed:special_latex");
        assertNull(TrappedPillowTagRules.validFormId(special));
        assertNull(TrappedPillowTagRules.copyFlaskPayload(special));
    }

    @Test
    void canonicalizesLegacyFormIdsAndCopiesFlaskPayload() {
        assertEquals("changed_synergy:form_latex_silk_moth/male",
                TrappedPillowTagRules.canonicalFormId("changed_synergy:form_latex_silk_moth"));
        UUID owner = UUID.randomUUID();
        CompoundTag flaskTag = new CompoundTag();
        flaskTag.putString(TrappedPillowData.TAG_FORM, "changed_synergy:form_latex_muntjac");
        flaskTag.putBoolean(TrappedPillowData.TAG_SAFE, true);
        flaskTag.putUUID(TrappedPillowData.TAG_OWNER, owner);
        flaskTag.putString("unrelated", "ignored");

        CompoundTag copied = TrappedPillowTagRules.copyFlaskPayload(flaskTag);
        assertNotNull(copied);
        assertEquals(
                ResourceLocation.fromNamespaceAndPath("changed_synergy", "form_latex_muntjac/male").toString(),
                copied.getString(TrappedPillowData.TAG_FORM));
        assertTrue(copied.getBoolean(TrappedPillowData.TAG_SAFE));
        assertEquals(owner, copied.getUUID(TrappedPillowData.TAG_OWNER));
        assertFalse(copied.contains("unrelated"));
        assertNull(TrappedPillowTagRules.copyRevivalRoot(copied));
    }

    @Test
    void preservesValidBondedRevivalPayloadAndRejectsMalformedOrStripped() {
        UUID token = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        CompoundTag revival = new CompoundTag();
        revival.putUUID("Token", token);
        revival.putUUID("Owner", owner);
        revival.putString("BondName", "Mint");
        revival.putString("Form", "changed_synergy:form_latex_lily_cat/female");

        CompoundTag flaskTag = new CompoundTag();
        flaskTag.putString(TrappedPillowData.TAG_FORM, "changed_synergy:form_latex_lily_cat/female");
        flaskTag.put(TrappedPillowTagRules.TAG_BOND_REVIVAL, revival);

        CompoundTag copied = TrappedPillowTagRules.copyFlaskPayload(flaskTag);
        assertNotNull(copied);
        CompoundTag copiedRevival = TrappedPillowTagRules.copyRevivalRoot(copied);
        assertNotNull(copiedRevival);
        assertEquals(token, copiedRevival.getUUID("Token"));
        assertEquals(owner, copiedRevival.getUUID("Owner"));
        assertEquals("Mint", copiedRevival.getString("BondName"));

        TrappedPillowTagRules.stripRevivalRoot(copied);
        assertNull(TrappedPillowTagRules.copyRevivalRoot(copied));
        assertEquals("changed_synergy:form_latex_lily_cat/female", copied.getString(TrappedPillowData.TAG_FORM));

        CompoundTag malformed = new CompoundTag();
        malformed.putString(TrappedPillowData.TAG_FORM, "changed:form_dark_latex_wolf/male");
        malformed.put(TrappedPillowTagRules.TAG_BOND_REVIVAL, new CompoundTag());
        assertNull(TrappedPillowTagRules.copyRevivalRoot(TrappedPillowTagRules.copyFlaskPayload(malformed)));
    }

    @Test
    void trapRevivalRequiresAUuidAndDoesNotShareMutableData() {
        var root = new CompoundTag();
        root.putString("Token", UUID.randomUUID().toString());
        assertNull(TrappedPillowTagRules.validatedRevivalCopy(root));
        UUID token = UUID.randomUUID();
        root.putUUID("Token", token);
        var copy = TrappedPillowTagRules.validatedRevivalCopy(root);
        assertNotNull(copy);
        copy.remove("Token");
        assertEquals(token, root.getUUID("Token"));
    }

    @Test
    void preservesOptionalSafeAndOwnerOmissions() {
        CompoundTag minimalFlask = new CompoundTag();
        minimalFlask.putString(TrappedPillowData.TAG_FORM, "changed:form_dark_latex_wolf/male");

        CompoundTag copied = TrappedPillowTagRules.copyFlaskPayload(minimalFlask);
        assertNotNull(copied);
        assertEquals("changed:form_dark_latex_wolf/male", copied.getString(TrappedPillowData.TAG_FORM));
        assertFalse(copied.contains(TrappedPillowData.TAG_SAFE));
        assertFalse(copied.contains(TrappedPillowData.TAG_OWNER));
    }

    @Test
    void trappedPillowKeepsRecipesAndPreservesBondRevivalInAllLootTables() throws Exception {
        Path data = Path.of("src/main/resources/data/changed_synergy");
        assertTrue(Files.exists(data.resolve("recipes/trapped_pillow.json")),
                "Crafting-table trapped_pillow recipe should remain available alongside right-click flask soaking");
        assertTrue(Files.exists(data.resolve("recipes/trapped_pillow_dye.json")),
                "Dyeing existing trapped pillow items should remain available");

        Path lootDir = data.resolve("loot_tables/blocks");
        int pillowLootCount = 0;
        try (var stream = Files.list(lootDir)) {
            for (Path p : stream.toList()) {
                if (!p.getFileName().toString().endsWith("_trapped_pillow.json")) {
                    continue;
                }
                pillowLootCount++;
                String json = Files.readString(p);
                assertTrue(json.contains("\"source\": \"ChangedSynergyBondRevival\""), p.toString());
                assertTrue(json.contains("\"target\": \"BlockEntityTag.ChangedSynergyBondRevival\""), p.toString());
                assertTrue(json.contains("\"target\": \"ChangedSynergyBondRevival\""), p.toString());
            }
        }
        assertEquals(16, pillowLootCount);
    }
}
