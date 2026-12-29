package net.parkabird.changedsynergy.world;

/** Bootstrap-free elevation and placement policy helpers for natural and small camps. */
final class CampPlacementRules {
    static final int NETHER_MIN_FLOOR_Y = 33;
    static final int NETHER_MAX_CEILING_Y = 118;
    static final int NETHER_HUGE_FUNGUS_MARGIN = 5;

    private CampPlacementRules() {}

    static boolean isWithinHorizontalMargin(
            int x, int y, int z,
            int minX, int minY, int minZ,
            int maxX, int maxY, int maxZ,
            int margin, int belowMargin, int aboveMargin) {
        return x >= minX - margin && x <= maxX + margin
                && z >= minZ - margin && z <= maxZ + margin
                && y >= minY - belowMargin && y <= maxY + aboveMargin;
    }

    static int swampAnchorY(int medianFloor, int seaLevel, int groundLevel) {
        // Seat y=0 flush with natural swamp shoreline (seaLevel - 1 = Y=62) instead of a raised +1 plateau.
        return Math.max(medianFloor, seaLevel) - 1 - groundLevel;
    }

    static int jungleAnchorY(int centerFloor, int upperFloor, int groundLevel) {
        // Canopy village starts at y=0 above the ground (no built-in dirt pad); seat on top of terrain.
        return Math.max(centerFloor, upperFloor) - groundLevel;
    }

    static int netherAnchorY(int medianFloor, int groundLevel) {
        // Seat y=0 nylium pad flush with the natural Nether forest shelf instead of raising a 1-block step.
        return medianFloor - 1 - groundLevel;
    }

    static String canonicalPath(String templatePath) {
        if (templatePath == null || templatePath.isEmpty()) return "";
        String canonical = net.parkabird.changedsynergy.ai.CampTemplateCatalog.canonicalTemplate(templatePath);
        int colon = canonical.indexOf(':');
        return colon >= 0 ? canonical.substring(colon + 1) : canonical;
    }

    static boolean usesSwampGridRetry(String templatePath) {
        return "container_cabins".equals(canonicalPath(templatePath));
    }

    static boolean isSwampCamp(String templatePath) {
        String p = canonicalPath(templatePath);
        return "container_cabins".equals(p) || "marsh_cabin".equals(p);
    }

    static boolean isJungleCamp(String templatePath) {
        return "canopy_village".equals(canonicalPath(templatePath));
    }

    static boolean protectCanopyBlock(String block) {
        return switch (block) {
            case "minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:structure_void",
                    "minecraft:bamboo", "minecraft:bamboo_sapling" -> false;
            default -> true;
        };
    }

    static boolean isSnowyCamp(String templatePath) {
        String p = canonicalPath(templatePath);
        return "point_prometheus".equals(p) || "burrow".equals(p) || "area_zero".equals(p);
    }

    static boolean isShoalCamp(String templatePath) {
        return "the_shoal".equals(canonicalPath(templatePath));
    }

    static boolean isTaigaLandmark(String templatePath) {
        return "area_zero".equals(canonicalPath(templatePath));
    }

    static boolean isMountainCamp(String templatePath) {
        return "observatory".equals(canonicalPath(templatePath));
    }

    static boolean isWarpedNetherCamp(String templatePath) {
        return "inverted_crib".equals(canonicalPath(templatePath));
    }

    static boolean isCrimsonNetherCamp(String templatePath) {
        return "crimson_house".equals(canonicalPath(templatePath));
    }

    static boolean isSoulDojo(String templatePath) {
        return "soul_dojo".equals(canonicalPath(templatePath));
    }

    static boolean isNetherCamp(String templatePath) {
        return switch (canonicalPath(templatePath)) {
            case "inverted_crib", "crimson_house", "soul_dojo" -> true;
            default -> false;
        };
    }
}
