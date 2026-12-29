package net.parkabird.changedsynergy.npc;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ai.CreaturePersonality;

/**
 * Safe, locked-down declarative NPC & dialogue graph definitions loaded from
 * {@code data/<namespace>/story_npcs/*.json}.
 * Supports full Synergy conversation graphs as well as compact datapack shorthand.
 */
@Mod.EventBusSubscriber(modid = "changed_synergy")
public final class NpcDefinitions extends SimpleJsonResourceReloadListener {
    public record Part(String text, String effect, int pause, String emotion, float speed, float intensity, boolean beat) {
    }

    public record Line(String channel, String condition, List<Part> parts) {
    }

    public record Choice(String id, String text, String next, String condition, String effect, List<String> requires) {
    }

    public record Node(List<Line> lines, List<Choice> choices) {
    }

    public record Profile(
            String id,
            String name,
            String template,
            String species,
            String trait,
            boolean chief,
            boolean dialogue,
            boolean sharedProgress,
            int backgroundColor,
            int foregroundColor,
            List<String> equipment,
            List<String> quests,
            Map<String, Node> nodes) {
    }

    private static volatile Map<String, Profile> profiles = Map.of();

    private static final Set<String> CONDITIONS = Set.of(
            "always", "chief", "can_join", "cannot_join", "member",
            "can_reversible", "can_permanent", "understands", "stranger",
            "human", "transformed", "day", "night_human", "night_transformed",
            "stiger", "spidtaur", "other_transformed",
            "human_join", "transformed_join", "hardcore", "not_hardcore",
            "high_familiarity", "low_familiarity",
            "high_familiarity_human", "low_familiarity_human",
            "high_familiarity_not_hardcore", "low_familiarity_not_hardcore",
            "x112_can_borrow", "x112_can_reverse", "x112_can_share",
            "crimson_can_borrow", "crimson_can_reverse",
            "stiger_has_order", "stiger_can_deliver",
            "stiger_has_earned_outfits", "stiger_no_earned_outfits");

    private static final Set<String> EFFECTS = Set.of(
            "none", "close", "join", "reversible", "permanent", "leave", "reverse_rite",
            "stiger_fatal_absorb", "stiger_fatal_absorb_pitfall_reward",
            "stiger_player_control_absorb", "stiger_friendly_takeover",
            "x112_borrow", "x112_reverse", "x112_share",
            "crimson_borrow", "crimson_reverse",
            "nether_forced_suit", "nether_punitive_takeover",
            "stiger_hug", "stiger_willing_tf",
            "stiger_select_order", "stiger_accept_order", "stiger_deliver_order");

    private NpcDefinitions() {
        super(new Gson(), "story_npcs");
    }

    @SubscribeEvent
    public static void reload(AddReloadListenerEvent event) {
        event.addListener(new NpcDefinitions());
    }

    public static Profile get(String id) {
        return id == null ? null : profiles.get(id);
    }

    public static Collection<Profile> all() {
        return profiles.values();
    }

    public static Set<String> ids() {
        return profiles.keySet();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<DatapackStoryDiagnostics.Entry> diagnostics = new ArrayList<>();
        Map<String, Profile> parsed = parseAll(files, diagnostics);
        profiles = Map.copyOf(parsed);
        DatapackStoryDiagnostics.replaceCategory("story_npcs", diagnostics, profiles.size());
    }

    public static Map<String, Profile> parseAll(
            Map<ResourceLocation, JsonElement> files,
            List<DatapackStoryDiagnostics.Entry> diagnostics) {
        Map<String, Profile> loaded = new LinkedHashMap<>();
        Map<String, String> sourceById = new LinkedHashMap<>();
        List<Map.Entry<ResourceLocation, JsonElement>> sorted = new ArrayList<>(files.entrySet());
        sorted.sort(Comparator.comparing(e -> e.getKey().toString()));

        for (Map.Entry<ResourceLocation, JsonElement> file : sorted) {
            String source = file.getKey().toString();
            try {
                Profile profile = parseOne(file.getKey(), file.getValue());
                String previous = sourceById.put(profile.id(), source);
                if (previous != null && diagnostics != null) {
                    diagnostics.add(new DatapackStoryDiagnostics.Entry(
                            "story_npcs",
                            source,
                            DatapackStoryDiagnostics.Severity.WARN,
                            "Duplicate NPC profile id '" + profile.id() + "' overrides earlier definition from " + previous));
                }
                loaded.put(profile.id(), profile);
            } catch (Exception ex) {
                if (diagnostics != null) {
                    diagnostics.add(new DatapackStoryDiagnostics.Entry(
                            "story_npcs",
                            source,
                            DatapackStoryDiagnostics.Severity.ERROR,
                            ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage()));
                }
            }
        }
        return loaded;
    }

