package dev.eternalblade2.animal;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/**
 * The Stormfinch (DESIGN.md, "Eternal animals"), of the Endless Gale: a small slate-blue finch with a pale breast, a
 * yellow flash like lightning down each wing and a ragged crest, in chattering flocks that flit and settle across the
 * moor. Wherever lightning strikes near (a storm coming, or one already on them), every finch within
 * {@link #ALARM_RANGE} blocks rises shrieking and flies hard away from it for half a minute, the flock all one way: an
 * early warning for anyone watching. Feathers when hunted; bred on seeds.
 */
public class Stormfinch extends FoldAnimal implements FlyingAnimal {
    /** How far a lightning strike sends them up, and how long they flee (drafts). */
    public static final double ALARM_RANGE = 96.0;
    private static final int FLEE_TICKS = 600;

    public float flap, flapSpeed, oFlap, oFlapSpeed;
    private float flapping = 1.0F;
    private float nextFlap = 1.0F;
    private @Nullable Vec3 fleeFrom;
    private long fleeUntil;

    public Stormfinch(EntityType<? extends Stormfinch> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 10, false);
        setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, -1.0F);
        setPathfindingMalus(PathType.FIRE, -1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 4.0).add(Attributes.FLYING_SPEED, 0.5)
                .add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FleeStormGoal(this));
        goalSelector.addGoal(2, new PanicGoal(this, 1.25));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.0, this::isFood, false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new FlockGoal(this));
        goalSelector.addGoal(7, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ItemTags.CHICKEN_FOOD);
    }

    @Override
    public boolean isFlying() {
        return !onGround();
    }

    /** Whether it's fleeing a storm just now (server side). */
    public boolean isFleeing() {
        return fleeFrom != null && level().getGameTime() < fleeUntil;
    }

    @Override
    protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {}

    @Override
    public void aiStep() {
        super.aiStep();
        // As a parrot's: the wings beat while it's off the ground, and it drifts down rather than drops.
        oFlap = flap;
        oFlapSpeed = flapSpeed;
        flapSpeed = Mth.clamp(flapSpeed + (!onGround() && !isPassenger() ? 4 : -1) * 0.3F, 0.0F, 1.0F);
        if (!onGround() && flapping < 1.0F) flapping = 1.0F;
        flapping *= 0.9F;
        Vec3 movement = getDeltaMovement();
        if (!onGround() && movement.y < 0.0) setDeltaMovement(movement.multiply(1.0, 0.6, 1.0));
        flap += flapping * 2.0F;
    }

    @Override
    protected boolean isFlapping() {
        return flyDist > nextFlap;
    }

    @Override
    protected void onFlap() {
        playSound(SoundEvents.PARROT_FLY, 0.1F, 1.6F);
        nextFlap = flyDist + flapSpeed / 2.0F;
    }

    /** Lightning has struck at {@code at}: every finch near enough rises and flees it. */
    public static void lightningAt(ServerLevel level, Vec3 at) {
        List<Stormfinch> finches = level.getEntitiesOfClass(Stormfinch.class, new AABB(at, at).inflate(ALARM_RANGE));
        for (Stormfinch finch : finches) {
            if (finch.position().distanceToSqr(at) > ALARM_RANGE * ALARM_RANGE) continue;
            boolean already = finch.isFleeing();
            finch.fleeFrom = at;
            finch.fleeUntil = level.getGameTime() + FLEE_TICKS;
            if (!already) finch.playSound(SoundEvents.PARROT_AMBIENT, 1.0F, 2.0F + finch.random.nextFloat() * 0.3F);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PARROT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PARROT_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.8F;
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.NEUTRAL;
    }

    /** Away from the lightning, hard and high, while the fright lasts. */
    static class FleeStormGoal extends Goal {
        private final Stormfinch finch;
        private int repath;

        FleeStormGoal(Stormfinch finch) {
            this.finch = finch;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return finch.isFleeing();
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void stop() {
            finch.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (--repath > 0 && !finch.getNavigation().isDone()) return;
            repath = adjustedTickDelay(20);
            Vec3 from = finch.fleeFrom;
            Vec3 away = from == null ? Vec3.ZERO : finch.position().subtract(from).multiply(1.0, 0.0, 1.0);
            // The flock all one way: straight away from the strike, not scattering.
            away = away.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
            int ground = finch.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                    Mth.floor(finch.getX()), Mth.floor(finch.getZ()));
            double y = Math.max(finch.getY(), ground + 6.0);
            Vec3 to = finch.position().add(away.scale(16.0)).with(net.minecraft.core.Direction.Axis.Y, y);
            if (!finch.getNavigation().moveTo(to.x, to.y, to.z, 1.8)) finch.getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.8);
        }
    }

    /** Back toward the rest of its flock when it's strayed from them. */
    static class FlockGoal extends Goal {
        private final Stormfinch finch;
        private int ticks;

        FlockGoal(Stormfinch finch) {
            this.finch = finch;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private @Nullable Vec3 centre() {
            List<Stormfinch> flock = finch.level().getEntitiesOfClass(Stormfinch.class, finch.getBoundingBox().inflate(16.0), other -> other != finch);
            if (flock.isEmpty()) return null;
            Vec3 sum = Vec3.ZERO;
            for (Stormfinch other : flock) sum = sum.add(other.position());
            return sum.scale(1.0 / flock.size());
        }

        @Override
        public boolean canUse() {
            if (finch.getRandom().nextInt(60) != 0) return false;
            Vec3 centre = centre();
            if (centre == null || centre.distanceToSqr(finch.position()) < 6 * 6) return false;
            ticks = adjustedTickDelay(60);
            return finch.getNavigation().moveTo(centre.x, centre.y + 1.0, centre.z, 1.1);
        }

        @Override
        public boolean canContinueToUse() {
            return --ticks > 0 && !finch.getNavigation().isDone();
        }
    }
}
