package dev.eternalblade2.fold;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Shattered Heights' features (DESIGN.md, "The Fold, unfolded"):
 *
 * <ul>
 *   <li>{@link Kind#VOID}: empties the void under the islands. The Fold has no aquifers, so everything open below its
 *       sea level fills with water (and lava at the very bottom) as the land is shaped; in the Heights, where there's
 *       no land under the islands at all, that would be a sea. This runs first in each chunk and drains every column of
 *       the Heights in it, leaving nothing down to the bottom of the world.</li>
 *   <li>{@link Kind#HANGING}: hanging roots and glow-berried vines dangling from the islands' undersides.</li>
 * </ul>
 */
public final class HeightsFeature extends Feature<NoneFeatureConfiguration> {
    public enum Kind { VOID, HANGING }

    private static final int SEA_LEVEL = 48, ISLANDS_TOP = 180, ISLANDS_BOTTOM = 40;
    private final Kind kind;

    public HeightsFeature(Kind kind) {
        super(NoneFeatureConfiguration.CODEC);
        this.kind = kind;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return kind == Kind.VOID ? drain(context.level(), context.origin()) : hang(context.level(), context.origin(), context.random());
    }

    private static boolean inHeights(WorldGenLevel level, BlockPos pos) {
        return level.getBiome(pos).is(Heights.BIOME);
    }

    private static boolean drain(WorldGenLevel level, BlockPos origin) {
        int x0 = origin.getX() & ~15, z0 = origin.getZ() & ~15;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean drained = false;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                if (!inHeights(level, pos.set(x0 + dx, SEA_LEVEL, z0 + dz))) continue;
                for (int y = level.getMinY(); y < SEA_LEVEL; y++) {
                    pos.setY(y);
                    if (level.getFluidState(pos).isEmpty()) continue;
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    drained = true;
                }
            }
        }
        return drained;
    }

    /** From the top down, the first island's underside in this column: roots, or a vine of glow berries. */
    private static boolean hang(WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(origin.getX(), ISLANDS_TOP, origin.getZ());
        if (!inHeights(level, pos)) return false;
        for (int y = ISLANDS_TOP; y > ISLANDS_BOTTOM; y--) {
            pos.setY(y);
            BlockState above = level.getBlockState(pos);
            if (!above.isFaceSturdy(level, pos, Direction.DOWN) || !level.getBlockState(pos.below()).isAir()) continue;
            BlockPos start = pos.below().immutable();
            if (random.nextInt(3) == 0) {
                level.setBlock(start, Blocks.HANGING_ROOTS.defaultBlockState(), Block.UPDATE_CLIENTS);
                return true;
            }
            int length = 2 + random.nextInt(6);
            for (int i = 0; i < length; i++) {
                BlockPos at = start.below(i);
                if (!level.getBlockState(at).isAir()) break;
                boolean last = i == length - 1 || !level.getBlockState(at.below()).isAir();
                BlockState vine = (last ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState()
                        .setValue(CaveVines.BERRIES, random.nextInt(4) == 0);
                level.setBlock(at, vine, Block.UPDATE_CLIENTS);
                if (last) break;
            }
            return true;
        }
        return false;
    }
}
