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
    /**
     * The Static Sea lies above this in the sea noise, which takes the router's vegetation slot; it starts where the
     * ground has begun to fall (worldgen/density_function/fold/sea_factor.json, from 0.2 to 0.35) and wins over the
     * Blight where they meet.
     */
    public static final float SEA_ABOVE = 0.25F;
    /** Below this in the sea noise the ground hasn't begun to fall toward a sea. */
    public static final float SHORE_BELOW = 0.2F;
    public static final MapCodec<FoldBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Biome.CODEC.fieldOf("ashen_reach").forGetter(source -> source.ashenReach),
            Biome.CODEC.fieldOf("blight").forGetter(source -> source.blight),
            Biome.CODEC.fieldOf("static_sea").forGetter(source -> source.staticSea)
    ).apply(instance, FoldBiomeSource::new));

    private final Holder<Biome> ashenReach;
    private final Holder<Biome> blight;
    private final Holder<Biome> staticSea;

    public FoldBiomeSource(Holder<Biome> ashenReach, Holder<Biome> blight, Holder<Biome> staticSea) {
        this.ashenReach = ashenReach;
        this.blight = blight;
        this.staticSea = staticSea;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(ashenReach, blight, staticSea);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        Climate.TargetPoint point = sampler.sample(x, y, z);
        if (Climate.unquantizeCoord(point.humidity()) > SEA_ABOVE) return staticSea;
        return Climate.unquantizeCoord(point.temperature()) < BLIGHT_BELOW ? blight : ashenReach;
    }

    /** The sea noise at a quart position (block / 4): the Static Sea lies above {@link #SEA_ABOVE}. */
    public static float sea(Climate.Sampler sampler, int x, int y, int z) {
        return Climate.unquantizeCoord(sampler.sample(x, y, z).humidity());
    }

    /** The region noise at a quart position (block / 4): the Blight lies below {@link #BLIGHT_BELOW}. */
    public static float region(Climate.Sampler sampler, int x, int y, int z) {
        return Climate.unquantizeCoord(sampler.sample(x, y, z).temperature());
    }
}
