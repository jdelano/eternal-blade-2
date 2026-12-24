package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Blight: the spore sickness of the Blight ({@link Blight}). A point of damage a second, through armor, and unlike
 * poison it can kill. The Purity Censer blocks it (data/eternalblade2/tags/mob_effect/relic_blocks/purity_censer).
 */
public class BlightEffect extends MobEffect {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, EternalBlade2.id("blight"));
    public static final int COLOR = 0x6F7A3A;

    public BlightEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        entity.hurtServer(level, entity.damageSources().source(DAMAGE), 1.0F + amplifier);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }
}
