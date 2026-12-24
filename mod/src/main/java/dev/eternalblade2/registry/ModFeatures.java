package dev.eternalblade2.registry;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.UnmadeRuinFeature;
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

    private ModFeatures() {}
}
