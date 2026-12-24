package dev.eternalblade2.mixin.entity;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.eternalblade2.armor.EternalShield;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A hit the Eternal Armor's shield soaks whole lands without showing on its wearer: no red flash or shaken view, no
 * push, no cry of pain. The hit itself, and what hangs on its having landed, goes on as ever: see {@link EternalShield}.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityShieldMixin {
    /** The red flash and the flinch, sent to everyone who can see it, its victim included. */
    @WrapWithCondition(method = "hurtServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;broadcastDamageEvent(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private boolean eternalblade$noFlinch(ServerLevel level, Entity victim, DamageSource source) {
        return !EternalShield.soaked(victim);
    }

    /** The mark that sends a player the push they were given. */
    @WrapWithCondition(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;markHurt()V"))
    private boolean eternalblade$noPush(LivingEntity victim) {
        return !EternalShield.soaked(victim);
    }

    /** The tilt of the view away from the blow. */
    @WrapWithCondition(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;indicateDamage(DD)V"))
    private boolean eternalblade$noTilt(LivingEntity victim, double xd, double zd) {
        return !EternalShield.soaked(victim);
    }

    @WrapWithCondition(method = "hurtServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;playHurtSound(Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private boolean eternalblade$noCry(LivingEntity victim, DamageSource source) {
        return !EternalShield.soaked(victim);
    }
}
