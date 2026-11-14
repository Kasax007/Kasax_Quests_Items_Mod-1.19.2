package net.kasax.questsicons.server;

import com.google.gson.JsonParseException;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pack options file: what a pack writes and what Quest Icons makes of it. */
class PackOptionsTest {
    @Test
    void tidyIsLeftAloneUnlessThePackAsks() {
        assertFalse(PackOptions.DEFAULT.ironChestsTidyOffByDefault());
        assertFalse(PackOptions.parse("{}").ironChestsTidyOffByDefault());
        assertFalse(PackOptions.parse("{\"upgraded_iron_chests_tidy\": \"keep\"}").ironChestsTidyOffByDefault());
        assertTrue(PackOptions.parse("{\"upgraded_iron_chests_tidy\": \"off_by_default\"}").ironChestsTidyOffByDefault());
    }

    @Test
    void unknownValuesAndKeysChangeNothing() {
        assertFalse(PackOptions.parse("{\"upgraded_iron_chests_tidy\": \"off\"}").ironChestsTidyOffByDefault());
        assertFalse(PackOptions.parse("{\"upgraded_iron_chests_tidy\": true}").ironChestsTidyOffByDefault());
        assertFalse(PackOptions.parse("{\"upgraded_iron_chests_tidy\": {\"a\": 1}}").ironChestsTidyOffByDefault());
        assertTrue(PackOptions.parse("{\"_comment\": \"x\", \"something_else\": 3, \"upgraded_iron_chests_tidy\": \"off_by_default\"}").ironChestsTidyOffByDefault());
    }

    @Test
    void aBrokenOrMissingFileMeansTheDefaults() throws Exception {
        assertThrows(JsonParseException.class, () -> PackOptions.parse("{ not json"));
        assertThrows(IllegalStateException.class, () -> PackOptions.parse("[1, 2]"));
        Path dir = Files.createTempDirectory("qi-pack-options");
        assertEquals(PackOptions.DEFAULT, PackOptions.load(dir.resolve("missing.json")));
        Path broken = dir.resolve("broken.json");
        Files.writeString(broken, "{ not json");
        assertEquals(PackOptions.DEFAULT, PackOptions.load(broken));
        Path list = dir.resolve("list.json");
        Files.writeString(list, "[]");
        assertEquals(PackOptions.DEFAULT, PackOptions.load(list));
        Path good = dir.resolve("pack_options.json");
        Files.writeString(good, "{\n  \"upgraded_iron_chests_tidy\": \"off_by_default\"\n}\n");
        assertTrue(PackOptions.load(good).ironChestsTidyOffByDefault());
    }
}
