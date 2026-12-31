package dev.eternalblade2.construct;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Entropy Resonator: a stone-and-copper construct with a jet pack, and two tuning forks rising from its shoulders.
 * It flies after its target at about {@link #CHASE_SPEED} blocks a second, faster than creative flight but slower
 * than sprint-flying, and punches when it catches up. Three to seven charged Blade hits, by its stage (see
 * {@link Construct}), its punch and arc growing with it. Every {@link #ARC_COOLDOWN} ticks the forks hum for
 * {@link #ARC_WINDUP} ticks, crackling, and it throws a {@link ResonantArc} that paralyzes what it hits.
 */
public class Resonator extends Construct {
    /** Its body in The Eternal Blade, which its body is a share of (see Construct); a charged Blade hit is 10,000. */
    public static final float BODY = 50_000.0F;
    /** Its punch and its arc, at the first stage and the last (drafts). */
    public static final float FIRST_HIT = 6.0F, LAST_HIT = 11.0F, FIRST_ARC = 3.0F, LAST_ARC = 6.0F;
    /** Ten seconds between arcs. */
    public static final int ARC_COOLDOWN = 200;
    /** The hum before an arc: a second to get out of the way. */
    public static final int ARC_WINDUP = 20;
    public static final int PUNCH_COOLDOWN = 20;
    /** Blocks a second, at full thrust: terminal speed is about ten times FLYING_SPEED a tick in air that keeps 91%. */
    public static final double CHASE_SPEED = 16.0;
    private static final double THRUST = CHASE_SPEED / 20.0 * 0.09 / 0.91;
    private static final EntityDataAccessor<Boolean> DATA_CHARGING = SynchedEntityData.defineId(Resonator.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions JET = new DustParticleOptions(0x9A6BFF, 1.1F);

    private int arcCooldown = 40;

    public Resonator(EntityType<? extends Resonator> type, Level level) {
        super(type, level, BODY, FIRST_HIT, LAST_HIT);
        this.moveControl = new JetControl(this);
        this.xpReward = 20;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, BODY)
            .add(Attributes.ATTACK_DAMAGE, FIRST_HIT)
            .add(Attributes.ARMOR, 8.0)
            .add(Attributes.MOVEMENT_SPEED, 0.3)
            .add(Attributes.FLYING_SPEED, THRUST)
            .add(Attributes.FOLLOW_RANGE, 48.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(DATA_CHARGING, false);
    }

    /** Whether its forks are humming before an arc. */
    public boolean isCharging() {
        return entityData.get(DATA_CHARGING);
    }

    private void setCharging(boolean charging) {
        entityData.set(DATA_CHARGING, charging);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new HuntGoal());
        this.goalSelector.addGoal(8, new DriftGoal());
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** It hunts players in a wave too, as everywhere. */
    @Override
    protected boolean huntsInWave() {
        return true;
    }

    @Override
    public void travel(Vec3 input) {
        travelFlying(input, 0.02F);
    }

    @Override
    public boolean onClimbable() {
        return false;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (arcCooldown > 0) arcCooldown--;
        super.customServerAiStep(level);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        // Exhaust from the jet pack's two nozzles, behind its back.
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        double backX = Mth.sin(yaw) * 0.45, backZ = -Mth.cos(yaw) * 0.45;
        double sideX = Mth.cos(yaw), sideZ = Mth.sin(yaw);
        double y = getY() + 1.05;
        for (int side = -1; side <= 1; side += 2) {
            double x = getX() + backX + side * sideX * 0.16, z = getZ() + backZ + side * sideZ * 0.16;
            level().addParticle(JET, x, y, z, 0.0, -0.15, 0.0);
            if (random.nextInt(4) == 0) level().addParticle(ParticleTypes.SMOKE, x, y - 0.2, z, 0.0, -0.05, 0.0);
        }
        if (isCharging()) {
            double top = getY() + 2.85;
            for (int side = -1; side <= 1; side += 2) {
                level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX() + side * sideX * 0.6, top, getZ() + side * sideZ * 0.6,
                        (random.nextDouble() - 0.5) * 0.3, random.nextDouble() * 0.2, (random.nextDouble() - 0.5) * 0.3);
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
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
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.3F;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("arc_cooldown", arcCooldown);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        arcCooldown = input.getIntOr("arc_cooldown", 40);
    }

    /** Where the arc leaves from: between the fork tips. */
    private Vec3 forks() {
        return new Vec3(getX(), getY() + 2.7, getZ()).add(getLookAngle().scale(0.4));
    }

    /**
     * Pushes it toward where it wants to be, as a vex flies: thrust toward the spot each tick, easing off close in so
     * it doesn't overshoot, and climbing when a wall is in the way.
     */
    private class JetControl extends MoveControl {
        JetControl(Resonator resonator) {
            super(resonator);
        }

        @Override
        public void tick() {
            if (operation != MoveControl.Operation.MOVE_TO) return;
            Vec3 delta = new Vec3(wantedX - getX(), wantedY - getY(), wantedZ - getZ());
            double distance = delta.length();
            if (distance < 0.5) {
                operation = MoveControl.Operation.WAIT;
                setDeltaMovement(getDeltaMovement().scale(0.7));
                return;
            }
            double thrust = getAttributeValue(Attributes.FLYING_SPEED) * speedModifier * Math.min(1.0, distance / 3.0);
            Vec3 push = delta.scale(thrust / distance);
            if (horizontalCollision) push = push.add(0.0, thrust, 0.0);
            setDeltaMovement(getDeltaMovement().add(push));
            LivingEntity target = getTarget();
            double faceX = target != null ? target.getX() - getX() : getDeltaMovement().x;
            double faceZ = target != null ? target.getZ() - getZ() : getDeltaMovement().z;
            setYRot(-((float) Mth.atan2(faceX, faceZ)) * Mth.RAD_TO_DEG);
            yBodyRot = getYRot();
        }
    }

    /** Chases its target, punches when it's close, and charges and throws an arc when it's ready and has a clear shot. */
    private class HuntGoal extends Goal {
        private int windup;
        private int punchCooldown;

        HuntGoal() {
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && canAttack(target);
        }

        @Override
        public void stop() {
            windup = 0;
            setCharging(false);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            boolean seen = getSensing().hasLineOfSight(target);
            double distance = distanceTo(target);
            if (punchCooldown > 0) punchCooldown--;
            if (windup > 0) {
                // Hangs in the air while the forks hum.
                setDeltaMovement(getDeltaMovement().scale(0.8));
                getMoveControl().setWait();
                if (--windup == 0) {
                    setCharging(false);
                    arcCooldown = ARC_COOLDOWN;
                    if (seen) shoot(target, distance);
                }
                return;
            }
            // Heads for a spot a little short of the target, level with its middle.
            Vec3 middle = target.getBoundingBox().getCenter();
            Vec3 away = position().add(0.0, getBbHeight() / 2, 0.0).subtract(middle);
            Vec3 spot = middle.add(away.lengthSqr() > 1.0E-4 ? away.normalize().scale(1.4 + target.getBbWidth() / 2) : Vec3.ZERO);
            getMoveControl().setWantedPosition(spot.x, spot.y - getBbHeight() / 2, spot.z, 1.0);
            if (seen && punchCooldown <= 0 && distance < 2.2 + target.getBbWidth() / 2) {
                swing(InteractionHand.MAIN_HAND);
                doHurtTarget(getServerLevel(Resonator.this), target);
                punchCooldown = PUNCH_COOLDOWN;
            } else if (seen && arcCooldown <= 0 && distance > 4.0 && distance < 32.0) {
                windup = ARC_WINDUP;
                setCharging(true);
                playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 0.6F);
            }
        }

        /** Throws the arc where the target will be when it gets there, near enough. */
        private void shoot(LivingEntity target, double distance) {
            Vec3 from = forks();
            Vec3 at = target.getBoundingBox().getCenter().add(target.getDeltaMovement().scale(distance / (ResonantArc.SPEED)));
            level().addFreshEntity(new ResonantArc(level(), Resonator.this, from, at.subtract(from), share(FIRST_ARC, LAST_ARC)));
            playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.5F, 1.4F);
        }
    }

    /** With nothing to chase, it drifts from spot to spot, keeping a few blocks off the ground. */
    private class DriftGoal extends Goal {
        DriftGoal() {
            setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && !getMoveControl().hasWanted() && random.nextInt(reducedTickDelay(20)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            for (int i = 0; i < 4; i++) {
                BlockPos pos = blockPosition().offset(random.nextInt(17) - 8, random.nextInt(7) - 3, random.nextInt(17) - 8);
                int ground = level().getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
                if (getY() > ground - 4) pos = pos.atY(Mth.clamp(pos.getY(), ground + 2, ground + 10));
                if (level().isEmptyBlock(pos) && level().isEmptyBlock(pos.above()) && level().isEmptyBlock(pos.above(2))) {
                    getMoveControl().setWantedPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.4);
                    return;
                }
            }
        }
    }
}
