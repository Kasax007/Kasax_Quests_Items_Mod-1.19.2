package net.kasax.questsicons.server;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PresentsTest {
    private static final String PARTY = """
            {"presents": [{"id": "birthday", "from": "06-20", "to": "06-21", "extra_hours_on_servers": 9,
              "title": {"text": "Happy birthday!"}, "wrapping": {"id": "minecraft:chest"},
              "contents": [{"id": "minecraft:cookie", "count": 8}, {"id": "minecraft:stick"}], "tune": "10 . 13", "snow": true}]}
            """;

    private static String on(String time, boolean server) {
        return Presents.parse(PARTY).getFirst().today(LocalDateTime.parse(time), server);
    }

    @Test
    void lastsFromTheFirstToTheEndOfTheLastDay() {
        assertNull(on("2026-06-19T23:59:59", false));
        assertEquals("birthday 2026", on("2026-06-20T00:00:00", false));
        assertEquals("birthday 2026", on("2026-06-21T23:59:59", false));
        assertNull(on("2026-06-22T00:00:00", false));
        assertNull(on("2026-07-01T12:00:00", false));
    }

    @Test
    void aServerGoesOnForOtherTimeZonesButDoesNotStartEarlier() {
        assertNull(on("2026-06-19T23:59:59", true));
        assertEquals("birthday 2026", on("2026-06-22T08:59:59", true));
        assertNull(on("2026-06-22T09:00:00", true));
    }

    @Test
    void everyYearIsAPresentOfItsOwn() {
        assertEquals("birthday 2027", on("2027-06-20T18:00:00", true));
    }

    @Test
    void daysMayCrossTheTurnOfTheYear() {
        Presents.Present p = Presents.parse("""
                {"presents": [{"id": "new_year", "from": "12-31", "to": "01-01", "contents": []}]}""").getFirst();
        assertEquals("new_year 2026", p.today(LocalDateTime.parse("2026-12-31T00:00:00"), false));
        assertEquals("new_year 2026", p.today(LocalDateTime.parse("2027-01-01T23:59:59"), false));
        assertNull(p.today(LocalDateTime.parse("2027-01-02T00:00:00"), false));
        assertNull(p.today(LocalDateTime.parse("2026-12-30T23:59:59"), false));
    }

    @Test
    void aSingleDayNeedsNoEnd() {
        Presents.Present p = Presents.parse("""
                {"presents": [{"id": "leap", "from": "02-29", "contents": []}]}""").getFirst();
        assertEquals("leap 2028", p.today(LocalDateTime.parse("2028-02-29T10:00:00"), false));
        assertEquals("leap 2027", p.today(LocalDateTime.parse("2027-02-28T10:00:00"), false));   // MonthDay: the last day of February
        assertNull(p.today(LocalDateTime.parse("2027-03-01T10:00:00"), false));
    }

    @Test
    void readsTheEntry() {
        Presents.Present p = Presents.parse(PARTY).getFirst();
        assertEquals(2, p.contents().size());
        assertArrayEquals(new int[]{10, -1, 13}, p.tune());
        assertTrue(p.snow());
    }

    @Test
    void withoutTheOptionThereIsNothing() {
        assertEquals(List.of(), Presents.parse("{}"));
        assertEquals(List.of(), Presents.parse("{\"presents\": []}"));
        assertEquals(List.of(), Presents.parse("{\"presents\": \"birthday\"}"));
    }

    @Test
    void aBrokenEntryDoesNotTakeTheOthersAlong() {
        List<Presents.Present> l = Presents.parse("""
                {"presents": [{"id": "no_day", "contents": []}, {"id": "Bad Id", "from": "06-20", "contents": []},
                  {"id": "bad_day", "from": "20.06.", "contents": []}, {"id": "nothing_in_it", "from": "06-20"},
                  {"id": "bad_tune", "from": "06-20", "contents": [], "tune": "25"}, "text",
                  {"id": "good", "from": "06-20", "contents": []}]}""");
        assertEquals(List.of("good"), l.stream().map(Presents.Present::id).toList());
    }

    @Test
    void tunesHaveOneNotePerStep() {
        assertArrayEquals(new int[0], Presents.tune("  "));
        assertArrayEquals(new int[]{0, -1, 24}, Presents.tune(" 0 .  24 "));
        assertThrows(IllegalArgumentException.class, () -> Presents.tune("1 x 2"));
    }
}
