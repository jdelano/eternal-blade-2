package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModBlocks;
import dev.eternalblade2.registry.ModEntities;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A seed pod the Gardener ({@link Gardener}) lobs at anyone out of its reach: it arcs, and bursts where it lands,
 * sprouting a patch of {@link ThornbriarBlock} round the spot, wider when the Gardener is stoked. It hits whoever it
 * strikes for {@link #DAMAGE}. It never hits the Gardener.
 */
public class SeedPod extends ThrowableItemProjectile {
    public static final float DAMAGE = 5.0F;
    private int spread = 1;

    public SeedPod(EntityType<? extends SeedPod> type, Level level) {
        super(type, level);
    }

    public SeedPod(Level level, LivingEntity thrower, int spread) {
        super(ModEntities.SEED_POD.get(), thrower, level, new ItemStack(Items.PITCHER_POD));
        this.spread = spread;
    }

    @Override
    protected Item getDefaultItem() {
        return Items.PITCHER_POD;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.05;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !(entity instanceof Gardener) && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel level && hit.getEntity() instanceof LivingEntity target) {
            target.hurtServer(level, damageSources().thrown(this, getOwner()), DAMAGE);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) return;
        sprout(level, BlockPos.containing(hit.getLocation()));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState()), getX(), getY(), getZ(), 16,
                0.3, 0.3, 0.3, 0.08);
        level.playSound(null, blockPosition(), SoundEvents.SWEET_BERRY_BUSH_PLACE, SoundSource.HOSTILE, 1.5F, 0.6F);
        discard();
    }

    /** Briars on every open spot of ground within {@link #spread} of {@code at}, a little up or down from it. */
    private void sprout(ServerLevel level, BlockPos at) {
        BlockState briar = ModBlocks.THORNBRIAR.get().defaultBlockState();
        for (int dx = -spread; dx <= spread; dx++) {
            for (int dz = -spread; dz <= spread; dz++) {
                if (dx * dx + dz * dz > spread * spread + 1) continue;
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos pos = at.offset(dx, dy, dz);
                    if (level.getBlockState(pos).isAir() && briar.canSurvive(level, pos)) {
                        level.setBlockAndUpdate(pos, briar);
                        break;
                    }
                }
            }
        }
    }
}
