package net.kasax.questsicons.compat;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** The chat line of the pack option for Upgraded Iron Chests: language file and fallback say the same. */
class UpgradedIronChestsTextTest {
    @Test
    void fallbackEqualsTheLanguageFile() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/assets/questsicons/lang/en_us.json")) {
            assertNotNull(in, "en_us.json is on the classpath");
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                JsonObject lang = JsonParser.parseReader(reader).getAsJsonObject();
                // HINT_FALLBACK is a compile-time constant: reading it does not load the class (which needs the game).
                assertEquals(lang.get("questsicons.pack.iron_chests_tidy_off").getAsString(), UpgradedIronChests.HINT_FALLBACK);
            }
        }
    }

    @Test
    void theLineHasNoFormatSign() {
        // The line is sent with translatableWithFallback and no arguments: a % would be read as a placeholder.
        assertFalse(UpgradedIronChests.HINT_FALLBACK.contains("%"));
    }
}
