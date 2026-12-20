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
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Pure declarative datapack definitions loaded from {@code data/<namespace>/story_quests/*.json}.
 */
@Mod.EventBusSubscriber(modid = "changed_synergy")
public final class StoryQuestDefinitions extends SimpleJsonResourceReloadListener {
    public record ItemRequirement(String itemId, int count) {
    }

    public record Objective(String type, String target, String node, int count) {
    }

    public record Rewards(List<ItemRequirement> items, List<String> flags, int familiarity, int xp) {
    }

    public record QuestDialogue(
            String offer,
            String acceptChoice,
            String accepted,
            String inProgress,
            String completeChoice,
            String completed) {
    }

    public record Quest(
            String id,
            String title,
            String description,
            boolean repeatable,
            List<String> requiresFlags,
            List<String> requiresQuests,
            List<Objective> objectives,
            boolean consumeItems,
            Rewards rewards,
            QuestDialogue dialogue) {
    }

    private static volatile Map<String, Quest> quests = Map.of();

    private StoryQuestDefinitions() {
        super(new Gson(), "story_quests");
    }

    @SubscribeEvent
    public static void reload(AddReloadListenerEvent event) {
        event.addListener(new StoryQuestDefinitions());
    }

    public static Quest get(String id) {
        return id == null ? null : quests.get(id);
    }

    public static Collection<Quest> all() {
        return quests.values();
    }

    public static Set<String> ids() {
        return quests.keySet();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<DatapackStoryDiagnostics.Entry> diagnostics = new ArrayList<>();
        Map<String, Quest> parsed = parseAll(files, diagnostics);
        quests = Map.copyOf(parsed);
        DatapackStoryDiagnostics.replaceCategory("story_quests", diagnostics, quests.size());
    }

    public static Map<String, Quest> parseAll(
            Map<ResourceLocation, JsonElement> files,
            List<DatapackStoryDiagnostics.Entry> diagnostics) {
        Map<String, Quest> loaded = new LinkedHashMap<>();
        Map<String, String> sourceById = new LinkedHashMap<>();
        List<Map.Entry<ResourceLocation, JsonElement>> sorted = new ArrayList<>(files.entrySet());
        sorted.sort(Comparator.comparing(e -> e.getKey().toString()));

        for (Map.Entry<ResourceLocation, JsonElement> entry : sorted) {
            String source = entry.getKey().toString();
            try {
                Quest quest = parseOne(entry.getKey(), entry.getValue());
                String previousSource = sourceById.put(quest.id(), source);
                if (previousSource != null && diagnostics != null) {
                    diagnostics.add(new DatapackStoryDiagnostics.Entry(
                            "story_quests",
                            source,
                            DatapackStoryDiagnostics.Severity.WARN,
                            "Duplicate quest id '" + quest.id() + "' overrides earlier definition from " + previousSource));
                }
                loaded.put(quest.id(), quest);
            } catch (Exception ex) {
                if (diagnostics != null) {
                    diagnostics.add(new DatapackStoryDiagnostics.Entry(
                            "story_quests",
                            source,
                            DatapackStoryDiagnostics.Severity.ERROR,
                            ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage()));
                }
            }
        }
        return loaded;
    }

    private static Quest parseOne(ResourceLocation fileId, JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            throw new JsonParseException("Quest root must be a JSON object");
        }
        JsonObject json = element.getAsJsonObject();

        String id = string(json, "id", fileId.toString());
        if (ResourceLocation.tryParse(id) == null) {
            throw new JsonParseException("Invalid quest id (expected namespace:path): " + id);
        }

        String title = string(json, "title", "").trim();
        if (title.isEmpty() || title.length() > 128) {
            throw new JsonParseException("Quest 'title' must be 1..128 non-blank characters");
        }
        String description = string(json, "description", "");
        if (description.length() > 512) {
            throw new JsonParseException("Quest 'description' exceeds 512 characters");
        }
        boolean repeatable = bool(json, "repeatable", false);
        boolean consumeItems = bool(json, "consume_items", true);

        List<String> requiresFlags = parseStringList(json, "requires_flags", 16, false);
        List<String> requiresQuests = parseStringList(json, "requires_quests", 16, true);

        if (!json.has("objectives") || !json.get("objectives").isJsonArray()) {
            throw new JsonParseException("Quest must contain an 'objectives' array");
        }
        List<Objective> objectives = new ArrayList<>();
        for (JsonElement elem : json.getAsJsonArray("objectives")) {
            if (!elem.isJsonObject()) {
                throw new JsonParseException("Each quest objective must be a JSON object");
            }
            objectives.add(parseObjective(elem.getAsJsonObject()));
        }
        if (objectives.isEmpty() || objectives.size() > 16) {
            throw new JsonParseException("Quest 'objectives' must contain 1..16 entries");
        }

        Rewards rewards = parseRewards(json.has("rewards") ? json.get("rewards") : null);
        QuestDialogue dialogue = parseDialogue(json.has("dialogue") ? json.get("dialogue") : null);

        return new Quest(
                id,
                title,
                description,
                repeatable,
                List.copyOf(requiresFlags),
                List.copyOf(requiresQuests),
                consumeItems ? combineCosts(objectives) : List.copyOf(objectives),
                consumeItems,
                rewards,
                dialogue);
    }

    // Readiness and payment must see the same totals, including "apple" and "minecraft:apple".
    private static List<Objective> combineCosts(List<Objective> objectives) {
        var slots = new LinkedHashMap<ResourceLocation, Integer>();
        var combined = new ArrayList<Objective>();
        for (var objective : objectives) {
            if (objective.type().equals("collect_item")) {
                var slot = slots.putIfAbsent(ResourceLocation.parse(objective.target()), combined.size());
                if (slot != null) {
                    var old = combined.get(slot);
                    combined.set(slot, new Objective(old.type(), old.target(), old.node(), old.count() + objective.count()));
                    continue;
                }
            }
            combined.add(objective);
        }
        return List.copyOf(combined);
    }

    private static Objective parseObjective(JsonObject obj) {
        String type = string(obj, "type", "");
        return switch (type) {
            case "collect_item" -> {
                String item = requireRl(obj, "item", "collect_item objective");
                int count = integer(obj, "count", 1, 1, 2304, "collect_item count");
                yield new Objective(type, item, "", count);
            }
            case "has_flag", "has_clue" -> {
                String flag = obj.has("flag") ? string(obj, "flag", "") : string(obj, "clue", "");
                flag = flag.trim();
                if (flag.isEmpty() || flag.length() > 128) {
                    throw new JsonParseException(type + " objective requires non-blank 'flag' or 'clue' (<=128 chars)");
                }
                yield new Objective("has_flag", flag, "", 1);
            }
            case "talk_to_npc" -> {
                String npc = requireRl(obj, "npc", "talk_to_npc objective");
                String node = string(obj, "node", "root").trim();
                if (node.isEmpty() || node.length() > 64) {
                    throw new JsonParseException("talk_to_npc 'node' must be 1..64 chars");
                }
                yield new Objective(type, npc, node, 1);
            }
            case "advancement" -> {
                String adv = requireRl(obj, "advancement", "advancement objective");
                yield new Objective(type, adv, "", 1);
            }
            case "dimension" -> {
                String dim = requireRl(obj, "dimension", "dimension objective");
                yield new Objective(type, dim, "", 1);
            }
            default -> throw new JsonParseException("Unknown objective type: " + type);
        };
    }

    private static Rewards parseRewards(JsonElement elem) {
        if (elem == null || elem.isJsonNull()) {
            return new Rewards(List.of(), List.of(), 0, 0);
        }
        if (!elem.isJsonObject()) {
            throw new JsonParseException("Quest 'rewards' must be a JSON object");
        }
        JsonObject obj = elem.getAsJsonObject();
        List<ItemRequirement> items = new ArrayList<>();
        if (obj.has("items")) {
            if (!obj.get("items").isJsonArray()) {
                throw new JsonParseException("Quest rewards 'items' must be an array");
            }
            for (JsonElement entry : obj.getAsJsonArray("items")) {
                if (!entry.isJsonObject()) {
                    throw new JsonParseException("Quest reward item must be an object");
                }
                JsonObject itemObj = entry.getAsJsonObject();
                String itemId = requireRl(itemObj, "item", "reward item");
                int count = integer(itemObj, "count", 1, 1, 64, "reward item count");
                items.add(new ItemRequirement(itemId, count));
            }
            if (items.size() > 16) {
                throw new JsonParseException("Quest rewards 'items' cannot exceed 16 entries");
            }
        }
        List<String> flags = parseStringList(obj, "flags", 16, false);
        int familiarity = integer(obj, "familiarity", 0, -100, 100, "reward familiarity");
        int xp = integer(obj, "xp", 0, 0, 10000, "reward xp");
        return new Rewards(List.copyOf(items), List.copyOf(flags), familiarity, xp);
    }

    private static QuestDialogue parseDialogue(JsonElement elem) {
        if (elem == null || elem.isJsonNull()) {
            return new QuestDialogue("", "", "", "", "", "");
        }
        if (!elem.isJsonObject()) {
            throw new JsonParseException("Quest 'dialogue' must be a JSON object");
        }
        JsonObject obj = elem.getAsJsonObject();
        return new QuestDialogue(
                boundedString(obj, "offer", 256),
                boundedString(obj, "accept_choice", 128),
                boundedString(obj, "accepted", 256),
                boundedString(obj, "in_progress", 256),
                boundedString(obj, "complete_choice", 128),
                boundedString(obj, "completed", 256));
    }

    private static List<String> parseStringList(JsonObject obj, String field, int max, boolean requireRl) {
        if (!obj.has(field)) {
            return List.of();
        }
        if (!obj.get(field).isJsonArray()) {
            throw new JsonParseException("Field '" + field + "' must be a JSON array");
        }
        List<String> list = new ArrayList<>();
        for (JsonElement elem : obj.getAsJsonArray(field)) {
            if (!elem.isJsonPrimitive() || !elem.getAsJsonPrimitive().isString()) {
                throw new JsonParseException("Entries in '" + field + "' must be strings");
            }
            String value = elem.getAsString().trim();
            if (value.isEmpty() || value.length() > 128) {
                throw new JsonParseException("Entries in '" + field + "' must be 1..128 chars");
            }
            if (requireRl && ResourceLocation.tryParse(value) == null) {
                throw new JsonParseException("Invalid ResourceLocation in '" + field + "': " + value);
            }
            list.add(value);
        }
        if (list.size() > max) {
            throw new JsonParseException("Field '" + field + "' cannot exceed " + max + " entries");
        }
        return list;
    }

    private static String requireRl(JsonObject obj, String key, String context) {
        String val = string(obj, key, "").trim();
        if (val.isEmpty() || ResourceLocation.tryParse(val) == null) {
            throw new JsonParseException("Missing or invalid ResourceLocation '" + key + "' in " + context);
        }
        return val;
    }

    private static String string(JsonObject obj, String key, String fallback) {
        if (!obj.has(key)) {
            return fallback;
        }
        JsonElement elem = obj.get(key);
        if (!elem.isJsonPrimitive() || !elem.getAsJsonPrimitive().isString()) {
            throw new JsonParseException("Field '" + key + "' must be a string");
        }
        return elem.getAsString();
    }

    private static String boundedString(JsonObject obj, String key, int maxLen) {
        String value = string(obj, key, "");
        if (value.length() > maxLen) {
            throw new JsonParseException("Field '" + key + "' exceeds " + maxLen + " characters");
        }
        return value;
    }

    private static boolean bool(JsonObject obj, String key, boolean fallback) {
        if (!obj.has(key)) {
            return fallback;
        }
        JsonElement elem = obj.get(key);
        if (!elem.isJsonPrimitive() || !elem.getAsJsonPrimitive().isBoolean()) {
            throw new JsonParseException("Field '" + key + "' must be a boolean");
        }
        return elem.getAsBoolean();
    }

    private static int integer(JsonObject obj, String key, int fallback, int min, int max, String context) {
        if (!obj.has(key)) {
            return fallback;
        }
        JsonElement elem = obj.get(key);
        if (!elem.isJsonPrimitive() || !elem.getAsJsonPrimitive().isNumber()) {
            throw new JsonParseException("Field '" + key + "' must be an integer");
        }
        int val = elem.getAsInt();
        if (val < min || val > max) {
            throw new JsonParseException(context + " out of range [" + min + ", " + max + "]: " + val);
        }
        return val;
    }
}