    private static Profile parseOne(ResourceLocation fileId, JsonElement rootElement) {
        if (rootElement == null || !rootElement.isJsonObject()) {
            throw new JsonParseException("NPC definition root must be a JSON object");
        }
        JsonObject json = rootElement.getAsJsonObject();

        String id = string(json, "id", fileId.toString()).trim();
        if (id.isEmpty() || ResourceLocation.tryParse(id) == null) {
            throw new JsonParseException("Invalid NPC id (expected namespace:path): " + id);
        }

        String name = string(json, "name", "");
        if (name.length() > 128) {
            throw new JsonParseException("NPC 'name' exceeds 128 characters");
        }

        String template = string(json, "template", "");
        String species = string(json, "species", "").trim();
        if (!species.isEmpty() && ResourceLocation.tryParse(species) == null) {
            throw new JsonParseException("Invalid 'species' ResourceLocation: " + species);
        }

        String trait = string(json, "trait", "CURIOUS").trim().toUpperCase(Locale.ROOT);
        CreaturePersonality.Trait.valueOf(trait);

        boolean chief = bool(json, "chief", false);
        boolean sharedProgress = bool(json, "shared_progress", false);
        int bgColor = parseColor(json, "background_color");
        int fgColor = parseColor(json, "foreground_color");

        List<String> equipment = parseRlList(json, "equipment", 16);
        List<String> quests = parseRlList(json, "quests", 32);

        boolean dialogueEnabled;
        Map<String, Node> nodes = new LinkedHashMap<>();
        boolean hasNodes = json.has("nodes");
        boolean hasDialogueObject = json.has("dialogue") && json.get("dialogue").isJsonObject();
        boolean hasDialogueBool = json.has("dialogue")
                && json.get("dialogue").isJsonPrimitive()
                && json.get("dialogue").getAsJsonPrimitive().isBoolean();

        if (json.has("dialogue") && !hasDialogueBool && !hasDialogueObject) {
            throw new JsonParseException("'dialogue' must be either a boolean or a shorthand dialogue object");
        }

        if (hasNodes) {
            if (!json.get("nodes").isJsonObject()) {
                throw new JsonParseException("'nodes' must be a JSON object");
            }
            dialogueEnabled = !hasDialogueBool || json.get("dialogue").getAsBoolean();
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("nodes").entrySet()) {
                if (!entry.getValue().isJsonObject()) {
                    throw new JsonParseException("Node '" + entry.getKey() + "' must be a JSON object");
                }
                nodes.put(entry.getKey(), parseNode(entry.getKey(), entry.getValue().getAsJsonObject()));
            }
        } else if (hasDialogueObject) {
            dialogueEnabled = true;
            JsonObject dlg = json.getAsJsonObject("dialogue");
            for (Map.Entry<String, JsonElement> entry : dlg.entrySet()) {
                String rawKey = entry.getKey();
                String nodeKey = rawKey.equals("greeting") && !dlg.has("root") ? "root" : rawKey;
                nodes.put(nodeKey, parseShorthandDialogueNode(nodeKey, entry.getValue()));
            }
        } else {
            dialogueEnabled = hasDialogueBool && json.get("dialogue").getAsBoolean();
        }

        if (dialogueEnabled && !nodes.containsKey("root")) {
            throw new JsonParseException("Dialogue-enabled NPC must define a 'root' node (or shorthand 'greeting')");
        }
        if (!dialogueEnabled && !nodes.isEmpty()) {
            throw new JsonParseException("Dialogue is disabled ('dialogue': false) so 'nodes' must be empty");
        }
        if (nodes.size() > 128) {
            throw new JsonParseException("NPC cannot have more than 128 dialogue nodes");
        }

        for (Map.Entry<String, Node> nodeEntry : nodes.entrySet()) {
            for (Choice c : nodeEntry.getValue().choices()) {
                if (!nodes.containsKey(c.next())) {
                    throw new JsonParseException("Node '" + nodeEntry.getKey() + "' choice '" + c.id() + "' points to missing node: " + c.next());
                }
                for (String req : c.requires()) {
                    if (!nodes.containsKey(req)) {
                        throw new JsonParseException("Node '" + nodeEntry.getKey() + "' choice '" + c.id() + "' requires missing node: " + req);
                    }
                }
            }
        }

