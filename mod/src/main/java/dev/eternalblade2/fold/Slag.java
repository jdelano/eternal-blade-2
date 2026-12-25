package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModEntities;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A glob of slag the Drowned Smith ({@link DrownedSmith}) flings from its forge, and the Crucible Lord
 * ({@link CrucibleLord}) casts from its ladle: it goes straight through the water, the sea doesn't slow it, trailing
 * bubbles there and smoke in the air. It hits for {@link #DAMAGE} and weighs whoever it hits down: Slowness for a few
 * seconds. It never hits a general.
 */
public class Slag extends Fireball {
    public static final float DAMAGE = 7.0F;

    public Slag(EntityType<? extends Slag> type, Level level) {
        super(type, level);
    }

    public Slag(Level level, LivingEntity thrower, Vec3 direction) {
        super(ModEntities.SLAG.get(), thrower, direction, level);
        setItem(new ItemStack(Items.MAGMA_BLOCK));
        accelerationPower = 0.08;
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return isInWater() ? ParticleTypes.BUBBLE : ParticleTypes.LARGE_SMOKE;
    }

    @Override
    protected float getInertia() {
        return 0.98F;
    }

    @Override
    protected float getLiquidInertia() {
        return 0.98F;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !(entity instanceof EternalGeneral) && !(entity instanceof Slag) && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!(level() instanceof ServerLevel level) || !(hit.getEntity() instanceof LivingEntity target)) return;
        if (target.hurtServer(level, damageSources().mobProjectile(this, getOwner() instanceof LivingEntity owner ? owner : null), DAMAGE)) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), getOwner());
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MAGMA_BLOCK.defaultBlockState()), getX(), getY(), getZ(),
                20, 0.3, 0.3, 0.3, 0.1);
        level.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY(), getZ(), 12, 0.4, 0.4, 0.4, 0.05);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.LAVA_EXTINGUISH, SoundSource.HOSTILE, 1.0F, 0.8F);
        discard();
    }
}
