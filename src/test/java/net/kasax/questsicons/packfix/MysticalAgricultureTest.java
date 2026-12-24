package net.kasax.questsicons.packfix;

import com.blakebr0.cucumber.crafting.ingredient.SizedIngredient;
import com.blakebr0.cucumber.inventory.CItemStacksHandler;
import com.blakebr0.cucumber.inventory.ItemStacksResourceHandler;
import com.blakebr0.cucumber.inventory.slot.ResourceHandlerSlot;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pack fixes for Mystical Agriculture and its library Cucumber: everything that works without the two mods. */
class MysticalAgricultureTest {
    private static final BlockPos A = new BlockPos(1, 2, 3);
    private static final BlockPos B = new BlockPos(1, 2, 4);

    @BeforeAll
    static void registries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** Items get their components when a world is loaded; here there is none. */
    private static ItemStack stack(Item item, int count) {
        item.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
        return new ItemStack(item, count);
    }

    @Test
    void theListOfAnAltarIsEmptiedInPlace() {
        CItemStacksHandler list = new CItemStacksHandler(9);
        NonNullList<ItemStack> stacks = list.getStacks();
        stacks.set(0, stack(Items.DIRT, 1));
        stacks.set(8, stack(Items.STONE, 5));
        Cucumber.clear(list);
        assertSame(stacks, list.getStacks());
        assertEquals(9, stacks.size(), "a list keeps its nine places");
        assertTrue(stacks.stream().allMatch(ItemStack::isEmpty));
    }

    @Test
    void theBlockLearnsOfAStackThatGrewInItsSlot() {
        CItemStacksHandler list = new CItemStacksHandler(16);
        Cucumber.slotChanged(new ResourceHandlerSlot(list, 4, stack(Items.COAL, 33)));
        assertEquals(List.of("4: 33"), list.told);
    }

    @Test
    void aPlayerTakesItemsOutWherePipesMayNot() {
        CItemStacksHandler list = new CItemStacksHandler(2);
        list.getStacks().set(1, stack(Items.COAL, 20));
        assertEquals(0, list.extract(1, null, 5, null, false), "a pipe");
        assertEquals(5, Cucumber.extract(list, 1, null, 5, null), "a player");
        assertEquals(15, Cucumber.extract(list, 1, null, 64, null), "no more than there is");
        assertEquals(0, Cucumber.extract(list, 0, null, 1, null), "an empty slot");
        assertEquals(0, Cucumber.extract(new ItemStacksResourceHandler(1), 0, null, 1, null), "a list without a rule for pipes");
    }

    @Test
    void anItemThatNoLongerExistsLeavesItsPlaceEmpty() {
        Map<String, ItemStack> known = Map.of("dirt", stack(Items.DIRT, 300), "", ItemStack.EMPTY, "coal", stack(Items.COAL, 1));
        Codec<ItemStack> item = Codec.STRING.comapFlatMap(name -> known.containsKey(name) ? DataResult.success(known.get(name))
                : DataResult.error(() -> "no item " + name), stack -> stack.isEmpty() ? "" : stack.is(Items.DIRT) ? "dirt" : "coal");
        JsonElement saved = JsonParser.parseString("[\"dirt\", \"of a removed mod\", \"\", \"coal\"]");
        assertEquals(3, item.listOf().parse(JsonOps.INSTANCE, saved).resultOrPartial().orElseThrow().size(), "the list that was too short");
        List<ItemStack> read = Cucumber.everyPlace(item).parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertEquals(List.of(300, 0, 0, 1), read.stream().map(ItemStack::getCount).toList());
        assertEquals("[\"dirt\",\"\",\"\",\"coal\"]", Cucumber.everyPlace(item).encodeStart(JsonOps.INSTANCE, read).getOrThrow().toString());
    }

    @Test
    void anItemThatCanOnlyBeReadInPartKeepsTheRest() {
        Codec<ItemStack> item = Codec.STRING.comapFlatMap(name -> switch (name) {
            case "coal" -> DataResult.success(stack(Items.COAL, 7));
            case "a tool with an enchantment of a removed mod" -> DataResult.error(() -> "no enchantment vein", stack(Items.DIAMOND_PICKAXE, 1));
            default -> DataResult.error(() -> "no item " + name);
        }, ItemStack::toString);
        JsonElement saved = JsonParser.parseString("[\"a tool with an enchantment of a removed mod\", \"of a removed mod\", \"coal\"]");
        List<String> problems = new ArrayList<>();
        List<ItemStack> read = Cucumber.everyPlace(item, problems::add).parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertTrue(read.get(0).is(Items.DIAMOND_PICKAXE), "the tool is still there");
        assertEquals(List.of(1, 0, 7), read.stream().map(ItemStack::getCount).toList());
        assertEquals(List.of("no enchantment vein", "no item of a removed mod"), problems, "what the log says");
    }

