package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * Stillwater: the Static Sea's dead water holding a swimmer who has no Tidewalker's Astrolabe ({@link StaticSea}). It
 * pulls them down: four times the weight and a fifth of the stroke, so even swimming up they sink, about a block a
 * second, and the depth drowns them. It slows their digging to a tenth, so they can't cut steps out either. It lasts
 * only while they're in the sea's water, so they can climb out where they reach a shore or a wave.
 */
public class StillwaterEffect extends MobEffect {
    public StillwaterEffect() {
        super(MobEffectCategory.HARMFUL, 0x3F6A80);
        addAttributeModifier(Attributes.GRAVITY, EternalBlade2.id("stillwater_weight"), 3.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(NeoForgeMod.SWIM_SPEED, EternalBlade2.id("stillwater_stroke"), -0.8, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, EternalBlade2.id("stillwater_digging"), -0.9, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
