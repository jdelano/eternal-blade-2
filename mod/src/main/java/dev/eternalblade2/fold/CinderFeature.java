package dev.eternalblade2.fold;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Cinderfields' landmarks (DESIGN.md, "The Fold, unfolded"), on the ground and never over lava:
 *
 * <ul>
 *   <li>{@link Kind#SPIRES}: a cluster of basalt spires, the tallest in the middle.</li>
 *   <li>{@link Kind#VENT}: a low cone of blackstone ringed with magma, a smoke column rising from the fire at its
 *       heart, so the plain smokes in every direction.</li>
 * </ul>
 */
public final class CinderFeature extends Feature<NoneFeatureConfiguration> {
    public enum Kind { SPIRES, VENT }

    private final Kind kind;

    public CinderFeature(Kind kind) {
        super(NoneFeatureConfiguration.CODEC);
        this.kind = kind;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        if (!solidGround(level, origin)) return false;
        return kind == Kind.SPIRES ? spires(level, origin, context.random()) : vent(level, origin, context.random());
    }

    /** Whether there's solid ground under {@code at}, not lava. */
    private static boolean solidGround(WorldGenLevel level, BlockPos at) {
        BlockState below = level.getBlockState(at.below());
        return below.isSolidRender() && !below.is(Blocks.MAGMA_BLOCK) && level.getFluidState(at).isEmpty();
    }

    private static boolean spires(WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockState basalt = Blocks.BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        int count = 2 + random.nextInt(5);
        for (int i = 0; i < count; i++) {
            int dx = i == 0 ? 0 : random.nextInt(7) - 3, dz = i == 0 ? 0 : random.nextInt(7) - 3;
            BlockPos foot = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, origin.offset(dx, 0, dz));
            if (!solidGround(level, foot)) continue;
            int height = (i == 0 ? 6 : 2) + random.nextInt(i == 0 ? 5 : 5) - (Math.abs(dx) + Math.abs(dz)) / 2;
            for (int y = 0; y < Math.max(2, height); y++) level.setBlock(foot.above(y), basalt, Block.UPDATE_CLIENTS);
        }
        return true;
    }

    private static boolean vent(WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockState blackstone = Blocks.BLACKSTONE.defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int d = Math.abs(dx) + Math.abs(dz);
                if (d > 3) continue;
                BlockPos at = origin.offset(dx, 0, dz);
                level.setBlock(at, d <= 1 ? blackstone : (random.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : blackstone), Block.UPDATE_CLIENTS);
                if (d <= 1) level.setBlock(at.above(), blackstone, Block.UPDATE_CLIENTS);
            }
        }
        BlockPos fire = origin.above(2);
        level.setBlock(fire.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true).setValue(CampfireBlock.SIGNAL_FIRE, true),
                Block.UPDATE_CLIENTS);
        return true;
    }
}
