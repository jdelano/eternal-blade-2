package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Static Sea's waves, frozen mid-break (DESIGN.md, "The Fold, unfolded"): ridges of stilled water standing on the
 * flat, still sea, every one of them rolling east, as if the whole sea stopped in one instant.
 *
 * <p>A wave's cross-section, across its ridge: a shell of stilled water round a hollow tube, the back rising from the
 * sea, the crest curling over the top and the lip hanging forward and down, so the tube's mouth opens at the front, low
 * down; a body of stilled water fills in behind it, sloping back down to the sea. Along the ridge the wave tapers off at
 * both ends, its curl shrinking from a full barrel in the middle to a plain roll at the ends. White foam caps the crest
 * and lip, and in a big wave a few drops of spray hang frozen in the air before the lip.
 *
 * <p>Two sizes: the great waves, a dozen blocks and more high with a tube a player can walk through, and the small
 * swells between them, a few blocks high.
 */
public final class StillWaveFeature extends Feature<NoneFeatureConfiguration> {
    /** Where on its circle the shell ends at the back, at the foot of the face: a little short of straight down. */
    private static final double BACK_END = 250.0;
    private final boolean great;

    public StillWaveFeature(boolean great) {
        super(NoneFeatureConfiguration.CODEC);
        this.great = great;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int sea = level.getSeaLevel();
        // Only where the sea is deep: a wave needs water to stand on.
        if (context.origin().getY() > sea - 5) return false;
        // Kept near the middle of its chunk, so the whole wave stays inside the chunks being generated round it.
        int x0 = (context.origin().getX() & ~15) + 8 + random.nextInt(7) - 3;
        int z0 = (context.origin().getZ() & ~15) + 8 + random.nextInt(7) - 3;
        int length = great ? 30 + random.nextInt(14) : 12 + random.nextInt(12);
        double radius = great ? 3.5 + random.nextDouble() * 2.5 : 1.0 + random.nextDouble();
        int thick = great ? 2 : 1;
        double phase = random.nextDouble() * Math.PI * 2;
        int base = sea - 1;
        BlockState water = ModBlocks.STILLED_WATER.get().defaultBlockState();
        BlockState foam = ModBlocks.STILLED_FOAM.get().defaultBlockState();
        for (int dz = -length / 2; dz <= length / 2; dz++) {
            double along = (dz + length / 2.0) / length;
            double taper = Math.pow(Math.sin(Math.PI * along), 0.7);
            double r = radius * taper;
            if (r < 0.8) continue;
            // The lip's angle on the shell's circle: hanging well down in a full barrel, standing up in a roll.
            double curl = great ? Math.pow(taper, 1.5) : 0.0;
            double lip = Mth.lerp(curl, 75.0, -35.0);
            double cx = x0 + Math.round(2.0 * Math.sin(along * Math.PI * 1.3 + phase));
            double cy = base + r + thick;
            double outer = r + thick;
            double back = 1.4 * outer + 1.0;
            int z = z0 + dz;
            for (int x = (int) Math.floor(cx - back); x <= (int) Math.ceil(cx + outer + 3); x++) {
                double dx = x - cx;
                double crestTop = cy + outer;
                double backTop = x <= cx ? base + (crestTop - base) * Math.pow(Math.max(0.0, 1.0 - (cx - x) / back), 1.6) : Double.NEGATIVE_INFINITY;
                for (int y = base - 1; y <= (int) Math.ceil(crestTop) + 3; y++) {
                    double dy = y - cy;
                    double d = Math.sqrt(dx * dx + dy * dy);
                    double angle = Math.toDegrees(Math.atan2(dy, dx));
                    if (angle < -90.0) angle += 360.0;
                    boolean shell = d >= r - 0.5 && d <= outer && angle >= lip && angle <= BACK_END;
                    boolean body = y <= backTop && d > outer;
                    BlockPos at = new BlockPos(x, y, z);
                    if (shell || body) {
                        boolean crest = shell && angle <= lip + 55.0 && d >= outer - 1.0;
                        place(level, at, crest ? foam : water);
                    } else if (great && curl > 0.6 && d > outer + 0.5 && d < outer + 3.5 && angle > lip - 55.0 && angle < lip - 5.0
                            && random.nextInt(9) == 0) {
                        // Spray, frozen where it flew.
                        place(level, at, foam);
                    }
                }
            }
        }
        return true;
    }

    /** Stilled water only takes the place of water or air: a wave never cuts into a tower or the shore. */
    private static void place(WorldGenLevel level, BlockPos at, BlockState state) {
        BlockState there = level.getBlockState(at);
        if (there.isAir() || there.is(Blocks.WATER)) level.setBlock(at, state, Block.UPDATE_CLIENTS);
    }
}
