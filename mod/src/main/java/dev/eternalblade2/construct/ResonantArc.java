package dev.eternalblade2.construct;

import dev.eternalblade2.registry.ModEffects;
import dev.eternalblade2.registry.ModEntities;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Resonator's arc: a crackling crescent, like the Blade's Arc Blade but blue-violet, flying straight and steady.
 * What it hits takes a little damage and is {@link Paralysis paralyzed} for {@link #PARALYSIS} ticks. A shield that
 * blocks it blocks the paralysis too, and a struck arc can be knocked back the way a ghast's fireball can.
 */
public class ResonantArc extends AbstractHurtingProjectile {
    /** What it does, set by what threw it (by its stage). */
    private float damage = Resonator.FIRST_ARC;
    /** Three seconds. */
    public static final int PARALYSIS = 60;
    /** Blocks a tick. */
    public static final double SPEED = 1.4;
    /** Ticks before it fades: about 56 blocks of range. */
    public static final int LIFETIME = 40;

    public ResonantArc(EntityType<? extends ResonantArc> type, Level level) {
        super(type, level);
        this.accelerationPower = 0.0;
    }

    public ResonantArc(Level level, LivingEntity shooter, Vec3 from, Vec3 direction, float damage) {
        this(ModEntities.RESONANT_ARC.get(), level);
        this.damage = damage;
        setOwner(shooter);
        setPos(from.x, from.y - getBbHeight() / 2, from.z);
        setDeltaMovement(direction.normalize().scale(SPEED));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount > LIFETIME) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && !(entity instanceof Construct && getOwner() instanceof Construct);
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (level() instanceof ServerLevel level && hitResult.getEntity() instanceof LivingEntity target) {
            DamageSource source = damageSources().mobProjectile(this, getOwner() instanceof LivingEntity owner ? owner : null);
            if (target.hurtServer(level, source, damage)) {
                target.addEffect(new MobEffectInstance(ModEffects.PARALYSIS, PARALYSIS), getEffectSource());
            }
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (level() instanceof ServerLevel level) {
            Vec3 at = hitResult.getLocation();
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 24, 0.4, 0.4, 0.4, 0.3);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.5F, 1.6F);
            discard();
        }
    }

    @Override
    protected float getInertia() {
        return 1.0F;
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.ELECTRIC_SPARK;
    }

    @Override
    public boolean isOnFire() {
        return false;
    }
}
