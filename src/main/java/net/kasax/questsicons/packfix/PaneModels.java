package net.kasax.questsicons.packfix;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.ShadeMode;
import net.kasax.questsicons.packfix.DiagonalPanes.View;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelDispatcher.MultiPartDefinition;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.multipart.CombinedCondition;
import net.minecraft.client.renderer.block.dispatch.multipart.KeyValueCondition;
import net.minecraft.client.renderer.block.dispatch.multipart.Selector;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Pack fix {@code diagonal_panes} (only with Diagonal Windows, on the client): the models of diagonal panes and of the panes beside
 * them look around themselves like those of normal panes, see {@link DiagonalPanes}.
 */
public final class PaneModels {
    /** Connected Glass has the edges between two panes on top of each other left out, by the names of its panes. */
    private static final String WITHOUT_EDGES = "connectedglass";
    /** Half as wide as the post in the middle of a pane; the arms begin at its sides. */
    private static final float POST = 1 / 16F;

    private PaneModels() {
    }

    /** A part of a diagonal pane that Diagonal Windows has turned. */
    public interface Turned {
        /** The part of the normal pane, not turned. */
        BlockStateModel.Unbaked questsicons$unturned();

        /** The part is stretched along the axis of this direction before it is turned. */
        Direction questsicons$stretched();
    }

    /** The parts of a diagonal pane, now with an idea of where they are. */
    public static MultiPartDefinition diagonal(MultiPartDefinition pane) {
        return new MultiPartDefinition(pane.selectors().stream()
                .map(part -> new Selector(part.condition(), new UnbakedPart(part.variant(), isSideWithoutArm(part)))).toList());
    }

    /**
     * Whether a part is the side that a pane shows where it has no arm: it asks for this one arm only, and Diagonal Windows adds that the
     * post must not be turned. The posts of railings and bars are no such sides, they are seen between their rods and stay whole.
     */
    static boolean isSideWithoutArm(Selector part) {
        return part.condition().orElse(null) instanceof CombinedCondition both && both.operation() == CombinedCondition.Operation.AND
                && both.terms().getFirst() instanceof KeyValueCondition arm && arm.tests().size() == 1;
    }

    /** The finished models of the game: a normal pane beside a diagonal one connects to it. */
    public static Map<BlockState, BlockStateModel> besideDiagonal(Map<BlockState, BlockStateModel> models) {
        Map<BlockState, BlockStateModel> all = models instanceof IdentityHashMap ? models : new IdentityHashMap<>(models);
        for (Block pane : DiagonalPanes.withDiagonal()) {
            for (BlockState state : pane.getStateDefinition().getPossibleStates()) {
                all.computeIfPresent(state, (one, model) -> new NormalPane(model));
            }
        }
        return all;
    }

