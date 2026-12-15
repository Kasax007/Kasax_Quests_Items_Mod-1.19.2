package net.kasax.questsicons.client;

import com.google.gson.JsonParseException;
import net.kasax.questsicons.quest.ThemePalette;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The player's file config/questsicons/client.json: what it may say and what Quest Icons makes of it. */
class ClientSettingsTest {
    @AfterEach
    void reset() {
        ClientSettings.theme = ClientSettings.BOOK;
        ClientSettings.themeColor = ThemePalette.BASE_COLOR;
    }

    @Test
    void readsThemeAndColour() {
        ClientSettings.parse("{\"theme\": \"custom\", \"theme_color\": \"#2E7D32\"}");
        assertEquals(ThemePalette.CUSTOM, ClientSettings.theme);
        assertEquals(0x2E7D32, ClientSettings.themeColor);
        ClientSettings.parse("{\"theme\": \" Blue \"}");
        assertEquals("blue", ClientSettings.theme);
        ClientSettings.parse("{\"theme\": \"book\", \"theme_color\": \"00ff88\"}");
        assertEquals(ClientSettings.BOOK, ClientSettings.theme);
        assertEquals(0x00FF88, ClientSettings.themeColor);
    }

    @Test
    void unknownValuesChangeNothing() {
        ClientSettings.parse("{\"theme\": \"green\", \"theme_color\": \"#112233\"}");
        ClientSettings.parse("{\"theme\": \"lilac\", \"theme_color\": \"#12345\"}");
        assertEquals("green", ClientSettings.theme);
        assertEquals(0x112233, ClientSettings.themeColor);
        ClientSettings.parse("{\"theme\": {\"a\": 1}, \"theme_color\": [1], \"other\": 3}");
        assertEquals("green", ClientSettings.theme);
        assertEquals(0x112233, ClientSettings.themeColor);
        ClientSettings.parse("{}");
        assertEquals("green", ClientSettings.theme);
    }

    @Test
    void brokenFilesThrowForLoadToCatch() {
        assertThrows(JsonParseException.class, () -> ClientSettings.parse("{ not json"));
        assertThrows(IllegalStateException.class, () -> ClientSettings.parse("[1, 2]"));
    }

}
