package dev.eternalblade2.animal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.UUID;

/**
 * The Lanternmoth (DESIGN.md, "Eternal animals"), of the Lightless: a soft grey moth as broad as a hand, its wings
 * marked with pale eyes, its body glowing like a lantern's flame, the only light the Lightless makes. It sheds glowstone
 * dust from its wings now and then, as a chicken lays. Fed a flower (or sugar), it follows whoever fed it for five
 * minutes and lights their way: wherever it flutters the air is lit, as by a torch, and the light goes with it. Bred on
 * flowers.
 */
public class Lanternmoth extends FoldAnimal implements FlyingAnimal {
    private static final EntityDataAccessor<Boolean> LIT = SynchedEntityData.defineId(Lanternmoth.class, EntityDataSerializers.BOOLEAN);
    /** How long a feeding keeps it lighting the way: five minutes (draft). */
    public static final int LIT_TIME = 6000;
    /** How bright the air it lights is: a torch's 14. */
    private static final int LIGHT = 14;

    private @Nullable UUID feeder;
    private long litUntil;
    /** The light it's put in the air, to take away when it moves on. */
    private @Nullable BlockPos lightAt;

    public Lanternmoth(EntityType<? extends Lanternmoth> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, -1.0F);
        setPathfindingMalus(PathType.WATER, -1.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 16.0F);
        setPathfindingMalus(PathType.FENCE, -1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 4.0).add(Attributes.FLYING_SPEED, 0.5)
                .add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(false);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FollowFeederGoal(this));
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(3, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(4, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LIT, false);
    }

    /** It lives where no light comes: it doesn't look for light, as other animals do. */
    @Override
    public float getWalkTargetValue(BlockPos pos, net.minecraft.world.level.LevelReader level) {
        return 0.0F;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ItemTags.FLOWERS) || stack.is(Items.SUGAR);
    }

    /** Whether it's lighting someone's way. */
    public boolean isLit() {
        return entityData.get(LIT);
    }

    @Override
    public boolean isFlying() {
        return !onGround();
    }

    @Override
    protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {}

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isFood(held) || isBaby()) return super.mobInteract(player, hand);
        InteractionResult fed = super.mobInteract(player, hand);
        if (!level().isClientSide()) {
            feeder = player.getUUID();
            litUntil = level().getGameTime() + LIT_TIME;
            entityData.set(LIT, true);
        }
        if (fed.consumesAction()) return fed;
        // One that can't breed just now still takes it, and lights the way.
        usePlayerItem(player, hand, held);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (random.nextInt(isLit() ? 4 : 12) == 0) {
                level().addParticle(ParticleTypes.FIREFLY, getRandomX(0.6), getY() + random.nextDouble() * 0.5, getRandomZ(0.6), 0.0, 0.0, 0.0);
            }
            return;
        }
        boolean lit = feeder != null && level().getGameTime() < litUntil;
        if (!lit && feeder != null) {
            feeder = null;
            entityData.set(LIT, false);
        }
        if (tickCount % 2 == 0) light(lit);
    }

    /** Puts its light in the air where it is, taking it from where it was. */
    private void light(boolean lit) {
        BlockPos want = null;
        if (lit && isAlive()) {
            BlockPos at = blockPosition();
            if (canLight(at)) want = at;
            else if (canLight(at.above())) want = at.above();
        }
        if (want != null && want.equals(lightAt)) return;
        clearLight();
        if (want == null) return;
        level().setBlock(want, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LIGHT), 3);
        lightAt = want;
    }

    private boolean canLight(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        return state.isAir() || state.is(Blocks.LIGHT) && state.getValue(LightBlock.LEVEL) == LIGHT && state.getFluidState().isEmpty();
    }

    private void clearLight() {
        if (lightAt != null && level().isLoaded(lightAt) && level().getBlockState(lightAt).is(Blocks.LIGHT)) {
            level().setBlock(lightAt, Blocks.AIR.defaultBlockState(), 3);
        }
        lightAt = null;
    }

    @Override
    public void remove(RemovalReason reason) {
        // Not as its chunk unloads (the light is saved with it and taken away when it wakes), but when it's gone.
        if (!level().isClientSide() && (reason.shouldDestroy() || reason == RemovalReason.CHANGED_DIMENSION)) clearLight();
        super.remove(reason);
    }

    @Override
    protected boolean sheds() {
        return true;
    }

    @Override
    protected void shed(ServerLevel level) {
        level.playSound(null, this, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.4F, 1.8F);
        spawnAtLocation(level, new ItemStack(Items.GLOWSTONE_DUST));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.storeNullable("Feeder", UUIDUtil.CODEC, feeder);
        output.putLong("LitUntil", litUntil);
        output.storeNullable("LightAt", BlockPos.CODEC, lightAt);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        feeder = input.read("Feeder", UUIDUtil.CODEC).orElse(null);
        litUntil = input.getLongOr("LitUntil", 0L);
        lightAt = input.read("LightAt", BlockPos.CODEC).orElse(null);
        entityData.set(LIT, feeder != null);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BAT_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.5F;
    }

    /** While it's lighting the way: keeps by its feeder's shoulder, a little above, drifting round them. */
    static class FollowFeederGoal extends Goal {
        private final Lanternmoth moth;
        private @Nullable Player feeder;
        private int repath;

        FollowFeederGoal(Lanternmoth moth) {
            this.moth = moth;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private @Nullable Player find() {
            if (!moth.isLit() || moth.feeder == null) return null;
            Player player = moth.level().getPlayerByUUID(moth.feeder);
            return player != null && player.isAlive() && !player.isSpectator() && player.distanceToSqr(moth) < 48 * 48 ? player : null;
        }

        @Override
        public boolean canUse() {
            feeder = find();
            return feeder != null;
        }

        @Override
        public boolean canContinueToUse() {
            return feeder != null && feeder == find();
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void stop() {
            feeder = null;
            moth.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (feeder == null) return;
            moth.getLookControl().setLookAt(feeder, 10.0F, moth.getMaxHeadXRot());
            if (--repath > 0) return;
            repath = adjustedTickDelay(8);
            float angle = (moth.tickCount + moth.getId() * 40) * 0.03F;
            double x = feeder.getX() + Math.cos(angle) * 1.6, y = feeder.getY() + 2.3, z = feeder.getZ() + Math.sin(angle) * 1.6;
            double distance = moth.distanceToSqr(feeder);
            if (distance > 20 * 20) {
                // Left far behind (the feeder went through a door, or ran): it catches up as moths do, all at once.
                if (moth.level().getBlockState(BlockPos.containing(x, y, z)).isAir()) moth.snapTo(x, y, z, moth.getYRot(), moth.getXRot());
                return;
            }
            if (!moth.getNavigation().moveTo(x, y, z, distance > 36 ? 1.8 : 1.0)) moth.getMoveControl().setWantedPosition(x, y, z, 1.0);
        }
    }
}
