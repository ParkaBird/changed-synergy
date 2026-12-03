package net.parkabird.changedsynergy.npc;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.parkabird.changedsynergy.ChangedSynergyMod;

/**
 * Collects per-file validation warnings and errors during datapack reloads
 * for {@code story_npcs}, {@code story_quests}, and {@code story_clues}.
 */
public final class DatapackStoryDiagnostics {
    public enum Severity {
        WARN,
        ERROR
    }

    public record Entry(String category, String source, Severity severity, String message) {
    }

    private static final Map<String, List<Entry>> BY_CATEGORY = new ConcurrentHashMap<>();

    private DatapackStoryDiagnostics() {
    }

    public static void replaceCategory(String category, List<Entry> entries, int loadedCount) {
        List<Entry> snapshot = entries == null || entries.isEmpty() ? List.of() : List.copyOf(entries);
        BY_CATEGORY.put(category, snapshot);

        int warnings = 0;
        int errors = 0;
        for (Entry entry : snapshot) {
            if (entry.severity() == Severity.WARN) {
                warnings++;
                ChangedSynergyMod.LOGGER.warn("[Story Datapack][{}] {}: {}", category, entry.source(), entry.message());
            } else {
                errors++;
                ChangedSynergyMod.LOGGER.error("[Story Datapack][{}] {}: {}", category, entry.source(), entry.message());
            }
        }
        ChangedSynergyMod.LOGGER.info(
                "[Story Datapack] Loaded {} {} ({} warnings, {} errors)",
                loadedCount, category, warnings, errors);

        if (snapshot.isEmpty()) {
            return;
        }
        try {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                int warnCount = warnings;
                int errCount = errors;
                server.execute(() -> notifyOperators(server, category, warnCount, errCount));
            }
        } catch (Throwable ignored) {
            // Headless unit tests run without a Forge/Minecraft server lifecycle.
        }
    }

    private static void notifyOperators(MinecraftServer server, String category, int warnings, int errors) {
        Component msg = Component.translatable(
                "message.changed_synergy.datapack.reload_issues",
                category,
                errors,
                warnings)
                .withStyle(errors > 0 ? ChatFormatting.RED : ChatFormatting.YELLOW);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.hasPermissions(2)) {
                player.sendSystemMessage(msg);
            }
        }
    }

    public static List<Entry> all() {
        List<Entry> combined = new ArrayList<>();
        for (List<Entry> entries : BY_CATEGORY.values()) {
            combined.addAll(entries);
        }
        combined.sort(Comparator.comparing(Entry::category)
                .thenComparing(Entry::severity)
                .thenComparing(Entry::source)
                .thenComparing(Entry::message));
        return List.copyOf(combined);
    }

    public static void clear() {
        BY_CATEGORY.clear();
    }
}