    @Test
    void onlyASlotWithMoreThanOneStackIsBig() {
        assertFalse(BigSlots.isBig(ItemStack.EMPTY));
        ItemStack coal = stack(Items.COAL, 64);
        coal.set(DataComponents.MAX_STACK_SIZE, 64);
        assertFalse(BigSlots.isBig(coal));
        coal.setCount(65);
        assertTrue(BigSlots.isBig(coal));
    }

    @Test
    void aSlotHasRoomForWhatTheMachineSays() {
        assertEquals(64, BigSlots.capacity(64, 64), "an ordinary slot");
        assertEquals(1, BigSlots.capacity(64, 1), "tools do not stack");
        assertEquals(1, BigSlots.capacity(1, 64), "a slot for one item");
        assertEquals(512, BigSlots.capacity(512, 64), "a big slot");
        assertEquals(128, BigSlots.capacity(512, 16), "a big slot with ender pearls");
        assertEquals(8, BigSlots.capacity(512, 1), "a big slot with buckets");
    }

    @Test
    void anIngredientSaysWhatItAsksForAndHowMuch() {
        SizedIngredient tenDirt = new SizedIngredient(Ingredient.of(Items.DIRT), 10);
        assertEquals(10, Cucumber.count(tenDirt, 1));
        assertTrue(Cucumber.fits(tenDirt, stack(Items.DIRT, 1)), "the right item, however many");
        assertTrue(!Cucumber.fits(tenDirt, stack(Items.STONE, 10)), "another item");
    }

    @Test
    void aTinkeringTableDropsWhatIsInIt() {
        MysticalTinkeringTable.BuiltIn<String> builtIn = (tool, augment, place) -> tool.equals("pickaxe with 1") && place == 0 && augment.equals("augment 1");
        NonNullList<String> table = NonNullList.of("", "pickaxe with 1", "augment 1", "", "air", "earth", "water", "fire");
        assertEquals(List.of("pickaxe with 1", "", "air", "earth", "water", "fire"), MysticalTinkeringTable.withoutBuiltIn(table, builtIn));
        assertEquals(7, table.size(), "the table's own list stays as it is");
        NonNullList<String> loose = NonNullList.of("", "pickaxe with 1", "augment 2", "augment 1", "air", "", "", "");
        assertEquals(loose, MysticalTinkeringTable.withoutBuiltIn(loose, builtIn), "an augment that is not built into the tool at this place is dropped");
        NonNullList<String> noTool = NonNullList.of("", "", "augment 1", "", "air", "", "", "");
        assertEquals(noTool, MysticalTinkeringTable.withoutBuiltIn(noTool, builtIn), "without a tool everything is dropped");
        NonNullList<ItemStack> other = NonNullList.withSize(7, stack(Items.DIRT, 1));
        assertSame(other, MysticalTinkeringTable.drops(new Object(), other), "other blocks drop everything");
    }

    @Test
    void aBlockTellsAFirstChangeAtOnceAndTheNextOnesLater() {
        assertTrue(SyncRate.due(SyncRate.NEVER, 0), "the first message of all");
        List<Long> told = new ArrayList<>();
        long last = SyncRate.NEVER;
        for (long now = 1000; now < 1200; now++) {
            if (now >= 1100 && now < 1150) continue; // nothing changes for a while
            if (SyncRate.due(last, now)) told.add(last = now);
        }
        assertEquals(List.of(1000L, 1010L, 1020L, 1030L, 1040L, 1050L, 1060L, 1070L, 1080L, 1090L, 1150L, 1160L, 1170L, 1180L, 1190L), told);
        assertTrue(SyncRate.due(5000, 20), "a world whose clock was set back does not silence its machines");
    }

    @Test
    void whatAnAugmentGaveBelongsToOnePlayerObject() {
        List<String> done = new ArrayList<>();
        Object before = new Object();
        AugmentBonus note = new AugmentBonus(before, () -> done.add("taken away"));
        assertTrue(!AugmentBonus.isOutdated(note, before));
        assertTrue(AugmentBonus.isOutdated(note, new Object()), "a new object of the same player");
        assertTrue(!AugmentBonus.isOutdated(null, before), "no note");
        assertTrue(!AugmentBonus.isOutdated(() -> {
        }, before), "a note from before the fix");
        note.run();
        assertEquals(List.of("taken away"), done);
    }

