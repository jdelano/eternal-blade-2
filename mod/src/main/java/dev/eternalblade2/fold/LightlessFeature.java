package dev.eternalblade2.fold;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Lightless's landmarks (DESIGN.md, "The Fold, unfolded"), in its sunken dark:
 *
 * <ul>
 *   <li>{@link Kind#PITS}: a sinkhole, a round shaft narrowing as it goes down a dozen or two blocks, sculk at its
 *       bottom: easy to fall into blind.</li>
 *   <li>{@link Kind#SPIRES}: a few thin, pointed spires of polished deepslate.</li>
 *   <li>{@link Kind#SENSORS}: a sculk sensor or two on the ground, which twitch and click at whoever passes.</li>
 * </ul>
 */
public final class LightlessFeature extends Feature<NoneFeatureConfiguration> {
    public enum Kind { PITS, SPIRES, SENSORS }

    private final Kind kind;

    public LightlessFeature(Kind kind) {
        super(NoneFeatureConfiguration.CODEC);
        this.kind = kind;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        if (!level.getBlockState(origin.below()).isSolidRender() || !level.getFluidState(origin).isEmpty()) return false;
        RandomSource random = context.random();
        return switch (kind) {
            case PITS -> pit(level, origin, random);
            case SPIRES -> spires(level, origin, random);
            case SENSORS -> sensors(level, origin, random);
        };
    }

    private static boolean pit(WorldGenLevel level, BlockPos origin, RandomSource random) {
        int radius = 2 + random.nextInt(3), depth = 12 + random.nextInt(14);
        BlockPos top = origin.below();
        for (int d = 0; d < depth; d++) {
            // Narrowing with depth, and wobbling a little.
            double r = radius * (1.0 - 0.45 * d / depth) + random.nextDouble() * 0.4;
            for (int dx = -radius - 1; dx <= radius + 1; dx++) {
                for (int dz = -radius - 1; dz <= radius + 1; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    BlockPos at = top.offset(dx, -d, dz);
                    if (level.getBlockState(at).is(Blocks.BEDROCK)) continue;
                    if (dist <= r) {
                        level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    } else if (dist <= r + 1.0 && !level.getBlockState(at).isAir()) {
                        level.setBlock(at, Blocks.DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
            // Clear what stood over the shaft's mouth.
            if (d == 0) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (dx * dx + dz * dz <= radius * radius) level.setBlock(origin.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        // Sculk over the bottom.
        int bottomR = Math.max(1, (int) Math.round(radius * 0.55));
        for (int dx = -bottomR; dx <= bottomR; dx++) {
            for (int dz = -bottomR; dz <= bottomR; dz++) {
                BlockPos floor = top.offset(dx, -depth, dz);
                if (dx * dx + dz * dz <= bottomR * bottomR && !level.getBlockState(floor).is(Blocks.BEDROCK)) {
                    level.setBlock(floor, Blocks.SCULK.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        return true;
    }

    private static boolean spires(WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockState spire = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        int count = 1 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            BlockPos foot = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG,
                    origin.offset(i == 0 ? 0 : random.nextInt(7) - 3, 0, i == 0 ? 0 : random.nextInt(7) - 3));
            if (!level.getBlockState(foot.below()).isSolidRender()) continue;
            int height = (i == 0 ? 7 : 3) + random.nextInt(i == 0 ? 8 : 4);
            for (int y = -1; y < height; y++) level.setBlock(foot.above(y), spire, Block.UPDATE_CLIENTS);
            level.setBlock(foot.above(height), Blocks.DEEPSLATE_TILE_WALL.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return true;
    }

    private static boolean sensors(WorldGenLevel level, BlockPos origin, RandomSource random) {
        boolean placed = false;
        for (int i = 0; i < 2; i++) {
            BlockPos at = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, origin.offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3));
            if (!level.getBlockState(at.below()).isSolidRender() || !level.getBlockState(at).isAir()) continue;
            level.setBlock(at.below(), Blocks.SCULK.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(at, Blocks.SCULK_SENSOR.defaultBlockState(), Block.UPDATE_CLIENTS);
            placed = true;
        }
        return placed;
    }
}
