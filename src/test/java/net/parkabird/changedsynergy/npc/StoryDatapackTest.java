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
    void loanMustStillMatchWhenTheReleaseHoldCompletes() {
        var saved = new CompoundTag();
        String form = "changed_synergy:form_latex_jerboa";
        assertFalse(NpcRites.matchesLoan(saved, "", false, "camp:here"));
        saved.putString("ReversibleForm", form);
        assertTrue(NpcRites.matchesLoan(saved, form, false, "camp:here")); // legacy
        saved.putString("ReversibleSource", "camp:here");
        assertTrue(NpcRites.matchesLoan(saved, form, false, "camp:here"));
        assertFalse(NpcRites.matchesLoan(saved, form, true, "camp:here"));
        assertFalse(NpcRites.matchesLoan(saved, "other", false, "camp:here"));
        assertFalse(NpcRites.matchesLoan(saved, form, false, "camp:elsewhere"));
        assertFalse(NpcRites.matchesLoan(saved, form, false, "npc:x112"));
    }

    @Test
    void relocationHasOneSitePerStandaloneCharacterAndNoCampChiefs() throws Exception {
        var expected = Map.of(
                "stiger_tailor", RelocationSite.TAILOR, "lab_researcher", RelocationSite.RESEARCHER,
                "area_zero_x112", RelocationSite.SUBJECT, "inverted_crib_resident", RelocationSite.HERMIT,
                "crimson_abode_resident", RelocationSite.HOSTESS);
        var directory = Path.of("src/main/resources/data/changed_synergy/story_npcs");
        for (var entry : expected.entrySet()) {
            var json = JsonParser.parseString(Files.readString(directory.resolve(entry.getKey() + ".json"))).getAsJsonObject();
            assertFalse(json.get("chief").getAsBoolean());
            assertEquals(entry.getValue(), RelocationSite.forProfile("changed_synergy:" + entry.getKey()));
        }
        try (var files = Files.list(directory)) {
            for (var file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                if (JsonParser.parseString(Files.readString(file)).getAsJsonObject().get("chief").getAsBoolean())
                    assertNull(RelocationSite.forProfile("changed_synergy:" + file.getFileName().toString().replace(".json", "")));
            }
        }
        assertNull(RelocationSite.forProfile("custom:lab_researcher"));
        for (String language : List.of("en_us", "zh_cn", "ru_ru")) {
            var file = Path.of("src/main/resources/assets/changed_synergy/lang", language + ".json");
            var text = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            for (String role : expected.keySet()) {
                for (String suffix : List.of(".title", ".move_hint")) {
                    String key = "npc.changed_synergy." + role + suffix;
                    assertTrue(text.has(key) && !text.get(key).getAsString().isBlank(), language + " " + key);
                }
            }
        }
    }

    @Test
    void relocationIndexRestoresBothEscortsAndWorkshopsUnderTheirOriginalKeys() {
        var data = new StoryNpcData();
        for (String key : List.of("home", "following", "workshop")) {
            var record = new CompoundTag();
            record.putString("Key", key);
            record.putString("Profile", switch (key) {
                case "following" -> AreaZeroSubject.ID;
                case "workshop" -> StigerTailorService.PROFILE_ID;
                default -> NetherEncounterService.WARPED_RESIDENT_ID;
            });
            record.putString("Dimension", "minecraft:overworld");
            if (!key.equals("home")) record.putUUID("Host", UUID.randomUUID());
            data.records.put(key, record);
        }
        data.records.get("following").putBoolean("Moving", true);
        var workshop = data.records.get("workshop");
        workshop.putUUID("Host", data.records.get("following").getUUID("Host"));
        var home = new CompoundTag();
        home.putString("Dimension", "minecraft:overworld");
        home.putDouble("HomeX", -12.5);
        workshop.put("OriginalHome", home);
        workshop.putString("Dimension", "minecraft:the_nether");

        var restored = StoryNpcData.load(data.save(new CompoundTag()));
        assertEquals(Set.of("following", "workshop"), restored.relocations);
        assertEquals(data.records, restored.records);
        assertTrue(restored.notifiedVisitors.isEmpty());
    }

    @Test
    void recoveryOnlyAdoptsUnclaimedTemplatesAndRejectsLateActors() {
        var record = new CompoundTag();
        var actor = UUID.randomUUID();
        assertTrue(StoryNpcData.matchesActor(record, 3, actor));
        record.putUUID("Actor", actor);
        record.putInt("Generation", 3);
        assertTrue(StoryNpcData.matchesActor(record, 3, actor));
        assertFalse(StoryNpcData.matchesActor(record, 3, UUID.randomUUID()));
        assertFalse(StoryNpcData.matchesActor(record, 2, actor));
        record.remove("Actor");
        assertFalse(StoryNpcData.matchesActor(record, 2, actor));
    }

    @Test
    void subjectMigrationKeepsCurrentProgressInEitherSaveOrder() {
        var resident = new CompoundTag();
        resident.putString("Template", "area_zero");
        resident.putBoolean("Resolved", true);
        resident.putDouble("HomeX", 53.844094);
        var forge = new CompoundTag();
        forge.put("ChangedSynergyStructureResident", resident);
        var snapshot = new CompoundTag();
        snapshot.put("ForgeData", forge);
        var legacy = new CompoundTag();
        legacy.put("Snapshot", snapshot);
        legacy.putString("Key", "resident:changed:custom_latex#old");
        legacy.putString("Dimension", "minecraft:overworld");

        var current = legacy.copy();
        AreaZeroSubject.upgradeRecord(current);
        assertEquals(AreaZeroSubject.ID + "@minecraft:overworld:" + new net.minecraft.core.BlockPos(3, 0, 0).asLong(),
                current.getString("Key"));
        current.putBoolean("ContainmentUnlocked", true);
        for (var order : List.of(List.of(current, legacy), List.of(legacy, current))) {
            var records = new net.minecraft.nbt.ListTag();
            records.addAll(order);
            var root = new CompoundTag();
            root.put("Records", records);
            var data = StoryNpcData.load(root);
            assertTrue(data.isDirty());
            assertEquals(Map.of(current.getString("Key"), current), data.records);
            var reload = StoryNpcData.load(data.save(new CompoundTag()));
            assertFalse(reload.isDirty());
            assertEquals(data.records, reload.records);
        }
    }

    @Test
    void paymentCombinesAliasesOnlyWhenItemsAreConsumed() {
        String json = """
                {"title":"Delivery", "consume_items":%s, "objectives":[
                    {"type":"collect_item","item":"apple","count":2},
                    {"type":"has_flag","flag":"seen"},
                    {"type":"collect_item","item":"minecraft:apple","count":3}
                ]}
                """;
        var id = ResourceLocation.parse("test:delivery");
        for (boolean pay : List.of(true, false)) {
            var diagnostics = new ArrayList<DatapackStoryDiagnostics.Entry>();
            var quest = StoryQuestDefinitions.parseAll(Map.of(id,
                    JsonParser.parseString(json.formatted(pay))), diagnostics).get(id.toString());
            assertEquals(List.of(), diagnostics);
            assertEquals(pay ? 2 : 3, quest.objectives().size());
            assertEquals(pay ? 5 : 2, quest.objectives().get(0).count());
            assertEquals("has_flag", quest.objectives().get(1).type());
        }
    }

    @Test
    void choiceIdsFitTheActionPacketAndDoNotShadowControls() {
        assertEquals("continue", NpcConversations.wireId("continue", 0));
        assertEquals("#1", NpcConversations.wireId("quest_open_complete:" + "a".repeat(64), 1));
        assertEquals("#2", NpcConversations.wireId("#1", 2));
        assertEquals("#3", NpcConversations.wireId("cancel", 3));
        assertEquals("#4", NpcConversations.wireId("advance", 4));
    }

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
        var ranger = loaded.get("changed_synergy:canopy_village_chief");
        assertNotNull(ranger);
        assertTrue(ranger.chief());
        assertEquals("canopy_village", ranger.template());
        assertEquals("changed_synergy:latex_muntjac_male", ranger.species());
        assertEquals(List.of("changed_synergy:ranger_outfit"), ranger.equipment());
        assertEquals("PROTECTIVE", ranger.trait());
        assertTrue(ranger.dialogue());
        for (String entry : List.of("root", "return")) {
            var greeting = ranger.nodes().get(entry);
            for (String form : List.of("human", "other_transformed", "stiger", "spidtaur")) {
                assertEquals(List.of("spoken", "mental"), greeting.lines().stream()
                        .filter(line -> form.equals(line.condition())).map(NpcDefinitions.Line::channel).toList());
            }
            assertTrue(greeting.choices().stream().anyMatch(c -> c.next().equals("tailor") && c.condition().equals("stiger")));
            assertTrue(greeting.choices().stream().anyMatch(c -> c.next().equals("past") && c.requires().equals(List.of("about", "home"))));
            for (String clue : List.of("canopy_log", "canopy_tailor_receipt", "green_muntjac")) {
                assertTrue(greeting.choices().stream().anyMatch(c -> c.condition().equals("clue:" + clue)));
            }
        }
        for (String role : List.of("storage", "dorm", "dining", "farm", "walkway")) {
            assertTrue(ranger.nodes().containsKey("resident_" + role));
            assertTrue(ranger.nodes().containsKey("resident_" + role + "_0"));
        }
    }

    @Test
    void chiefFormResponsesHaveLocalizedPartsAndValidStyles() throws Exception {
        var resources = Path.of("src/main/resources");
        var lines = JsonParser.parseString(Files.readString(resources.resolve(
                "data/changed_synergy/camp_dialogue/chief_forms.json"))).getAsJsonObject().getAsJsonObject("lines");
        for (var locale : List.of("en_us", "zh_cn", "ru_ru")) {
            var lang = JsonParser.parseString(Files.readString(resources.resolve(
                    "assets/changed_synergy/lang/" + locale + ".json"))).getAsJsonObject();
            for (var voice : List.of("matriarch", "weaver", "archivist", "pathfinder", "cavern",
                    "supervisor", "steward", "lookout", "scavenger", "ranger")) {
                for (var response : List.of(".same_form", ".other_form")) {
                    assertTrue(lines.has(voice + response), voice + response);
                }
            }
            assertTrue(lines.has("status.form_unavailable"));
            for (var line : lines.entrySet()) {
                var parts = line.getValue().getAsJsonArray();
                assertTrue(parts.size() > 0, line.getKey());
                for (var element : parts) {
                    var part = element.getAsJsonObject();
                    String key = part.get("text").getAsString();
                    assertTrue(key.startsWith("camp.changed_synergy." + line.getKey() + "."), key);
                    assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), locale + " " + key);
                    assertTrue(NpcTextStyle.supportsEmotion(part.get("emotion").getAsString()), key);
                    assertTrue(NpcTextStyle.supportsEffect(part.get("effect").getAsString()), key);
                }
            }
        }
    }

    @Test
    void chiefPermanentConfirmationRechecksEligibilityAndKeepsAnExit() throws Exception {
        var dir = Path.of("src/main/resources/data/changed_synergy/story_npcs");
        try (var files = Files.newDirectoryStream(dir, "*_chief.json")) {
            for (var file : files) {
                var profile = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                var nodes = profile.getAsJsonObject("nodes");
                var choices = nodes.getAsJsonObject("confirm_permanent").getAsJsonArray("choices");
                boolean confirm = false, back = false;
                for (var element : choices) {
                    var choice = element.getAsJsonObject();
                    if (choice.get("effect").getAsString().equals("permanent")) {
                        assertEquals("can_permanent", choice.get("condition").getAsString(), file.toString());
                        confirm = true;
                    }
                    if (choice.get("next").getAsString().equals("explain_form")) back = true;
                }
                assertTrue(confirm && back, file.toString());
            }
        }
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

    @Test
    void netherEncounterDialogueTreesGatingAndLocalizationsAreComplete() throws Exception {
        assertTrue(NpcDefinitions.validCondition("met:changed_synergy:inverted_crib_resident"));
        assertTrue(NpcDefinitions.validCondition("met:changed_synergy:crimson_abode_resident"));
        assertTrue(NpcDefinitions.validCondition("crimson_can_borrow"));
        assertTrue(NpcDefinitions.validCondition("crimson_can_reverse"));
        assertFalse(NpcDefinitions.validCondition("met:not valid!"));

        assertTrue(NpcDefinitions.validEffect("crimson_borrow"));
        assertTrue(NpcDefinitions.validEffect("crimson_reverse"));
        assertTrue(NpcDefinitions.validEffect("nether_forced_suit"));
        assertTrue(NpcDefinitions.validEffect("nether_punitive_takeover"));

        assertEquals(0x1B1B1B, NetherEncounterService.SCLERA_COLOR);
        assertEquals(0xF0B830, NetherEncounterService.CRIMSON_LEFT_IRIS);
        assertEquals(0xD9388A, NetherEncounterService.CRIMSON_RIGHT_IRIS);
        assertEquals(0xE59428, NetherEncounterService.WARPED_IRIS);

        Path npcDir = Path.of("src/main/resources/data/changed_synergy/story_npcs");
        Map<ResourceLocation, JsonElement> files = new LinkedHashMap<>();
        for (String stem : List.of("crimson_abode_resident", "inverted_crib_resident")) {
            try (var reader = new InputStreamReader(Files.newInputStream(npcDir.resolve(stem + ".json")), StandardCharsets.UTF_8)) {
                files.put(ResourceLocation.fromNamespaceAndPath("changed_synergy", stem), JsonParser.parseReader(reader));
            }
        }
        List<DatapackStoryDiagnostics.Entry> diag = new ArrayList<>();
        Map<String, NpcDefinitions.Profile> loaded = NpcDefinitions.parseAll(files, diag);
        assertEquals(List.of(), diag);

        var crimson = loaded.get(NetherEncounterService.CRIMSON_RESIDENT_ID);
        var warped = loaded.get(NetherEncounterService.WARPED_RESIDENT_ID);
        assertNotNull(crimson);
        assertNotNull(warped);
        assertFalse(crimson.chief());
        assertFalse(warped.chief());
        assertEquals("crimson_house", crimson.template());
        assertEquals("inverted_crib", warped.template());
        assertEquals("changed_synergy:latex_crimson_cat_female", crimson.species());
        assertEquals(NetherEncounterService.CRIMSON_SPECIES, crimson.species());
        assertEquals(NetherEncounterService.WARPED_SPECIES, warped.species());

        // Expressive multi-part text presentation: every major spoken line splits into multiple animated/paced parts
        assertTrue(crimson.nodes().get("root").lines().get(0).parts().size() >= 4,
                "Crimson Hostess root line should use expressive multi-part presentation");
        assertTrue(warped.nodes().get("dangerous_house").lines().get(0).parts().size() >= 4,
                "Warped Hermit dangerous_house line should use expressive multi-part presentation");

        // Cross-NPC met gating on both root & return nodes
        for (String nodeKey : List.of("root", "return")) {
            var warpedNeighbor = crimson.nodes().get(nodeKey).choices().stream()
                    .filter(c -> "warped_neighbor".equals(c.id())).findFirst().orElseThrow();
            assertEquals("met:" + NetherEncounterService.WARPED_RESIDENT_ID, warpedNeighbor.condition());

            var crimsonNeighbor = warped.nodes().get(nodeKey).choices().stream()
                    .filter(c -> "crimson_neighbor".equals(c.id())).findFirst().orElseThrow();
            assertEquals("met:" + NetherEncounterService.CRIMSON_RESIDENT_ID, crimsonNeighbor.condition());
        }

        // Crimson borrow & reverse effects
        var confirmTf = crimson.nodes().get("try_form").choices().stream()
                .filter(c -> "confirm_tf".equals(c.id())).findFirst().orElseThrow();
        assertEquals("crimson_can_borrow", confirmTf.condition());
        assertEquals("crimson_borrow", confirmTf.effect());
        assertEquals("tf_confirm", confirmTf.next());

        var reverseForm = crimson.nodes().get("return").choices().stream()
                .filter(c -> "reverse_form".equals(c.id())).findFirst().orElseThrow();
        assertEquals("crimson_can_reverse", reverseForm.condition());
        assertEquals("crimson_reverse", reverseForm.effect());
        assertEquals("reverse_form", reverseForm.next());
        assertTrue(crimson.nodes().get("root").choices().stream().anyMatch(c -> "reverse_form".equals(c.id())),
                "Second-structure visits should expose reverse_form directly on root");

        // Shared transfer marker helper reads and clears current + legacy return markers uniformly.
        CompoundTag transferTag = new CompoundTag();
        transferTag.putLong("SubjectReturnAt", 500L);
        assertEquals(500L, StoryNpcService.pendingReturnAt(transferTag));
        StoryNpcService.clearReturnMarkers(transferTag);
        assertEquals(0L, StoryNpcService.pendingReturnAt(transferTag));

        // Stiger Tailor declares shared_progress in JSON rather than relying on a hardcoded check.
        try (var reader = new InputStreamReader(Files.newInputStream(npcDir.resolve("stiger_tailor.json")), StandardCharsets.UTF_8)) {
            var tailor = NpcDefinitions.parseAll(
                    Map.of(ResourceLocation.fromNamespaceAndPath("changed_synergy", "stiger_tailor"), JsonParser.parseReader(reader)),
                    new ArrayList<>()).get("changed_synergy:stiger_tailor");
            assertNotNull(tailor);
            assertTrue(tailor.sharedProgress());
        }

        // Warped forced_suit & punitive_takeover trap flows
        assertEquals("forced_suit", warped.nodes().get("dangerous_house").choices().get(0).next());
        assertEquals("nether_forced_suit", warped.nodes().get("forced_suit").choices().get(0).effect());
        assertEquals("punitive_takeover", warped.nodes().get("trap_unique").choices().get(0).next());
        assertEquals("nether_punitive_takeover", warped.nodes().get("punitive_takeover").choices().get(0).effect());

        // Collect every lang key used by both NPCs + titles/messages/ESC punchlines and verify EN/ZH/RU parity
        Set<String> requiredKeys = new java.util.LinkedHashSet<>(List.of(
                "npc.changed_synergy.crimson_abode_resident.title",
                "npc.changed_synergy.inverted_crib_resident.title",
                "npc.changed_synergy.inverted_crib_resident.release",
                "npc.changed_synergy.inverted_crib_resident.action_unavailable",
                "npc.changed_synergy.inverted_crib_resident.forced_suit.0.0",
                "npc.changed_synergy.inverted_crib_resident.punitive_takeover.0.0"
        ));
        for (var profile : List.of(crimson, warped)) {
            for (var node : profile.nodes().values()) {
                for (var line : node.lines()) {
                    for (var part : line.parts()) {
                        requiredKeys.add(part.text());
                    }
                }
                for (var choice : node.choices()) {
                    requiredKeys.add(choice.text());
                }
            }
        }
        Path langDir = Path.of("src/main/resources/assets/changed_synergy/lang");
        for (String langFile : List.of("en_us.json", "zh_cn.json", "ru_ru.json")) {
            var json = JsonParser.parseString(Files.readString(langDir.resolve(langFile), StandardCharsets.UTF_8))
                    .getAsJsonObject();
            for (String key : requiredKeys) {
                assertTrue(json.has(key) && !json.get(key).getAsString().isBlank(),
                        "Missing or blank lang key '" + key + "' in " + langFile);
            }
        }
    }
}
