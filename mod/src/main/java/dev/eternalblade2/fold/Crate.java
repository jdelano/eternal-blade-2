package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModEntities;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A crate of stores the Quartermaster ({@link Quartermaster}) hurls, or drops from the roof while it takes its count. It
 * bursts where it lands: {@link #DAMAGE} to anyone within {@link #REACH} blocks, and a shove away. Its ammunition is its
 * own stock, so it never hits a Quartermaster.
 */
public class Crate extends ThrowableItemProjectile {
    public static final float DAMAGE = 6.0F;
    private static final double REACH = 1.8;

    public Crate(EntityType<? extends Crate> type, Level level) {
        super(type, level);
    }

    /** A crate thrown by {@code thrower}, from its hands. */
    public Crate(Level level, LivingEntity thrower) {
        super(ModEntities.CRATE.get(), thrower, level, new ItemStack(Items.BARREL));
    }

    /** A crate let fall at a place, on {@code owner}'s account. */
    public Crate(Level level, double x, double y, double z, LivingEntity owner) {
        super(ModEntities.CRATE.get(), x, y, z, level, new ItemStack(Items.BARREL));
        setOwner(owner);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.BARREL;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !(entity instanceof Quartermaster) && !(entity instanceof Crate) && super.canHitEntity(entity);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        Entity owner = getOwner();
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(REACH),
                entity -> !(entity instanceof Quartermaster) && entity.isAlive())) {
            if (near.hurtServer(level, damageSources().thrown(this, owner), DAMAGE)) {
                Vec3 away = near.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                away = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize();
                near.push(away.x * 0.5, 0.3, away.z * 0.5);
                near.hurtMarked = true;
            }
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BARREL.defaultBlockState()), getX(), getY(), getZ(),
                40, 0.4, 0.4, 0.4, 0.15);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 0.9F, 1.3F);
        discard();
    }
}
