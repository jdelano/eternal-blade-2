package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModItems;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Drowned Smith, the Drowned Foundry's general (DESIGN.md, "The generals"): a smith of verdigris and iron in a
 * diving helmet, kelp hanging off it, working Entropy's forge on the sea floor. It comes out of the forge hall the
 * first time a player walks into the Foundry ({@link FortressSites}), and keeps to it ({@link EternalGeneral}).
 *
 * <p>An Eternal-scale general (drafts, to be tuned in play): a body of {@link #BODY}, eight charged Blade hits. It's
 * heavy: it walks the sea floor rather than swimming, the water doesn't slow or push it, and it never drowns. It brings
 * its hammer down on anyone close, flings {@link Slag} at anyone it can see out of reach, and every so often works the
 * forge's <b>bellows</b>: it stands and draws the water in, a current dragging every player near toward it for
 * {@link #BELLOWS_TIME} ticks, then slams the floor, a shockwave hurting and throwing back anyone close. It doesn't
 * fight back while it works the bellows, which is the time to hit it, if you can keep out of the slam. Below half its
 * body it's stoked: faster, flinging three globs at once, working the bellows more often, its shockwave wider.
 *
 * <p>When it falls it drops Entropy's orders to it, the Foundry drains, and the Ember Core wakes in every player's Crown
 * ({@link FortressSites}).
 */
public class DrownedSmith extends EternalGeneral {
    public static final float BODY = 80_000.0F;
    private static final int SLAG_GAP = 90, SLAG_GAP_STOKED = 60;
    private static final int BELLOWS_GAP = 360, BELLOWS_GAP_STOKED = 240, BELLOWS_TIME = 60;
    /**
     * The bellows' current, a block and a half a second toward it: a player's motion is set afresh each tick, so it
     * doesn't build up, and swimming with the Astrolabe outpaces it.
     */
    private static final double PULL = 0.08, PULL_REACH = 20.0;
    private static final float SLAM_DAMAGE = 12.0F;
    private static final double STOKED_SPEED = 0.32;
    public static final byte THROW_EVENT = 62;
    public static final int THROW_TIME = 10;
    private static final EntityDataAccessor<Boolean> BELLOWS = SynchedEntityData.defineId(DrownedSmith.class, EntityDataSerializers.BOOLEAN);

    private int nextSlag = 60, nextBellows = 240, bellows;
    /** Client side: ticks left of its throwing swing. */
    private int throwTicks;

    public DrownedSmith(EntityType<? extends DrownedSmith> type, Level level) {
        super(type, level, BODY, BossEvent.BossBarColor.BLUE);
        this.xpReward = 150;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.ATTACK_KNOCKBACK, 2.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BELLOWS, false);
    }

    /** No float goal: it sinks, and walks the sea floor. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new BellowsGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new HomeGoal());
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean isWorkingBellows() {
        return entityData.get(BELLOWS);
    }

    @Override
    protected boolean busy() {
        return bellows > 0;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (stoked() && getAttributeBaseValue(Attributes.MOVEMENT_SPEED) < STOKED_SPEED) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(STOKED_SPEED);
            level.playSound(null, blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 2.0F, 0.6F);
        }
        if (bellows > 0) {
            bellowsTick(level);
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;
        if (--nextBellows <= 0) {
            bellows = BELLOWS_TIME;
            entityData.set(BELLOWS, true);
            getNavigation().stop();
            level.playSound(null, blockPosition(), SoundEvents.CONDUIT_ACTIVATE, SoundSource.HOSTILE, 3.0F, 0.5F);
            return;
        }
        if (--nextSlag <= 0 && hasLineOfSight(target) && distanceToSqr(target) > 16.0) {
            fling(level, target, stoked() ? 3 : 1);
            nextSlag = stoked() ? SLAG_GAP_STOKED : SLAG_GAP;
        }
    }

    /** The bellows: the water drawn in toward it, everyone near dragged along; then the slam. */
    private void bellowsTick(ServerLevel level) {
        bellows--;
        Vec3 center = position().add(0.0, 1.0, 0.0);
        List<ServerPlayer> near = level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(PULL_REACH),
                player -> !player.isSpectator() && !player.isCreative() && player.isAlive());
        for (ServerPlayer player : near) {
            Vec3 toward = center.subtract(player.position());
            if (toward.lengthSqr() < 4.0) continue;
            player.push(toward.normalize().scale(PULL));
            player.hurtMarked = true;
        }
        if (bellows % 4 == 0) {
            for (int i = 0; i < 8; i++) {
                double angle = getRandom().nextDouble() * Math.PI * 2, r = 4.0 + getRandom().nextDouble() * 8.0;
                level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX() + Math.cos(angle) * r, getY() + 1.0 + getRandom().nextDouble() * 3.0,
                        getZ() + Math.sin(angle) * r, 0, -Math.cos(angle), 0.0, -Math.sin(angle), 0.4);
            }
        }
        if (bellows > 0) return;
        double reach = stoked() ? 7.0 : 5.0;
        for (LivingEntity near2 : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach), entity -> entity != this && entity.isAlive())) {
            if (near2.hurtServer(level, damageSources().mobAttack(this), SLAM_DAMAGE)) {
                Vec3 away = near2.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                away = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize();
                near2.push(away.x * 1.2, 0.5, away.z * 1.2);
                near2.hurtMarked = true;
            }
        }
        level.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY() + 0.5, getZ(), 80, reach / 2, 0.5, reach / 2, 0.2);
        level.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 3.0F, 0.5F);
        entityData.set(BELLOWS, false);
        nextBellows = stoked() ? BELLOWS_GAP_STOKED : BELLOWS_GAP;
        nextSlag = 30;
    }

    /** Slag flung at the target, the first aimed and the rest spread round it. */
    private void fling(ServerLevel level, LivingEntity target, int globs) {
        Vec3 from = new Vec3(getX(), getY() + getBbHeight() * 0.7, getZ());
        for (int i = 0; i < globs; i++) {
            Vec3 aim = target.getEyePosition().subtract(from);
            if (i > 0) aim = aim.add(getRandom().triangle(0.0, 3.0), getRandom().triangle(0.0, 1.5), getRandom().triangle(0.0, 3.0));
            Slag slag = new Slag(level, this, aim.normalize());
            slag.setPos(from);
            level.addFreshEntity(slag);
        }
        level.broadcastEntityEvent(this, THROW_EVENT);
        level.playSound(null, blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.5F, 0.5F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == THROW_EVENT) {
            throwTicks = THROW_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How far through its throwing swing it is, from 1 as it starts to 0; 0 when it isn't throwing. Client side. */
    public float getThrowAnim(float partialTicks) {
        return throwTicks <= 0 ? 0.0F : Math.max(0.0F, (throwTicks - partialTicks) / THROW_TIME);
    }

    /** Bubbles rising off it, and client-side swing timing. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide()) return;
        if (throwTicks > 0) throwTicks--;
        if (isInWater() && getRandom().nextFloat() < 0.3F) {
            level().addParticle(ParticleTypes.BUBBLE, getX() + (getRandom().nextDouble() - 0.5), getY() + getBbHeight() * 0.9,
                    getZ() + (getRandom().nextDouble() - 0.5), 0.0, 0.05, 0.0);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        FortressSites.get(level.getServer()).markSmithDefeated();
        level.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY(1.0), getZ(), 120, 1.0, 1.0, 1.0, 0.2);
        level.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_DEATH, SoundSource.HOSTILE, 4.0F, 0.4F);
        spawnAtLocation(level, new ItemStack(ModItems.SMITH_ORDERS.get()));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 0.5F);
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }

    /** While it works the bellows it stands still and fights no one. */
    private final class BellowsGoal extends Goal {
        BellowsGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return bellows > 0;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().multiply(0.0, 1.0, 0.0));
        }
    }
}
