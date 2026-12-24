package net.kasax.questsicons.packfix;

import com.jaquadro.minecraft.storagedrawers.api.storage.IDrawer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pack fix drawer_balance_loop: how the items of drawers of different size are spread. */
class DrawerBalanceTest {
    /** Storage Drawers' own way (26.3.0.1), to compare with. Null: no result. */
    private static int[] original(int total, int[] capacity) {
        int[] amount = new int[capacity.length];
        for (int round = 0; total > 0; round++) {
            if (round > 1000) return null;
            int open = 0;
            for (int i = 0; i < capacity.length; i++) if (amount[i] < capacity[i]) open++;
            int each = total / open;
            int extra = total - each * open;
            for (int i = 0; i < capacity.length; i++) {
                int add = Math.min(capacity[i] - amount[i], each + (i < extra ? 1 : 0));
                amount[i] += add;
                total -= add;
            }
        }
        return amount;
    }

    /** A drawer that counts like the one of Storage Drawers. */
    private static class Box implements IDrawer {
        final int max;
        int count;
        Runnable onChange = () -> {
        };

        Box(int count, int max) {
            this.count = count;
            this.max = max;
        }

        @Override
        public int getStoredItemCount() {
            return count;
        }

        @Override
        public int getRemainingCapacity() {
            return max - count;
        }

        @Override
        public int adjustStoredItemCount(int amount) {
            int before = count;
            count = Math.clamp((long) count + amount, 0, max);
            if (count != before) onChange.run();
            return Math.abs(amount) - Math.abs(count - before);
        }
    }

    private static int[] counts(List<Box> boxes) {
        return boxes.stream().mapToInt(b -> b.count).toArray();
    }

    @Test
    void differentSizesAreFilledEvenly() {
        assertArrayEquals(new int[]{64, 87, 86, 64}, DrawerBalance.spread(301, new int[]{64, 2048, 2048, 64}));
        assertArrayEquals(new int[]{5, 5, 5, 4, 3, 3}, DrawerBalance.spread(25, new int[]{5, 5, 5, 5, 3, 3}));
    }

    @Test
    void sameSizesComeOutAsBefore() {
        for (int n = 1; n < 9; n++) {
            int[] capacity = new int[n];
            Arrays.fill(capacity, 32);
            for (int total = 0; total <= 32 * n; total++) {
                assertArrayEquals(original(total, capacity), DrawerBalance.spread(total, capacity));
            }
        }
    }

    @Test
    void nothingIsLostAndNothingIsOverfull() {
        Random random = new Random(26);
        int without = 0;
        for (int k = 0; k < 20_000; k++) {
            int[] capacity = random.ints(1 + random.nextInt(9), 1, 70).toArray();
            int total = random.nextInt(Arrays.stream(capacity).sum() + 1);
            int[] amount = DrawerBalance.spread(total, capacity);
            assertEquals(total, Arrays.stream(amount).sum(), () -> Arrays.toString(capacity));
            int lowest = Integer.MAX_VALUE;
            int highest = 0;
            for (int i = 0; i < amount.length; i++) {
                assertTrue(amount[i] >= 0 && amount[i] <= capacity[i]);
                if (amount[i] < capacity[i]) lowest = Math.min(lowest, amount[i]);
                highest = Math.max(highest, amount[i]);
            }
            // even: no drawer that still has room lies more than one item below the fullest one
            if (lowest != Integer.MAX_VALUE) assertTrue(highest - lowest <= 1, Arrays.toString(capacity) + " " + Arrays.toString(amount));
            if (original(total, capacity) == null) without++;
        }
        assertTrue(without > 1000, "among these should be many that need the fix: " + without);
    }

    @Test
    void moreItemsThanRoomAreNotSpread() {
        assertNull(DrawerBalance.spread(11, new int[]{5, 5}));
        assertArrayEquals(new int[]{5, 5}, DrawerBalance.spread(10, new int[]{5, 5}));
        assertArrayEquals(new int[]{0, 0}, DrawerBalance.spread(0, new int[]{0, 0}));
    }

    @Test
    void hugeDrawersDoNotOverflow() {
        int[] capacity = {Integer.MAX_VALUE, Integer.MAX_VALUE, 64};
        assertArrayEquals(new int[]{2_000_000_000, 2_000_000_000, 64}, DrawerBalance.spread(4_000_000_064L, capacity));
    }

    @Test
    void differentSizesAreDoneHereAndSameSizesAreLeftToStorageDrawers() {
        List<Box> boxes = List.of(new Box(64, 64), new Box(200, 2048), new Box(0, 2048), new Box(37, 64));
        assertEquals(List.of(), DrawerBalance.balance(boxes), "nothing is left to do");
        assertArrayEquals(new int[]{64, 87, 86, 64}, counts(boxes));

        List<Box> same = List.of(new Box(64, 64), new Box(0, 64), new Box(3, 64));
        assertEquals(same, DrawerBalance.balance(same));
        assertArrayEquals(new int[]{64, 0, 3}, counts(same), "Storage Drawers balances them, not we");
        assertEquals(List.of(), DrawerBalance.balance(List.of()));
    }

