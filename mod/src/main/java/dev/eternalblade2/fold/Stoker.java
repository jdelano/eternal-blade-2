package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModItems;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.phys.Vec3;

/**
 * The Stoker, the Stokehold's general (DESIGN.md, "The generals"): a furnace of a construct that keeps the generators
 * cold. It comes out of the furnace core the first time a player walks into the Stokehold ({@link FortressSites}), and
 * while it lives Ada's relay won't light.
 *
 * <p>It's fought with the empty gear the player arrives with, so its numbers are a hard fight for an 8-damage sword, not
 * the Eternal scale later generals have (drafts, to be tuned in play; its fire is the danger, since fire goes through
 * armor): {@link #HEALTH} health, burning slams, and a
 * volley of fireballs every few seconds. Below half health it stokes itself: it moves faster, its volleys grow, and
 * every {@link #ERUPT_GAP} ticks it bursts into a ring of fire. Fire and lava don't hurt it.
 *
 * <p>When it falls it drops Entropy's orders to it, which point to the next fortress, and the Purity Censer wakes in
 * every player's Crown, wherever they are ({@link FortressSites}).
 */
public class Stoker extends Monster {
    public static final float HEALTH = 240.0F;
    /** Ticks between volleys, then between volleys and between bursts of fire once it's below half health. */
    private static final int VOLLEY_GAP = 140, VOLLEY_GAP_STOKED = 90, ERUPT_GAP = 180;
    private static final double STOKED_SPEED = 0.32;

    private final ServerBossEvent bossEvent = new ServerBossEvent(UUID.randomUUID(), Component.translatable("entity.eternalblade2.stoker"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private int nextVolley = 60;
    private int nextErupt = ERUPT_GAP;

    public Stoker(EntityType<? extends Stoker> type, Level level) {
        super(type, level);
        this.xpReward = 50;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    private boolean stoked() {
        return getHealth() < getMaxHealth() / 2;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bossEvent.setProgress(getHealth() / getMaxHealth());
        if (stoked() && getAttributeBaseValue(Attributes.MOVEMENT_SPEED) < STOKED_SPEED) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(STOKED_SPEED);
            level.playSound(null, blockPosition(), SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 3.0F, 0.5F);
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;
        if (--nextVolley <= 0 && hasLineOfSight(target)) {
            volley(level, target, stoked() ? 4 : 3);
            nextVolley = stoked() ? VOLLEY_GAP_STOKED : VOLLEY_GAP;
        }
        if (stoked() && --nextErupt <= 0) {
            erupt(level);
            nextErupt = ERUPT_GAP;
        }
    }

    /** Fireballs at the target, spread a little, as a blaze throws them. */
    private void volley(ServerLevel level, LivingEntity target, int count) {
        double dx = target.getX() - getX(), dy = target.getY(0.5) - getY(0.5), dz = target.getZ() - getZ();
        double spread = Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.5;
        for (int i = 0; i < count; i++) {
            Vec3 aim = new Vec3(getRandom().triangle(dx, 2.297 * spread), dy, getRandom().triangle(dz, 2.297 * spread));
            SmallFireball fireball = new SmallFireball(level, this, aim.normalize());
            fireball.setPos(fireball.getX(), getY(0.5) + 0.5, fireball.getZ());
            level.addFreshEntity(fireball);
        }
        level.levelEvent(null, LevelEvent.SOUND_BLAZE_FIREBALL, blockPosition(), 0);
    }

    /** A ring of fire on the floor round it, and anyone close enough set alight. */
    private void erupt(ServerLevel level) {
        BlockPos center = blockPosition();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 < 4 || d2 > 16) continue;
                BlockPos at = center.offset(dx, 0, dz);
                if (level.getBlockState(at).isAir() && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) {
                    level.setBlock(at, BaseFireBlock.getState(level, at), Block.UPDATE_ALL);
                }
            }
        }
        level.sendParticles(ParticleTypes.FLAME, getX(), getY(0.5), getZ(), 60, 2.0, 1.0, 2.0, 0.05);
        level.playSound(null, center, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 3.0F, 0.6F);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.0), e -> e != this)) {
            near.igniteForSeconds(3.0F);
        }
    }

    /** Smoke from its chimney, thicker once it's stoked, and sparks from its grate. Client side only. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide()) return;
        double yaw = Math.toRadians(yBodyRot);
        // The chimney stands at its back, to its left (StokerModel, drawn 1.25 times its size): 5/16 of a block each
        // way and 50/16 up from its feet, before the scaling.
        double leftX = Math.cos(yaw), leftZ = Math.sin(yaw), backX = Math.sin(yaw), backZ = -Math.cos(yaw);
        double x = getX() + (leftX + backX) * 0.39, z = getZ() + (leftZ + backZ) * 0.39, y = getY() + 3.95;
        boolean stoked = getHealth() < getMaxHealth() / 2;
        if (getRandom().nextFloat() < (stoked ? 0.9F : 0.5F)) {
            level().addParticle(stoked ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, x, y, z, 0.0, 0.06, 0.0);
        }
        if (getRandom().nextFloat() < 0.15F) {
            double frontX = -backX, frontZ = -backZ;
            level().addParticle(ParticleTypes.FLAME, getX() + frontX * 0.6, getY() + 1.6, getZ() + frontZ * 0.6,
                    frontX * 0.02, 0.01, frontZ * 0.02);
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit) target.igniteForSeconds(stoked() ? 3.0F : 2.0F);
        return hit;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        FortressSites.get(level.getServer()).markStokerDefeated();
        level.playSound(null, blockPosition(), SoundEvents.BLAZE_DEATH, SoundSource.HOSTILE, 4.0F, 0.5F);
        spawnAtLocation(level, new ItemStack(ModItems.STOKER_ORDERS.get()));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
