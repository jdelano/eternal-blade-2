package dev.eternalblade2.registry;

import dev.eternalblade2.fold.CinderFeature;
import dev.eternalblade2.fold.GlowFeature;
import dev.eternalblade2.fold.GaleFeature;
import dev.eternalblade2.fold.LightlessFeature;
import dev.eternalblade2.fold.HeightsFeature;
import dev.eternalblade2.fold.SeamFeature;
import dev.eternalblade2.fold.DrownedTowerFeature;
import dev.eternalblade2.fold.StillWaveFeature;
import dev.eternalblade2.EternalBlade2;
import com.mojang.serialization.MapCodec;
import dev.eternalblade2.fold.FoldBiomeSource;
import dev.eternalblade2.fold.UnmadeRuinFeature;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EternalBlade2.MODID);

    /** The ruins of the Meridian towns in the Ashen Reach. */
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> UNMADE_RUIN =
            FEATURES.register("unmade_ruin", UnmadeRuinFeature::new);

    /** The Static Sea's frozen waves, great and small (fold/StillWaveFeature), and its drowned towers. */
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> STILL_WAVE =
            FEATURES.register("still_wave", () -> new StillWaveFeature(true));
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> STILL_SWELL =
            FEATURES.register("still_swell", () -> new StillWaveFeature(false));
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> DROWNED_TOWER =
            FEATURES.register("drowned_tower", DrownedTowerFeature::new);

    /** The Cinderfields' basalt spires and smoking vents (fold/CinderFeature). */
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CINDER_SPIRES =
            FEATURES.register("cinder_spires", () -> new CinderFeature(CinderFeature.Kind.SPIRES));
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CINDER_VENT =
            FEATURES.register("cinder_vent", () -> new CinderFeature(CinderFeature.Kind.VENT));
    /** The Glow's crystal spires and the shards scattered about them (fold/GlowFeature). */
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> GLOW_SPIRES =
            FEATURES.register("glow_spires", () -> new GlowFeature(GlowFeature.Kind.SPIRES));
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> GLOW_SHARDS =
            FEATURES.register("glow_shards", () -> new GlowFeature(GlowFeature.Kind.SHARDS));
    /** The Endless Gale's tors and storm-bent snags (fold/GaleFeature). */
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> GALE_TORS =
            FEATURES.register("gale_tors", () -> new GaleFeature(GaleFeature.Kind.TORS));
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> GALE_SNAGS =
            FEATURES.register("gale_snags", () -> new GaleFeature(GaleFeature.Kind.SNAGS));
    /** The Lightless's pits, spires and sculk sensors (fold/LightlessFeature). */
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> LIGHTLESS_PITS =
            FEATURES.register("lightless_pits", () -> new LightlessFeature(LightlessFeature.Kind.PITS));
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> LIGHTLESS_SPIRES =
            FEATURES.register("lightless_spires", () -> new LightlessFeature(LightlessFeature.Kind.SPIRES));
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> LIGHTLESS_SENSORS =
            FEATURES.register("lightless_sensors", () -> new LightlessFeature(LightlessFeature.Kind.SENSORS));
    /** The Shattered Heights' drained void and hanging roots and vines (fold/HeightsFeature). */
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> HEIGHTS_VOID =
            FEATURES.register("heights_void", () -> new HeightsFeature(HeightsFeature.Kind.VOID));
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> HEIGHTS_HANGING =
            FEATURES.register("heights_hanging", () -> new HeightsFeature(HeightsFeature.Kind.HANGING));
    /** The Seam's tears (fold/SeamFeature). */
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> SEAM_TEARS =
            FEATURES.register("seam_tears", SeamFeature::new);

    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, EternalBlade2.MODID);

    /** The Fold's biome source (fold/FoldBiomeSource). */
    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<FoldBiomeSource>> FOLD_BIOMES =
            BIOME_SOURCES.register("fold", () -> FoldBiomeSource.CODEC);

    private ModFeatures() {}
}
