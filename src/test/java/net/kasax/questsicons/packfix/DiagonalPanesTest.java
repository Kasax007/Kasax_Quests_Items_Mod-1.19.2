package net.kasax.questsicons.packfix;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadTransform;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadView;
import net.kasax.questsicons.packfix.DiagonalPanes.View;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelDispatcher.MultiPartDefinition;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.multipart.CombinedCondition;
import net.minecraft.client.renderer.block.dispatch.multipart.Condition;
import net.minecraft.client.renderer.block.dispatch.multipart.KeyValueCondition;
import net.minecraft.client.renderer.block.dispatch.multipart.Selector;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Diagonal panes: how a turned part finds its neighbours, and which edges lie between two panes, and where a turned arm ends. */
class DiagonalPanesTest {
    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void aDiagonalPaneIsNamedAfterTheNormalOne() {
        assertEquals(Identifier.parse("minecraft:glass_pane"), DiagonalPanes.normal(Identifier.parse("diagonalwindows:minecraft/glass_pane")));
        assertEquals(Identifier.parse("a:b/c"), DiagonalPanes.normal(Identifier.parse("diagonalwindows:a/b/c")));
        for (String other : new String[]{"minecraft:glass_pane", "diagonalwindows:something", "diagonalwindows:/x", "diagonalfences:minecraft/oak_fence"}) {
            assertNull(DiagonalPanes.normal(Identifier.parse(other)), other);
        }
    }

