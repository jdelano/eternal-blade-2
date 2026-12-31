package dev.eternalblade2.animal;

import dev.eternalblade2.registry.ModItems;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.EnumSet;

/**
 * The Ashgrazer (DESIGN.md, "Eternal animals"), of the Ashen Reach: a low, heavy grazer under a shaggy grey fleece the
 * colour of the ash it walks on, its face soot-dark, two short horns curling back. Hunted, it gives mutton; shorn, it
 * gives ashwool, and the fleece grows back as it grazes. It grazes the ash itself, so it isn't used up (there's no end
 * of ash), and grazes anywhere else it stands just the same. Bred on wheat.
 */
public class Ashgrazer extends FoldAnimal implements Shearable {
    private static final EntityDataAccessor<Boolean> SHORN = SynchedEntityData.defineId(Ashgrazer.class, EntityDataSerializers.BOOLEAN);
    /** Entity event: it's begun to graze (as the sheep's 10). */
    private static final byte GRAZE_EVENT = 10;
    private static final int GRAZE_TIME = 40;

    private int grazeTicks;
    private GrazeGoal grazeGoal;

    public Ashgrazer(EntityType<? extends Ashgrazer> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.MOVEMENT_SPEED, 0.22);
    }

    @Override
    protected void registerGoals() {
        grazeGoal = new GrazeGoal(this);
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.25));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, grazeGoal);
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHORN, false);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ItemTags.SHEEP_FOOD);
    }

    public boolean isShorn() {
        return entityData.get(SHORN);
    }

    public void setShorn(boolean shorn) {
        entityData.set(SHORN, shorn);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        grazeTicks = grazeGoal.ticks;
        super.customServerAiStep(level);
    }

    @Override
    public void aiStep() {
        if (level().isClientSide()) grazeTicks = Math.max(0, grazeTicks - 1);
        super.aiStep();
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == GRAZE_EVENT) grazeTicks = GRAZE_TIME;
        else super.handleEntityEvent(id);
    }

    /** How far its head is lowered to graze, 0 to 1, as the sheep's. */
    public float getHeadGrazePosition(float partialTicks) {
        if (grazeTicks <= 0) return 0.0F;
        if (grazeTicks >= 4 && grazeTicks <= 36) return 1.0F;
        return grazeTicks < 4 ? (grazeTicks - partialTicks) / 4.0F : -(grazeTicks - GRAZE_TIME - partialTicks) / 4.0F;
    }

    /** Its head's tilt as it grazes: down, nibbling. */
    public float getHeadGrazeAngle(float partialTicks, float xRot) {
        if (grazeTicks > 4 && grazeTicks <= 36) {
            float nibble = (grazeTicks - 4 - partialTicks) / 32.0F;
            return Mth.PI / 5.0F + 0.22F * Mth.sin(nibble * 28.7F);
        }
        return grazeTicks > 0 ? Mth.PI / 5.0F : xRot * Mth.DEG_TO_RAD;
    }

    /** It's grazed: its fleece grows back, and a lamb grows. */
    void grazed() {
        setShorn(false);
        if (isBaby()) ageUp(60);
    }

    @Override
    public boolean readyForShearing() {
        return isAlive() && !isShorn() && !isBaby();
    }

    @Override
    public void shear(ServerLevel level, SoundSource source, ItemStack tool) {
        level.playSound(null, this, SoundEvents.SHEEP_SHEAR, source, 1.0F, 0.8F);
        int count = 1 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            ItemEntity drop = spawnAtLocation(level, new ItemStack(ModItems.ASHWOOL.get()), 1.0F);
            if (drop != null) {
                drop.setDeltaMovement(drop.getDeltaMovement().add((random.nextFloat() - random.nextFloat()) * 0.1F,
                        random.nextFloat() * 0.05F, (random.nextFloat() - random.nextFloat()) * 0.1F));
            }
        }
        setShorn(true);
        gameEvent(GameEvent.SHEAR);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Shorn", isShorn());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setShorn(input.getBooleanOr("Shorn", false));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SHEEP_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SHEEP_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SHEEP_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7F;
    }

    /** Grazing, now and then, wherever it stands: its head goes down, and its fleece grows back. Takes nothing. */
    static class GrazeGoal extends Goal {
        private final Ashgrazer grazer;
        int ticks;

        GrazeGoal(Ashgrazer grazer) {
            this.grazer = grazer;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return grazer.getRandom().nextInt(grazer.isBaby() ? 50 : 1000) == 0 && grazer.onGround();
        }

        @Override
        public void start() {
            ticks = adjustedTickDelay(GRAZE_TIME);
            grazer.level().broadcastEntityEvent(grazer, GRAZE_EVENT);
            grazer.getNavigation().stop();
        }

        @Override
        public void stop() {
            ticks = 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0;
        }

        @Override
        public void tick() {
            ticks = Math.max(0, ticks - 1);
            if (ticks == adjustedTickDelay(4)) grazer.grazed();
        }
    }
}
