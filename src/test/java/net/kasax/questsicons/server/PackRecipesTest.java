package net.kasax.questsicons.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The recipes a pack can switch on: off by default, and every one of them asks for its own switch. */
class PackRecipesTest {
    @Test
    void offUnlessThePackSwitchesThemOn() {
        assertEquals(Set.of(), PackRecipes.parse("{}"));
        assertEquals(Set.of(), PackRecipes.parse("{\"pack_recipes\": {}}"));
        assertEquals(Set.of(), PackRecipes.parse("{\"pack_recipes\": {\"infinite_drawer_upgrade\": false}}"));
        assertEquals(Set.of("infinite_drawer_upgrade"), PackRecipes.parse("{\"pack_recipes\": {\"_note\": \"x\", \"infinite_drawer_upgrade\": true}}"));
    }

    @Test
    void whatIsNotUnderstoodChangesNothing() {
        assertEquals(Set.of(), PackRecipes.parse("{\"pack_recipes\": true}"));
        assertEquals(Set.of(), PackRecipes.parse("{\"pack_recipes\": {\"infinite_drawer_upgrade\": \"yes\"}}"));
        assertEquals(Set.of("infinite_drawer_upgrade"), PackRecipes.parse("{\"pack_recipes\": {\"infinite_everything\": true, \"infinite_drawer_upgrade\": true}}"));
    }

    @Test
    void aBrokenOrMissingFileSwitchesNothingOn() throws Exception {
        Path dir = Files.createTempDirectory("qi-pack-recipes");
        assertEquals(Set.of(), PackRecipes.load(dir.resolve("missing.json")));
        Path broken = dir.resolve("broken.json");
        Files.writeString(broken, "{ not json");
        assertEquals(Set.of(), PackRecipes.load(broken));
        Path good = dir.resolve("pack_options.json");
        Files.writeString(good, "{\"pack_recipes\": {\"infinite_drawer_upgrade\": true}}");
        assertEquals(Set.of("infinite_drawer_upgrade"), PackRecipes.load(good));
    }

    /** The recipe and the advancement that shows it ask for the switch and for the mod. */
    @Test
    void theFilesAskForTheirSwitch() throws Exception {
        for (String recipe : PackRecipes.KNOWN) {
            for (String path : new String[] {"recipe/" + recipe, "advancement/recipes/misc/" + recipe}) {
                try (Reader in = new InputStreamReader(PackRecipes.class.getResourceAsStream("/data/questsicons/" + path + ".json"), StandardCharsets.UTF_8)) {
                    JsonObject file = JsonParser.parseReader(in).getAsJsonObject();
                    String conditions = file.getAsJsonArray("fabric:load_conditions").toString();
                    assertTrue(conditions.contains("{\"condition\":\"questsicons:pack_recipe\",\"recipe\":\"" + recipe + "\"}"), path + ": " + conditions);
                    assertTrue(conditions.contains("fabric:all_mods_loaded"), path + ": " + conditions);
                }
            }
        }
    }
}
