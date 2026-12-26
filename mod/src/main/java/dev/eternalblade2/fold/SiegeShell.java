package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A shell from the Siegebreaker's mortar ({@link Siegebreaker}): lobbed high to come down on a spot, which a ring of
 * fire marks while it flies. Where it comes down it bursts, hurting everyone near but the Siegebreaker (most at the
 * middle) and throwing them back; it breaks no blocks. A turned sentry it bursts by ({@link SentryBlock}) is knocked
 * back into Entropy's hand.
 */
public class SiegeShell extends ThrowableItemProjectile {
    public static final float DAMAGE = 14.0F;
    public static final double RADIUS = 3.5;
    private static final double SENTRY_RADIUS = 2.6;
    private static final double GRAVITY = 0.05;
    private Vec3 aim = Vec3.ZERO;
    private int fuse = 100;

    public SiegeShell(EntityType<? extends SiegeShell> type, Level level) {
        super(type, level);
    }

    /**
     * A shell from {@code from}, its flight worked out to come down on {@code aim} after about {@code ticks} ticks
     * (allowing for the air slowing it, 0.99 a tick, and its gravity).
     */
    public static SiegeShell lob(ServerLevel level, LivingEntity thrower, Vec3 from, Vec3 aim, int ticks) {
        SiegeShell shell = new SiegeShell(ModEntities.SIEGE_SHELL.get(), level);
        shell.setOwner(thrower);
        shell.setItem(new ItemStack(Items.FIRE_CHARGE));
        shell.setPos(from);
        shell.aim = aim;
        shell.fuse = ticks + 20;
        double k = 99.0 * (1.0 - Math.pow(0.99, ticks));
        Vec3 d = aim.subtract(from);
        shell.setDeltaMovement(d.x / k, (d.y + 99.0 * GRAVITY * ticks) / k - 99.0 * GRAVITY, d.z / k);
        return shell;
    }

    @Override
    protected Item getDefaultItem() {
        return Items.FIRE_CHARGE;
    }

    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !(entity instanceof Siegebreaker) && super.canHitEntity(entity);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 1, 0.05, 0.05, 0.05, 0.0);
        // The ring of fire where it will come down.
        if (tickCount % 2 == 0) {
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8 + tickCount * 0.05;
                level.sendParticles(ParticleTypes.FLAME, aim.x + Math.cos(a) * RADIUS * 0.8, aim.y + 0.15, aim.z + Math.sin(a) * RADIUS * 0.8,
                        1, 0.0, 0.02, 0.0, 0.0);
            }
        }
        if (--fuse <= 0 || (getDeltaMovement().y < 0.0 && getY() <= aim.y + 0.3)) burst(level);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level && !isRemoved()) burst(level);
    }

    private void burst(ServerLevel level) {
        Vec3 at = position();
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 12, 0.8, 0.3, 0.8, 0.0);
        level.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3.0F, 0.7F);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS + 1.0),
                entity -> entity.isAlive() && !(entity instanceof Siegebreaker))) {
            double d = near.position().add(0.0, near.getBbHeight() * 0.5, 0.0).distanceTo(at);
            if (d > RADIUS) continue;
            if (near.hurtServer(level, damageSources().explosion(this, getOwner()), (float) (DAMAGE * (1.0 - 0.5 * d / RADIUS)))) {
                Vec3 away = near.position().subtract(at).multiply(1.0, 0.0, 1.0);
                away = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize();
                near.push(away.x * 0.9, 0.5, away.z * 0.9);
                near.hurtMarked = true;
            }
        }
        // A turned sentry it bursts by goes back to Entropy.
        int r = (int) Math.ceil(SENTRY_RADIUS);
        BlockPos middle = BlockPos.containing(at);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-r, -r, -r), middle.offset(r, r, r))) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof SentryBlock) || !state.getValue(SentryBlock.TURNED)) continue;
            if (Vec3.atCenterOf(pos).distanceTo(at) > SENTRY_RADIUS) continue;
            SentryBlock.setTurned(level, pos.immutable(), false);
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(40.0))) {
                player.sendOverlayMessage(Component.translatable("message.eternalblade2.sentry.knocked"));
            }
        }
        discard();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("aim", Vec3.CODEC, aim);
        output.putInt("fuse", fuse);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        aim = input.read("aim", Vec3.CODEC).orElse(position());
        fuse = input.getIntOr("fuse", 40);
    }
}
