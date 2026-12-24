package dev.eternalblade2.fold;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * Where the Fold's biomes lie. The Fold's noise router puts its region noise where a world's temperature would be
 * (worldgen/density_function/fold/region); below {@link #BLIGHT_BELOW} it's the Blight, everywhere else the Ashen
 * Reach. The terrain sinks into marsh off the same noise (fold/blight), so the ground and the biome agree.
 *
 * <p>Vanilla's own multi-noise source would do this from a list in the dimension's JSON, but Minecraft marks a world
 * with such a list as experimental and warns every player who loads it; a source of the mod's own doesn't.
 */
public final class FoldBiomeSource extends BiomeSource {
    public static final float BLIGHT_BELOW = -0.25F;
    /**
     * Below this the Blight's ground is all marsh; between it and {@link #BLIGHT_BELOW} the Ashen Reach's dunes sink into
     * it (worldgen/density_function/fold/blight.json).
     */
    public static final float MARSH_BELOW = -0.45F;
    public static final MapCodec<FoldBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Biome.CODEC.fieldOf("ashen_reach").forGetter(source -> source.ashenReach),
            Biome.CODEC.fieldOf("blight").forGetter(source -> source.blight)
    ).apply(instance, FoldBiomeSource::new));

    private final Holder<Biome> ashenReach;
    private final Holder<Biome> blight;

    public FoldBiomeSource(Holder<Biome> ashenReach, Holder<Biome> blight) {
        this.ashenReach = ashenReach;
        this.blight = blight;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(ashenReach, blight);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return region(sampler, x, y, z) < BLIGHT_BELOW ? blight : ashenReach;
    }

    /** The region noise at a quart position (block / 4): the Blight lies below {@link #BLIGHT_BELOW}. */
    public static float region(Climate.Sampler sampler, int x, int y, int z) {
        return Climate.unquantizeCoord(sampler.sample(x, y, z).temperature());
    }
}
