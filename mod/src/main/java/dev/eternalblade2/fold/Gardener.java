package dev.eternalblade2.fold;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import dev.eternalblade2.story.Ada;
import dev.eternalblade2.trial.SetBurden;
import dev.eternalblade2.trial.Burdens;
import dev.eternalblade2.trial.Trial;
import dev.eternalblade2.registry.ModItems;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Gardener, the Sealed Garden's general (DESIGN.md, "The generals"): a tall, gaunt figure of wicker and vine, a
 * hood like a closed bud, a crystal heart glowing in its chest, flowers on its shoulders and a pruning hook in its
 * hand. It comes out of its arbour the first time a player walks into the Garden ({@link FortressSites}), and keeps to
 * it ({@link EternalGeneral}).
 *
 * <p>An Eternal-scale general (drafts, to be tuned in play): a body of {@link #BODY}, twelve charged Blade hits. It
 * sweeps its hook at anyone close, and lobs {@link SeedPod}s at anyone out of reach, which sprout thornbriar where they
 * land ({@link ThornbriarBlock}). Every so often it <b>burrows</b>: it sinks into the garden's earth and can't be
 * hurt, and the ground churns under whoever it's after, following them; then the churning stops, marking a spot, and a
 * moment later it bursts up out of it, hurting and throwing whoever is still there. Coming up, it's stuck fast in the
 * ground for a few seconds and fights no one: the time to hit it. Below half its body it's stoked: faster, three pods
 * to a throw and the briars wider, burrowing more often and stuck for less.
 *
 * <p>When it falls it drops Entropy's orders to it, the glasshouse's sealed glass clears and the garden grows, and the
 * Stormeye Anchor wakes in every player's Crown ({@link FortressSites}).
 */
public class Gardener extends EternalGeneral {
    public static final float BODY = 120_000.0F;
    private static final int POD_GAP = 70, POD_GAP_STOKED = 45;
    private static final int BURROW_GAP = 320, BURROW_GAP_STOKED = 220;
    /** Sinking; under, the ground churning under the target; the spot marked, still; then stuck after it comes up. */
    private static final int DIVE_TIME = 20, FOLLOW_TIME = 30, MARK_TIME = 24, STUCK_TIME = 70, STUCK_TIME_STOKED = 45;
    private static final double ERUPT_REACH = 2.5;
    private static final float ERUPT_DAMAGE = 14.0F;
    private static final double STOKED_SPEED = 0.33;
    public static final byte THROW_EVENT = 101;
    public static final int THROW_TIME = 10;
    public static final int NONE = 0, DIVING = 1, UNDER = 2, STUCK = 3;
    private static final EntityDataAccessor<Integer> BURROW = SynchedEntityData.defineId(Gardener.class, EntityDataSerializers.INT);

    private int nextPod = 50, nextBurrow = 200, phase;
    private Vec3 mark = Vec3.ZERO;
    /** Client side: ticks left of its throwing swing. */
    private int throwTicks;

    public Gardener(EntityType<? extends Gardener> type, Level level) {
        super(type, level, BODY, BossEvent.BossBarColor.GREEN);
        this.xpReward = 250;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0)
                .add(Attributes.ATTACK_DAMAGE, 11.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BURROW, NONE);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new StillGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new HomeGoal());
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** {@link #NONE}, {@link #DIVING}, {@link #UNDER} or {@link #STUCK}. */
    public int burrow() {
        return entityData.get(BURROW);
    }

    private void setBurrow(int state) {
        entityData.set(BURROW, state);
        setInvisible(state == UNDER);
    }

    @Override
    protected boolean busy() {
        return burrow() != NONE;
    }

    // --- Its trial: the light

    /** How long unhurt before it mends, how much of its body a second, and how far the sun lamp withers its briars. */
    public static final int MEND_DELAY = 60;
    public static final float MEND_RATE = 0.025F;
    private static final int WITHER_REACH = 3;

    @Override
    protected Trial openTrial(ServerLevel level, AABB arena) {
        setMending(MEND_DELAY, MEND_RATE, true);
        return Trial.start(level, arena, this);
    }

    /** Whether the sun lamp's light reaches it, carried or set down. */
    public boolean inTheLight() {
        return Burdens.lightNear(level(), position());
    }

    /** Under the ground nothing reaches it; in the dark of its glasshouse, its bark turns every blow. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (burrow() == UNDER && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (hasTrial() && !inTheLight() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            struck();
            level.playSound(null, blockPosition(), SoundEvents.WOOD_HIT, SoundSource.HOSTILE, 2.0F, 0.6F);
            level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY(0.6), getZ(), 8, 0.5, 0.6, 0.5, 0.02);
            if (source.getEntity() instanceof ServerPlayer player) {
                player.sendOverlayMessage(Component.translatable("message.eternalblade2.gardener.dark"));
                Ada.light(player);
            }
            return false;
        }
        return super.hurtServer(level, source, damage);
    }

    /** The lamp's light on it, softening its bark; its briars withering wherever the lamp goes. */
    private void lightTick(ServerLevel level) {
        Trial trial = trial();
        if (trial == null || tickCount % 10 != 0) return;
        if (inTheLight()) {
            level.sendParticles(ParticleTypes.WAX_OFF, getX(), getY(0.6), getZ(), 6, 0.5, 0.8, 0.5, 0.05);
        }
        List<Vec3> lamps = new java.util.ArrayList<>();
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, trial.arena(), Burdens::carrying)) lamps.add(player.position());
        for (SetBurden set : level.getEntitiesOfClass(SetBurden.class, trial.arena())) lamps.add(set.position());
        for (Vec3 lamp : lamps) {
            BlockPos center = BlockPos.containing(lamp);
            for (BlockPos at : BlockPos.betweenClosed(center.offset(-WITHER_REACH, -1, -WITHER_REACH), center.offset(WITHER_REACH, 2, WITHER_REACH))) {
                if (level.getBlockState(at).getBlock() instanceof ThornbriarBlock) {
                    level.destroyBlock(at, false);
                    level.sendParticles(ParticleTypes.SMOKE, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.01);
                }
            }
        }
    }

    @Override
    public boolean isPickable() {
        return burrow() != UNDER && super.isPickable();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        lightTick(level);
        if (stoked() && getAttributeBaseValue(Attributes.MOVEMENT_SPEED) < STOKED_SPEED) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(STOKED_SPEED);
            level.playSound(null, blockPosition(), SoundEvents.CREAKING_ACTIVATE, SoundSource.HOSTILE, 2.0F, 0.6F);
        }
        if (burrow() != NONE) {
            burrowTick(level);
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;
        if (--nextBurrow <= 0 && home() != null && target.distanceToSqr(Vec3.atCenterOf(home())) < LEASH * LEASH) {
            setBurrow(DIVING);
            phase = DIVE_TIME;
            getNavigation().stop();
            level.playSound(null, blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 2.5F, 0.5F);
            return;
        }
        if (--nextPod <= 0 && hasLineOfSight(target) && distanceToSqr(target) > 16.0) {
            lob(level, target, stoked() ? 3 : 1);
            nextPod = stoked() ? POD_GAP_STOKED : POD_GAP;
        }
    }

    /** Down into the earth, the ground churning after the target, the spot marked, up out of it; then stuck. */
    private void burrowTick(ServerLevel level) {
        phase--;
        LivingEntity target = getTarget();
        switch (burrow()) {
            case DIVING -> {
                earth(level, position(), 6, 0.6);
                if (phase > 0) return;
                setBurrow(UNDER);
                phase = FOLLOW_TIME + MARK_TIME;
                mark = target != null ? target.position() : position();
            }
            case UNDER -> {
                if (phase > MARK_TIME && target != null && target.isAlive()) mark = target.position();
                if (phase == MARK_TIME) level.playSound(null, BlockPos.containing(mark), SoundEvents.ROOTED_DIRT_PLACE, SoundSource.HOSTILE, 3.0F, 0.5F);
                earth(level, mark, phase > MARK_TIME ? 3 : 8, phase > MARK_TIME ? 0.5 : 0.9);
                if (phase % 6 == 0) level.playSound(null, BlockPos.containing(mark), SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 1.5F, 0.5F);
                if (phase > 0) return;
                erupt(level);
            }
            case STUCK -> {
                if (phase % 10 == 0) earth(level, position(), 4, 0.5);
                if (phase > 0) return;
                setBurrow(NONE);
                nextBurrow = stoked() ? BURROW_GAP_STOKED : BURROW_GAP;
                nextPod = 20;
            }
            default -> setBurrow(NONE);
        }
    }

    /** It bursts up at the mark: whoever's still there is hurt and thrown; then it's stuck fast. */
    private void erupt(ServerLevel level) {
        snapTo(mark.x, mark.y, mark.z, getYRot(), 0.0F);
        setBurrow(STUCK);
        phase = stoked() ? STUCK_TIME_STOKED : STUCK_TIME;
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(ERUPT_REACH, 1.0, ERUPT_REACH),
                entity -> entity != this && entity.isAlive() && !(entity instanceof ServerPlayer player && player.isSpectator()))) {
            if (near.hurtServer(level, damageSources().mobAttack(this), ERUPT_DAMAGE)) {
                Vec3 away = near.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                away = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize();
                near.push(away.x * 0.6, 0.9, away.z * 0.6);
                near.hurtMarked = true;
            }
        }
        earth(level, mark, 50, 1.2);
        level.playSound(null, blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 4.0F, 0.4F);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2F, 0.7F);
    }

    /** Clods of earth thrown up at a spot. */
    private void earth(ServerLevel level, Vec3 at, int count, double spread) {
        BlockState ground = level.getBlockState(BlockPos.containing(at).below());
        if (ground.isAir()) ground = Blocks.ROOTED_DIRT.defaultBlockState();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.1, at.z, count, spread, 0.1, spread, 0.15);
    }

    /** Seed pods lobbed at the target, the first aimed and the rest spread round it. */
    private void lob(ServerLevel level, LivingEntity target, int pods) {
        for (int i = 0; i < pods; i++) {
            SeedPod pod = new SeedPod(level, this, stoked() ? 2 : 1);
            pod.setPos(getX(), getY() + getBbHeight() * 0.8, getZ());
            double dx = target.getX() - getX(), dz = target.getZ() - getZ(), dy = target.getY(0.33) - pod.getY();
            double flat = Math.sqrt(dx * dx + dz * dz);
            pod.shoot(dx, dy + flat * 0.25, dz, 1.2F, i == 0 ? 2.0F : 16.0F);
            level.addFreshEntity(pod);
        }
        level.broadcastEntityEvent(this, THROW_EVENT);
        level.playSound(null, blockPosition(), SoundEvents.WITCH_THROW, SoundSource.HOSTILE, 1.5F, 0.6F);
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

    /** Petals and motes of light drifting off it; client-side swing timing. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide()) return;
        if (throwTicks > 0) throwTicks--;
        if (burrow() != UNDER && getRandom().nextFloat() < 0.15F) {
            level().addParticle(getRandom().nextBoolean() ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.GLOW,
                    getX() + (getRandom().nextDouble() - 0.5), getY() + getBbHeight() * (0.6 + getRandom().nextDouble() * 0.3),
                    getZ() + (getRandom().nextDouble() - 0.5), 0.0, 0.0, 0.0);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        setBurrow(NONE);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY(0.6), getZ(), 80, 1.0, 1.2, 1.0, 0.05);
        level.sendParticles(ParticleTypes.GLOW, getX(), getY(0.6), getZ(), 40, 0.6, 1.0, 0.6, 0.05);
        level.playSound(null, blockPosition(), SoundEvents.CREAKING_DEATH, SoundSource.HOSTILE, 4.0F, 0.6F);
        // Only the Garden's own Gardener, woken from its arbour, wins the Garden: not one summoned elsewhere.
        if (home() == null) return;
        FortressSites.get(level.getServer()).markGardenerDefeated();
        giveCores(level, dev.eternalblade2.vault.General.GARDENER, source);
        if (!isEcho()) spawnAtLocation(level, new ItemStack(ModItems.GARDENER_ORDERS.get()));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("burrow", burrow());
        output.putInt("phase", phase);
        output.store("mark", Vec3.CODEC, mark);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setBurrow(input.getIntOr("burrow", NONE));
        phase = input.getIntOr("phase", 0);
        mark = input.read("mark", Vec3.CODEC).orElse(position());
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CREAKING_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CREAKING_SWAY;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CREAKING_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CREAKING_STEP, 1.0F, 0.6F);
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }

    /** While it's burrowed or stuck fast it stays where it is and fights no one. */
    private final class StillGoal extends Goal {
        StillGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return burrow() != NONE;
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
