package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Glow's crystal (DESIGN.md, "The Fold, unfolded"), on its flats:
 *
 * <ul>
 *   <li>{@link Kind#SPIRES}: a cluster of glowing crystal prisms grown up out of the ground at a slant, all leaning the
 *       same way, the tallest (two blocks thick) in the middle.</li>
 *   <li>{@link Kind#SHARDS}: a scatter of glow shards ({@link GlowShardBlock}) across the ground.</li>
 * </ul>
 */
public final class GlowFeature extends Feature<NoneFeatureConfiguration> {
    public enum Kind { SPIRES, SHARDS }

    private final Kind kind;

    public GlowFeature(Kind kind) {
        super(NoneFeatureConfiguration.CODEC);
        this.kind = kind;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        if (!solidGround(level, origin)) return false;
        return kind == Kind.SPIRES ? spires(level, origin, context.random()) : shards(level, origin, context.random());
    }

    /** Whether there's solid ground under {@code at} and nothing in its way. */
    private static boolean solidGround(WorldGenLevel level, BlockPos at) {
        return level.getBlockState(at.below()).isSolidRender() && level.getBlockState(at).isAir() && level.getFluidState(at).isEmpty();
    }

    private static boolean spires(WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockState crystal = ModBlocks.GLOW_CRYSTAL.get().defaultBlockState();
        // The way the whole cluster leans, as a fraction of a block sideways per block up.
        double angle = random.nextDouble() * Math.PI * 2, lean = 0.15 + random.nextDouble() * 0.3;
        double leanX = Math.cos(angle) * lean, leanZ = Math.sin(angle) * lean;
        int count = 3 + random.nextInt(5);
        for (int i = 0; i < count; i++) {
            int dx = i == 0 ? 0 : random.nextInt(9) - 4, dz = i == 0 ? 0 : random.nextInt(9) - 4;
            BlockPos foot = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, origin.offset(dx, 0, dz));
            if (!solidGround(level, foot)) continue;
            int height = i == 0 ? 8 + random.nextInt(7) : 2 + random.nextInt(6);
            int thick = i == 0 ? 2 : 1;
            // Sunk a block into the ground, so the slant doesn't leave it standing on a corner.
            for (int y = -1; y < height; y++) {
                int ox = (int) Math.round(leanX * Math.max(0, y)), oz = (int) Math.round(leanZ * Math.max(0, y));
                // The thick spire tapers to a point: its top quarter is one block.
                int t = y >= height - Math.max(2, height / 4) ? 1 : thick;
                for (int a = 0; a < t; a++) {
                    for (int b = 0; b < t; b++) level.setBlock(foot.offset(ox + a, y, oz + b), crystal, Block.UPDATE_CLIENTS);
                }
            }
        }
        return true;
    }

    private static boolean shards(WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockState shard = ModBlocks.GLOW_SHARD.get().defaultBlockState();
        boolean placed = false;
        for (int i = 0; i < 12; i++) {
            BlockPos at = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, origin.offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4));
            if (!solidGround(level, at) || !shard.canSurvive(level, at)) continue;
            level.setBlock(at, shard, Block.UPDATE_CLIENTS);
            placed = true;
        }
        return placed;
    }
}
