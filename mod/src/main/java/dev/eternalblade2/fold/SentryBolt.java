package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A bolt from one of the Bastion's sentries ({@link SentryBlock}): it flies straight, can't be picked up, and is gone
 * as soon as it strikes anything. Entropy's bolts pass through the Siegebreaker; a turned sentry's pass through players
 * and, striking the Siegebreaker, break its guard rather than harming it ({@link Siegebreaker#boltHit}).
 */
public class SentryBolt extends Arrow {
    private static final double BASE_DAMAGE = 1.7;
    private static final int LIFE = 60;
    private boolean turned;

    public SentryBolt(EntityType<? extends SentryBolt> type, Level level) {
        super(type, level);
    }

    public static SentryBolt create(ServerLevel level, Vec3 at, boolean turned) {
        SentryBolt bolt = new SentryBolt(ModEntities.SENTRY_BOLT.get(), level);
        bolt.setPos(at);
        bolt.turned = turned;
        bolt.pickup = AbstractArrow.Pickup.DISALLOWED;
        bolt.setBaseDamage(BASE_DAMAGE);
        bolt.setNoGravity(true);
        return bolt;
    }

    /** Whether a turned sentry shot it. */
    public boolean turned() {
        return turned;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount > LIFE) discard();
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (turned ? entity instanceof Player : entity instanceof Siegebreaker) return false;
        return super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (hit.getEntity() instanceof Siegebreaker breaker) {
            if (turned) breaker.boltHit(this);
            discard();
            return;
        }
        super.onHitEntity(hit);
        if (!level().isClientSide()) discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 4, 0.1, 0.1, 0.1, 0.1);
            discard();
        }
    }
}
