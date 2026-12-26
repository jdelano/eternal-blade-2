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
     * The Seam lies above this in the same noise, at its far end from the Blight, so the two never meet; it wins over
     * every biome but the Blight, and its ground over theirs (worldgen/density_function/fold/seam_factor.json).
     */
    public static final float SEAM_ABOVE = 0.52F;
    /** Above this in the region noise the land has begun to give way to the Seam: every fortress but its own keeps below it. */
    public static final float SEAM_EDGE = 0.48F;
    /**
     * Below this the Blight's ground is all marsh; between it and {@link #BLIGHT_BELOW} the Ashen Reach's dunes sink into
     * it (worldgen/density_function/fold/blight.json).
     */
    public static final float MARSH_BELOW = -0.45F;
    /**
     * The Static Sea lies above this in the sea noise, which takes the router's vegetation slot; it starts where the
     * ground has begun to fall (worldgen/density_function/fold/sea_factor.json, from 0.2 to 0.35). Where biomes meet,
     * the earlier one in the pack wins: the Blight over the Static Sea, which wins over the Cinderfields, which win
     * over the Glow, which wins over the Endless Gale, which wins over the Lightless and the Shattered Heights (the two ends of one noise), and the terrain follows suit (worldgen/density_function/fold/blight_presence.json).
     */
    public static final float SEA_ABOVE = 0.25F;
    /** Below this in the sea noise the ground hasn't begun to fall toward a sea. */
    public static final float SHORE_BELOW = 0.2F;
    /**
     * The Cinderfields lie above this in the cinder noise, which takes the router's continents slot; the land rises and
     * the lava canyons begin from {@link #CINDER_EDGE} (worldgen/density_function/fold/cinder_factor.json). The Blight
     * and the Static Sea win over them where they meet.
     */
    public static final float CINDER_ABOVE = 0.3F;
    /** Below this in the cinder noise the land hasn't begun to change toward the Cinderfields. */
    public static final float CINDER_EDGE = 0.25F;
    /**
     * The Glow lies above this in the glow noise, which takes the router's erosion slot; the land flattens from
     * {@link #GLOW_EDGE} (worldgen/density_function/fold/glow_factor.json). Every biome before it wins over it.
     */
    public static final float GLOW_ABOVE = 0.3F;
    /** Below this in the glow noise the land hasn't begun to flatten toward the Glow. */
    public static final float GLOW_EDGE = 0.25F;
    /**
     * The Endless Gale lies above this in the gale noise, which takes the router's ridges slot; the land rises into
     * its moor from {@link #GALE_EDGE} (worldgen/density_function/fold/gale_factor.json). Every biome before it wins
     * over it.
     */
    public static final float GALE_ABOVE = 0.3F;
    /** Below this in the gale noise the land hasn't begun to rise toward the Gale. */
    public static final float GALE_EDGE = 0.25F;
    /**
     * The Lightless lies above this in the lightless noise, which takes the router's depth slot; the land sinks into
     * its basin from {@link #LIGHTLESS_EDGE} (worldgen/density_function/fold/lightless_factor.json). Every biome before
     * it wins over it.
     */
    public static final float LIGHTLESS_ABOVE = 0.3F;
    /** Below this in the lightless noise the land hasn't begun to sink toward the Lightless. */
    public static final float LIGHTLESS_EDGE = 0.25F;
    /**
     * The Shattered Heights lie below this in the same noise, at its other end from the Lightless, so the two never
     * meet; the land breaks up into the sky a little inside it (worldgen/density_function/fold/heights_factor.json).
     * Every biome before it wins over it.
     */
    public static final float HEIGHTS_BELOW = -0.27F;
    /** Above this in the lightless noise the land hasn't begun to break up toward the Heights. */
    public static final float HEIGHTS_EDGE = -0.22F;
    public static final MapCodec<FoldBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Biome.CODEC.fieldOf("ashen_reach").forGetter(source -> source.ashenReach),
            Biome.CODEC.fieldOf("blight").forGetter(source -> source.blight),
            Biome.CODEC.fieldOf("static_sea").forGetter(source -> source.staticSea),
            Biome.CODEC.fieldOf("cinderfields").forGetter(source -> source.cinderfields),
            Biome.CODEC.fieldOf("glow").forGetter(source -> source.glow),
            Biome.CODEC.fieldOf("endless_gale").forGetter(source -> source.gale),
            Biome.CODEC.fieldOf("lightless").forGetter(source -> source.lightless),
            Biome.CODEC.fieldOf("shattered_heights").forGetter(source -> source.heights),
            Biome.CODEC.fieldOf("seam").forGetter(source -> source.seam)
    ).apply(instance, FoldBiomeSource::new));

    private final Holder<Biome> ashenReach;
    private final Holder<Biome> blight;
    private final Holder<Biome> staticSea;
    private final Holder<Biome> cinderfields;
    private final Holder<Biome> glow;
    private final Holder<Biome> gale;
    private final Holder<Biome> lightless;
    private final Holder<Biome> heights;
    private final Holder<Biome> seam;

    public FoldBiomeSource(Holder<Biome> ashenReach, Holder<Biome> blight, Holder<Biome> staticSea, Holder<Biome> cinderfields,
                           Holder<Biome> glow, Holder<Biome> gale, Holder<Biome> lightless,
                           Holder<Biome> heights, Holder<Biome> seam) {
        this.ashenReach = ashenReach;
        this.blight = blight;
        this.staticSea = staticSea;
        this.cinderfields = cinderfields;
        this.glow = glow;
        this.gale = gale;
        this.lightless = lightless;
        this.heights = heights;
        this.seam = seam;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(ashenReach, blight, staticSea, cinderfields, glow, gale, lightless, heights, seam);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        Climate.TargetPoint point = sampler.sample(x, y, z);
        if (Climate.unquantizeCoord(point.temperature()) < BLIGHT_BELOW) return blight;
        if (Climate.unquantizeCoord(point.temperature()) > SEAM_ABOVE) return seam;
        if (Climate.unquantizeCoord(point.humidity()) > SEA_ABOVE) return staticSea;
        if (Climate.unquantizeCoord(point.continentalness()) > CINDER_ABOVE) return cinderfields;
        if (Climate.unquantizeCoord(point.erosion()) > GLOW_ABOVE) return glow;
        if (Climate.unquantizeCoord(point.weirdness()) > GALE_ABOVE) return gale;
        if (Climate.unquantizeCoord(point.depth()) > LIGHTLESS_ABOVE) return lightless;
        if (Climate.unquantizeCoord(point.depth()) < HEIGHTS_BELOW) return heights;
        return ashenReach;
    }

    /** The cinder noise at a quart position (block / 4): the Cinderfields lie above {@link #CINDER_ABOVE}. */
    public static float cinder(Climate.Sampler sampler, int x, int y, int z) {
        return Climate.unquantizeCoord(sampler.sample(x, y, z).continentalness());
    }

    /** The lightless noise at a quart position (block / 4): the Lightless lies above {@link #LIGHTLESS_ABOVE}. */
    public static float lightless(Climate.Sampler sampler, int x, int y, int z) {
        return Climate.unquantizeCoord(sampler.sample(x, y, z).depth());
    }

    /** The gale noise at a quart position (block / 4): the Endless Gale lies above {@link #GALE_ABOVE}. */
    public static float gale(Climate.Sampler sampler, int x, int y, int z) {
        return Climate.unquantizeCoord(sampler.sample(x, y, z).weirdness());
    }

    /** The glow noise at a quart position (block / 4): the Glow lies above {@link #GLOW_ABOVE}. */
    public static float glow(Climate.Sampler sampler, int x, int y, int z) {
        return Climate.unquantizeCoord(sampler.sample(x, y, z).erosion());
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
