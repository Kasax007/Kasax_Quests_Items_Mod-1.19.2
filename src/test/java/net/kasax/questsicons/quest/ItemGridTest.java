package net.kasax.questsicons.quest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Item grids in quest texts: recipes and building plans. */
class ItemGridTest {
    @Test
    void readsARecipe() {
        ItemGrid g = ItemGrid.parse("{grid:BPB/.F./.S. B=minecraft:stone_bricks P=minecraft:stone_pickaxe "
                + "F=minecraft:flint_and_steel S=#c:rods/wooden result:mymod:tool count:2}");
        assertNotNull(g);
        assertEquals(3, g.columns());
        assertEquals(3, g.rows().size());
        assertEquals("minecraft:stone_bricks", g.at(0, 0).idString());
        assertEquals("minecraft:stone_pickaxe", g.at(1, 0).idString());
        assertEquals("#c:rods/wooden", g.at(1, 2).idString());
        assertNull(g.at(0, 1));
        assertNull(g.at(3, 0));
        assertNull(g.at(0, 3));
        assertEquals("mymod:tool", g.result().idString());
        assertEquals(2, g.count());
        assertEquals("center", g.align());
    }

    @Test
    void readsABuildingPlan() {
        ItemGrid g = ItemGrid.parse("{grid:.FF./F..F/F..F/F..F/.FF. F=minionade_mining_dimension:portal_frame align:left}");
        assertNotNull(g);
        assertEquals(4, g.columns());
        assertEquals(5, g.rows().size());
        int frames = 0;
        for (int row = 0; row < 5; row++) for (int col = 0; col < 4; col++) if (g.at(col, row) != null) frames++;
        assertEquals(10, frames);
        assertNull(g.result());
        assertEquals("left", g.align());
    }

    @Test
    void refusesWhatIsNoGrid() {
        assertNull(ItemGrid.parse("{image:a:b.png width:3}"));
        assertNull(ItemGrid.parse("Punch a tree"));
        assertNull(ItemGrid.parse("{grid:}"));
        assertNull(ItemGrid.parse("{grid:AAA/AAA}"));
        assertNull(ItemGrid.parse("{grid:AAAAAAAAAAAAAAAAAAAAAAAA A=minecraft:stone}"));
        assertEquals(1, ItemGrid.parse("{grid:A A=minecraft:stone count:x}").count());
    }

    @Test
    void aGridLeavesNoTextBehind() {
        assertEquals("ab", QuestObject.text("a{grid:A A=minecraft:stone}b").getString());
    }
}
