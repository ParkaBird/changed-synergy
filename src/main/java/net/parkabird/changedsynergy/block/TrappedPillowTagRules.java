package net.parkabird.changedsynergy.block;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/** Bootstrap-safe NBT and form-tag validation rules for trapped pillow items and interactions. */
public final class TrappedPillowTagRules {
    public static final String TAG_BOND_REVIVAL = "ChangedSynergyBondRevival";
    private static final String TAG_REVIVAL_TOKEN = "Token";
    private static final ResourceLocation SPECIAL_LATEX_ID =
            ResourceLocation.fromNamespaceAndPath("changed", "special_latex");

    private TrappedPillowTagRules() {}

    public static String canonicalFormId(String raw) {
        if (raw == null) {
            return "";
        }
        return switch (raw) {
            case "changed_synergy:form_latex_silk_moth" -> "changed_synergy:form_latex_silk_moth/male";
            case "changed_synergy:form_latex_muntjac" -> "changed_synergy:form_latex_muntjac/male";
            case "changed_synergy:form_latex_muntjac_female" -> "changed_synergy:form_latex_muntjac/female";
            case "changed_synergy:form_white_latex_wolf_partial" ->
                    "changed_synergy:form_pure_white_latex_wolf_partial";
            default -> raw;
        };
    }

    @Nullable
    public static ResourceLocation validFormId(@Nullable CompoundTag tag) {
        if (tag == null || !tag.contains(TrappedPillowData.TAG_FORM, Tag.TAG_STRING)) {
            return null;
        }
        String raw = tag.getString(TrappedPillowData.TAG_FORM);
        if (raw.isEmpty()) {
            return null;
        }
        ResourceLocation parsed = ResourceLocation.tryParse(canonicalFormId(raw));
        if (parsed == null || SPECIAL_LATEX_ID.equals(parsed)) {
            return null;
        }
        return parsed;
    }

    @Nullable
    public static CompoundTag copyRevivalRoot(@Nullable CompoundTag tag) {
        if (tag == null || !tag.contains(TAG_BOND_REVIVAL, Tag.TAG_COMPOUND)) {
            return null;
        }
        return validatedRevivalCopy(tag.getCompound(TAG_BOND_REVIVAL));
    }

    @Nullable
    static CompoundTag validatedRevivalCopy(@Nullable CompoundTag root) {
        return root != null && root.hasUUID(TAG_REVIVAL_TOKEN) ? root.copy() : null;
    }

    public static void stripRevivalRoot(@Nullable CompoundTag tag) {
        if (tag != null) {
            tag.remove(TAG_BOND_REVIVAL);
        }
    }

    @Nullable
    public static CompoundTag copyFlaskPayload(@Nullable CompoundTag flaskTag) {
        ResourceLocation formId = validFormId(flaskTag);
        if (formId == null || flaskTag == null) {
            return null;
        }
        CompoundTag out = new CompoundTag();
        out.putString(TrappedPillowData.TAG_FORM, formId.toString());
        if (flaskTag.contains(TrappedPillowData.TAG_SAFE, Tag.TAG_BYTE)) {
            out.putBoolean(TrappedPillowData.TAG_SAFE, flaskTag.getBoolean(TrappedPillowData.TAG_SAFE));
        }
        if (flaskTag.hasUUID(TrappedPillowData.TAG_OWNER)) {
            UUID owner = flaskTag.getUUID(TrappedPillowData.TAG_OWNER);
            out.putUUID(TrappedPillowData.TAG_OWNER, owner);
        }
        CompoundTag revival = copyRevivalRoot(flaskTag);
        if (revival != null) {
            out.put(TAG_BOND_REVIVAL, revival);
        }
        return out;
    }
}
