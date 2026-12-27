package net.parkabird.changedsynergy;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InfuserRecipeBookTest {
    @Test
    void unlockListsEveryInfuserRecipeExactlyOnce() throws Exception {
        var data = Path.of("src/main/resources/data/changed_synergy");
        var recipes = data.resolve("recipes");
        var expected = new TreeSet<String>();
        try (var files = Files.walk(recipes)) {
            for (var file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                var json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (!"changed:infuser".equals(json.get("type").getAsString())) continue;
                String path = recipes.relativize(file).toString().replace('\\', '/');
                expected.add("changed_synergy:" + path.substring(0, path.length() - ".json".length()));
            }
        }
        var unlock = data.resolve("advancements/recipes/changed_forms/latex_forms.json");
        var rewards = JsonParser.parseString(Files.readString(unlock)).getAsJsonObject()
                .getAsJsonObject("rewards").getAsJsonArray("recipes");
        var actual = new TreeSet<String>();
        for (var id : rewards) assertTrue(actual.add(id.getAsString()), "Duplicate recipe " + id);
        assertFalse(expected.isEmpty());
        assertEquals(expected, actual);
    }
}
