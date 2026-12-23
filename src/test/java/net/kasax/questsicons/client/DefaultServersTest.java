package net.kasax.questsicons.client;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Default servers of a modpack: added once, never twice, and the player's servers stay. */
class DefaultServersTest {
    /** Dreamcraft's community server (V1.6.12), next to the key migrations in the same file. */
    static final String DREAMCRAFT = """
            {
              "upgraded_iron_chests_tidy": "off_by_default",
              "key_migrations": [],
              "default_servers": [
                {"id": "dreamcraft-community-server", "name": "Dreamcraft Community Server", "address": "209.102.254.137"}
              ]
            }""";

    @Test
    void parsesTheDreamcraftServer() {
        List<DefaultServers.Entry> all = DefaultServers.parse(DREAMCRAFT);
        assertEquals(List.of(new DefaultServers.Entry("dreamcraft-community-server", "Dreamcraft Community Server", "209.102.254.137", true)), all);
    }

    @Test
    void noListMeansNoServers() {
        assertTrue(DefaultServers.parse("{\"upgraded_iron_chests_tidy\": \"keep\"}").isEmpty());
        assertTrue(DefaultServers.parse("{\"default_servers\": {\"id\": \"x\"}}").isEmpty());
    }

    @Test
    void entriesWithMistakesAreSkipped() {
        List<DefaultServers.Entry> all = DefaultServers.parse("""
                {"default_servers": [
                  {"id": "ok-1", "name": "One", "address": "one.example.org", "position": "bottom"},
                  {"name": "No id", "address": "a.example.org"},
                  {"id": "bad id!", "name": "Bad id", "address": "a.example.org"},
                  {"id": "no-name", "address": "a.example.org"},
                  {"id": "blank-name", "name": "  ", "address": "a.example.org"},
                  {"id": "bad-address", "name": "Space", "address": "a example.org"},
                  {"id": "no-address", "name": "None"},
                  {"id": "bad-position", "name": "Left", "address": "a.example.org", "position": "left"},
                  "not an object",
                  {"id": "ok-1", "name": "Twice", "address": "two.example.org"},
                  {"id": "ok-2", "name": " Two ", "address": "[2001:db8::1]:25566"}
                ]}""");
        assertEquals(List.of(
                new DefaultServers.Entry("ok-1", "One", "one.example.org", false),
                new DefaultServers.Entry("ok-2", "Two", "[2001:db8::1]:25566", true)), all);
    }

    @Test
    void addressesCompareLikeTheGame() {
        assertTrue(DefaultServers.sameAddress("209.102.254.137", "209.102.254.137:25565"));
        assertTrue(DefaultServers.sameAddress(" Play.Example.COM. ", "play.example.com"));
        assertTrue(DefaultServers.sameAddress("[2001:db8::1]:25565", "[2001:DB8::1]"));
        assertFalse(DefaultServers.sameAddress("play.example.com:25566", "play.example.com"));
        assertFalse(DefaultServers.sameAddress("209.102.254.137", "209.102.254.138"));
        assertEquals("2001:db8::1", DefaultServers.normalize("2001:db8::1"));
        assertEquals("[2001:db8::1]:25566", DefaultServers.normalize("[2001:db8::1]:25566"));
    }

    @Test
    void spellingsCoverTheDefaultPort() {
        assertEquals(List.of("209.102.254.137", "209.102.254.137:25565"), DefaultServers.spellings("209.102.254.137"));
        assertEquals(List.of("Host.org:25565", "host.org", "host.org:25565"), DefaultServers.spellings("Host.org:25565"));
        assertEquals(List.of("host.org:25566"), DefaultServers.spellings("host.org:25566"));
    }

    @Test
    void aServerTheListHasIsNotAddedAgain() {
        DefaultServers.Entry e = DefaultServers.parse(DREAMCRAFT).getFirst();
        assertEquals(DefaultServers.Action.ADD, DefaultServers.plan(e, List.of()));
        assertEquals(DefaultServers.Action.ADD, DefaultServers.plan(e, Arrays.asList("mc.hypixel.net", null, "localhost")));
        assertEquals(DefaultServers.Action.ALREADY_LISTED, DefaultServers.plan(e, List.of("mc.hypixel.net", "209.102.254.137:25565")));
    }

    @Test
    void aServerListedUnderItsOtherAddressIsNotAddedAgain() {
        DefaultServers.Entry e = DefaultServers.parse("""
                {"default_servers": [
                  {"id": "s", "name": "Server", "address": "203.0.113.5", "other_addresses": ["play.example.org", "alt.example.org:25570"]}
                ]}""").getFirst();
        assertEquals(List.of("play.example.org", "alt.example.org:25570"), e.others());
        assertEquals(DefaultServers.Action.ALREADY_LISTED, DefaultServers.plan(e, List.of("mc.example.net", "Play.Example.org:25565")));
        assertEquals(DefaultServers.Action.ALREADY_LISTED, DefaultServers.plan(e, List.of("alt.example.org:25570")));
        assertEquals(DefaultServers.Action.ADD, DefaultServers.plan(e, List.of("alt.example.org", "example.org")));
        assertEquals(List.of("203.0.113.5", "203.0.113.5:25565", "play.example.org", "play.example.org:25565", "alt.example.org:25570"), DefaultServers.spellings(e));
    }

    @Test
    void otherAddressesWithMistakesSkipTheEntry() {
        assertTrue(DefaultServers.parse("{\"default_servers\": [{\"id\": \"a\", \"name\": \"A\", \"address\": \"a.org\", \"other_addresses\": \"b.org\"}]}").isEmpty());
        assertTrue(DefaultServers.parse("{\"default_servers\": [{\"id\": \"a\", \"name\": \"A\", \"address\": \"a.org\", \"other_addresses\": [\"b org\"]}]}").isEmpty());
    }

    @Test
    void theJournalKeepsWhatRan(@TempDir Path dir) throws Exception {
        Path journal = DefaultServers.journal(dir);
        assertEquals(dir.resolve("questsicons").resolve("applied_default_servers.txt"), journal);
        assertTrue(DefaultServers.readJournal(journal).isEmpty());
        DefaultServers.writeJournal(journal, List.of("dreamcraft-community-server"));
        DefaultServers.writeJournal(journal, List.of("second"));
        assertEquals(Set.of("dreamcraft-community-server", "second"), DefaultServers.readJournal(journal));
        String text = Files.readString(journal, StandardCharsets.UTF_8);
        assertEquals(1, text.split("# Quest Icons", -1).length - 1, "one header");
    }
}
