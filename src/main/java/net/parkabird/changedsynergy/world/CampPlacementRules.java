package net.parkabird.changedsynergy.world;

/** Bootstrap-free elevation and placement policy helpers for natural and small camps. */
final class CampPlacementRules {
    private CampPlacementRules() {}

    static int swampAnchorY(int medianFloor, int seaLevel, int groundLevel) {
        // Seat y=0 flush with natural swamp shoreline (seaLevel - 1 = Y=62) instead of a raised +1 plateau.
        return Math.max(medianFloor, seaLevel) - 1 - groundLevel;
    }

    static int jungleAnchorY(int centerFloor, int upperFloor, int groundLevel) {
        // Canopy village starts at y=0 above the ground (no built-in dirt pad); seat on top of terrain.
        return Math.max(centerFloor, upperFloor) - groundLevel;
    }

    static boolean usesSwampGridRetry(String templatePath) {
        return "container_cabins".equals(templatePath) || "container_cabins_fd".equals(templatePath);
    }

    static boolean isSwampCamp(String templatePath) {
        return usesSwampGridRetry(templatePath) || "marsh_cabin".equals(templatePath);
    }

    static boolean isJungleCamp(String templatePath) {
        return "canopy_village".equals(templatePath) || "canopy_village_fd".equals(templatePath);
    }
}
