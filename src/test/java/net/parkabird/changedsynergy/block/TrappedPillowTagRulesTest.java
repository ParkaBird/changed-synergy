package net.parkabird.changedsynergy.block;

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
}
