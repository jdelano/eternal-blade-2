package dev.eternalblade2.fold;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Endless Gale's landmarks (DESIGN.md, "The Fold, unfolded"), on its moor:
 *
 * <ul>
 *   <li>{@link Kind#TORS}: a tor, stacked slabs of tuff and stone worn by the wind, leaning and narrowing as they
 *       rise, a few smaller stacks round it.</li>
 *   <li>{@link Kind#SNAGS}: a dead tree bent flat by the wind, its trunk leaning hard over and a few bare boughs
 *       streaming the same way: of Storms' twisted wood, if Storms is there, or stripped dark oak if not.</li>
 * </ul>
 *
 * <p>They all lean north-east, the way the Gale mostly blows ({@link Gale#WIND_FROM}).
 */
public final class GaleFeature extends Feature<NoneFeatureConfiguration> {
    public enum Kind { TORS, SNAGS }

    private final Kind kind;

    public GaleFeature(Kind kind) {
        super(NoneFeatureConfiguration.CODEC);
        this.kind = kind;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        if (!solidGround(level, origin)) return false;
        return kind == Kind.TORS ? tors(level, origin, context.random()) : snag(level, origin, context.random());
    }

    private static boolean solidGround(WorldGenLevel level, BlockPos at) {
        return level.getBlockState(at.below()).isSolidRender() && level.getFluidState(at).isEmpty();
    }

    private static boolean tors(WorldGenLevel level, BlockPos origin, RandomSource random) {
        int count = 1 + random.nextInt(4);
        for (int i = 0; i < count; i++) {
            int dx = i == 0 ? 0 : random.nextInt(9) - 4, dz = i == 0 ? 0 : random.nextInt(9) - 4;
            BlockPos foot = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, origin.offset(dx, 0, dz));
            if (!solidGround(level, foot)) continue;
            int height = i == 0 ? 5 + random.nextInt(5) : 2 + random.nextInt(3);
            int width = i == 0 ? 2 : 1;
            for (int y = -1; y < height; y++) {
                // Leaning downwind a block every few up, and the top third a block narrower.
                int lean = Math.max(0, y) / 3;
                int w = y > height * 2 / 3 ? Math.max(1, width - 1) : width;
                BlockState slab = (y + i) % 3 == 0 ? Blocks.STONE.defaultBlockState() : Blocks.TUFF.defaultBlockState();
                for (int a = 0; a < w; a++) {
                    for (int b = 0; b < w; b++) level.setBlock(foot.offset(lean + a, y, -lean + b), slab, Block.UPDATE_CLIENTS);
                }
            }
        }
        return true;
    }

    private static boolean snag(WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockState wood = twisted();
        int height = 4 + random.nextInt(4);
        BlockPos at = origin;
        for (int y = 0; y < height; y++) {
            level.setBlock(at, axis(wood, y < 2 ? Direction.Axis.Y : Direction.Axis.X), Block.UPDATE_CLIENTS);
            // Bent hard over: from its third block it goes sideways downwind as much as up.
            at = y >= 2 && random.nextBoolean() ? at.east() : at.above();
            if (y >= 2 && random.nextInt(3) == 0) level.setBlock(at.north(), axis(wood, Direction.Axis.Z), Block.UPDATE_CLIENTS);
        }
        // A couple of bare boughs streaming downwind off the top.
        for (int i = 0; i < 2; i++) {
            BlockPos bough = at.offset(1 + i, i - 1, -i);
            if (level.getBlockState(bough).isAir()) level.setBlock(bough, axis(wood, Direction.Axis.X), Block.UPDATE_CLIENTS);
        }
        return true;
    }

    /** Storms' twisted log if Storms is loaded, stripped dark oak if not. */
    private static BlockState twisted() {
        return BuiltInRegistries.BLOCK.getOptional(Identifier.parse("storms:twisted_log")).map(Block::defaultBlockState)
                .orElse(Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
    }

    private static BlockState axis(BlockState state, Direction.Axis axis) {
        return state.hasProperty(BlockStateProperties.AXIS) ? state.setValue(RotatedPillarBlock.AXIS, axis) : state;
    }
}