    @Test
    void aDrawerNamedTwiceCountsOnce() {
        Box a = new Box(10, 64);
        Box b = new Box(0, 64);
        assertEquals(List.of(a, b), DrawerBalance.balance(List.of(a, b, a, b)));
        Box small = new Box(0, 4);
        assertEquals(List.of(), DrawerBalance.balance(List.of(a, b, small, a, b, small)));
        assertArrayEquals(new int[]{3, 4, 3}, counts(List.of(small, a, b)));
    }

    @Test
    void creativeVendingStaysOutOfIt() {
        Box vending = new Box(Integer.MAX_VALUE, Integer.MAX_VALUE);
        Box a = new Box(10, 64);
        assertEquals(List.of(a), DrawerBalance.balance(List.of(vending, a)));
        Box b = new Box(0, 4);
        assertEquals(List.of(), DrawerBalance.balance(List.of(vending, a, b)));
        assertArrayEquals(new int[]{Integer.MAX_VALUE, 6, 4}, counts(List.of(vending, a, b)));
    }

    @Test
    void drawersThatHoldMoreThanTheyShouldLoseNothing() {
        List<Box> boxes = List.of(new Box(100, 64), new Box(60, 64), new Box(4, 4));
        assertEquals(List.of(), DrawerBalance.balance(boxes));
        assertArrayEquals(new int[]{100, 60, 4}, counts(boxes), "more items than room: nothing moves");
        boxes = List.of(new Box(100, 64), new Box(0, 64), new Box(0, 4));
        assertEquals(List.of(), DrawerBalance.balance(boxes));
        assertArrayEquals(new int[]{48, 48, 4}, counts(boxes));
    }

    @Test
    void hugeAmountsOfTheSameSizeAreAddedUpRight() {
        List<Box> boxes = List.of(new Box(2_000_000_000, Integer.MAX_VALUE), new Box(1_000_000_000, Integer.MAX_VALUE));
        assertEquals(List.of(), DrawerBalance.balance(boxes), "too many for the sum in Storage Drawers");
        assertArrayEquals(new int[]{1_500_000_000, 1_500_000_000}, counts(boxes));
    }

    @Test
    void whatComesInMeanwhileIsKept() {
        Box small = new Box(4, 4);
        Box big = new Box(0, 64);
        Box other = new Box(20, 64);
        small.onChange = () -> big.count += 5; // something reacts to the first change and puts items into the second drawer
        small.count = 0;
        assertEquals(List.of(), DrawerBalance.balance(List.of(small, big, other)));
        assertArrayEquals(new int[]{4, 13, 8}, counts(List.of(small, big, other)));
    }

    @Test
    void whatIsTakenOutMeanwhileDoesNotComeBack() {
        Box small = new Box(0, 4);
        Box big = new Box(0, 64);
        Box other = new Box(70, 64_000);
        int[] taken = {0};
        small.onChange = () -> { // something reacts to the first drawer and empties the last one, which had 37 items to give
            taken[0] += other.count;
            other.count = 0;
        };
        assertEquals(List.of(), DrawerBalance.balance(List.of(small, big, other)));
        assertEquals(70, Arrays.stream(counts(List.of(small, big, other))).sum() + taken[0]);
    }

    @Test
    void somethingThatReactsAtOnceNeitherLosesNorMultipliesItems() {
        Random random = new Random(24);
        for (int k = 0; k < 20_000; k++) {
            List<Box> boxes = new ArrayList<>(List.of(new Box(random.nextInt(100), 100_000)));
            for (int i = 1 + random.nextInt(5); i > 0; i--) {
                int max = 1 + random.nextInt(70);
                boxes.add(random.nextInt(boxes.size() + 1), new Box(random.nextInt(max + 1), max));
            }
            int before = Arrays.stream(counts(boxes)).sum();
            int[] outside = {0, random.nextInt(4)}; // the items taken out, and how often something still reacts
            for (Box box : boxes) box.onChange = () -> {
                if (outside[1]-- <= 0) return;
                Box one = boxes.get(random.nextInt(boxes.size()));
                int items = Math.clamp(random.nextInt(81) - 40, -one.count, one.max - one.count);
                outside[0] -= items;
                one.adjustStoredItemCount(items);
            };
            assertEquals(List.of(), DrawerBalance.balance(boxes));
            assertEquals(before, Arrays.stream(counts(boxes)).sum() + outside[0]);
        }
    }

    @Test
    void objectsThatAreNoDrawersAreLeftAlone() {
        List<?> others = List.of("a", "b", "a");
        assertSame(others, DrawerBalance.balance(others));
    }
}
