package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Glow sickness: the Glow's light burning through whoever stands in it ({@link Glow}). Every two seconds it does a
 * point of damage and a point more for each level, through armor and the Eternal shield (the damage type is tagged to
 * bypass armor, and the shield takes its share at the armor step), and it tires them, as hunger does. Its level rises
 * the longer they stay. The Leadheart Filter blocks it (data/eternalblade2/tags/mob_effect/relic_blocks/leadheart_filter).
 */
public class GlowSicknessEffect extends MobEffect {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, EternalBlade2.id("glow_sickness"));
    public static final int COLOR = 0x7CE8A0;
    /** Its beat: a multiple of 20, so a top-up every second (as {@link Glow} gives) keeps it. */
    public static final int BEAT = 40;

    public GlowSicknessEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        entity.hurtServer(level, entity.damageSources().source(DAMAGE), 1.0F + amplifier);
        if (entity instanceof Player player) player.causeFoodExhaustion(0.5F * (amplifier + 1));
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % BEAT == 0;
    }
}
