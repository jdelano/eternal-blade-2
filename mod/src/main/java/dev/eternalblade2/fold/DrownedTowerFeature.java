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
import org.jspecify.annotations.Nullable;

/**
 * The drowned towers under the Static Sea (DESIGN.md, "The Fold, unfolded"): Meridian towers that stood where the sea
 * is now, on its floor, their tops anywhere from well under the water to breaking its still surface. Square and
 * hollow, Meridian stone at the corners and brick between; a doorway at the foot, window slits up the walls, a floor
 * every seven blocks with a hole to swim up through, and walls broken off unevenly at the top. Most were cut through
 * by the unmaking, as the Ashen Reach's ruins were ({@link UnmadeRuinFeature.Cut}).
 */
public final class DrownedTowerFeature extends Feature<NoneFeatureConfiguration> {
    private static final int STOREY = 7;

    public DrownedTowerFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int sea = level.getSeaLevel();
        BlockPos foot = context.origin();
        if (foot.getY() > sea - 10) return false;
        int r = 3 + random.nextInt(2);
        int height = Math.max(6, sea - foot.getY() + random.nextInt(15) - 9);
        Direction door = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        UnmadeRuinFeature.@Nullable Cut cut = random.nextInt(3) == 0 ? null
                : UnmadeRuinFeature.Cut.random(foot.above(height / 2 + random.nextInt(Math.max(1, height / 2))), random);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                BlockPos column = foot.offset(dx, 0, dz);
                foundation(level, column, cut);
                boolean wall = Math.abs(dx) == r || Math.abs(dz) == r;
                boolean corner = Math.abs(dx) == r && Math.abs(dz) == r;
                if (!wall) {
                    // A floor each storey, with a hole by one wall to swim up through.
                    boolean hole = dx >= r - 2 && Math.abs(dz) <= 1;
                    set(level, column.below(), stone(), cut);
                    for (int k = STOREY; k < height - 2; k += STOREY) {
                        if (!hole) set(level, column.above(k), brick(random), cut);
                    }
                    continue;
                }
                int h = corner ? height : height - random.nextInt(5);
                boolean middle = dx == 0 || dz == 0;
                for (int k = 0; k < h; k++) {
                    if (middle && k % 4 == 2 && k > 2) continue;
                    if (k < 2 && isDoor(dx, dz, r, door)) continue;
                    set(level, column.above(k), corner ? stone() : brick(random), cut);
                }
            }
        }
        return true;
    }

    private static boolean isDoor(int dx, int dz, int r, Direction door) {
        return dx == door.getStepX() * r && dz == door.getStepZ() * r;
    }

    /** Meridian stone down to the sea floor, where it dips under the tower. */
    private static void foundation(WorldGenLevel level, BlockPos column, UnmadeRuinFeature.@Nullable Cut cut) {
        BlockPos.MutableBlockPos at = column.below(2).mutable();
        for (int k = 0; k < 8 && !level.getBlockState(at).isSolidRender(); k++, at.move(Direction.DOWN)) set(level, at, stone(), cut);
    }

    private static BlockState stone() {
        return ModBlocks.MERIDIAN_STONE.get().defaultBlockState();
    }

    private static BlockState brick(RandomSource random) {
        return random.nextInt(5) == 0 ? stone() : ModBlocks.MERIDIAN_BRICKS.get().defaultBlockState();
    }

    /** Sets a block, unless the unmaking took it, or it would cut into a frozen wave. */
    private static void set(WorldGenLevel level, BlockPos at, BlockState state, UnmadeRuinFeature.@Nullable Cut cut) {
        if (cut != null && cut.unmade(at)) return;
        BlockState there = level.getBlockState(at);
        if (there.is(ModBlocks.STILLED_WATER.get()) || there.is(ModBlocks.STILLED_FOAM.get())) return;
        level.setBlock(at, state, Block.UPDATE_CLIENTS);
    }
}