        return new Profile(
                id,
                name,
                template,
                species,
                trait,
                chief,
                dialogueEnabled,
                sharedProgress,
                bgColor,
                fgColor,
                List.copyOf(equipment),
                List.copyOf(quests),
                Map.copyOf(nodes));
    }

    private static Node parseShorthandDialogueNode(String nodeKey, JsonElement elem) {
        if (elem.isJsonObject()) {
            return parseNode(nodeKey, elem.getAsJsonObject());
        }
        List<Line> lines = new ArrayList<>();
        if (elem.isJsonPrimitive() && elem.getAsJsonPrimitive().isString()) {
            lines.add(simpleSpokenLine(elem.getAsString()));
        } else if (elem.isJsonArray()) {
            for (JsonElement item : elem.getAsJsonArray()) {
                lines.add(parseLine(nodeKey, item));
            }
        } else {
            throw new JsonParseException("Shorthand dialogue entry '" + nodeKey + "' must be a string, array, or node object");
        }
        if (lines.isEmpty() || lines.size() > 32) {
            throw new JsonParseException("Node '" + nodeKey + "' lines count out of range 1..32");
        }
        return new Node(List.copyOf(lines), List.of(defaultCloseChoice()));
    }

    private static Node parseNode(String nodeKey, JsonObject object) {
        if (!object.has("lines") || !object.get("lines").isJsonArray()) {
            throw new JsonParseException("Node '" + nodeKey + "' must contain a 'lines' array");
        }
        List<Line> lines = new ArrayList<>();
        for (JsonElement value : object.getAsJsonArray("lines")) {
            lines.add(parseLine(nodeKey, value));
        }
        if (lines.isEmpty() || lines.size() > 32) {
            throw new JsonParseException("Node '" + nodeKey + "' must contain 1..32 lines");
        }

        List<Choice> choices = new ArrayList<>();
        if (!object.has("choices")) {
            choices.add(defaultCloseChoice());
        } else {
            if (!object.get("choices").isJsonArray()) {
                throw new JsonParseException("Node '" + nodeKey + "' 'choices' must be an array");
            }
            Set<String> ids = new HashSet<>();
            for (JsonElement value : object.getAsJsonArray("choices")) {
                if (!value.isJsonObject()) {
                    throw new JsonParseException("Node '" + nodeKey + "' choice must be a JSON object");
                }
                JsonObject c = value.getAsJsonObject();
                String condition = string(c, "condition", "always");
                String effect = string(c, "effect", "none");
                String choiceId = string(c, "id", "").trim();
                if (choiceId.isBlank() || choiceId.length() > 64 || !ids.add(choiceId)) {
                    throw new JsonParseException("Node '" + nodeKey + "' has invalid or duplicate choice id: " + choiceId);
                }
                if (!validCondition(condition)) {
                    throw new JsonParseException("Node '" + nodeKey + "' choice '" + choiceId + "' has unknown condition: " + condition);
                }
                if (!validEffect(effect)) {
                    throw new JsonParseException("Node '" + nodeKey + "' choice '" + choiceId + "' has unknown effect: " + effect);
                }
                List<String> requires = new ArrayList<>();
                if (c.has("requires")) {
                    if (!c.get("requires").isJsonArray()) {
                        throw new JsonParseException("Choice '" + choiceId + "' 'requires' must be an array");
                    }
                    for (JsonElement req : c.getAsJsonArray("requires")) {
                        requires.add(req.getAsString());
                    }
                    if (requires.size() > 16) {
                        throw new JsonParseException("Choice '" + choiceId + "' has too many prerequisites (>16)");
                    }
                }
                choices.add(new Choice(
                        choiceId,
                        string(c, "text", ""),
                        string(c, "next", "root"),
                        condition,
                        effect,
                        List.copyOf(requires)));
            }
            if (choices.isEmpty() || choices.size() > 12) {
                throw new JsonParseException("Node '" + nodeKey + "' must contain 1..12 choices");
            }
        }
        return new Node(List.copyOf(lines), List.copyOf(choices));
    }

    private static Line parseLine(String nodeKey, JsonElement elem) {
        if (elem.isJsonPrimitive() && elem.getAsJsonPrimitive().isString()) {
            return simpleSpokenLine(elem.getAsString());
        }
        if (!elem.isJsonObject()) {
            throw new JsonParseException("Node '" + nodeKey + "' line must be a string or JSON object");
        }
        JsonObject line = elem.getAsJsonObject();
        List<Part> parts = new ArrayList<>();
        if (line.has("parts")) {
            if (!line.get("parts").isJsonArray()) {
                throw new JsonParseException("Node '" + nodeKey + "' line 'parts' must be an array");
            }
            for (JsonElement p : line.getAsJsonArray("parts")) {
                if (p.isJsonPrimitive() && p.getAsJsonPrimitive().isString()) {
                    parts.add(new Part(p.getAsString(), "auto", 0, "neutral", 1.0F, 1.0F, false));
                } else if (p.isJsonObject()) {
                    JsonObject part = p.getAsJsonObject();
                    String effect = string(part, "effect", "auto");
                    String emotion = string(part, "emotion", "neutral");
                    if (!NpcTextStyle.supportsEffect(effect) || !NpcTextStyle.supportsEmotion(emotion)) {
                        throw new JsonParseException("Unknown text style " + effect + "/" + emotion + " in node '" + nodeKey + "'");
                    }
                    int pause = part.has("pause") ? part.get("pause").getAsInt() : 0;
                    if (pause < 0 || pause > 2000) {
                        throw new JsonParseException("Invalid pause " + pause + " in node '" + nodeKey + "'");
                    }
                    float speed = part.has("speed") ? part.get("speed").getAsFloat() : 1.0F;
                    float intensity = part.has("intensity") ? part.get("intensity").getAsFloat() : 1.0F;
                    if (!Float.isFinite(speed) || speed < 0.25F || speed > 3.0F
                            || !Float.isFinite(intensity) || intensity < 0.0F || intensity > 2.0F) {
                        throw new JsonParseException("Invalid text speed or intensity in node '" + nodeKey + "'");
                    }
                    parts.add(new Part(
                            string(part, "text", ""),
                            effect,
                            pause,
                            emotion,
                            speed,
                            intensity,
                            part.has("beat") && part.get("beat").getAsBoolean()));
                } else {
                    throw new JsonParseException("Node '" + nodeKey + "' line part must be a string or object");
                }
            }
        } else if (line.has("text")) {
            parts.add(new Part(string(line, "text", ""), "auto", 0, "neutral", 1.0F, 1.0F, false));
        }

        String channel = string(line, "channel", "spoken");
        String condition = string(line, "condition", "always");
        if (!Set.of("spoken", "mental").contains(channel)) {
            throw new JsonParseException("Invalid line channel '" + channel + "' in node '" + nodeKey + "'");
        }
        if (!validCondition(condition)) {
            throw new JsonParseException("Unknown line condition '" + condition + "' in node '" + nodeKey + "'");
        }
        if (parts.isEmpty() || parts.size() > 32) {
            throw new JsonParseException("Line parts out of range 1..32 in node '" + nodeKey + "'");
        }
        return new Line(channel, condition, List.copyOf(parts));
    }

    private static Line simpleSpokenLine(String text) {
        return new Line("spoken", "always", List.of(
                new Part(text, "auto", 0, "neutral", 1.0F, 1.0F, false)));
    }

    private static Choice defaultCloseChoice() {
        return new Choice("leave", "npc.changed_synergy.choice.leave", "root", "always", "close", List.of());
    }

    public static boolean validCondition(String c) {
        if (c == null || c.isEmpty()) {
            return false;
        }
        if (CONDITIONS.contains(c)) {
            return true;
        }
        if (c.startsWith("clue:") && c.length() > 5) {
            return true;
        }
        if (c.startsWith("!clue:") && c.length() > 6) {
            return true;
        }
        if (c.startsWith("flag:") && c.length() > 5) {
            return true;
        }
        if (c.startsWith("!flag:") && c.length() > 6) {
            return true;
        }
        if (c.startsWith("quest_available:") && ResourceLocation.tryParse(c.substring(16)) != null) {
            return true;
        }
        if (c.startsWith("quest_active:") && ResourceLocation.tryParse(c.substring(13)) != null) {
            return true;
        }
        if (c.startsWith("quest_ready:") && ResourceLocation.tryParse(c.substring(12)) != null) {
            return true;
        }
        if (c.startsWith("quest_completed:") && ResourceLocation.tryParse(c.substring(16)) != null) {
            return true;
        }
        if (c.startsWith("advancement:") && ResourceLocation.tryParse(c.substring(12)) != null) {
            return true;
        }
        if (c.startsWith("has_item:")) {
            return parseItemAndCount(c.substring(9), 2304) != null;
        }
        if (c.startsWith("stiger_earned:")) {
            return StigerTailorService.order(c.substring("stiger_earned:".length())) != null;
        }
        if (c.startsWith("met:") && ResourceLocation.tryParse(c.substring(4)) != null) {
            return true;
        }
        return false;
    }

    public static boolean validEffect(String e) {
        if (e == null || e.isEmpty()) {
            return false;
        }
        if (EFFECTS.contains(e)) {
            return true;
        }
        if (e.startsWith("set_flag:") && e.length() > 9 && e.length() <= 137) {
            return true;
        }
        if (e.startsWith("clear_flag:") && e.length() > 11 && e.length() <= 139) {
            return true;
        }
        if (e.startsWith("start_quest:") && ResourceLocation.tryParse(e.substring(12)) != null) {
            return true;
        }
        if (e.startsWith("complete_quest:") && ResourceLocation.tryParse(e.substring(15)) != null) {
            return true;
        }
        if (e.startsWith("give_item:")) {
            return parseItemAndCount(e.substring(10), 64) != null;
        }
        if (e.startsWith("take_item:")) {
            return parseItemAndCount(e.substring(10), 64) != null;
        }
        return false;
    }

    public record ItemAmount(String itemId, int count) {
    }

    public static ItemAmount parseItemAndCount(String spec, int maxCount) {
        if (spec == null || spec.isEmpty()) {
            return null;
        }
        int lastColon = spec.lastIndexOf(':');
        int firstColon = spec.indexOf(':');
        // Distinguish "namespace:path" from "namespace:path:count" (or "item:count").
        if (lastColon > firstColon) {
            String maybeCount = spec.substring(lastColon + 1);
            try {
                int count = Integer.parseInt(maybeCount);
                String item = spec.substring(0, lastColon);
                if (count >= 1 && count <= maxCount && ResourceLocation.tryParse(item) != null) {
                    return new ItemAmount(item, count);
                }
                return null;
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return ResourceLocation.tryParse(spec) != null ? new ItemAmount(spec, 1) : null;
    }

    private static List<String> parseRlList(JsonObject json, String key, int maxEntries) {
        if (!json.has(key)) {
            return List.of();
        }
        if (!json.get(key).isJsonArray()) {
            throw new JsonParseException("'" + key + "' must be a JSON array");
        }
        List<String> list = new ArrayList<>();
        for (JsonElement elem : json.getAsJsonArray(key)) {
            if (!elem.isJsonPrimitive() || !elem.getAsJsonPrimitive().isString()) {
                throw new JsonParseException("Entries in '" + key + "' must be strings");
            }
            String val = elem.getAsString().trim();
            if (val.isEmpty() || ResourceLocation.tryParse(val) == null) {
                throw new JsonParseException("Invalid ResourceLocation in '" + key + "': " + val);
            }
            list.add(val);
        }
        if (list.size() > maxEntries) {
            throw new JsonParseException("'" + key + "' cannot exceed " + maxEntries + " entries");
        }
        return list;
    }

    private static int parseColor(JsonObject json, String key) {
        if (!json.has(key)) {
            return -1;
        }
        JsonElement elem = json.get(key);
        if (!elem.isJsonPrimitive()) {
            throw new JsonParseException("Color '" + key + "' must be an integer or hex string");
        }
        JsonPrimitive prim = elem.getAsJsonPrimitive();
        int value;
        if (prim.isNumber()) {
            value = prim.getAsInt();
        } else if (prim.isString()) {
            String raw = prim.getAsString().trim();
            if (raw.startsWith("#")) {
                raw = raw.substring(1);
            } else if (raw.startsWith("0x") || raw.startsWith("0X")) {
                raw = raw.substring(2);
            }
            try {
                value = Integer.parseInt(raw, 16);
            } catch (NumberFormatException ex) {
                throw new JsonParseException("Invalid hex color '" + key + "': " + prim.getAsString());
            }
        } else {
            throw new JsonParseException("Color '" + key + "' must be an integer or hex string");
        }
        if (value < 0 || value > 0xFFFFFF) {
            throw new JsonParseException("Color '" + key + "' out of 24-bit RGB range: " + value);
        }
        return value;
    }

    private static String string(JsonObject object, String name, String fallback) {
        if (!object.has(name)) {
            return fallback;
        }
        JsonElement elem = object.get(name);
        if (!elem.isJsonPrimitive() || !elem.getAsJsonPrimitive().isString()) {
            throw new JsonParseException("Field '" + name + "' must be a string");
        }
        return elem.getAsString();
    }

    private static boolean bool(JsonObject object, String name, boolean fallback) {
        if (!object.has(name)) {
            return fallback;
        }
        JsonElement elem = object.get(name);
        if (!elem.isJsonPrimitive() || !elem.getAsJsonPrimitive().isBoolean()) {
            throw new JsonParseException("Field '" + name + "' must be a boolean");
        }
        return elem.getAsBoolean();
    }
}
