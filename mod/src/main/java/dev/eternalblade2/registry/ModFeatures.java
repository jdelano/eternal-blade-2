package dev.eternalblade2.registry;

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

    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, EternalBlade2.MODID);

    /** The Fold's biome source (fold/FoldBiomeSource). */
    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<FoldBiomeSource>> FOLD_BIOMES =
            BIOME_SOURCES.register("fold", () -> FoldBiomeSource.CODEC);

    private ModFeatures() {}
}
