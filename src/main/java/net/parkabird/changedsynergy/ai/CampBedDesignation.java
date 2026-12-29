package net.parkabird.changedsynergy.ai;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.parkabird.changedsynergy.npc.CampDialogue;

/** Designated chief sleeping positions across built-in camps and NPC structures. */
final class CampBedDesignation {
    private static final Map<String, List<BlockPos>> CHIEF_BEDS = Map.of(
            "burrow", List.of(new BlockPos(23, 1, 33), new BlockPos(24, 1, 33)),
            "point_prometheus", List.of(new BlockPos(34, 2, 30)),
            "observatory", List.of(new BlockPos(6, 3, 17), new BlockPos(6, 3, 18)),
            "hyena_hideout", List.of(new BlockPos(21, 4, 22)),
            "green_lab", List.of(new BlockPos(34, 13, 24)),
            "forest_treehouse", List.of(new BlockPos(9, 29, 14)),
            "canopy_village", List.of(new BlockPos(8, 35, 23), new BlockPos(8, 35, 24)),
            "desert_refuge", List.of(new BlockPos(1, 7, 20), new BlockPos(1, 7, 21)),
            "the_shoal", List.of(new BlockPos(7, 5, 30)),
            "lush_cabin", List.of(new BlockPos(15, 15, 23)));

    private CampBedDesignation() {}

    static boolean isChiefOwner(ChangedEntity mob) {
        return CampDialogue.chief(mob) || NaturalCampService.laboratoryResident(mob);
    }

    private static String templatePath(String template) {
        String canonical = CampTemplateCatalog.canonicalTemplate(template);
        int colon = canonical.indexOf(':');
        return colon >= 0 ? canonical.substring(colon + 1) : canonical;
    }

    static List<BlockPos> localBedsForTemplate(String template) {
        return CHIEF_BEDS.getOrDefault(templatePath(template), List.of());
    }

    static boolean allowsResidentFallback(String template) {
        return !"canopy_village".equals(templatePath(template));
    }

    static Set<BlockPos> chiefBeds(ChangedEntity mob, ServerLevel level) {
        var data = mob.getPersistentData().getCompound(StructureResidentGoal.DATA);
        List<BlockPos> locals = localBedsForTemplate(data.getString("Template"));
        if (locals.isEmpty()) return Set.of();
        List<BlockPos> placed = StructureStorageOwnership.transformLocalPositions(mob, locals);
        if (placed.isEmpty()) return Set.of();
        Set<BlockPos> resolved = new LinkedHashSet<>();
        for (BlockPos worldPos : placed) {
            BlockPos normalized = level.hasChunkAt(worldPos) ? PlayerOutpostRestGoal.restingPlace(level, worldPos) : null;
            resolved.add(normalized != null ? normalized : worldPos);
        }
        return Set.copyOf(resolved);
    }
}
