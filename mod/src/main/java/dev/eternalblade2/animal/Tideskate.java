package dev.eternalblade2.animal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.TryFindWaterGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Tideskate (DESIGN.md, "Eternal animals"), of the Static Sea: a broad ray, slate-blue speckled with pale points
 * that flicker like the sea's static, gliding on slow wingbeats. Saddled, it can be ridden across the sea: it skims the
 * surface with its rider dry on its back, so the Stillwater can't take hold of them (fold/StaticSea), steered by where
 * they look, a boat's way over water a boat can't cross. It won't go ashore. Bred on fish or kelp.
 */
public class Tideskate extends FoldAnimal {
    private static final EntityDataAccessor<Boolean> SADDLED = SynchedEntityData.defineId(Tideskate.class, EntityDataSerializers.BOOLEAN);
    /** Its pace ridden, a push a tick: about nine blocks a second flat out (draft). */
    private static final float RIDDEN_SPEED = 0.05F;
    /** How deep it rides: its back just above the water. */
    private static final double RIDE_DEPTH = 0.15;

    public Tideskate(EntityType<? extends Tideskate> type, Level level) {
        super(type, level);
        moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02F, 0.1F, true);
        lookControl = new SmoothSwimmingLookControl(this, 10);
        setPathfindingMalus(PathType.WATER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 1.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new TryFindWaterGoal(this));
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(3, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0, 40));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SADDLED, false);
    }

    /** The sea's depths are dim, and that's where it lives: it doesn't look for light, as a land animal does. */
    @Override
    public float getWalkTargetValue(BlockPos pos, net.minecraft.world.level.LevelReader level) {
        return 0.0F;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ItemTags.FISHES) || stack.is(Items.KELP) || stack.is(Items.DRIED_KELP);
    }

    public boolean isSaddled() {
        return entityData.get(SADDLED);
    }

    public void setSaddled(boolean saddled) {
        entityData.set(SADDLED, saddled);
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
    public boolean checkSpawnObstruction(LevelReader level) {
        return level.isUnobstructed(this);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.SADDLE) && !isSaddled() && !isBaby()) {
            if (!level().isClientSide()) {
                setSaddled(true);
                level().playSound(null, this, SoundEvents.HORSE_SADDLE.value(), SoundSource.NEUTRAL, 0.5F, 1.0F);
                held.consume(1, player);
            }
            return InteractionResult.SUCCESS;
        }
        if (isSaddled() && !isVehicle() && !player.isSecondaryUseActive() && !isFood(held)) {
            if (!level().isClientSide()) player.startRiding(this);
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return isSaddled() && getFirstPassenger() instanceof Player player ? player : super.getControllingPassenger();
    }

    @Override
    protected void tickRidden(Player controller, Vec3 riddenInput) {
        super.tickRidden(controller, riddenInput);
        setRot(controller.getYRot(), 0.0F);
        yRotO = yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player controller, Vec3 selfInput) {
        float forward = controller.zza;
        return new Vec3(controller.xxa * 0.4F, 0.0, forward < 0.0F ? forward * 0.3F : forward);
    }

    @Override
    protected float getRiddenSpeed(Player controller) {
        return isInWater() ? RIDDEN_SPEED : 0.0F;
    }

    @Override
    protected void travelInWater(Vec3 input, double baseGravity, boolean isFalling, double oldY) {
        if (getControllingPassenger() != null) {
            // Ridden: skimming, its back just out of the water.
            Vec3 movement = getDeltaMovement();
            setDeltaMovement(movement.x, (surface() - RIDE_DEPTH - getY()) * 0.4, movement.z);
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            Vec3 after = getDeltaMovement();
            setDeltaMovement(after.x * 0.9, 0.0, after.z * 0.9);
            if (level().isClientSide() && after.horizontalDistanceSqr() > 0.04 && random.nextInt(2) == 0) {
                Vec3 side = Vec3.directionFromRotation(0.0F, getYRot() + (random.nextBoolean() ? 90.0F : -90.0F)).scale(1.1);
                level().addParticle(ParticleTypes.SPLASH, getX() + side.x, surface(), getZ() + side.z, 0.0, 0.1, 0.0);
            }
            return;
        }
        // As a dolphin swims.
        moveRelative(getSpeed(), input);
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(0.9));
        if (getTarget() == null) setDeltaMovement(getDeltaMovement().add(0.0, -0.005, 0.0));
    }

    /** The height of the water's surface over it. */
    private double surface() {
        BlockPos pos = blockPosition();
        for (int up = 0; up < 8 && level().getFluidState(pos.above()).is(FluidTags.WATER); up++) pos = pos.above();
        FluidState fluid = level().getFluidState(pos);
        return fluid.is(FluidTags.WATER) ? pos.getY() + fluid.getHeight(level(), pos) : getY() + RIDE_DEPTH;
    }

    @Override
    protected void dropEquipment(ServerLevel level) {
        super.dropEquipment(level);
        if (isSaddled()) spawnAtLocation(level, Items.SADDLE);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Saddled", isSaddled());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setSaddled(input.getBooleanOr("Saddled", false));
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SQUID_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SQUID_DEATH;
    }

    @Override
    protected SoundEvent getSwimSound() {
        return SoundEvents.DOLPHIN_SWIM;
    }
}
