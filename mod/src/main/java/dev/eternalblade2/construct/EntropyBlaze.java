package dev.eternalblade2.construct;

import java.util.EnumSet;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A blaze whose rods are stone, glowing violet at the ends, two to four charged Blade hits by its stage (see
 * {@link Construct}), its blows, bolts and arcs growing with it. It hovers and fights like a blaze, only harder: its
 * volleys are four {@link EntropyBolt}s, which don't burn (fire resistance and the Ember Core don't stop them), with
 * a short wind-up and a short rest; it closes in on a target that keeps its distance and climbs fast after one that
 * flies; and every {@link #ARC_COOLDOWN} ticks it crackles for {@link #ARC_WINDUP} ticks and throws a
 * {@link ResonantArc}, as a Resonator does. Water doesn't hurt it.
 */
public class EntropyBlaze extends Construct {
    /** Its body in The Eternal Blade, which its body is a share of (see Construct); a charged Blade hit is 10,000. */
    public static final float BODY = 30_000.0F;
    /** Its blow up close, its bolts and its arc, at the first stage and the last (drafts). */
    public static final float FIRST_HIT = 5.0F, LAST_HIT = 9.0F, FIRST_BOLT = 4.0F, LAST_BOLT = 8.0F, FIRST_ARC = 3.0F, LAST_ARC = 6.0F;
    /** Ticks: the volley's wind-up, between its bolts, and its rest. */
    public static final int VOLLEY_WINDUP = 20, VOLLEY_GAP = 5, VOLLEY_REST = 40, VOLLEY_BOLTS = 4;
    public static final int ARC_COOLDOWN = 160, ARC_WINDUP = 15;
    /** It keeps within this many blocks of its target. */
    private static final double KEEP_WITHIN = 14.0;
    private static final DustParticleOptions MOTE = new DustParticleOptions(0x8A4FD0, 1.0F);
    private float allowedHeightOffset = 0.5F;
    private int nextHeightOffsetChangeTick;

    public EntropyBlaze(EntityType<? extends EntropyBlaze> type, Level level) {
        super(type, level, BODY, FIRST_HIT, LAST_HIT);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, BODY)
            .add(Attributes.ATTACK_DAMAGE, FIRST_HIT)
            .add(Attributes.ARMOR, 4.0)
            .add(Attributes.MOVEMENT_SPEED, 0.23)
            .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(4, new VolleyGoal(this));
        this.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.0));
        this.goalSelector.addGoal(3, new VaultGoal(this));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0, 0.0F));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BLAZE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BLAZE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BLAZE_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7F;
    }

    @Override
    public void aiStep() {
        // Falls slowly, as a blaze does.
        if (!onGround() && getDeltaMovement().y < 0.0) {
            setDeltaMovement(getDeltaMovement().multiply(1.0, 0.6, 1.0));
        }
        if (level().isClientSide()) {
            level().addParticle(MOTE, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0.0, 0.0, 0.0);
            if (random.nextInt(3) == 0) {
                level().addParticle(ParticleTypes.SMOKE, getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0.0, 0.0, 0.0);
            }
        }
        super.aiStep();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (--nextHeightOffsetChangeTick <= 0) {
            nextHeightOffsetChangeTick = 100;
            allowedHeightOffset = (float) random.triangle(0.5, 6.891);
        }
        // Rises to stay above its target, as a blaze does.
        LivingEntity target = getTarget();
        if (target != null && target.getEyeY() > getEyeY() + allowedHeightOffset && canAttack(target)) {
            Vec3 movement = getDeltaMovement();
            setDeltaMovement(movement.add(0.0, (0.45 - movement.y) * 0.4, 0.0));
            this.needsSync = true;
        }
        super.customServerAiStep(level);
    }

    /**
     * A blaze's attack, quickened: up close it strikes; further off, a wind-up and then a volley of bolts, closing in
     * when it's far; and, on its own timer, an arc.
     */
    private static class VolleyGoal extends Goal {
        private final EntropyBlaze blaze;
        private int attackStep;
        private int attackTime;
        private int lastSeen;
        private int arcCooldown = ARC_COOLDOWN / 2;
        private int arcWindup;

        VolleyGoal(EntropyBlaze blaze) {
            this.blaze = blaze;
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = blaze.getTarget();
            return target != null && target.isAlive() && blaze.canAttack(target);
        }

        @Override
        public void start() {
            attackStep = 0;
        }

        @Override
        public void stop() {
            lastSeen = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            attackTime--;
            LivingEntity target = blaze.getTarget();
            if (target == null) return;
            boolean seen = blaze.getSensing().hasLineOfSight(target);
            lastSeen = seen ? 0 : lastSeen + 1;
            double distance = blaze.distanceToSqr(target);
            double follow = blaze.getAttributeValue(Attributes.FOLLOW_RANGE);
            if (distance < 4.0) {
                if (!seen) return;
                if (attackTime <= 0) {
                    attackTime = 20;
                    blaze.doHurtTarget(getServerLevel(blaze), target);
                }
                blaze.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
            } else if (distance < follow * follow && seen) {
                if (attackTime <= 0) {
                    // Step 1 winds up; steps 2 to VOLLEY_BOLTS + 1 each fire a bolt, the last one into the rest.
                    attackStep++;
                    if (attackStep == 1) {
                        attackTime = VOLLEY_WINDUP;
                    } else {
                        shoot(target, distance);
                        if (attackStep <= VOLLEY_BOLTS) {
                            attackTime = VOLLEY_GAP;
                        } else {
                            attackTime = VOLLEY_REST;
                            attackStep = 0;
                        }
                    }
                }
                tickArc(target);
                if (distance > KEEP_WITHIN * KEEP_WITHIN) {
                    blaze.getMoveControl().setWantedPosition(target.getX(), target.getY() + 2.0, target.getZ(), 1.0);
                }
                blaze.getLookControl().setLookAt(target, 10.0F, 10.0F);
            } else if (lastSeen < 5) {
                blaze.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
            }
            super.tick();
        }

        /** Its arc: a crackling wind-up, then a Resonant Arc straight at the target. */
        private void tickArc(LivingEntity target) {
            if (arcWindup > 0) {
                if (blaze.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, blaze.getX(), blaze.getY(0.6), blaze.getZ(), 3, 0.4, 0.4, 0.4, 0.05);
                }
                if (--arcWindup == 0) {
                    Vec3 from = new Vec3(blaze.getX(), blaze.getY(0.6), blaze.getZ());
                    Vec3 at = target.getBoundingBox().getCenter();
                    blaze.level().addFreshEntity(new ResonantArc(blaze.level(), blaze, from, at.subtract(from), blaze.share(FIRST_ARC, LAST_ARC)));
                    blaze.playSound(SoundEvents.BREEZE_SHOOT, 1.5F, 1.2F);
                }
                return;
            }
            if (--arcCooldown <= 0) {
                arcCooldown = ARC_COOLDOWN + blaze.getRandom().nextInt(40);
                arcWindup = ARC_WINDUP;
                blaze.playSound(SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.8F);
            }
        }

        private void shoot(LivingEntity target, double distance) {
            double spread = Math.sqrt(Math.sqrt(distance)) * 0.5;
            double dx = target.getX() - blaze.getX();
            double dy = target.getY(0.5) - blaze.getY(0.5);
            double dz = target.getZ() - blaze.getZ();
            Vec3 direction = new Vec3(blaze.getRandom().triangle(dx, 2.297 * spread), dy, blaze.getRandom().triangle(dz, 2.297 * spread));
            EntropyBolt bolt = new EntropyBolt(blaze.level(), blaze, direction.normalize(), blaze.share(FIRST_BOLT, LAST_BOLT));
            bolt.setPos(bolt.getX(), blaze.getY(0.5) + 0.5, bolt.getZ());
            blaze.level().addFreshEntity(bolt);
            blaze.playSound(SoundEvents.BREEZE_SHOOT, 1.0F, 0.6F + blaze.getRandom().nextFloat() * 0.2F);
        }
    }
}
