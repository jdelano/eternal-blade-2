package dev.eternalblade2.fold;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An echo of the Wayfinder ({@link Wayfinder}): alike in every way but that its lantern doesn't burn. It strikes
 * weakly, lasts {@link #LIFE} ticks, and is gone at a touch, whatever touches it. It drops nothing.
 */
public class WayfinderEcho extends Monster {
    private static final int LIFE = 240;
    /** The false runes its dark lantern shows while the Wayfinder calls a stop, one bit each. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> RUNES =
            net.minecraft.network.syncher.SynchedEntityData.defineId(WayfinderEcho.class, net.minecraft.network.syncher.EntityDataSerializers.INT);

    public WayfinderEcho(EntityType<? extends WayfinderEcho> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RUNES, 0);
    }

    public int runes() {
        return entityData.get(RUNES);
    }

    public void setRunes(int mask) {
        entityData.set(RUNES, mask);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount > LIFE) vanish();
    }

    /** Gone at a touch. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        vanish();
        return false;
    }

    /** Gone, in a puff. */
    public void vanish() {
        if (level() instanceof ServerLevel level && !isRemoved()) {
            level.sendParticles(ParticleTypes.PORTAL, getX(), getY(1.0), getZ(), 30, 0.4, 0.8, 0.4, 0.3);
            level.sendParticles(ParticleTypes.POOF, getX(), getY(0.6), getZ(), 10, 0.3, 0.6, 0.3, 0.02);
            level.playSound(null, blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 1.5F, 1.4F);
        }
        discard();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
