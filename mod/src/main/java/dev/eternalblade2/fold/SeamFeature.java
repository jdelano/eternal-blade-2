package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Seam's tears (DESIGN.md, "The Fold, unfolded"): cracks in the Fold's wall hanging in the air a few blocks over
 * the ground, jagged lines of {@link ModBlocks#RIFT} running up and across, home glimpsed through them.
 */
public final class SeamFeature extends Feature<NoneFeatureConfiguration> {
    public SeamFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockState rift = ModBlocks.RIFT.get().defaultBlockState();
        Direction across = random.nextBoolean() ? Direction.EAST : Direction.SOUTH;
        BlockPos at = context.origin().above(3 + random.nextInt(5));
        int height = 10 + random.nextInt(14);
        boolean placed = false;
        for (int i = 0; i < height; i++) {
            // A jagged line: up, and now and then a step across; wider at the middle.
            int width = i > height / 5 && i < height * 4 / 5 ? (i > height / 3 && i < height * 2 / 3 ? 3 : 2) : 1;
            for (int w = 0; w < width; w++) {
                BlockPos pos = at.relative(across, w);
                if (level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, rift, Block.UPDATE_CLIENTS);
                    placed = true;
                }
            }
            at = at.above();
            int step = random.nextInt(5);
            if (step == 0) at = at.relative(across);
            else if (step == 1) at = at.relative(across.getOpposite());
        }
        return placed;
    }
}
