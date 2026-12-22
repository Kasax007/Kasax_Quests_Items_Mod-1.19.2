package net.kasax.questsicons.quest;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A line of quest text that shows items in a grid: a recipe or a building plan.
 * <pre>
 * {grid:BPB/.F./.S. B=minecraft:stone_bricks P=minecraft:stone_pickaxe F=#c:tools S=minecraft:stick result:minecraft:shears}
 * </pre>
 * The rows come first, separated by {@code /}, one character per slot; {@code .} is an empty slot. Then every character
 * gets its item or tag. Optional: {@code result:<item>} (an arrow and the item), {@code count:<n>} for the result and
 * {@code align:left|center|right}.
 */
public record ItemGrid(List<String> rows, Map<Character, ItemSpec> items, @Nullable ItemSpec result, int count, String align) {
    public static final String PREFIX = "{grid:";
    private static final int MAX = 16;

    /** Null when the line is no grid or none of its slots names an item. */
    public static @Nullable ItemGrid parse(String line) {
        String s = line.trim();
        if (!s.startsWith(PREFIX)) return null;
        String[] parts = s.substring(PREFIX.length(), s.endsWith("}") ? s.length() - 1 : s.length()).trim().split("\\s+");
        List<String> rows = List.of(parts[0].split("/", -1));
        if (rows.size() > MAX || rows.stream().anyMatch(r -> r.length() > MAX)) return null;
        Map<Character, ItemSpec> items = new HashMap<>();
        ItemSpec result = null;
        int count = 1;
        String align = "center";
        for (int i = 1; i < parts.length; i++) {
            String p = parts[i];
            if (p.length() > 2 && p.charAt(1) == '=') {
                items.put(p.charAt(0), ItemSpec.of(p.substring(2)));
            } else if (p.startsWith("result:")) {
                result = ItemSpec.of(p.substring(7));
            } else if (p.startsWith("count:")) {
                try {
                    count = Math.max(1, Integer.parseInt(p.substring(6)));
                } catch (NumberFormatException ignored) {
                }
            } else if (p.startsWith("align:")) {
                align = p.substring(6);
            }
        }
        return items.isEmpty() ? null : new ItemGrid(rows, items, result, count, align);
    }

    public int columns() {
        int n = 0;
        for (String r : rows) n = Math.max(n, r.length());
        return n;
    }

    /** The item of a slot; null for an empty one or a character without an item. */
    public @Nullable ItemSpec at(int column, int row) {
        if (row < 0 || row >= rows.size() || column < 0 || column >= rows.get(row).length()) return null;
        return items.get(rows.get(row).charAt(column));
    }
}