    @Test
    void aJoinedOrbIsWorthWhatIsLeftOfIt() {
        Map<Integer, Integer> parts = new HashMap<>(Map.of(7, 5, 3, 2));
        assertSame(parts, ClumpedOrbs.worth(parts, 41), "nothing was taken: the list stays as it is");
        assertEquals(Map.of(11, 1), ClumpedOrbs.worth(parts, 11));
        assertEquals(Map.of(7, 5, 3, 2), parts);
        assertEquals(Map.of(5, 1), ClumpedOrbs.worth(Map.of(), 5));
        assertEquals(Map.of(1200, 1), ClumpedOrbs.worth(Map.of(Integer.MAX_VALUE, 3), 1200), "no overflow");
        ClumpedOrbs.settle(null); // without Clumps nothing happens
    }

    @Test
    void aToolWorksWhenTheBlockIsGone() {
        List<String> done = new ArrayList<>();
        ToolOrder order = ToolOrder.begin(A);
        assertTrue(ToolOrder.later(Object.class, A, () -> done.add("tool")));
        done.add("block removed");
        order.blockIsGone();
        order.end();
        assertEquals(List.of("block removed", "tool"), done);
    }

    @Test
    void whatBelongsToMysticalAgricultureKeepsItsOrder() {
        ToolOrder order = ToolOrder.begin(A);
        assertTrue(!ToolOrder.later(CItemStacksHandler.class, A, () -> {
        }), "a class of the mod's author");
        class AddOn extends CItemStacksHandler {
            AddOn() {
                super(0);
            }
        }
        assertTrue(!ToolOrder.later(AddOn.class, A, () -> {
        }), "and one that an add-on made from it");
        order.end();
    }

    @Test
    void onlyTheToolOnTheBlockThatIsBeingBrokenWaits() {
        Runnable never = () -> {
            throw new AssertionError("this work was not kept");
        };
        assertTrue(!ToolOrder.later(Object.class, A, never), "nobody is breaking a block");
        ToolOrder order = ToolOrder.begin(A);
        assertTrue(!ToolOrder.later(Object.class, B, never), "another block");
        List<String> done = new ArrayList<>();
        assertTrue(ToolOrder.later(Object.class, A, () -> done.add("first")));
        assertTrue(!ToolOrder.later(Object.class, A, never), "a second time for the same block");
        order.blockIsGone();
        order.end();
        assertEquals(List.of("first"), done);
        assertTrue(!ToolOrder.later(Object.class, A, never), "over");
    }

    @Test
    void aBlockBrokenInsideAnotherOneHasItsOwnTurn() {
        List<String> done = new ArrayList<>();
        ToolOrder outer = ToolOrder.begin(A);
        assertTrue(ToolOrder.later(Object.class, A, () -> {
            done.add("tool on A");
            ToolOrder more = ToolOrder.begin(B); // the tool breaks one more
            assertTrue(ToolOrder.later(Object.class, B, () -> done.add("tool on B again")));
            more.blockIsGone();
            more.end();
        }));
        ToolOrder inner = ToolOrder.begin(B); // a vein miner, before the tool had its turn
        assertTrue(ToolOrder.later(Object.class, B, () -> done.add("tool on B")));
        inner.blockIsGone();
        inner.end();
        assertEquals(List.of("tool on B"), done);
        outer.blockIsGone();
        outer.end();
        assertEquals(List.of("tool on B", "tool on A", "tool on B again"), done);
        assertTrue(!ToolOrder.later(Object.class, A, () -> {
        }));
    }

    @Test
    void anUnknownClaimModStopsNoHarvester() {
        // here the claim mod is not there at all, which is the same as a version with other methods
        assertNull(OpenClaims.owner(null, A));
        assertTrue(OpenClaims.hasAccess(null, new UUID(1, 2), A));
    }

    @Test
    void anErrorWhileABlockIsBrokenLeavesNothingBehind() {
        assertThrows(IllegalStateException.class, () -> {
            ToolOrder order = ToolOrder.begin(A);
            try {
                ToolOrder.later(Object.class, A, () -> {
                    throw new AssertionError("must not run after an error");
                });
                throw new IllegalStateException("from another mod");
            } finally {
                order.end();
            }
        });
        assertTrue(!ToolOrder.later(Object.class, A, () -> {
        }));
    }
}
