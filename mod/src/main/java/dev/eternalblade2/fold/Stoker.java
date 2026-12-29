package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModItems;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.phys.Vec3;
import dev.eternalblade2.story.Ada;
import dev.eternalblade2.trial.Trial;
import java.util.List;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * The Stoker, the Stokehold's general (DESIGN.md, "The generals"): a furnace of a construct that keeps the generators
 * cold. It comes out of the furnace core the first time a player walks into the Stokehold ({@link FortressSites}), and
 * while it lives Ada's relay won't light.
 *
 * <p>It's fought with the empty gear the player arrives with, so its numbers are a hard fight for an 8-damage sword, not
 * the Eternal scale later generals have (drafts, to be tuned in play; its fire is the danger, since fire goes through
 * armor): {@link #HEALTH} health, burning slams, and a
 * volley of fireballs every few seconds. Below half health it stokes itself: it moves faster, its volleys grow, and
 * every {@link #ERUPT_GAP} ticks it bursts into a ring of fire. Fire and lava don't hurt it.
 *
 * <p>Its trial is the vents (DESIGN.md, "The trials"): the furnace core heats while it lives, and the heat is the
 * trial's clock ({@link Trial}). Four vent grates in the core's floor are its wards: one held (one more for each more
 * player) vents the heat; with none held the heat builds, {@link #HEAT} seconds of it, and then it unmakes everyone in
 * the core. It hates the grates, and goes for whoever stands on one. Its health scales with the players in the core.
 *
 * <p>When it falls it drops Entropy's orders to it, which point to the next fortress, and the Purity Censer wakes in
 * every player's Crown, wherever they are ({@link FortressSites}).
 */
public class Stoker extends Monster implements Trial.Host {
    public static final float HEALTH = 240.0F;
    /** Ticks between volleys, then between volleys and between bursts of fire once it's below half health. */
    private static final int VOLLEY_GAP = 140, VOLLEY_GAP_STOKED = 90, ERUPT_GAP = 180;
    private static final double STOKED_SPEED = 0.32;
    /** Seconds of heat while too few vents are held. */
    public static final int HEAT = 40;
    private static final net.minecraft.resources.Identifier SCALED = dev.eternalblade2.EternalBlade2.id("trial_scale");
    private @Nullable AABB arena;
    private List<BlockPos> vents = List.of();
    private @Nullable Trial trial;
    /** An echo, called up at the Stokehold's vault (vault/Vaults): no orders; it fades when left alone. */
    private boolean echo;
    private int echoAlone;

    public boolean isEcho() {
        return echo;
    }

    public void setEcho(boolean value) {
        echo = value;
        if (value) setCustomName(Component.translatable("general.eternalblade2.echo", getType().getDescription()));
    }

    /** Every player who took part in its trial, and so gets its Core when it falls (vault/Vaults). */
    private final java.util.Set<java.util.UUID> fought = new java.util.HashSet<>();

    private final ServerBossEvent bossEvent = new ServerBossEvent(UUID.randomUUID(), Component.translatable("entity.eternalblade2.stoker"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private int nextVolley = 60;
    private int nextErupt = ERUPT_GAP;

    public Stoker(EntityType<? extends Stoker> type, Level level) {
        super(type, level);
        this.xpReward = 50;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    private boolean stoked() {
        return getHealth() < getMaxHealth() / 2;
    }

    /** Its trial: the furnace core, and the vent grates in its floor. */
    public void setTrial(AABB arena, List<BlockPos> vents) {
        this.arena = arena;
        this.vents = List.copyOf(vents);
    }

    private void tickTrial(ServerLevel level) {
        if (arena == null || vents.isEmpty()) return;
        if (trial == null || trial.ended()) {
            trial = Trial.start(level, arena, this).clock(Component.translatable("trial.eternalblade2.heat"), BossEvent.BossBarColor.RED,
                    vents, 1, HEAT);
        }
        if (tickCount % 10 == 0) {
            for (ServerPlayer player : trial.inside()) {
                Ada.vents(player);
                if (trial.onWard(player) && getTarget() != player) setTarget(player);
            }
        }
    }

    @Override
    public boolean alive() {
        return isAlive() && !isRemoved();
    }

    /** The heat took the core: it goes back into its furnace, to come out whole for whoever comes next. */
    @Override
    public void onWipe(ServerLevel level, Trial trial) {
        level.playSound(null, blockPosition(), SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 4.0F, 0.3F);
        discard();
    }

    /** Half again its health for each more player in the core, up to four times, keeping the share left. */
    @Override
    public void onPlayers(ServerLevel level, Trial trial, int players) {
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        float share = getHealth() / getMaxHealth();
        health.removeModifier(SCALED);
        float scale = Trial.bodyScale(players);
        if (scale > 1.0F) {
            health.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(SCALED, scale - 1.0F,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        setHealth(share * getMaxHealth());
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (trial != null && !trial.ended() && tickCount % 20 == 0) for (ServerPlayer player : trial.inside()) fought.add(player.getUUID());
        if (echo) {
            echoAlone = trial == null || trial.ended() || trial.inside().isEmpty() ? echoAlone + 1 : 0;
            if (echoAlone > EternalGeneral.ECHO_FADE) {
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(0.5), getZ(), 60, 0.6, 1.0, 0.6, 0.1);
                if (trial != null && !trial.ended()) {
                    onWipe(level, trial);
                    trial.end();
                } else {
                    discard();
                }
                return;
            }
        }
        bossEvent.setProgress(getHealth() / getMaxHealth());
        tickTrial(level);
        if (stoked() && getAttributeBaseValue(Attributes.MOVEMENT_SPEED) < STOKED_SPEED) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(STOKED_SPEED);
            level.playSound(null, blockPosition(), SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 3.0F, 0.5F);
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;
        if (--nextVolley <= 0 && hasLineOfSight(target)) {
            volley(level, target, stoked() ? 4 : 3);
            nextVolley = stoked() ? VOLLEY_GAP_STOKED : VOLLEY_GAP;
        }
        if (stoked() && --nextErupt <= 0) {
            erupt(level);
            nextErupt = ERUPT_GAP;
        }
    }

    /** Fireballs at the target, spread a little, as a blaze throws them. */
    private void volley(ServerLevel level, LivingEntity target, int count) {
        double dx = target.getX() - getX(), dy = target.getY(0.5) - getY(0.5), dz = target.getZ() - getZ();
        double spread = Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.5;
        for (int i = 0; i < count; i++) {
            Vec3 aim = new Vec3(getRandom().triangle(dx, 2.297 * spread), dy, getRandom().triangle(dz, 2.297 * spread));
            SmallFireball fireball = new SmallFireball(level, this, aim.normalize());
            fireball.setPos(fireball.getX(), getY(0.5) + 0.5, fireball.getZ());
            level.addFreshEntity(fireball);
        }
        level.levelEvent(null, LevelEvent.SOUND_BLAZE_FIREBALL, blockPosition(), 0);
    }

    /** A ring of fire on the floor round it, and anyone close enough set alight. */
    private void erupt(ServerLevel level) {
        BlockPos center = blockPosition();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 < 4 || d2 > 16) continue;
                BlockPos at = center.offset(dx, 0, dz);
                if (level.getBlockState(at).isAir() && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) {
                    level.setBlock(at, BaseFireBlock.getState(level, at), Block.UPDATE_ALL);
                }
            }
        }
        level.sendParticles(ParticleTypes.FLAME, getX(), getY(0.5), getZ(), 60, 2.0, 1.0, 2.0, 0.05);
        level.playSound(null, center, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 3.0F, 0.6F);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.0), e -> e != this)) {
            near.igniteForSeconds(3.0F);
        }
    }

    /** Smoke from its chimney, thicker once it's stoked, and sparks from its grate. Client side only. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide()) return;
        double yaw = Math.toRadians(yBodyRot);
        // The chimney stands at its back, to its left (StokerModel, drawn 1.25 times its size): 5/16 of a block each
        // way and 50/16 up from its feet, before the scaling.
        double leftX = Math.cos(yaw), leftZ = Math.sin(yaw), backX = Math.sin(yaw), backZ = -Math.cos(yaw);
        double x = getX() + (leftX + backX) * 0.39, z = getZ() + (leftZ + backZ) * 0.39, y = getY() + 3.95;
        boolean stoked = getHealth() < getMaxHealth() / 2;
        if (getRandom().nextFloat() < (stoked ? 0.9F : 0.5F)) {
            level().addParticle(stoked ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, x, y, z, 0.0, 0.06, 0.0);
        }
        if (getRandom().nextFloat() < 0.15F) {
            double frontX = -backX, frontZ = -backZ;
            level().addParticle(ParticleTypes.FLAME, getX() + frontX * 0.6, getY() + 1.6, getZ() + frontZ * 0.6,
                    frontX * 0.02, 0.01, frontZ * 0.02);
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit) target.igniteForSeconds(stoked() ? 3.0F : 2.0F);
        return hit;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        FortressSites.get(level.getServer()).markStokerDefeated();
        if (source.getEntity() instanceof ServerPlayer player) fought.add(player.getUUID());
        if (trial != null) for (ServerPlayer player : trial.inside()) fought.add(player.getUUID());
        dev.eternalblade2.vault.Vaults.giveCores(level, dev.eternalblade2.vault.General.STOKER, fought);
        level.playSound(null, blockPosition(), SoundEvents.BLAZE_DEATH, SoundSource.HOSTILE, 4.0F, 0.5F);
        if (!echo) spawnAtLocation(level, new ItemStack(ModItems.STOKER_ORDERS.get()));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("fought", net.minecraft.core.UUIDUtil.CODEC.listOf(), java.util.List.copyOf(fought));
        output.putBoolean("echo", echo);
        output.store("vents", BlockPos.CODEC.listOf(), vents);
        if (arena != null) {
            output.store("arena_from", BlockPos.CODEC, BlockPos.containing(arena.minX, arena.minY, arena.minZ));
            output.store("arena_to", BlockPos.CODEC, BlockPos.containing(arena.maxX, arena.maxY, arena.maxZ));
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        fought.clear();
        input.read("fought", net.minecraft.core.UUIDUtil.CODEC.listOf()).ifPresent(fought::addAll);
        echo = input.getBooleanOr("echo", false);
        vents = input.read("vents", BlockPos.CODEC.listOf()).orElse(List.of());
        var from = input.read("arena_from", BlockPos.CODEC);
        var to = input.read("arena_to", BlockPos.CODEC);
        arena = from.isPresent() && to.isPresent() ? new AABB(Vec3.atLowerCornerOf(from.get()), Vec3.atLowerCornerOf(to.get())) : null;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
