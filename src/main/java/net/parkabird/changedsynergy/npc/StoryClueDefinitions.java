package net.parkabird.changedsynergy.npc;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Pure declarative story clue / trigger definitions loaded from
 * {@code data/<namespace>/story_clues/*.json}.
 */
@Mod.EventBusSubscriber(modid = "changed_synergy")
public final class StoryClueDefinitions extends SimpleJsonResourceReloadListener {
    public record ClueDef(String id, List<String> keywords, List<String> items, String toast) {
    }

    private static volatile Map<String, ClueDef> clues = Map.of();

    private StoryClueDefinitions() {
        super(new Gson(), "story_clues");
    }

    @SubscribeEvent
    public static void reload(AddReloadListenerEvent event) {
        event.addListener(new StoryClueDefinitions());
    }

    public static ClueDef get(String id) {
        return id == null ? null : clues.get(id);
    }

    public static Collection<ClueDef> all() {
        return clues.values();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<DatapackStoryDiagnostics.Entry> diagnostics = new ArrayList<>();
        Map<String, ClueDef> parsed = parseAll(files, diagnostics);
        clues = Map.copyOf(parsed);
        DatapackStoryDiagnostics.replaceCategory("story_clues", diagnostics, clues.size());
    }

    public static Map<String, ClueDef> parseAll(
            Map<ResourceLocation, JsonElement> files,
            List<DatapackStoryDiagnostics.Entry> diagnostics) {
        Map<String, ClueDef> loaded = new LinkedHashMap<>();
        Map<String, String> sourceById = new LinkedHashMap<>();
        List<Map.Entry<ResourceLocation, JsonElement>> sorted = new ArrayList<>(files.entrySet());
        sorted.sort(Comparator.comparing(e -> e.getKey().toString()));

        for (Map.Entry<ResourceLocation, JsonElement> entry : sorted) {
            String source = entry.getKey().toString();
            try {
                ClueDef def = parseOne(entry.getKey(), entry.getValue());
                String previousSource = sourceById.put(def.id(), source);
                if (previousSource != null && diagnostics != null) {
                    diagnostics.add(new DatapackStoryDiagnostics.Entry(
                            "story_clues",
                            source,
                            DatapackStoryDiagnostics.Severity.WARN,
                            "Duplicate clue id '" + def.id() + "' overrides earlier definition from " + previousSource));
                }
                loaded.put(def.id(), def);
            } catch (Exception ex) {
                if (diagnostics != null) {
                    diagnostics.add(new DatapackStoryDiagnostics.Entry(
                            "story_clues",
                            source,
                            DatapackStoryDiagnostics.Severity.ERROR,
                            ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage()));
                }
            }
        }
        return loaded;
    }

    private static ClueDef parseOne(ResourceLocation fileId, JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            throw new JsonParseException("Story clue root must be a JSON object");
        }
        JsonObject json = element.getAsJsonObject();

        String id = json.has("id") ? requireString(json, "id").trim() : fileId.toString();
        if (id.isEmpty() || id.length() > 128) {
            throw new JsonParseException("Story clue 'id' must be 1..128 non-blank characters");
        }

        List<String> keywords = new ArrayList<>();
        if (json.has("keywords")) {
            if (!json.get("keywords").isJsonArray()) {
                throw new JsonParseException("Story clue 'keywords' must be a JSON array");
            }
            for (JsonElement elem : json.getAsJsonArray("keywords")) {
                if (!elem.isJsonPrimitive() || !elem.getAsJsonPrimitive().isString()) {
                    throw new JsonParseException("Each story clue keyword must be a string");
                }
                String kw = elem.getAsString().trim().toLowerCase(Locale.ROOT);
                if (kw.isEmpty() || kw.length() > 128) {
                    throw new JsonParseException("Each story clue keyword must be 1..128 characters");
                }
                keywords.add(kw);
            }
            if (keywords.size() > 32) {
                throw new JsonParseException("Story clue 'keywords' cannot exceed 32 entries");
            }
        }

        List<String> items = new ArrayList<>();
        if (json.has("items")) {
            if (!json.get("items").isJsonArray()) {
                throw new JsonParseException("Story clue 'items' must be a JSON array");
            }
            for (JsonElement elem : json.getAsJsonArray("items")) {
                if (!elem.isJsonPrimitive() || !elem.getAsJsonPrimitive().isString()) {
                    throw new JsonParseException("Each story clue item id must be a string");
                }
                String item = elem.getAsString().trim();
                if (ResourceLocation.tryParse(item) == null) {
                    throw new JsonParseException("Invalid item ResourceLocation in story clue: " + item);
                }
                items.add(item);
            }
            if (items.size() > 32) {
                throw new JsonParseException("Story clue 'items' cannot exceed 32 entries");
            }
        }

        if (keywords.isEmpty() && items.isEmpty()) {
            throw new JsonParseException("Story clue must specify at least one keyword or item trigger");
        }

        String toast = json.has("toast") ? requireString(json, "toast") : "";
        if (toast.length() > 256) {
            throw new JsonParseException("Story clue 'toast' exceeds 256 characters");
        }
        return new ClueDef(id, List.copyOf(keywords), List.copyOf(items), toast);
    }

    private static String requireString(JsonObject obj, String key) {
        JsonElement elem = obj.get(key);
        if (elem == null || !elem.isJsonPrimitive() || !elem.getAsJsonPrimitive().isString()) {
            throw new JsonParseException("Field '" + key + "' must be a string");
        }
        return elem.getAsString();
    }
}