    @Test
    void theArmOfATurnedPartPointsWhereItsNeighborIs() {
        BlockPos pane = new BlockPos(100, 64, -37);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = View.TURNED.real(pane, pane.relative(side), new BlockPos.MutableBlockPos()).immutable();
            String arm = View.TURNED.arm(side);
            assertEquals(arm.startsWith("north") ? -1 : 1, next.getZ() - pane.getZ(), arm);
            assertEquals(arm.endsWith("west") ? -1 : 1, next.getX() - pane.getX(), arm);
            assertEquals(pane.getY(), next.getY());
            // and the end of the arm, half a block from the middle, lies in the corner between the two
            float x = DiagonalPanes.turnedX(side.getStepX() * 0.5F * DiagonalPanes.STRETCH, side.getStepZ() * 0.5F * DiagonalPanes.STRETCH);
            float z = DiagonalPanes.turnedZ(side.getStepX() * 0.5F * DiagonalPanes.STRETCH, side.getStepZ() * 0.5F * DiagonalPanes.STRETCH);
            assertEquals((next.getX() - pane.getX()) * 0.5F, x, 1.0E-5F, arm);
            assertEquals((next.getZ() - pane.getZ()) * 0.5F, z, 1.0E-5F, arm);
            // a straight part looks where it stands
            assertEquals(pane.relative(side), View.STRAIGHT.real(pane, pane.relative(side), new BlockPos.MutableBlockPos()));
            assertEquals(side.getSerializedName(), View.STRAIGHT.arm(side));
        }
        assertEquals(pane.above(), View.TURNED.real(pane, pane.above(), new BlockPos.MutableBlockPos()));
        assertEquals(pane.offset(2, 1, 0), View.TURNED.real(pane, pane.offset(1, 1, -1), new BlockPos.MutableBlockPos()));
    }

    @Test
    void theBlocksAroundATurnedPartAreAllDifferent() {
        Set<BlockPos> real = new HashSet<>();
        for (BlockPos at : BlockPos.betweenClosed(-1, -1, -1, 1, 1, 1)) {
            real.add(View.TURNED.real(BlockPos.ZERO, at, new BlockPos.MutableBlockPos()).immutable());
        }
        assertEquals(27, real.size());
    }

    @Test
    void otherBlocksAreWhatTheyAre() {
        for (BlockState state : new BlockState[]{Blocks.STONE.defaultBlockState(), Blocks.GLASS_PANE.defaultBlockState(), Blocks.AIR.defaultBlockState()}) {
            assertSame(state, View.STRAIGHT.seen(state));
            assertSame(state, View.TURNED.seen(state));
            assertFalse(DiagonalPanes.isDiagonal(state));
        }
        assertTrue(DiagonalPanes.withDiagonal().isEmpty(), "Diagonal Windows is not there in this test");
    }

    @Test
    void onlyAnEdgeThatGoesOnInTheNextPaneIsLeftOut() {
        BlockState post = Blocks.GLASS_PANE.defaultBlockState();
        BlockState north = post.setValue(BlockStateProperties.NORTH, true);
        QuadView topOfNorth = quad(Direction.UP, 7, 9, 0, 7);
        QuadView topOfPost = quad(Direction.UP, 7, 9, 7, 9);
        QuadView bottomOfEast = quad(Direction.DOWN, 9, 16, 7, 9);
        QuadView sideOfNorth = quad(Direction.WEST, 7, 7, 0, 7);
        assertTrue(PaneModels.isEdgeBetween(topOfNorth, north, null));
        assertFalse(PaneModels.isEdgeBetween(topOfNorth, post, north), "the pane above has no such arm");
        assertFalse(PaneModels.isEdgeBetween(topOfNorth, null, north), "there is no pane above");
        assertTrue(PaneModels.isEdgeBetween(topOfPost, post, null));
        assertFalse(PaneModels.isEdgeBetween(topOfPost, null, post));
        assertFalse(PaneModels.isEdgeBetween(bottomOfEast, null, north));
        assertTrue(PaneModels.isEdgeBetween(bottomOfEast, null, post.setValue(BlockStateProperties.EAST, true)));
        assertFalse(PaneModels.isEdgeBetween(sideOfNorth, north, north), "the glass itself stays");
        assertFalse(PaneModels.isEdgeBetween(quad(null, 7, 9, 0, 7), north, north));
    }

    @Test
    void thePostIsTurnedOnlyInTheMiddleOfADiagonalWall() {
        assertTrue(DiagonalPanes.isPostTurned(Set.of("north_east", "south_west")::contains));
        assertTrue(DiagonalPanes.isPostTurned(Set.of("north_west", "south_east")::contains));
        for (Set<String> arms : List.of(Set.<String>of(), Set.of("north_east"), Set.of("north_east", "north_west"), Set.of("south_east", "south_west"),
                Set.of("north_east", "south_west", "north"), Set.of("north", "south"), Set.of("west", "north_east"),
                Set.of("north_east", "south_east", "south_west", "north_west"))) {
            assertFalse(DiagonalPanes.isPostTurned(arms::contains), arms.toString());
        }
        assertFalse(DiagonalPanes.isPostTurned(Blocks.GLASS_PANE.defaultBlockState().setValue(BlockStateProperties.NORTH, true)));
    }

    @Test
    void theSidesOfATurnedArmEndAtThePost() {
        for (boolean alongX : new boolean[]{false, true}) {
            for (int way : new int[]{-1, 1}) {
                for (int side : new int[]{-1, 1}) {
                    // from the end of the arm to the post, twice as high as it is long; the picture goes along with it
                    Corners arm = new Corners(alongX ? Direction.NORTH : Direction.EAST);
                    for (int i = 0; i < 4; i++) {
                        float along = 0.5F + way * (i < 2 ? 8 : 1) / 16F;
                        float across = 0.5F + side / 16F;
                        arm.set(i, alongX ? along : across, i % 3 == 0 ? 0 : 1, alongX ? across : along, i < 2 ? 0 : 7, i % 3 == 0 ? 0 : 16);
                    }
                    PaneModels.reachPost(arm.quad(), alongX, arm.face.getOpposite()::equals);
                    for (int i = 0; i < 4; i++) {
                        float x = (arm.at[i][0] - 0.5F) * (alongX ? DiagonalPanes.STRETCH : 1);
                        float z = (arm.at[i][2] - 0.5F) * (alongX ? 1 : DiagonalPanes.STRETCH);
                        float toSide = Math.max(Math.abs(DiagonalPanes.turnedX(x, z)), Math.abs(DiagonalPanes.turnedZ(x, z)));
                        if (i >= 2) assertEquals(1 / 16F, toSide, 1.0E-5F, "on a side of the post");
                        else assertEquals(0.5F * DiagonalPanes.STRETCH, Math.abs(alongX ? x : z), 1.0E-5F, "the other end stays");
                        // the arm is as long as seven sixteenths of the picture, and the picture is not squeezed
                        assertEquals(16 * (0.5F - Math.abs(alongX ? x : z) / DiagonalPanes.STRETCH), arm.at[i][3], 1.0E-4F);
                        assertEquals(i % 3 == 0 ? 0 : 1, arm.at[i][1]);
                        assertEquals(i % 3 == 0 ? 0 : 16, arm.at[i][4]);
                    }
                }
            }
        }
    }

    @Test
    void otherFacesOfATurnedArmStay() {
        Corners top = new Corners(Direction.UP);
        Corners bars = new Corners(Direction.EAST);
        for (int i = 0; i < 4; i++) {
            top.set(i, (i < 2 ? 7 : 9) / 16F, 1, (i % 3 == 0 ? 0 : 7) / 16F, 1, 2);
            bars.set(i, 0.5F, i % 3 == 0 ? 0 : 1, i < 2 ? 0 : 0.5F, 3, 4);
        }
        for (Corners face : new Corners[]{top, bars}) {
            float[][] before = Arrays.stream(face.at).map(float[]::clone).toArray(float[][]::new);
            PaneModels.reachPost(face.quad(), false, side -> true);
            assertArrayEquals(before, face.at);
        }
    }

    @Test
    void theInnerSidesOfTwoTurnedArmsMeetInTheCorner() {
        // the arm called north and its eastern side, the arm called east and its northern side
        Corners north = new Corners(Direction.EAST);
        Corners east = new Corners(Direction.NORTH);
        for (int i = 0; i < 4; i++) {
            north.set(i, 9 / 16F, i % 3 == 0 ? 0 : 1, (i < 2 ? 0 : 7) / 16F, i < 2 ? 0 : 7, 0);
            east.set(i, (i < 2 ? 16 : 9) / 16F, i % 3 == 0 ? 0 : 1, 7 / 16F, i < 2 ? 0 : 7, 0);
        }
        PaneModels.reachPost(north.quad(), false, Set.of(Direction.NORTH, Direction.EAST)::contains);
        PaneModels.reachPost(east.quad(), true, Set.of(Direction.NORTH, Direction.EAST)::contains);
        for (int i = 2; i < 4; i++) {
            // both end where the two sides cross
            assertEquals(1 / 16F, north.at[i][0] - 0.5F, 1.0E-5F);
            assertEquals(-1 / 16F, (north.at[i][2] - 0.5F) * DiagonalPanes.STRETCH, 1.0E-5F);
            assertEquals(1 / 16F, (east.at[i][0] - 0.5F) * DiagonalPanes.STRETCH, 1.0E-5F);
            assertEquals(-1 / 16F, east.at[i][2] - 0.5F, 1.0E-5F);
            assertEquals(16 * north.at[i][2], north.at[i][3], 1.0E-4F, "the picture is not squeezed");
        }
    }

    @Test
    void theSidesGoOnceAroundTheGlass() {
        int kinds = 0;
        for (int arms = 0; arms < 256; arms++) {
            Set<Direction> straight = arms(arms);
            Set<Direction> turned = arms(arms >> 4);
            // a pane has a diagonal arm only where it has no straight one beside it; and a post that is turned needs none of this
            if (turned.isEmpty() || turned.stream().anyMatch(side -> straight.contains(side) || straight.contains(side.getClockWise()))) continue;
            Set<String> names = new HashSet<>();
            straight.forEach(side -> names.add(View.STRAIGHT.arm(side)));
            turned.forEach(side -> names.add(View.TURNED.arm(side)));
            if (DiagonalPanes.isPostTurned(names::contains)) continue;
            kinds++;
            List<float[][]> sides = new ArrayList<>();
            for (Direction arm : Direction.Plane.HORIZONTAL) {
                if (straight.contains(arm)) {
                    for (Direction face : new Direction[]{arm.getClockWise(), arm.getCounterClockWise()}) {
                        Corners side = side(face, arm, 1 / 16F, 0.5F);
                        assertTrue(PaneModels.trimPost(side.quad(), turned::contains));
                        assertEquals(1 / 16F, side.fromMiddle(arm)[0], 1.0E-6F, "a straight arm stays as it is");
                        sides.add(side.ends());
                    }
                } else {
                    Corners side = side(arm, arm.getClockWise(), -1 / 16F, 1 / 16F);
                    if (PaneModels.trimPost(side.quad(), turned::contains)) sides.add(side.ends());
                }
                if (!turned.contains(arm)) continue;
                for (Direction face : new Direction[]{arm.getClockWise(), arm.getCounterClockWise()}) {
                    Corners side = side(face, arm, 1 / 16F, 0.5F);
                    PaneModels.reachPost(side.quad(), arm.getAxis() == Direction.Axis.X, turned::contains);
                    sides.add(turned(side.ends(), arm));
                }
            }
            for (float[][] side : sides) {
                float[] middle = {(side[0][0] + side[1][0]) / 2, (side[0][1] + side[1][1]) / 2};
                for (Direction arm : straight) assertFalse(isInside(middle, arm.getStepX(), arm.getStepZ()), names + ": a side inside of the glass");
                for (Direction arm : turned) {
                    float x = DiagonalPanes.turnedX(arm.getStepX(), arm.getStepZ());
                    float z = DiagonalPanes.turnedZ(arm.getStepX(), arm.getStepZ());
                    assertFalse(isInside(middle, x, z), names + ": a side inside of the glass");
                }
                for (float[] end : side) {
                    if (Math.hypot(end[0], end[1]) > 0.25) continue; // where the next pane begins
                    long met = sides.stream().flatMap(Arrays::stream).filter(other -> Math.hypot(end[0] - other[0], end[1] - other[1]) < 1.0E-4).count();
                    assertEquals(2, met, names + ": the glass is open at " + end[0] * 16 + ", " + end[1] * 16);
                }
            }
        }
        assertEquals(29, kinds);
    }

    private static Set<Direction> arms(int bits) {
        Set<Direction> arms = EnumSet.noneOf(Direction.class);
        for (Direction side : Direction.Plane.HORIZONTAL) if ((bits >> side.get2DDataValue() & 1) != 0) arms.add(side);
        return arms;
    }

    /** A side of the pane that shows to {@code face}, beside the middle of the block from {@code from} to {@code to} towards {@code along}. */
    private static Corners side(Direction face, Direction along, float from, float to) {
        Corners side = new Corners(face);
        for (int i = 0; i < 4; i++) {
            float at = i < 2 ? from : to;
            float x = 0.5F + face.getStepX() / 16F + along.getStepX() * at;
            float z = 0.5F + face.getStepZ() / 16F + along.getStepZ() * at;
            side.set(i, x, i % 3 == 0 ? 0 : 1, z, 8 + 16 * at, i % 3 == 0 ? 16 : 0);
        }
        return side;
    }

    private static float[][] turned(float[][] ends, Direction arm) {
        float stretchX = arm.getAxis() == Direction.Axis.X ? DiagonalPanes.STRETCH : 1;
        float stretchZ = arm.getAxis() == Direction.Axis.X ? 1 : DiagonalPanes.STRETCH;
        float[][] turned = new float[2][];
        for (int i = 0; i < 2; i++) {
            float x = ends[i][0] * stretchX;
            float z = ends[i][1] * stretchZ;
            turned[i] = new float[]{DiagonalPanes.turnedX(x, z), DiagonalPanes.turnedZ(x, z)};
        }
        return turned;
    }

    private static boolean isInside(float[] at, float armX, float armZ) {
        return at[0] * armX + at[1] * armZ > 1.0E-4 && Math.abs(at[0] * armZ - at[1] * armX) < 1 / 16F - 1.0E-4;
    }

    @Test
    void aTrimmedSideOfThePostKeepsItsPicture() {
        for (Direction face : Direction.Plane.HORIZONTAL) {
            for (Direction arm : new Direction[]{face, face.getCounterClockWise()}) {
                Direction towards = arm == face ? face.getClockWise() : face.getCounterClockWise();
                Corners side = side(face, towards, -1 / 16F, 1 / 16F);
                assertTrue(PaneModels.trimPost(side.quad(), arm::equals));
                assertArrayEquals(new float[]{-1 / 16F, (1 - DiagonalPanes.STRETCH) / 16F}, side.fromMiddle(towards), 1.0E-6F, face + " and the arm " + arm);
                for (int i = 0; i < 4; i++) {
                    float at = side.fromMiddle(towards)[i < 2 ? 0 : 1];
                    assertEquals(8 + 16 * at, side.at[i][3], 1.0E-4F, "the picture is not squeezed");
                    assertEquals(i % 3 == 0 ? 16 : 0, side.at[i][4], 1.0E-4F);
                }
            }
            assertFalse(PaneModels.trimPost(side(face, face.getClockWise(), -1 / 16F, 1 / 16F).quad(), Set.of(face, face.getCounterClockWise())::contains));
            // a piece of the side of which nothing is left, and the bars of iron, which stand in the middle
            assertFalse(PaneModels.trimPost(side(face, face.getClockWise(), 0, 1 / 16F).quad(), face::equals));
            Corners bar = new Corners(face);
            for (int i = 0; i < 4; i++) bar.set(i, 0.5F + face.getStepZ() * (i < 2 ? -1 : 1) / 16F, i % 3 == 0 ? 0 : 1, 0.5F + face.getStepX() * (i < 2 ? -1 : 1) / 16F, 0, 0);
            float[][] before = Arrays.stream(bar.at).map(float[]::clone).toArray(float[][]::new);
            assertTrue(PaneModels.trimPost(bar.quad(), side -> true));
            assertArrayEquals(before, bar.at);
        }
        Corners top = new Corners(Direction.UP);
        assertTrue(PaneModels.trimPost(top.quad(), side -> true));
    }

    @Test
    void aPieceOfASideWithoutAnyHeightIsTrimmedToo() {
        for (Direction face : Direction.Plane.HORIZONTAL) {
            for (int first = 0; first < 4; first++) {
                Corners side = side(face, face.getClockWise(), -1 / 16F, 1 / 16F);
                float[][] at = Arrays.stream(side.at).map(float[]::clone).toArray(float[][]::new);
                for (int i = 0; i < 4; i++) side.set(i, at[(i + first) & 3][0], 0.5F, at[(i + first) & 3][2], at[(i + first) & 3][3], 8);
                assertTrue(PaneModels.trimPost(side.quad(), face::equals));
                for (float[] corner : side.at) {
                    float to = (corner[0] - 0.5F) * face.getClockWise().getStepX() + (corner[2] - 0.5F) * face.getClockWise().getStepZ();
                    assertTrue(Math.abs(to + 1 / 16F) < 1.0E-6F || Math.abs(to - (1 - DiagonalPanes.STRETCH) / 16F) < 1.0E-6F, face + " " + to);
                    assertEquals(8 + 16 * to, corner[3], 1.0E-4F, "the picture is not squeezed");
                }
            }
        }
    }

    /**
     * The post in the middle, beside a turned arm: a glass pane shows only what lies outside of the arm, but between the rods of a railing
     * one sees all of it. The conditions are the ones Diagonal Windows makes out of those of a pane, of bars and of a railing.
     */
    @Test
    void onlyThePostOfGlassIsTrimmed() {
        Condition notTurned = new CombinedCondition(CombinedCondition.Operation.OR, List.of(arms("false", "north_east", "south_west")));
        assertArrayEquals(new float[]{-1 / 16F, (1 - DiagonalPanes.STRETCH) / 16F}, drawnSide(both(arms("false", "north"), notTurned)), 1.0E-6F,
                "a glass pane without an arm to the north");
        float[] whole = {-1 / 16F, 1 / 16F};
        assertArrayEquals(whole, drawnSide(null), "the post of a railing");
        assertArrayEquals(whole, drawnSide(notTurned), "the same after Diagonal Windows");
        assertArrayEquals(whole, drawnSide(both(arms("false", "north", "east", "south", "west"), notTurned)), "the post of bars without arms");
        assertArrayEquals(whole, drawnSide(arms("true", "north", "east", "south", "west")), "the end of a single arm of bars");
        assertArrayEquals(whole, drawnSide(arms("true", "north")), "an arm");
        assertArrayEquals(whole, drawnSide(both(arms("false", "north"), notTurned), Blocks.STONE.defaultBlockState()), "the model drawn for another block");
    }

    /** Where the north side of a post begins and ends when a part with this condition draws it, with a turned arm called north. */
    private static float[] drawnSide(Condition condition) {
        // a normal pane is seen as it is, so its arm to the north stands for the turned one here
        return drawnSide(condition, Blocks.GLASS_PANE.defaultBlockState().setValue(BlockStateProperties.NORTH, true));
    }

    private static float[] drawnSide(Condition condition, BlockState state) {
        Corners side = side(Direction.NORTH, Direction.EAST, -1 / 16F, 1 / 16F);
        ArrayDeque<QuadTransform> transforms = new ArrayDeque<>();
        QuadEmitter emitter = (QuadEmitter) Proxy.newProxyInstance(QuadEmitter.class.getClassLoader(), new Class<?>[]{QuadEmitter.class}, (self, method, args) -> {
            switch (method.getName()) {
                case "pushTransform" -> transforms.push((QuadTransform) args[0]);
                case "popTransform" -> transforms.pop();
                default -> throw new UnsupportedOperationException(method.getName());
            }
            return null;
        });
        BlockAndTintGetter world = (BlockAndTintGetter) Proxy.newProxyInstance(BlockAndTintGetter.class.getClassLoader(), new Class<?>[]{BlockAndTintGetter.class},
                (self, method, args) -> {
                    throw new UnsupportedOperationException(method.getName());
                });
        BlockStateModel.Unbaked post = new DrawnPart(() -> transforms.forEach(transform -> assertTrue(transform.transform(side.quad()))));
        MultiPartDefinition pane = PaneModels.diagonal(new MultiPartDefinition(List.of(new Selector(Optional.ofNullable(condition), post))));
        pane.selectors().getFirst().variant().bake(null).emitQuads(emitter, world, BlockPos.ZERO, state, RandomSource.create(1), face -> false);
        assertTrue(transforms.isEmpty(), "every change is taken back");
        return side.fromMiddle(Direction.EAST);
    }

    private static Condition both(Condition one, Condition other) {
        return new CombinedCondition(CombinedCondition.Operation.AND, List.of(one, other));
    }

    private static Condition arms(String value, String... names) {
        KeyValueCondition.Terms is = new KeyValueCondition.Terms(List.of(new KeyValueCondition.Term(value, false)));
        return new KeyValueCondition(Arrays.stream(names).collect(Collectors.toMap(name -> name, name -> is)));
    }

    @Test
    void aPaneWithoutAWorldAroundItIsDrawnAsBefore() {
        assertFalse(DiagonalPanes.isBesideDiagonal(null, BlockPos.ZERO));
        assertFalse(DiagonalPanes.isBesideDiagonal(EmptyBlockGetter.INSTANCE, null));
        assertFalse(DiagonalPanes.isBesideDiagonal(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        List<String> drawn = new ArrayList<>();
        MultiPartDefinition pane = PaneModels.diagonal(new MultiPartDefinition(List.of(new Selector(Optional.empty(), new TurnedPart(new DrawnPart(() -> drawn.add("turned")))))));
        BlockStateModel part = pane.selectors().getFirst().variant().bake(null);
        part.emitQuads(null, null, null, Blocks.GLASS_PANE.defaultBlockState(), RandomSource.create(1), side -> false);
        part.emitQuads(null, null, BlockPos.ZERO, Blocks.GLASS_PANE.defaultBlockState(), RandomSource.create(1), side -> false);
        assertEquals(List.of("turned", "turned"), drawn);
    }

    /** A part that Diagonal Windows has turned. */
    private record TurnedPart(BlockStateModel.Unbaked part) implements BlockStateModel.Unbaked, PaneModels.Turned {
        @Override
        public BlockStateModel.Unbaked questsicons$unturned() {
            return part;
        }

        @Override
        public Direction questsicons$stretched() {
            return Direction.NORTH;
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
        }

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            return part.bake(baker);
        }
    }

    /** A part that only does this when it is drawn. */
    private record DrawnPart(Runnable drawn) implements BlockStateModel.Unbaked, BlockStateModel {
        @Override
        public void resolveDependencies(Resolver resolver) {
        }

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            return this;
        }

        @Override
        public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
        }

        @Override
        public Material.Baked particleMaterial() {
            return null;
        }

        @Override
        public int materialFlags() {
            return 0;
        }

        @Override
        public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                              Predicate<Direction> cullTest) {
            drawn.run();
        }
    }

    /** The corners of a face that can be changed: x, y, z, u, v. */
    private static final class Corners {
        private final Direction face;
        private final float[][] at = new float[4][5];

        Corners(Direction face) {
            this.face = face;
        }

        void set(int i, float x, float y, float z, float u, float v) {
            at[i] = new float[]{x, y, z, u, v};
        }

        /** Where the side begins and ends, counted from the middle of the block. */
        float[][] ends() {
            assertEquals(at[0][0], at[1][0], 1.0E-6F, "an upright end");
            assertEquals(at[0][2], at[1][2], 1.0E-6F, "an upright end");
            assertEquals(at[2][0], at[3][0], 1.0E-6F, "an upright end");
            assertEquals(at[2][2], at[3][2], 1.0E-6F, "an upright end");
            return new float[][]{{at[0][0] - 0.5F, at[0][2] - 0.5F}, {at[2][0] - 0.5F, at[2][2] - 0.5F}};
        }

        /** How far away from the middle the two ends are towards a side of the block. */
        float[] fromMiddle(Direction towards) {
            float[][] ends = ends();
            return new float[]{ends[0][0] * towards.getStepX() + ends[0][1] * towards.getStepZ(), ends[1][0] * towards.getStepX() + ends[1][1] * towards.getStepZ()};
        }

        MutableQuadView quad() {
            return (MutableQuadView) Proxy.newProxyInstance(MutableQuadView.class.getClassLoader(), new Class<?>[]{MutableQuadView.class}, (self, method, args) ->
                    switch (method.getName()) {
                        case "nominalFace" -> face;
                        case "x" -> at[(int) args[0]][0];
                        case "y" -> at[(int) args[0]][1];
                        case "z" -> at[(int) args[0]][2];
                        case "u" -> at[(int) args[0]][3];
                        case "v" -> at[(int) args[0]][4];
                        case "pos" -> {
                            for (int i = 0; i < 3; i++) at[(int) args[0]][i] = (float) args[1 + i];
                            yield self;
                        }
                        case "uv" -> {
                            for (int i = 0; i < 2; i++) at[(int) args[0]][3 + i] = (float) args[1 + i];
                            yield self;
                        }
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }

    /** A face from {@code x0} to {@code x1} and {@code z0} to {@code z1}, in sixteenths of a block. */
    private static QuadView quad(Direction face, float x0, float x1, float z0, float z1) {
        return (QuadView) Proxy.newProxyInstance(QuadView.class.getClassLoader(), new Class<?>[]{QuadView.class}, (self, method, args) ->
                switch (method.getName()) {
                    case "nominalFace" -> face;
                    case "x" -> ((int) args[0] < 2 ? x0 : x1) / 16;
                    case "z" -> ((int) args[0] % 3 == 0 ? z0 : z1) / 16;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
