package dev.eternalblade2.gate;

import dev.eternalblade2.fold.EternalGeneral;
import dev.eternalblade2.fold.SiegeShell;
import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.story.Ada;
import dev.eternalblade2.trial.Bearer;
import dev.eternalblade2.trial.Trial;
import dev.eternalblade2.trial.UnmakingBolt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Remnant (DESIGN.md, "The last stand"): whatever is left of Entropy, dragged together out of the Seam by its Cores
 * burning when the gate opens, a towering patchwork of its generals' broken pieces. It fights with their moves a few at
 * a time (the Siegebreaker's mortar, the Stoker's fire, the Wayfinder's blink, a bolt of unmaking at whoever holds a
 * ward), more of them each stage, and it can't leave the hall.
 *
 * <p>Its trial: four wards before the arch and the gate's clock (thirty seconds, while too few are held); bearers
 * rising behind the shards with charges; the bank beside the battery, ten charges a stage. Each time the bank fills,
 * the gate flares and holds it fast for {@link #WINDOW} ticks, when every blow lands; its body is in thirds, one a stage,
 * and no window takes it past the end of its third. Emptied, the gate opens a stage further ({@link Gate.State});
 * between windows it mends what it lost of its third unless a ward is held. The third third emptied, it's gone, and
 * the gate opens wide ({@link LastStand#end}).
 */
public class Remnant extends EternalGeneral {
    public static final float BODY = 240_000.0F;
    public static final int WINDOW = 300, WAVE_GAP = 200, MARK = 24;
    private static final float MEND = 0.01F, SLAM = 14.0F, BOLT = 6.0F;
    private static final double SLAM_RADIUS = 2.8;
    public static final String BEARER = "eternalblade2.remnant_bearer";
    public static final int FIGHTING = 0, MARKING = 1, HELD = 2;
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Remnant.class, EntityDataSerializers.INT);

    private final List<BlockPos> wards = new ArrayList<>();
    private final List<BlockPos> spots = new ArrayList<>();
    private BlockPos bank = BlockPos.ZERO;
    private int phase, nextAttack = 80, nextWave = 60, attacks;
    private Vec3 mark = Vec3.ZERO;
    /** While held fast: the floor of its third, below which no blow takes it. */
    private float floor;

    public Remnant(EntityType<? extends Remnant> type, Level level) {
        super(type, level, BODY, BossEvent.BossBarColor.PURPLE);
        this.xpReward = 1000;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.ENTITY_INTERACTION_RANGE, 4.5)
                .add(Attributes.ARMOR, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, FIGHTING);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new HomeGoal());
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 24.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    /** Its hall: the wards before the arch, the bank beside the battery, and where its bearers rise. */
    public void setSite(List<BlockPos> wardList, BlockPos bankPos, List<BlockPos> bearerSpots) {
        wards.clear();
        wards.addAll(wardList);
        bank = bankPos;
        spots.clear();
        spots.addAll(bearerSpots);
    }

    public int state() {
        return entityData.get(STATE);
    }

    @Override
    protected boolean busy() {
        return state() != FIGHTING;
    }

    private int stage() {
        return level() instanceof ServerLevel level ? Math.min(2, Gate.State.get(level.getServer()).stage()) : 0;
    }

    /** The top of its current third. */
    private float top() {
        return getMaxBody() * (3 - stage()) / 3.0F;
    }

    @Override
    protected Trial openTrial(ServerLevel level, AABB arena) {
        Trial trial = Trial.start(level, arena, this)
                .clock(Component.translatable("trial.eternalblade2.gate_clock"), BossEvent.BossBarColor.BLUE, wards, 1, 30)
                .bank(Component.translatable("trial.eternalblade2.gate_bank"), List.of(bank), 10, 3);
        if (getBody() > top()) setBody(top());
        return trial;
    }

    /** Held fast, no blow takes it past the end of its third. */
    @Override
    protected void setBody(float value) {
        super.setBody(floor > 0.0F && value < floor ? floor : value);
    }

    /** Nothing lands until the gate's light holds it. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (state() != HELD && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            struck();
            level.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 2.0F, 0.4F);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(0.6), getZ(), 10, 0.6, 0.8, 0.6, 0.05);
            if (source.getEntity() instanceof ServerPlayer player) {
                player.sendOverlayMessage(Component.translatable("gate.eternalblade2.remnant_glances"));
                Ada.remnant(player);
            }
            return false;
        }
        boolean hit = super.hurtServer(level, source, damage);
        if (hit && state() == HELD && floor > 0.0F && getBody() <= floor + 1.0F) thirdDone(level);
        return hit;
    }

    /** The bank filled: the gate flares and holds it fast. */
    @Override
    public void onBankFilled(ServerLevel level, Trial trial, ServerPlayer by) {
        entityData.set(STATE, HELD);
        phase = WINDOW;
        floor = stage() < 2 ? getMaxBody() * (2 - stage()) / 3.0F : 0.0F;
        getNavigation().stop();
        level.playSound(null, blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 4.0F, 0.5F);
        level.playSound(null, blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1.5F, 1.4F);
        for (ServerPlayer player : trial.inside()) player.sendOverlayMessage(Component.translatable("gate.eternalblade2.flare"));
    }

    /** Its third emptied: the gate opens a stage further. */
    private void thirdDone(ServerLevel level) {
        Gate.State state = Gate.State.get(level.getServer());
        state.setStage(state.stage() + 1);
        floor = 0.0F;
        entityData.set(STATE, FIGHTING);
        nextAttack = 60;
        level.playSound(null, blockPosition(), SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.HOSTILE, 4.0F, 0.6F);
        Trial trial = trial();
        if (trial != null) {
            for (ServerPlayer player : trial.inside()) {
                player.sendSystemMessage(Component.translatable("gate.eternalblade2.stage", state.stage()));
            }
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        Trial trial = trial();
        if (trial == null) return;
        // It can't leave the hall.
        BlockPos home = getHome();
        if (home != null && !trial.arena().contains(position())) teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        if (state() == HELD) {
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().multiply(0.0, 1.0, 0.0));
            if (phase % 4 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, getX(), getY(0.5), getZ(), 6, 0.6, 1.5, 0.6, 0.02);
                level.sendParticles(ParticleTypes.ENCHANT, getX(), getY(1.0), getZ(), 12, 0.8, 0.8, 0.8, 0.5);
            }
            if (--phase > 0) return;
            // The light faded before its third emptied.
            floor = 0.0F;
            entityData.set(STATE, FIGHTING);
            nextAttack = 40;
            for (ServerPlayer player : trial.inside()) player.sendOverlayMessage(Component.translatable("gate.eternalblade2.fades"));
            return;
        }
        // Between windows it mends what it lost of its third, unless a ward is held: the gate's light keeps its wounds open.
        if (tickCount % 20 == 0 && trial.heldWards() == 0 && getBody() < top()) {
            setBody(Math.min(top(), getBody() + getMaxBody() * MEND));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(0.6), getZ(), 6, 0.8, 1.0, 0.8, 0.0);
        }
        waves(level, trial);
        if (state() == MARKING) {
            getNavigation().stop();
            if (phase % 2 == 0) ring(level, mark, SLAM_RADIUS, ParticleTypes.REVERSE_PORTAL, 16);
            if (--phase <= 0) blink(level);
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || --nextAttack > 0) return;
        attack(level, trial, target);
        nextAttack = stage() == 0 ? 100 : stage() == 1 ? 80 : 60;
    }

    /** One of its generals' moves, a few at a time: more of them each stage. */
    private void attack(ServerLevel level, Trial trial, LivingEntity target) {
        int moves = stage() + 2;
        switch (attacks++ % moves) {
            case 0 -> {
                // The Siegebreaker's mortar.
                Vec3 from = position().add(0.0, getBbHeight() + 0.3, 0.0);
                level.addFreshEntity(SiegeShell.lob(level, this, from, target.position(), 34));
                level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 1.6F);
            }
            case 1 -> {
                // The Stoker's fire.
                Vec3 eye = getEyePosition();
                for (int i = -1; i <= 1; i++) {
                    Vec3 to = target.getEyePosition().subtract(eye).add(i * 1.5, 0.0, i * 1.5).normalize();
                    // Its fire burns whoever it hits, not the hall.
                    SmallFireball fire = new SmallFireball(level, this, to) {
                        @Override
                        protected void onHitBlock(net.minecraft.world.phys.BlockHitResult hit) {}
                    };
                    fire.setPos(eye.x, eye.y - 0.4, eye.z);
                    level.addFreshEntity(fire);
                }
                level.playSound(null, blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 2.0F, 0.6F);
            }
            case 2 -> {
                // The Wayfinder's blink.
                mark = target.position();
                phase = MARK;
                entityData.set(STATE, MARKING);
                getNavigation().stop();
                level.playSound(null, BlockPos.containing(mark), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.HOSTILE, 2.0F, 0.6F);
            }
            default -> {
                // A bolt of unmaking at whoever holds a ward, or else its target.
                LivingEntity at = target;
                for (ServerPlayer player : trial.inside()) {
                    if (trial.onWard(player)) at = player;
                }
                level.addFreshEntity(UnmakingBolt.thrown(level, this, at, new ItemStack(Items.ECHO_SHARD), BOLT));
                level.playSound(null, blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 2.0F, 0.5F);
            }
        }
    }

    private void blink(ServerLevel level) {
        entityData.set(STATE, FIGHTING);
        level.sendParticles(ParticleTypes.PORTAL, getX(), getY(1.0), getZ(), 40, 0.6, 1.0, 0.6, 0.4);
        teleportTo(mark.x, mark.y, mark.z);
        level.playSound(null, BlockPos.containing(mark), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 3.0F, 0.6F);
        level.sendParticles(ParticleTypes.EXPLOSION, mark.x, mark.y + 0.2, mark.z, 3, 1.0, 0.1, 1.0, 0.0);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SLAM_RADIUS + 1.0),
                entity -> entity != this && entity.isAlive() && !(entity instanceof Bearer))) {
            double dx = near.getX() - mark.x, dz = near.getZ() - mark.z;
            if (dx * dx + dz * dz > SLAM_RADIUS * SLAM_RADIUS) continue;
            if (near.hurtServer(level, damageSources().mobAttack(this), SLAM) && dx * dx + dz * dz > 1.0E-6) {
                near.knockback(1.0, -dx, -dz);
                near.hurtMarked = true;
            }
        }
    }

    /** Bearers rise behind the shards, a wave at a time: two, and another for each more player. */
    private void waves(ServerLevel level, Trial trial) {
        if (spots.isEmpty()) return;
        List<Bearer> alive = level.getEntitiesOfClass(Bearer.class, trial.arena(), bearer -> bearer.isAlive() && bearer.entityTags().contains(BEARER));
        if (!alive.isEmpty() || --nextWave > 0) return;
        nextWave = WAVE_GAP;
        int count = 2 + Math.max(0, trial.players() - 1);
        for (int i = 0; i < count; i++) {
            BlockPos spot = spots.get(getRandom().nextInt(spots.size()));
            Bearer bearer = ModEntities.BEARER.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (bearer == null) continue;
            bearer.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, getRandom().nextFloat() * 360.0F, 0.0F);
            bearer.addTag(BEARER);
            bearer.setCharges(2);
            bearer.setPersistenceRequired();
            level.addFreshEntity(bearer);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, 30, 0.3, 0.8, 0.3, 0.1);
        }
        level.playSound(null, spots.get(0), SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.HOSTILE, 2.0F, 0.6F);
    }

    private void clearBearers(ServerLevel level) {
        Trial trial = trial();
        AABB around = trial != null ? trial.arena() : getBoundingBox().inflate(LEASH);
        for (Bearer bearer : level.getEntitiesOfClass(Bearer.class, around, bearer -> bearer.entityTags().contains(BEARER))) bearer.discard();
    }

    private static void ring(ServerLevel level, Vec3 at, double radius, net.minecraft.core.particles.ParticleOptions particle, int count) {
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count;
            level.sendParticles(particle, at.x + Math.cos(a) * radius, at.y + 0.1, at.z + Math.sin(a) * radius, 1, 0.0, 0.02, 0.0, 0.0);
        }
    }

    /** The clock ran out, or everyone fell: the gate slams shut, keeping the stages it opened. */
    @Override
    public void onWipe(ServerLevel level, Trial trial) {
        clearBearers(level);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, trial.arena())) {
            player.sendSystemMessage(Component.translatable("gate.eternalblade2.slams"));
        }
        super.onWipe(level, trial);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        clearBearers(level);
        level.playSound(null, blockPosition(), SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 4.0F, 0.4F);
        LastStand.end(level);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("wards", BlockPos.CODEC.listOf(), List.copyOf(wards));
        output.store("bearer_spots", BlockPos.CODEC.listOf(), List.copyOf(spots));
        output.store("bank", BlockPos.CODEC, bank);
        output.putInt("state", state());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        wards.clear();
        input.read("wards", BlockPos.CODEC.listOf()).ifPresent(wards::addAll);
        spots.clear();
        input.read("bearer_spots", BlockPos.CODEC.listOf()).ifPresent(spots::addAll);
        bank = input.read("bank", BlockPos.CODEC).orElse(BlockPos.ZERO);
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
