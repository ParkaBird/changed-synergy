package net.parkabird.changedsynergy.npc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class StoryDatapackTest {
    @Test
    void allBuiltInStoryNpcsParseWithoutDiagnostics() throws Exception {
        Path dir = Path.of("src/main/resources/data/changed_synergy/story_npcs");
        assertTrue(Files.isDirectory(dir), "Built-in story_npcs directory should exist");

        Map<ResourceLocation, JsonElement> files = new LinkedHashMap<>();
        try (var stream = Files.list(dir)) {
            for (Path file : stream.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                String stem = file.getFileName().toString().replaceFirst("\\.json$", "");
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath("changed_synergy", stem);
                try (var reader = new InputStreamReader(Files.newInputStream(file), StandardCharsets.UTF_8)) {
                    files.put(id, JsonParser.parseReader(reader));
                }
            }
        }

        List<DatapackStoryDiagnostics.Entry> diagnostics = new ArrayList<>();
        Map<String, NpcDefinitions.Profile> loaded = NpcDefinitions.parseAll(files, diagnostics);
        assertEquals(files.size(), loaded.size());
        assertEquals(List.of(), diagnostics, "Built-in NPC files produced unexpected diagnostics: " + diagnostics);
    }

    @Test
    void supportsIssue19ShorthandNpcAndQuestSchema() {
        String npcJson = """
                {
                  "id": "adapted:facility_technician",
                  "name": "Facility Technician",
                  "species": "changed:gas_wolf_male",
                  "background_color": "#384E5C",
                  "foreground_color": "#9BE2FF",
                  "shared_progress": true,
                  "dialogue": {
                    "greeting": "Welcome to the facility."
                  },
                  "quests": [
                    "adapted:restore_auxiliary_power"
                  ]
                }
                """;
        String questJson = """
                {
                  "id": "adapted:restore_auxiliary_power",
                  "title": "Restore Auxiliary Power",
                  "description": "Bring 4 Redstone Blocks back to the technician.",
                  "objectives": [
                    { "type": "collect_item", "item": "minecraft:redstone_block", "count": 4 },
                    { "type": "has_flag", "flag": "adapted:breaker_found" },
                    { "type": "talk_to_npc", "npc": "adapted:facility_technician" },
                    { "type": "advancement", "advancement": "minecraft:story/root" },
                    { "type": "dimension", "dimension": "minecraft:overworld" }
                  ],
                  "rewards": {
                    "items": [{ "item": "minecraft:emerald", "count": 3 }],
                    "flags": ["adapted:power_restored"],
                    "familiarity": 15,
                    "xp": 40
                  }
                }
                """;

        List<DatapackStoryDiagnostics.Entry> npcDiag = new ArrayList<>();
        Map<String, NpcDefinitions.Profile> npcs = NpcDefinitions.parseAll(
                Map.of(ResourceLocation.parse("adapted:tech_file"), JsonParser.parseString(npcJson)),
                npcDiag);
        assertEquals(List.of(), npcDiag);
        NpcDefinitions.Profile profile = npcs.get("adapted:facility_technician");
        assertNotNull(profile);
        assertEquals("Facility Technician", profile.name());
        assertEquals(0x384E5C, profile.backgroundColor());
        assertEquals(0x9BE2FF, profile.foregroundColor());
        assertTrue(profile.sharedProgress());
        assertEquals(List.of("adapted:restore_auxiliary_power"), profile.quests());
        assertTrue(profile.nodes().containsKey("root"));
        assertEquals("Welcome to the facility.", profile.nodes().get("root").lines().get(0).parts().get(0).text());
        assertEquals("close", profile.nodes().get("root").choices().get(0).effect());

        List<DatapackStoryDiagnostics.Entry> questDiag = new ArrayList<>();
        Map<String, StoryQuestDefinitions.Quest> quests = StoryQuestDefinitions.parseAll(
                Map.of(ResourceLocation.parse("adapted:restore_auxiliary_power"), JsonParser.parseString(questJson)),
                questDiag);
        assertEquals(List.of(), questDiag);
        StoryQuestDefinitions.Quest quest = quests.get("adapted:restore_auxiliary_power");
        assertNotNull(quest);
        assertEquals(5, quest.objectives().size());
        assertEquals(15, quest.rewards().familiarity());
        assertEquals(40, quest.rewards().xp());
        assertEquals(List.of("adapted:power_restored"), quest.rewards().flags());
    }

    @Test
    void validatesExpandedConditionsEffectsGracefulErrorsAndDuplicateIds() {
        assertTrue(NpcDefinitions.validCondition("flag:power_on"));
        assertTrue(NpcDefinitions.validCondition("!flag:power_on"));
        assertTrue(NpcDefinitions.validCondition("quest_available:adapted:restore_auxiliary_power"));
        assertTrue(NpcDefinitions.validCondition("quest_active:adapted:restore_auxiliary_power"));
        assertTrue(NpcDefinitions.validCondition("quest_ready:adapted:restore_auxiliary_power"));
        assertTrue(NpcDefinitions.validCondition("quest_completed:adapted:restore_auxiliary_power"));
        assertTrue(NpcDefinitions.validCondition("has_item:minecraft:iron_ingot:4"));
        assertTrue(NpcDefinitions.validCondition("advancement:minecraft:story/root"));
        assertFalse(NpcDefinitions.validCondition("has_item:minecraft:iron_ingot:99999"));

        assertTrue(NpcDefinitions.validEffect("set_flag:power_on"));
        assertTrue(NpcDefinitions.validEffect("clear_flag:power_on"));
        assertTrue(NpcDefinitions.validEffect("start_quest:adapted:restore_auxiliary_power"));
        assertTrue(NpcDefinitions.validEffect("complete_quest:adapted:restore_auxiliary_power"));
        assertTrue(NpcDefinitions.validEffect("give_item:minecraft:apple:5"));
        assertTrue(NpcDefinitions.validEffect("take_item:minecraft:emerald"));
        assertFalse(NpcDefinitions.validEffect("give_item:minecraft:apple:999"));

        Map<ResourceLocation, JsonElement> mixed = new LinkedHashMap<>();
        mixed.put(ResourceLocation.parse("a:good_npc"), JsonParser.parseString("""
                { "id": "pack:shared_id", "dialogue": { "greeting": "First" } }
                """));
        mixed.put(ResourceLocation.parse("b:dup_npc"), JsonParser.parseString("""
                { "id": "pack:shared_id", "dialogue": { "greeting": "Second" } }
                """));
        mixed.put(ResourceLocation.parse("c:bad_missing_next"), JsonParser.parseString("""
                {
                  "nodes": {
                    "root": {
                      "lines": ["Hi"],
                      "choices": [{ "id": "go", "text": "Go", "next": "does_not_exist" }]
                    }
                  }
                }
                """));
        mixed.put(ResourceLocation.parse("d:bad_color"), JsonParser.parseString("""
                { "background_color": "#ZZZZZZ", "dialogue": { "greeting": "Hi" } }
                """));

        List<DatapackStoryDiagnostics.Entry> diag = new ArrayList<>();
        Map<String, NpcDefinitions.Profile> loaded = NpcDefinitions.parseAll(mixed, diag);
        assertEquals(1, loaded.size());
        assertEquals("Second", loaded.get("pack:shared_id").nodes().get("root").lines().get(0).parts().get(0).text());
        assertEquals(3, diag.size());
        assertEquals(1, diag.stream().filter(d -> d.severity() == DatapackStoryDiagnostics.Severity.WARN).count());
        assertEquals(2, diag.stream().filter(d -> d.severity() == DatapackStoryDiagnostics.Severity.ERROR).count());
    }

    @Test
    void validatesStoryCluesAndPersistsPlayerQuestsInStoryNpcData() {
        Map<ResourceLocation, JsonElement> clueFiles = new LinkedHashMap<>();
        clueFiles.put(ResourceLocation.parse("adapted:valid_clue"), JsonParser.parseString("""
                {
                  "keywords": ["Auxiliary Reactor"],
                  "items": ["minecraft:compass"],
                  "toast": "Clue discovered!"
                }
                """));
        clueFiles.put(ResourceLocation.parse("adapted:empty_clue"), JsonParser.parseString("""
                {
                  "keywords": [],
                  "items": []
                }
                """));

        List<DatapackStoryDiagnostics.Entry> clueDiag = new ArrayList<>();
        Map<String, StoryClueDefinitions.ClueDef> clues = StoryClueDefinitions.parseAll(clueFiles, clueDiag);
        assertEquals(1, clues.size());
        assertNotNull(clues.get("adapted:valid_clue"));
        assertNull(clues.get("adapted:empty_clue"));
        assertEquals(List.of("auxiliary reactor"), clues.get("adapted:valid_clue").keywords());
        assertEquals(1, clueDiag.size());
        assertEquals(DatapackStoryDiagnostics.Severity.ERROR, clueDiag.get(0).severity());

        UUID playerId = UUID.randomUUID();
        StoryNpcData original = new StoryNpcData();
        original.clues.computeIfAbsent(playerId, id -> new java.util.HashSet<>(Set.of("adapted:valid_clue")));
        original.questState(playerId).active().add("adapted:restore_auxiliary_power");
        original.questState(playerId).completed().add("adapted:intro");

        CompoundTag saved = original.save(new CompoundTag());
        StoryNpcData reloaded = StoryNpcData.load(saved);
        assertTrue(reloaded.clues.get(playerId).contains("adapted:valid_clue"));
        assertTrue(reloaded.questState(playerId).active().contains("adapted:restore_auxiliary_power"));
        assertTrue(reloaded.questState(playerId).completed().contains("adapted:intro"));
    }
}
