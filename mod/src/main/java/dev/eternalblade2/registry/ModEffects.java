package dev.eternalblade2.registry;

import dev.eternalblade2.fold.StillwaterEffect;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.BlightEffect;
import dev.eternalblade2.fold.GlowSicknessEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, EternalBlade2.MODID);

    /** The Blight's spore sickness (fold/BlightEffect). */
    public static final DeferredHolder<MobEffect, BlightEffect> BLIGHT = EFFECTS.register("blight", BlightEffect::new);

    /** The Static Sea's dead water holding a swimmer down (fold/StillwaterEffect). */
    public static final DeferredHolder<MobEffect, StillwaterEffect> STILLWATER = EFFECTS.register("stillwater", StillwaterEffect::new);

    /** The Glow's light burning through whoever stands in it (fold/GlowSicknessEffect). */
    public static final DeferredHolder<MobEffect, GlowSicknessEffect> GLOW_SICKNESS = EFFECTS.register("glow_sickness", GlowSicknessEffect::new);
    /** From a Resonator's or an Entropy Blaze's arc: nothing moves (construct/Paralysis). */
    public static final DeferredHolder<MobEffect, dev.eternalblade2.construct.Paralysis> PARALYSIS = EFFECTS.register("paralysis",
            dev.eternalblade2.construct.Paralysis::new);

    private ModEffects() {}
}
