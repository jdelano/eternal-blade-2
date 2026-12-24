package dev.eternalblade2.registry;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.BlightEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, EternalBlade2.MODID);

    /** The Blight's spore sickness (fold/BlightEffect). */
    public static final DeferredHolder<MobEffect, BlightEffect> BLIGHT = EFFECTS.register("blight", BlightEffect::new);

    private ModEffects() {}
}
