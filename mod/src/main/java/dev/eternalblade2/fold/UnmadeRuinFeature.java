package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jspecify.annotations.Nullable;

/**
 * The ruins of the Meridian towns the Fold unmade, half-buried in the Ashen Reach's ash: houses, towers, colonnades and
 * arches of Meridian stone and brick (the house and tower plans follow The Eternal Blade's Halcyon ruins). Most are
 * cut through by a clean slant where the unmaking took the rest of them, and the broken tops of their walls have
 * crumbled to ash.
 *
 * <p>They gather in towns. The Reach is split into cells {@link #CELL} chunks across; one cell in three has a town, a
 * tower at its middle and a ruin in most chunks within {@link #TOWN_RADIUS} of it. Elsewhere, one chunk in
 * {@link #LONE_ODDS} has a ruin on its own.
 */
public final class UnmadeRuinFeature extends Feature<NoneFeatureConfiguration> {
    private static final int CELL = 8;
    private static final int TOWN_RADIUS = 2;
    private static final int LONE_ODDS = 24;
    /** Chunks a town's middle can be in from its cell's edge, so the whole town stays in the cell. */
    private static final int TOWN_MARGIN = TOWN_RADIUS;

    public UnmadeRuinFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int cx = context.origin().getX() >> 4, cz = context.origin().getZ() >> 4;
        int town = townDistance(level.getSeed(), cx, cz);
        if (town > TOWN_RADIUS ? random.nextInt(LONE_ODDS) != 0 : town > 0 && random.nextInt(5) < 2) return false;
        int x = (cx << 4) + 4 + random.nextInt(8), z = (cz << 4) + 4 + random.nextInt(8);
        Ruin ruin = new Ruin(level, new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), z), random);
        if (town == 0) {
            ruin.tower();
        } else {
            switch (random.nextInt(6)) {
                case 0, 1, 2 -> ruin.house();
                case 3 -> ruin.tower();
                case 4 -> ruin.colonnade();
                default -> ruin.arch();
            }
        }
        return true;
    }

    /** How many chunks (the larger of the two axes) this chunk is from its cell's town; past the radius if there's none. */
    static int townDistance(long seed, int cx, int cz) {
        int gx = Math.floorDiv(cx, CELL), gz = Math.floorDiv(cz, CELL);
        RandomSource cell = RandomSource.create(seed ^ (gx * 341873128712L + gz * 132897987541L));
        if (cell.nextInt(3) != 0) return Integer.MAX_VALUE;
        int span = CELL - 2 * TOWN_MARGIN;
        int tx = gx * CELL + TOWN_MARGIN + cell.nextInt(span), tz = gz * CELL + TOWN_MARGIN + cell.nextInt(span);
        return Math.max(Math.abs(cx - tx), Math.abs(cz - tz));
    }

    /**
     * The slant the unmaking cut a ruin along: everything on one side of a tilted plane through it is gone. The plane
     * always leans so that what's above a missing block is missing too, so nothing is left hanging.
     */
    private record Cut(double px, double py, double pz, double nx, double ny, double nz) {
        static Cut random(BlockPos center, RandomSource random) {
            double angle = random.nextDouble() * Math.PI * 2;
            double up = 0.15 + random.nextDouble() * 0.65;
            double across = Math.sqrt(1 - up * up);
            return new Cut(center.getX() + random.nextInt(5) - 2, center.getY() + 1 + random.nextInt(3), center.getZ() + random.nextInt(5) - 2,
                    Math.cos(angle) * across, up, Math.sin(angle) * across);
        }

        boolean unmade(BlockPos at) {
            return (at.getX() - px) * nx + (at.getY() - py) * ny + (at.getZ() - pz) * nz > 0;
        }
    }

    private static final class Ruin {
        private final WorldGenLevel level;
        /** The ground at the ruin's middle: the first block of air above the ash. */
        private final BlockPos center;
        private final RandomSource random;
        private final Direction along;
        private final @Nullable Cut cut;

        Ruin(WorldGenLevel level, BlockPos center, RandomSource random) {
            this.level = level;
            this.center = center;
            this.random = random;
            this.along = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            this.cut = random.nextInt(4) == 0 ? null : Cut.random(center, random);
        }

        /** Four walls of uneven height round a paved floor, with a doorway and windows, the corners standing tallest. */
        void house() {
            int halfWidth = 2 + random.nextInt(3), halfDepth = 2 + random.nextInt(2), height = 3 + random.nextInt(3);
            Direction across = along.getClockWise();
            for (int i = -halfWidth; i <= halfWidth; i++) {
                for (int j = -halfDepth; j <= halfDepth; j++) {
                    BlockPos column = center.relative(across, i).relative(along, j);
                    boolean sideWall = Math.abs(i) == halfWidth, endWall = Math.abs(j) == halfDepth;
                    foundation(column);
                    if (!sideWall && !endWall) {
                        pave(column);
                        continue;
                    }
                    boolean corner = sideWall && endWall;
                    boolean door = j == halfDepth && i == 0;
                    int h = corner ? height + 1 : height - random.nextInt(3);
                    for (int k = 0; k < h; k++) {
                        if (door && k < 2) continue;
                        if (!corner && !door && k == 2 && Math.floorMod(i + j, 3) == 0) continue;
                        set(column.above(k), corner ? stone() : brick());
                    }
                    if (!corner && h > 0 && random.nextInt(3) == 0) crumble(column.above(h));
                }
            }
        }

        /** The stump of a square tower, taller than anything round it: broken walls, a doorway, hollow inside. */
        void tower() {
            int r = 2 + random.nextInt(2), height = 7 + random.nextInt(6);
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos column = center.offset(dx, 0, dz);
                    foundation(column);
                    boolean wall = Math.abs(dx) == r || Math.abs(dz) == r;
                    if (!wall) {
                        pave(column);
                        for (int k = 0; k < height; k++) clearAsh(column.above(k));
                        continue;
                    }
                    boolean corner = Math.abs(dx) == r && Math.abs(dz) == r;
                    int h = corner ? height : height - random.nextInt(4);
                    for (int k = 0; k < h; k++) set(column.above(k), corner ? stone() : brick());
                    if (!corner && random.nextInt(3) == 0) crumble(column.above(h));
                }
            }
            BlockPos door = center.relative(along, r);
            clearAsh(door);
            clearAsh(door.above());
            unset(door);
            unset(door.above());
        }

        /** A row of pillars, most of them broken off, on a paved strip, with one lying where it fell. */
        void colonnade() {
            int count = 4 + random.nextInt(3);
            int start = -(count - 1) * 3 / 2;
            for (int i = 0; i < count; i++) {
                BlockPos foot = center.relative(along, start + i * 3);
                for (int w = -1; w <= 1; w++) pave(foot.relative(along.getClockWise(), w));
                pillar(foot, 2 + random.nextInt(5));
            }
            BlockPos fallen = center.relative(along.getClockWise(), 3);
            for (int i = 0; i < 3 + random.nextInt(2); i++) {
                BlockPos at = fallen.relative(along, i - 1);
                foundation(at);
                set(at, brick());
            }
        }

        /** Two pillars and the lintel between them, one side often fallen. */
        void arch() {
            int half = 2 + random.nextInt(2), height = 5 + random.nextInt(3);
            boolean broken = random.nextInt(3) == 0;
            Direction across = along.getClockWise();
            for (int side = -1; side <= 1; side += 2) {
                pillar(center.relative(across, side * half), broken && side == 1 ? 2 + random.nextInt(height - 2) : height);
            }
            for (int i = -half; i <= half; i++) {
                if (broken && i > 0) continue;
                set(center.relative(across, i).above(height), i == 0 ? stone() : brick());
            }
        }

        private void pillar(BlockPos foot, int height) {
            foundation(foot);
            for (int k = 0; k < height; k++) set(foot.above(k), k == 0 || k == height - 1 ? stone() : brick());
            if (random.nextInt(3) == 0) crumble(foot.above(height));
        }

        /** Meridian stone from under the ruin's floor down to the ground, where the ash dips below it. */
        private void foundation(BlockPos column) {
            BlockPos.MutableBlockPos at = column.below().mutable();
            for (int k = 0; k < 8 && !level.getBlockState(at).isSolidRender(); k++, at.move(Direction.DOWN)) set(at, stone());
        }

        /** A floor of worn Meridian stone, ash drifted over some of it. */
        private void pave(BlockPos at) {
            set(at.below(), random.nextInt(4) == 0 ? ModBlocks.ASH.get().defaultBlockState() : stone());
        }

        /** The top of a broken wall, crumbled to ash. */
        private void crumble(BlockPos at) {
            if (level.getBlockState(at.below()).isSolidRender()) set(at, ModBlocks.ASH.get().defaultBlockState());
        }

        /**
         * Empties a block the ash has drifted into, so a room or doorway is clear; not where the unmaking took the room
         * too, or the dune would be left with a hole in it.
         */
        private void clearAsh(BlockPos at) {
            if (level.getBlockState(at).is(ModBlocks.ASH.get())) unset(at);
        }

        private void unset(BlockPos at) {
            if (cut != null && cut.unmade(at)) return;
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        private BlockState stone() {
            return ModBlocks.MERIDIAN_STONE.get().defaultBlockState();
        }

        private BlockState brick() {
            return random.nextInt(5) == 0 ? stone() : ModBlocks.MERIDIAN_BRICKS.get().defaultBlockState();
        }

        private void set(BlockPos at, BlockState state) {
            if (cut != null && cut.unmade(at)) return;
            level.setBlock(at, state, Block.UPDATE_CLIENTS);
        }
    }
}
