package dev.eternalblade2.trial;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A wanderer ({@link Trial}): a harmless, skittish Fold beast that mustn't be killed until it's in the right place. It
 * shies away from any player who comes near, so it's herded, not led; left alone it grazes about. Killed, it tells the
 * trial it's in whether it died on one of the trial's marks. The sandbox's wanderer ({@link TrialSandbox}); the
 * Beastmaster's branded stags will be its kin.
 */
public class Stray extends PathfinderMob {
    private static final double SHY = 6.0;

    public Stray(EntityType<? extends Stray> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ShyGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            Trial trial = Trials.at(level, position());
            if (trial != null) trial.wandererKilled(this);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.GOAT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GOAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GOAT_DEATH;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** It moves off, away from the nearest player who comes within {@link #SHY} blocks. */
    private final class ShyGoal extends Goal {
        private @Nullable Player near;
        private int recalc;

        ShyGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private @Nullable Player nearest() {
            return level().getNearestPlayer(getX(), getY(), getZ(), SHY,
                    entity -> entity instanceof Player player && !player.isSpectator() && player.isAlive());
        }

        @Override
        public boolean canUse() {
            near = nearest();
            return near != null;
        }

        @Override
        public boolean canContinueToUse() {
            return near != null && near.isAlive() && distanceTo(near) < SHY + 2.0;
        }

        @Override
        public void start() {
            recalc = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            Player nearest = nearest();
            if (nearest != null) near = nearest;
            if (near == null || --recalc > 0) return;
            recalc = 8;
            Vec3 away = position().subtract(near.position()).multiply(1.0, 0.0, 1.0);
            if (away.lengthSqr() < 1.0E-4) away = new Vec3(getRandom().nextDouble() - 0.5, 0.0, getRandom().nextDouble() - 0.5);
            Vec3 to = position().add(away.normalize().scale(4.0));
            getNavigation().moveTo(to.x, to.y, to.z, 1.4);
        }
    }
}
