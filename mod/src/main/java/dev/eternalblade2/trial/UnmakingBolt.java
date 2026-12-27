package dev.eternalblade2.trial;

import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.registry.ModItems;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A bolt thrown by the hiders of the trials: the bearers' unmaking ({@link Bearer}), the Quartermaster's clerks' quills
 * ({@link dev.eternalblade2.fold.Clerk}). It flies straight and hurts what it hits; it never hits a hider or a general.
 */
public class UnmakingBolt extends Fireball {
    public static final float DAMAGE = 4.0F;
    private static final double SPEED = 0.7;
    private static final int LIFE = 100;
    private float damage = DAMAGE;

    public UnmakingBolt(EntityType<? extends UnmakingBolt> type, Level level) {
        super(type, level);
    }

    public static UnmakingBolt thrown(ServerLevel level, LivingEntity owner, LivingEntity target) {
        return thrown(level, owner, target, new ItemStack(ModItems.CHARGE.get()), DAMAGE);
    }

    /** A bolt that looks like {@code look} and does {@code damage}. */
    public static UnmakingBolt thrown(ServerLevel level, LivingEntity owner, LivingEntity target, ItemStack look, float damage) {
        UnmakingBolt bolt = new UnmakingBolt(ModEntities.UNMAKING_BOLT.get(), level);
        bolt.setOwner(owner);
        bolt.damage = damage;
        Vec3 at = owner.getEyePosition().add(owner.getLookAngle().scale(0.6));
        bolt.setPos(at);
        bolt.setItem(look);
        Vec3 to = target.getEyePosition().subtract(at);
        bolt.setDeltaMovement(to.lengthSqr() < 1.0E-4 ? Vec3.ZERO : to.normalize().scale(SPEED));
        bolt.accelerationPower = 0.0;
        return bolt;
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.WITCH;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount > LIFE) discard();
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !(entity instanceof Bearer) && !(entity instanceof dev.eternalblade2.fold.EternalGeneral) && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level() instanceof ServerLevel level && hit.getEntity() instanceof LivingEntity target) {
            target.hurtServer(level, damageSources().indirectMagic(this, getOwner()), damage);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.WITCH, getX(), getY(), getZ(), 12, 0.2, 0.2, 0.2, 0.05);
        level.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 1.0F, 0.5F);
        discard();
    }
}
