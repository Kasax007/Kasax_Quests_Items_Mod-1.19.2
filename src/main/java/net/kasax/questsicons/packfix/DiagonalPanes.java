package net.kasax.questsicons.packfix;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * What the panes of Diagonal Windows look like to a model that only knows normal panes (pack fix {@code diagonal_panes}).
 * <p>
 * A pane with a diagonal arm is a block of its own, {@code diagonalwindows:<mod>/<pane>}. Its model is made of the parts of the normal
 * pane: some stand as they do there, the diagonal ones are turned by 45 degrees. A model that looks around itself (connected textures,
 * faces that are hidden between two panes) knows neither that block nor the turn. So every part gets to see the world the way it
 * expects it: a diagonal pane is the normal pane it was made from, and for a turned part the world is turned back, so that the arm it
 * calls north is the one that points north-east.
 */
public final class DiagonalPanes {
    static final String NAMESPACE = "diagonalwindows";
    /** The turned parts are longer: from the middle of a block it is further to a corner than to a side. */
    static final float STRETCH = (float) Math.sqrt(2);
    private static final float HALF = (float) Math.sqrt(0.5);

    private DiagonalPanes() {
    }

    /** How a part of a diagonal pane stands. */
    public enum View {
        STRAIGHT {
            @Override
            String arm(Direction side) {
                return side.getSerializedName();
            }

            @Override
            int realX(int x, int z) {
                return x;
            }

            @Override
            int realZ(int x, int z) {
                return z;
            }
        },
        /** By an eighth of a circle: north is north-east, east is south-east, south is south-west, west is north-west. */
        TURNED {
            @Override
            String arm(Direction side) {
                return switch (side) {
                    case NORTH -> "north_east";
                    case EAST -> "south_east";
                    case SOUTH -> "south_west";
                    default -> "north_west";
                };
            }

            @Override
            int realX(int x, int z) {
                return x - z;
            }

            @Override
            int realZ(int x, int z) {
                return x + z;
            }
        };

        private final Map<BlockState, BlockState> seen = new ConcurrentHashMap<>();

        /** The name of the arm of a diagonal pane that a part of this kind calls {@code side}. */
        abstract String arm(Direction side);

        /** Where a block really is that a part of this kind looks for {@code x} to the east and {@code z} to the south of itself. */
        abstract int realX(int x, int z);

        abstract int realZ(int x, int z);

        /** The real position of a block that a part of the pane at {@code pane} looks for at {@code pos}. */
        public BlockPos.MutableBlockPos real(BlockPos pane, BlockPos pos, BlockPos.MutableBlockPos real) {
            int x = pos.getX() - pane.getX();
            int z = pos.getZ() - pane.getZ();
            return real.set(pane.getX() + realX(x, z), pos.getY(), pane.getZ() + realZ(x, z));
        }

        /** A block as a part of this kind sees it: panes are normal panes with the arms of this kind, all others are what they are. */
        public BlockState seen(BlockState state) {
            Block normal = Panes.NORMAL.get(state.getBlock());
            if (normal == null && (this == STRAIGHT || !Panes.WITH_DIAGONAL.contains(state.getBlock()))) return state;
            return seen.computeIfAbsent(state, one -> look(one, normal == null ? one.getBlock() : normal, this));
        }
    }

    /** Whether a block is a pane with a diagonal arm. */
    public static boolean isDiagonal(BlockState state) {
        return Panes.NORMAL.containsKey(state.getBlock());
    }

    /** Whether the post in the middle of a pane is turned, too: only where nothing but a diagonal wall runs through it. */
    static boolean isPostTurned(BlockState state) {
        return isPostTurned(arm -> state.getBlock().getStateDefinition().getProperty(arm) instanceof BooleanProperty has && state.getValue(has));
    }

    static boolean isPostTurned(Predicate<String> arms) {
        for (Direction side : Direction.Plane.HORIZONTAL) if (arms.test(View.STRAIGHT.arm(side))) return false;
        boolean north = arms.test(View.TURNED.arm(Direction.NORTH));
        boolean east = arms.test(View.TURNED.arm(Direction.EAST));
        return north != east && arms.test(View.TURNED.arm(Direction.SOUTH)) == north && arms.test(View.TURNED.arm(Direction.WEST)) == east;
    }

    /** The normal panes that turn into another block as soon as they get a diagonal arm. */
    public static Set<Block> withDiagonal() {
        return Collections.unmodifiableSet(Panes.WITH_DIAGONAL);
    }

    /** Whether one of the 26 blocks around a pane is a pane with a diagonal arm. Without a world around it (a preview, a hand) there is none. */
    public static boolean isBesideDiagonal(net.minecraft.world.level.BlockGetter level, BlockPos pane) {
        if (level == null || pane == null) return false;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = -1; y <= 1; y++) {
            for (int z = -1; z <= 1; z++) {
                for (int x = -1; x <= 1; x++) {
                    if ((x | y | z) == 0) continue;
                    BlockState near = level.getBlockState(at.setWithOffset(pane, x, y, z));
                    if (near != null && isDiagonal(near)) return true;
                }
            }
        }
        return false;
    }

    /** Where a point of a turned part lies, both counted from the middle of the block. */
    static float turnedX(float x, float z) {
        return (x - z) * HALF;
    }

    static float turnedZ(float x, float z) {
        return (x + z) * HALF;
    }

    /** The normal pane that a diagonal one was made from, by their names; null for all other blocks. */
    static Identifier normal(Identifier id) {
        int slash = id.getPath().indexOf('/');
        if (!id.getNamespace().equals(NAMESPACE) || slash <= 0) return null;
        return Identifier.tryBuild(id.getPath().substring(0, slash), id.getPath().substring(slash + 1));
    }

    static BooleanProperty side(Direction side) {
        return switch (side) {
            case NORTH -> BlockStateProperties.NORTH;
            case EAST -> BlockStateProperties.EAST;
            case SOUTH -> BlockStateProperties.SOUTH;
            case WEST -> BlockStateProperties.WEST;
            default -> throw new IllegalArgumentException("a pane has no arm " + side);
        };
    }

    private static BlockState look(BlockState state, Block normal, View view) {
        BlockState seen = normal.defaultBlockState();
        for (Property<?> property : state.getProperties()) seen = copy(state, seen, property);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            // a pane without diagonal arms has no such property
            boolean arm = state.getBlock().getStateDefinition().getProperty(view.arm(side)) instanceof BooleanProperty has && state.getValue(has);
            seen = seen.setValue(side(side), arm);
        }
        return seen;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> property) {
        return to.trySetValue(property, from.getValue(property));
    }

    /** Looked up when the first model asks, long after all blocks are there. */
    private static final class Panes {
        static final Map<Block, Block> NORMAL = new IdentityHashMap<>();
        static final Set<Block> WITH_DIAGONAL = Collections.newSetFromMap(new IdentityHashMap<>());

        static {
            for (Block block : BuiltInRegistries.BLOCK) {
                Identifier normal = normal(BuiltInRegistries.BLOCK.getKey(block));
                if (normal == null) continue;
                BuiltInRegistries.BLOCK.getOptional(normal).filter(Panes::hasFourArms).ifPresent(pane -> {
                    NORMAL.put(block, pane);
                    WITH_DIAGONAL.add(pane);
                });
            }
        }

        private static boolean hasFourArms(Block pane) {
            return Direction.Plane.HORIZONTAL.stream().allMatch(side -> pane.defaultBlockState().hasProperty(side(side)));
        }
    }
}
