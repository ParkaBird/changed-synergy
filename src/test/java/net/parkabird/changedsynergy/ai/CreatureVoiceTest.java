package net.parkabird.changedsynergy.ai;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class CreatureVoiceTest {
    @Test
    void explicitIdentitiesOverrideBodyAndNameHeuristics() {
        check("avian", "changed_synergy:latex_duck_male", "changed_synergy:latex_duck_female");
        check("feline_small", "changed:latex_hypno_cat", "changed:latex_watermelon_cat",
                "changed:latex_medusa_cat", "changed_synergy:latex_cattail_female",
                "changed_synergy:latex_lily_cat_male", "changedvanilla:latex_ocelot", "changed_addon:latex_calico_cat");
        check("humanoid", "changed:latex_human", "changed:dark_latex_wolf_partial",
                "changed_synergy:pure_white_latex_wolf_partial", "changedvanilla:latex_fox_partial",
                "changed_addon:latex_snow_leopard_partial");
        check("feline_big", "changed_addon:latex_snep", "changed_addon:latex_snep_feral",
                "changed_addon:biosynth_snow_leopard_male", "changed_addon:biosynth_snow_leopard_female",
                "changed_addon:experiment_10");
        check("canine_fox", "changed_addon:phoenix_fox_hybrid");
        check("canine_wolf", "changed_addon:luminara_crystal_being_male",
                "changed_addon:luminara_crystal_being_female");
        check("canine_wolf", "changed:latex_mimic_plant");
        check("draconic", "changed:latex_alien", "changed:latex_leaf", "changed:dark_latex_double_yufeng");
        check("hyena", "changed:latex_gnoll_taur", "changed_synergy:latex_spotted_hyena_female");
        check("ursine", "changed_synergy:latex_grizzly", "changed_synergy:latex_brown_bear");
        check("insect", "changed_synergy:latex_dragonfly_male", "changed_synergy:latex_dragonfly_female");
        check("silent", "changed:headless_knight");
        assertNull(CreatureVoice.forId("changed:custom_latex", "neutral", false, 0));
        assertNull(CreatureVoice.forId("other:latex_alien", "neutral", false, 0));
    }

    private static void check(String expected, String... ids) {
        for (String id : ids) {
            for (int i = 0; i < 3; i++) {
                assertEquals(expected, CreatureVoice.forId(id, "hostile", true, i), id);
                assertEquals(expected, CreatureVoice.forId(id, "neutral", false, i), id);
            }
        }
    }

    @Test
    void mixedSpeciesChangeCallOnlyInTheirOwnContext() {
        String stiger = "changed:latex_stiger";
        assertEquals("feline_big", CreatureVoice.forId(stiger, "hostile", false, 0));
        assertEquals("arachnid", CreatureVoice.forId(stiger, "hostile", false, 2));
        assertEquals("feline_big", CreatureVoice.forId(stiger, "fond", false, 2));
        String fusion = "changed_addon:latex_dragon_snow_leopard_shark";
        assertEquals("feline_big", CreatureVoice.forId(fusion, "fond", false, 1));
        assertEquals("draconic", CreatureVoice.forId(fusion, "hostile", false, 1));
        assertEquals("aquatic", CreatureVoice.forId(fusion, "fond", true, 1));
        for (String sex : List.of("male", "female")) {
            String dog = "changed:latex_squid_dog_" + sex;
            assertEquals("aquatic", CreatureVoice.forId(dog, "happy", true, 2));
            assertEquals("canine_wolf", CreatureVoice.forId(dog, "happy", false, 2));
        }
    }

    @Test
    void allLocalesCoverEveryMoodAndEachOfItsThreeVariants() throws IOException {
        for (String locale : List.of("en_us", "zh_cn", "ru_ru")) {
            try (var stream = getClass().getResourceAsStream("/assets/changed_synergy/lang/" + locale + ".json")) {
                assertNotNull(stream);
                JsonObject lang = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                verify(lang, "vocalization", """
                        canine_wolf canine_fox feline_small feline_big feline_cheetah hyena ursine aquatic
                        cetacean draconic avian corvid chicken owl herbivore cervid caprine bovine pig
                        small_mammal small_carnivore lagomorph insect arachnid reptile crocodilian serpent
                        hybrid creeper humanoid zombie skeleton slime""", "neutral happy fond sad hostile");
                verify(lang, "juvenile_voice", "dark_pup white_pup gas_pup", "friendly curious warning distress quiet");
            }
        }
    }

    private static void verify(JsonObject lang, String kind, String profiles, String moods) {
        for (String profile : profiles.split("\\s+")) {
            for (String mood : moods.split(" ")) {
                var calls = new java.util.HashSet<String>();
                for (int i = 0; i < 3; i++) {
                    String key = "dialogue.changed_synergy." + kind + "." + profile + "." + mood + "." + i;
                    assertTrue(lang.has(key), key);
                    String text = lang.get(key).getAsString();
                    assertFalse(text.isBlank(), key);
                    assertTrue(calls.add(text), key);
                }
            }
        }
    }
}
