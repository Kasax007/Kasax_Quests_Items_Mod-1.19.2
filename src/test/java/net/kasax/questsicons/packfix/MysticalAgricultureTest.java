package net.kasax.questsicons.packfix;

import com.blakebr0.cucumber.inventory.CItemStacksHandler;
import com.blakebr0.cucumber.inventory.slot.ResourceHandlerSlot;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
