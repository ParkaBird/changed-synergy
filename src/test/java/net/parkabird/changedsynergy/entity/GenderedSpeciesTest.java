package net.parkabird.changedsynergy.entity;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.parkabird.changedsynergy.client.model.SilkMothModelLayers;
import org.junit.jupiter.api.Test;

class GenderedSpeciesTest {
    private static final Path RES = Path.of("src/main/resources");

    @Test
    void changedEntityAndEggIdsUseSuffixesAndFormsUseSlashPaths() throws Exception {
        var assets = RES.resolve("assets/changed_synergy");
        var forms = Files.readString(RES.resolve("data/changed/tags/changed/latex_variant/latex.json"));
        var entities = Files.readString(RES.resolve("data/changed/tags/entity_types/latexes.json"));
        for (String lang : List.of("en_us", "zh_cn", "ru_ru")) {
            var names = JsonParser.parseString(Files.readString(assets.resolve("lang/" + lang + ".json"))).getAsJsonObject();
            for (String base : List.of("muntjac", "cervine_fusion_taur", "spotted_hyena", "manul", "gray_fox",
                    "lily_cat", "cattail", "firefly", "dragonfly", "duck", "silk_moth")) {
                for (String sex : List.of("male", "female")) {
                    String key = "latex_" + base + "_" + sex;
                    String egg = key + "_spawn_egg";
                    assertTrue(names.has("entity.changed_synergy." + key), lang + " " + key);
                    assertTrue(names.has("item.changed_synergy." + egg), lang + " " + egg);
                    assertTrue(Files.isRegularFile(assets.resolve("models/item/" + egg + ".json")), egg);
                    assertTrue(entities.contains("changed_synergy:" + key), key);
                    assertTrue(forms.contains("changed_synergy:form_latex_" + base + "/" + sex), key);
                }
            }
        }
    }

    @Test
    void bothMothBodiesKeepAllAnimatedLimbs() {
        for (var layer : List.of(SilkMothModelLayers.male(), SilkMothModelLayers.female())) {
            var root = layer.bakeRoot();
            var torso = root.getChild("Torso");
            for (String side : List.of("Left", "Right")) {
                assertTrue(root.hasChild(side + "Arm"));
                assertTrue(root.hasChild(side + "Arm2"));
                assertTrue(torso.getChild(side + "Wing").getChild(side + "WingPivot").hasChild(side + "WingFlap"));
                assertTrue(torso.getChild(side + "Wing2").getChild(side + "WingPivot2").hasChild(side + "Wing2Flap"));
            }
        }
    }
}