    private record UnbakedPart(BlockStateModel.Unbaked part, boolean isSideWithoutArm) implements BlockStateModel.Unbaked {
        @Override
        public void resolveDependencies(Resolver resolver) {
            part.resolveDependencies(resolver);
        }

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            BlockStateModel plain = part.bake(baker);
            if (!(part instanceof Turned turned)) return new Part(plain, plain, View.STRAIGHT, 1, 1, isSideWithoutArm);
            boolean alongX = turned.questsicons$stretched().getAxis() == Direction.Axis.X;
            return new Part(plain, turned.questsicons$unturned().bake(baker), View.TURNED,
                    alongX ? DiagonalPanes.STRETCH : 1, alongX ? 1 : DiagonalPanes.STRETCH, false);
        }
    }

    /**
     * A part of a diagonal pane. Without a place in the world it is the plain one, as before; in the world the part of the normal
     * pane is asked what it looks like there, and turned afterwards.
     */
    private record Part(BlockStateModel plain, BlockStateModel normal, View view, float stretchX, float stretchZ,
                        boolean isSideWithoutArm) implements BlockStateModel {
        @Override
        public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
            plain.collectParts(random, output);
        }

        @Override
        public Material.Baked particleMaterial() {
            return plain.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return plain.materialFlags();
        }

        @Override
        public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                              Predicate<Direction> cullTest) {
            if (level == null || pos == null) {
                plain.emitQuads(emitter, level, pos, state, random, cullTest);
                return;
            }
            BlockState pane = view.seen(state);
            SeenLevel seen = new SeenLevel(level, pos, view);
            boolean turned = view == View.TURNED;
            // the sides of a turned part do not lie on the sides of the block
            Predicate<Direction> hidden = side -> side == null ? cullTest.test(null)
                    : !(turned && side.getAxis().isHorizontal()) && cullTest.test(side) || seen.hides(pane, side);
            BlockState above = withoutEdges(pane) ? samePane(pane, seen, Direction.UP) : null;
            BlockState below = withoutEdges(pane) ? samePane(pane, seen, Direction.DOWN) : null;
            boolean edges = above != null || below != null;
            // the turned arms, where the post in the middle is not turned with them
            BlockState arms = DiagonalPanes.isPostTurned(state) ? null : View.TURNED.seen(state);
            Predicate<Direction> isTurnedArm = side -> arms.getValueOrElse(DiagonalPanes.side(side), false);
            // the one pushed last is asked first: it still sees the part as it stands in the normal pane
            boolean change = turned || isSideWithoutArm && arms != null;
            if (change) emitter.pushTransform(quad -> turned ? turn(quad, arms == null ? null : isTurnedArm) : trimPost(quad, isTurnedArm));
            if (edges) emitter.pushTransform(quad -> !isEdgeBetween(quad, above, below));
            try {
                normal.emitQuads(emitter, seen, pos, pane, random, hidden);
            } finally {
                if (edges) emitter.popTransform();
                if (change) emitter.popTransform();
            }
        }

        /** Like Diagonal Windows turns the parts. {@code arms}: which turned arms there are, or null if the post is turned with them. */
        private boolean turn(MutableQuadView quad, Predicate<Direction> arms) {
            if (arms != null) reachPost(quad, stretchX != 1, arms);
            for (int i = 0; i < 4; i++) {
                float x = (quad.x(i) - 0.5F) * stretchX;
                float z = (quad.z(i) - 0.5F) * stretchZ;
                quad.pos(i, 0.5F + DiagonalPanes.turnedX(x, z), quad.y(i), 0.5F + DiagonalPanes.turnedZ(x, z));
                if (quad.hasNormal(i)) {
                    quad.normal(i, DiagonalPanes.turnedX(quad.normalX(i), quad.normalZ(i)), quad.normalY(i),
                            DiagonalPanes.turnedZ(quad.normalX(i), quad.normalZ(i)));
                }
            }
            Direction face = quad.nominalFace();
            if (quad.cullFace() != null && quad.cullFace().getAxis().isHorizontal()) quad.cullFace(null).nominalFace(face);
            quad.shadeMode(ShadeMode.ENHANCED);
            return true;
        }
    }

    /**
     * The sides of a turned arm go on until they meet the post, or the side of another turned arm. Without this they end a little before
     * it, and coloured glass has a light stripe there. The top and the bottom stay as Diagonal Windows has them.
     *
     * @param arms which turned arms the pane has, by the names of the normal pane
     */
    static void reachPost(MutableQuadView quad, boolean alongX, Predicate<Direction> arms) {
        Direction face = quad.nominalFace();
        if (face == null || face.getAxis().isVertical()) return;
        for (int i = 0; i < 4; i++) {
            float at = (alongX ? quad.x(i) : quad.z(i)) - 0.5F;
            if (Math.abs(Math.abs(at) - POST) > 1.0E-4F) continue;
            for (int j = i + 1; j <= i + 3; j += 2) {
                int next = j & 3;
                float far = (alongX ? quad.x(next) : quad.z(next)) - 0.5F;
                if (Math.abs(quad.y(next) - quad.y(i)) > 1.0E-4F || Math.abs(far) < POST + 1.0E-4F || far * at < 0) continue;
                // The arm is stretched afterwards: then the gap to the post is as long as half the post is wide. Where another arm
                // begins at a right angle, the two sides meet as far from the middle as the arms are half as wide.
                float left = 1 / DiagonalPanes.STRETCH;
                float step = Math.signum(at) * POST * (arms.test(face) ? 1 - left : left);
                float part = step / (far - at);
                quad.uv(i, quad.u(i) - (quad.u(next) - quad.u(i)) * part, quad.v(i) - (quad.v(next) - quad.v(i)) * part);
                quad.pos(i, alongX ? quad.x(i) - step : quad.x(i), quad.y(i), alongX ? quad.z(i) : quad.z(i) - step);
                break;
            }
        }
    }

    /**
     * The sides of a post that is not turned with the arms: what lies inside of a turned arm is cut off. So the sides of the post and the
     * arms go once around the glass, and it is as clear in the middle of a corner as beside it.
     *
     * @param arms which turned arms the pane has, by the names of the normal pane
     * @return whether anything of this side is left
     */
    static boolean trimPost(MutableQuadView quad, Predicate<Direction> arms) {
        Direction face = quad.nominalFace();
        if (face == null || face.getAxis().isVertical()) return true;
        // the arm that is called like this side is the next one clockwise, the other one is called like the side before
        boolean next = arms.test(face);
        boolean before = arms.test(face.getCounterClockWise());
        if (!next && !before) return true;
        boolean alongX = face.getAxis() == Direction.Axis.Z;
        int toArm = (next ? face.getClockWise() : face.getCounterClockWise()).getAxisDirection().getStep();
        float[] at = new float[4];
        for (int i = 0; i < 4; i++) {
            at[i] = ((alongX ? quad.x(i) : quad.z(i)) - 0.5F) * toArm;
            float out = ((alongX ? quad.z(i) : quad.x(i)) - 0.5F) * face.getAxisDirection().getStep();
            if (Math.abs(out - POST) > 1.0E-4F || Math.abs(at[i]) > POST + 1.0E-4F) return true; // not a side of the post
        }
        float end = POST * (1 - DiagonalPanes.STRETCH);
        if (next && before || Math.min(Math.min(at[0], at[1]), Math.min(at[2], at[3])) > end - 1.0E-4F) return false;
        for (int i = 0; i < 4; i++) {
            if (at[i] <= end) continue;
            int along = at[(i + 1) & 3] < at[(i + 3) & 3] ? (i + 1) & 3 : (i + 3) & 3;
            float part = (at[i] - end) / (at[i] - at[along]);
            quad.uv(i, quad.u(i) + (quad.u(along) - quad.u(i)) * part, quad.v(i) + (quad.v(along) - quad.v(i)) * part);
            float cut = 0.5F + end * toArm;
            quad.pos(i, alongX ? cut : quad.x(i), quad.y(i), alongX ? quad.z(i) : cut);
        }
        return true;
    }

    /** A pane without diagonal arms: beside one that has some it sees a normal pane there, everywhere else nothing changes. */
    private record NormalPane(BlockStateModel model) implements BlockStateModel {
        @Override
        public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
            model.collectParts(random, output);
        }

        @Override
        public Material.Baked particleMaterial() {
            return model.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return model.materialFlags();
        }

        @Override
        public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
            return model.particleMaterial(level, pos, state);
        }

        @Override
        public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
            return model.materialFlags(level, pos, state, random);
        }

        @Override
        public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
            return DiagonalPanes.isBesideDiagonal(level, pos) ? null : model.createGeometryKey(level, pos, state, random);
        }

        @Override
        public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                              Predicate<Direction> cullTest) {
            if (!DiagonalPanes.isBesideDiagonal(level, pos)) {
                model.emitQuads(emitter, level, pos, state, random, cullTest);
                return;
            }
            SeenLevel seen = new SeenLevel(level, pos, View.STRAIGHT);
            model.emitQuads(emitter, seen, pos, state, random, side -> cullTest.test(side) || side != null && seen.hides(state, side));
        }
    }

    private static boolean withoutEdges(BlockState pane) {
        return DiagonalPanes.withDiagonal().contains(pane.getBlock())
                && BuiltInRegistries.BLOCK.getKey(pane.getBlock()).getNamespace().equals(WITHOUT_EDGES);
    }

    private static BlockState samePane(BlockState pane, SeenLevel seen, Direction side) {
        BlockState next = seen.getBlockState(seen.pane.relative(side));
        return next.is(pane.getBlock()) ? next : null;
    }

    /** Whether a face is the top or bottom of a part that goes on in the pane above or below (null: there is another block). */
    static boolean isEdgeBetween(QuadView quad, BlockState above, BlockState below) {
        Direction face = quad.nominalFace();
        if (face == null || face.getAxis().isHorizontal()) return false;
        BlockState next = face == Direction.UP ? above : below;
        if (next == null) return false;
        float x = (quad.x(0) + quad.x(1) + quad.x(2) + quad.x(3)) / 4 - 0.5F;
        float z = (quad.z(0) + quad.z(1) + quad.z(2) + quad.z(3)) / 4 - 0.5F;
        if (x * x + z * z < 0.01F) return true; // the post, which every pane has
        return next.getValue(DiagonalPanes.side(Direction.getApproximateNearest(x, 0, z)));
    }

    /** The world as a part of a pane sees it. */
    private static final class SeenLevel implements BlockAndTintGetter {
        private final BlockAndTintGetter level;
        private final BlockPos pane;
        private final View view;
        private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();

        SeenLevel(BlockAndTintGetter level, BlockPos pane, View view) {
            this.level = level;
            this.pane = pane;
            this.view = view;
        }

        /** Whether a side of the pane is hidden by the same pane next to it. */
        boolean hides(BlockState state, Direction side) {
            return state.skipRendering(getBlockState(pane.relative(side)), side);
        }

        private BlockPos real(BlockPos pos) {
            return view.real(pane, pos, at);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            BlockState state = level.getBlockState(real(pos));
            return state == null ? Blocks.AIR.defaultBlockState() : view.seen(state);
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return level.getFluidState(real(pos));
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return level.getBlockEntity(real(pos).immutable());
        }

        @Override
        public Object getBlockEntityRenderData(BlockPos pos) {
            return level.getBlockEntityRenderData(real(pos).immutable());
        }

        @Override
        public boolean hasBiomes() {
            return level.hasBiomes();
        }

        @Override
        public Holder<Biome> getBiomeFabric(BlockPos pos) {
            return level.getBiomeFabric(real(pos).immutable());
        }

        @Override
        public CardinalLighting cardinalLighting() {
            return level.cardinalLighting();
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return level.getLightEngine();
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            return level.getBrightness(layer, real(pos));
        }

        @Override
        public int getRawBrightness(BlockPos pos, int darkening) {
            return level.getRawBrightness(real(pos), darkening);
        }

        @Override
        public boolean canSeeSky(BlockPos pos) {
            return level.canSeeSky(real(pos));
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver color) {
            return level.getBlockTint(real(pos), color);
        }

        @Override
        public int getHeight() {
            return level.getHeight();
        }

        @Override
        public int getMinY() {
            return level.getMinY();
        }
    }
}
