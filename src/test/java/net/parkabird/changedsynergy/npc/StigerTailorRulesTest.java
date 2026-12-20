package net.parkabird.changedsynergy.npc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StigerTailorRulesTest {
    @Test
    void firstVisitAlwaysOpensRoot() {
        assertEquals("root", StigerTailorService.Rules.resolveGreetingNode(
                false, false, false, 0L, 100000L));
    }

    @Test
    void recentReturnOpensNormalReturn() {
        assertEquals("return", StigerTailorService.Rules.resolveGreetingNode(
                true, false, false, 1000L, 1000L + StigerTailorService.LONG_TIME_NO_SEE_TICKS - 1L));
    }

    @Test
    void longTimeNoSeeWithoutFatalHistoryOpensLongTimeGreeting() {
        assertEquals("return_long", StigerTailorService.Rules.resolveGreetingNode(
                true, false, false, 1000L, 1000L + StigerTailorService.LONG_TIME_NO_SEE_TICKS));
    }

    @Test
    void longTimeNoSeeWithFatalHistoryOpensTeasingFatalGreeting() {
        assertEquals("return_long_fatal", StigerTailorService.Rules.resolveGreetingNode(
                true, true, false, 1000L, 1000L + StigerTailorService.LONG_TIME_NO_SEE_TICKS));
    }

    @Test
    void immediateReturnAfterFatalAbsorptionOpensTeasingFatalGreeting() {
        assertEquals("return_long_fatal", StigerTailorService.Rules.resolveGreetingNode(
                true, true, true, 1000L, 1200L));
    }

    @Test
    void handlesZeroOrRolledBackTimestampAndNonPendingFatalReturn() {
        assertEquals("return", StigerTailorService.Rules.resolveGreetingNode(
                true, false, false, 0L, 1_000_000L));
        assertEquals("return", StigerTailorService.Rules.resolveGreetingNode(
                true, false, false, 50_000L, 10_000L));
        assertEquals("return", StigerTailorService.Rules.resolveGreetingNode(
                true, true, false, 1000L, 2000L));
    }

    @Test
    void pendingPitfallRewardTakesPriorityOnReturn() {
        assertEquals("return_pitfall_reward", StigerTailorService.Rules.resolveGreetingNode(
                true, true, true, true, 1000L, 1200L));
        assertEquals("return_pitfall_reward", StigerTailorService.Rules.resolveGreetingNode(
                true, true, false, true, 1000L, 1000L + StigerTailorService.LONG_TIME_NO_SEE_TICKS));
    }

    @Test
    void familiarityThresholdMatchesFamiliarTier() {
        assertFalse(StigerTailorService.Rules.isHighFamiliarity(29));
        assertTrue(StigerTailorService.Rules.isHighFamiliarity(30));
    }

    @Test
    void sharedProfilePersistsAcrossSaveAndLoad() {
        StoryNpcData original = new StoryNpcData();
        var shared = original.sharedProfile(StigerTailorService.PROFILE_ID);
        var memories = new net.minecraft.nbt.CompoundTag();
        var playerMem = new net.minecraft.nbt.CompoundTag();
        playerMem.putInt("Affection", 42);
        playerMem.putBoolean("Relationship", true);
        memories.put("player-1", playerMem);
        shared.put("PlayerMemories", memories);

        net.minecraft.nbt.CompoundTag saved = original.save(new net.minecraft.nbt.CompoundTag());
        StoryNpcData loaded = StoryNpcData.load(saved);
        assertEquals(42, loaded.sharedProfile(StigerTailorService.PROFILE_ID)
                .getCompound("PlayerMemories").getCompound("player-1").getInt("Affection"));
        assertTrue(loaded.sharedProfile(StigerTailorService.PROFILE_ID)
                .getCompound("PlayerMemories").getCompound("player-1").getBoolean("Relationship"));
    }

    @Test
    void catalogContainsBothRoutes() {
        assertNotNull(StigerTailorService.order("forest_canopy_outfit"));
        assertNotNull(StigerTailorService.order("lab_coat"));
        assertEquals("A", StigerTailorService.order("forest_canopy_outfit").route());
        assertEquals("B", StigerTailorService.order("lab_coat").route());
    }

    @Test
    void stigerOrderTreesMatchFlippedRoutesAndTranslationKeys() throws Exception {
        var json = com.google.gson.JsonParser.parseString(
                java.nio.file.Files.readString(
                        java.nio.file.Path.of("src/main/resources/data/changed_synergy/story_npcs/stiger_tailor.json"),
                        java.nio.charset.StandardCharsets.UTF_8));
        var diagnostics = new java.util.ArrayList<DatapackStoryDiagnostics.Entry>();
        var parsed = NpcDefinitions.parseAll(
                java.util.Map.of(net.minecraft.resources.ResourceLocation.parse("changed_synergy:stiger_tailor"), json),
                diagnostics);
        assertEquals(java.util.List.of(), diagnostics);
        NpcDefinitions.Profile profile = parsed.get(StigerTailorService.PROFILE_ID);
        assertNotNull(profile);

        NpcDefinitions.Node replaceNode = profile.nodes().get("order_a");
        NpcDefinitions.Node weaveNode = profile.nodes().get("order_b");
        assertNotNull(replaceNode);
        assertNotNull(weaveNode);
        assertEquals("stiger_has_earned_outfits", replaceNode.lines().get(0).condition());
        assertEquals("stiger_no_earned_outfits", replaceNode.lines().get(1).condition());

        var replaceChoices = replaceNode.choices().stream()
                .filter(c -> c.id().startsWith("order_"))
                .toList();
        var weaveChoices = weaveNode.choices().stream()
                .filter(c -> c.id().startsWith("order_"))
                .toList();
        assertEquals(7, replaceChoices.size());
        assertEquals(7, weaveChoices.size());
        for (var choice : replaceChoices) {
            String orderId = choice.id().substring("order_".length());
            assertEquals("A", StigerTailorService.order(orderId).route());
            assertEquals("stiger_earned:" + orderId, choice.condition());
        }
        for (var choice : weaveChoices) {
            String orderId = choice.id().substring("order_".length());
            assertEquals("B", StigerTailorService.order(orderId).route());
            assertEquals("always", choice.condition());
        }

        for (String locale : new String[]{"en_us.json", "zh_cn.json", "ru_ru.json"}) {
            try (var stream = StigerTailorRulesTest.class.getResourceAsStream("/assets/changed_synergy/lang/" + locale)) {
                assertNotNull(stream, "Missing lang resource: " + locale);
                var dict = com.google.gson.JsonParser.parseReader(
                        new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8))
                        .getAsJsonObject();
                for (String key : new String[]{
                        "npc.changed_synergy.stiger_tailor.order_a.empty.0",
                        "npc.changed_synergy.stiger_tailor.order_a.empty.1"}) {
                    assertTrue(dict.has(key) && !dict.get(key).getAsString().isBlank(),
                            "Missing key " + key + " in " + locale);
                }
                for (var choice : replaceChoices) {
                    assertTrue(dict.has(choice.text()) && !dict.get(choice.text()).getAsString().isBlank(),
                            "Missing key " + choice.text() + " in " + locale);
                }
                for (var choice : weaveChoices) {
                    assertTrue(dict.has(choice.text()) && !dict.get(choice.text()).getAsString().isBlank(),
                            "Missing key " + choice.text() + " in " + locale);
                }
            }
        }
    }

    @Test
    void spidtaurRecipeUsesGlowBerriesAndDiffersFromStiger() throws Exception {
        var json = com.google.gson.JsonParser.parseString(
                java.nio.file.Files.readString(
                        java.nio.file.Path.of("src/main/resources/data/changed_synergy/recipes/form_latex_spidtaur.json"),
                        java.nio.charset.StandardCharsets.UTF_8))
                .getAsJsonObject();
        var ingredients = new java.util.HashSet<String>();
        json.getAsJsonArray("ingredients").forEach(e -> ingredients.add(e.getAsJsonObject().get("item").getAsString()));
        assertTrue(ingredients.contains("minecraft:glow_berries"));
        assertFalse(ingredients.equals(java.util.Set.of(
                "changed:latex_base",
                "changed:white_latex_goo",
                "minecraft:spider_eye",
                "minecraft:string",
                "minecraft:cobweb")));
    }

    @Test
    void humanGrabProgressAdvancesMonotonicallyAcrossPulses() {
        float tolerance = 12.0F;
        float progress = 0.0F;
        float[] expected = {3.0F, 6.0F, 9.0F, 12.0F};
        for (int pulse = 1; pulse <= 4; pulse++) {
            progress = StigerTailorService.Rules.nextHumanGrabProgress(progress, tolerance, pulse, 4);
            assertEquals(expected[pulse - 1], progress, 0.0001F);
        }
        // Even if current progress decayed externally between pulses, the target floor prevents empty/full bouncing.
        assertEquals(6.0F, StigerTailorService.Rules.nextHumanGrabProgress(0.0F, tolerance, 2, 4), 0.0001F);
        assertEquals(9.0F, StigerTailorService.Rules.nextHumanGrabProgress(0.0F, tolerance, 3, 4), 0.0001F);
        assertEquals(12.0F, StigerTailorService.Rules.nextHumanGrabProgress(10.0F, tolerance, 4, 4), 0.0001F);
    }

    @Test
    void playerHugDialogueKeysExistAcrossLocalesWithoutNeutralPlaceholders() throws Exception {
        String[] locales = {"en_us.json", "zh_cn.json", "ru_ru.json"};
        String[] voices = {"white", "dark", "organic", "aquatic", "light"};
        String[] cues = {
            "player_hug_received_bonded",
            "player_hug_received_friend",
            "player_hug_received_neutral",
            "player_hug_released_bonded",
            "player_hug_released_friend"
        };
        for (String locale : locales) {
            try (var stream = StigerTailorRulesTest.class.getResourceAsStream("/assets/changed_synergy/lang/" + locale)) {
                assertNotNull(stream, "Missing lang resource: " + locale);
                var json = com.google.gson.JsonParser.parseReader(
                        new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8))
                        .getAsJsonObject();
                for (String voice : voices) {
                    for (String cue : cues) {
                        for (int i = 0; i < 2; i++) {
                            String key = "dialogue.changed_synergy." + voice + "." + cue + "." + i;
                            assertTrue(json.has(key), "Missing key " + key + " in " + locale);
                            String value = json.get(key).getAsString();
                            assertFalse(value.isBlank(), "Blank value for " + key + " in " + locale);
                            if (cue.equals("player_hug_received_neutral")) {
                                assertFalse(value.contains("%1$s") || value.contains("%2$s"),
                                        "Neutral hug key must not use social address placeholders: " + key + " in " + locale);
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void stigerTransfurAndTryOnChoicesRequireHumanForm() throws Exception {
        var json = com.google.gson.JsonParser.parseString(
                java.nio.file.Files.readString(
                        java.nio.file.Path.of("src/main/resources/data/changed_synergy/story_npcs/stiger_tailor.json"),
                        java.nio.charset.StandardCharsets.UTF_8));
        var diagnostics = new java.util.ArrayList<DatapackStoryDiagnostics.Entry>();
        var parsed = NpcDefinitions.parseAll(
                java.util.Map.of(net.minecraft.resources.ResourceLocation.parse("changed_synergy:stiger_tailor"), json),
                diagnostics);
        assertEquals(java.util.List.of(), diagnostics);
        NpcDefinitions.Node routeC = parsed.get(StigerTailorService.PROFILE_ID).nodes().get("route_c");
        assertNotNull(routeC);
        var byId = routeC.choices().stream().collect(
                java.util.stream.Collectors.toMap(NpcDefinitions.Choice::id, java.util.function.Function.identity()));
        assertEquals("low_familiarity_human", byId.get("try_on_low").condition());
        assertEquals("high_familiarity_human", byId.get("try_on_high").condition());
        assertEquals("high_familiarity_human", byId.get("willing_tf").condition());
    }

    @Test
    void contactHolderLocationKeysExistAcrossLocales() throws Exception {
        for (String locale : new String[]{"en_us.json", "zh_cn.json", "ru_ru.json"}) {
            try (var stream = StigerTailorRulesTest.class.getResourceAsStream("/assets/changed_synergy/lang/" + locale)) {
                assertNotNull(stream, "Missing lang resource: " + locale);
                var dict = com.google.gson.JsonParser.parseReader(
                        new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8))
                        .getAsJsonObject();
                for (String key : new String[]{
                        "menu.changed_synergy.relationship.controlled_by",
                        "menu.changed_synergy.relationship.suiting_player"}) {
                    assertTrue(dict.has(key), "Missing key " + key + " in " + locale);
                    String value = dict.get(key).getAsString();
                    assertTrue(value.contains("%s"), "Missing %s placeholder in " + key + " (" + locale + ")");
                }
            }
        }
    }
}
