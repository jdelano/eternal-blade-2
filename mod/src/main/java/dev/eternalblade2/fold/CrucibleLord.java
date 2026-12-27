package dev.eternalblade2.fold;

import net.minecraft.world.phys.AABB;
import dev.eternalblade2.trial.Trial;
import dev.eternalblade2.registry.ModBlocks;
import dev.eternalblade2.registry.ModItems;
import dev.eternalblade2.story.Ada;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Crucible Lord, the Crucible's general (DESIGN.md, "The generals"): a great crucible on four iron legs, a figure of
 * molten metal risen from it to the waist, a ladle in its fist. It comes out of its crucible the first time a player
 * walks into the Crucible ({@link FortressSites}), and keeps to it ({@link EternalGeneral}).
 *
 * <p>An Eternal-scale general (drafts, to be tuned in play): a body of {@link #BODY}, ten charged Blade hits. But it's
 * <b>fed</b>: four feed valves in the crucible hall's walls ({@link FeedValveBlock}) pour into it, and while any is open
 * every hit glances off it, the Blade's charge unspent. A player shuts them by hand. With all four shut its fire sinks
 * and its crust cracks, and it can be hurt; {@link #EXPOSED_TIME} ticks later it stokes the feeds and opens them all
 * again. It swings its ladle at anyone close, casts {@link Slag} at anyone it can see out of reach, and every so often
 * <b>pours</b>: it stands and tips its crucible, and a ring of molten metal runs out across the floor from it, hurting
 * and throwing back anyone it catches on the ground: jump it. Fire is nothing to someone with the Ember Core, so its
 * blows are weight and heat together, and the Core doesn't stop them. Below half its body it's stoked: faster, three
 * globs to a cast, pouring more often and two rings to a pour, and the feeds open sooner.
 *
 * <p>Its trial is the order (DESIGN.md, "The trials"): its valves have to be shut in the order it calls. Each time its
 * feeds open, their faces light one after another ({@link FeedValveBlock#CALL}), a numeral on each and flames running
 * down its channel, {@link #CALL_STEP} ticks apart; then a bar runs down from {@link #WINDOW} ticks (three seconds less
 * for each more player). A wrong valve, or the bar running out, floods the floor with molten metal (a ring of its pour)
 * and it stokes the feeds open again, calling a new order. Shut in order, its crust cracks as before.
 *
 * <p>When it falls it drops Entropy's orders to it and the Crucible's program disk, and the Leadheart Filter wakes in
 * every player's Crown ({@link FortressSites}).
 */
public class CrucibleLord extends EternalGeneral {
    public static final float BODY = 100_000.0F;
    private static final int CAST_GAP = 80, CAST_GAP_STOKED = 50;
    private static final int POUR_GAP = 400, POUR_GAP_STOKED = 280, TIP_TIME = 30;
    /** How long its feeds stay shut before it opens them again. */
    public static final int EXPOSED_TIME = 240, EXPOSED_TIME_STOKED = 160;
    /** How long it stands stoking the feeds before they open. */
    private static final int STOKE_TIME = 40;
    private static final double RING_SPEED = 0.4, RING_REACH = 12.0, RING_BAND = 0.8;
    private static final float RING_DAMAGE = 10.0F;
    private static final double STOKED_SPEED = 0.3;
    /** Its casting swing; well clear of vanilla's entity events (63 is the Sniffer's, which the client casts any entity to). */
    public static final byte CAST_EVENT = 100;
    public static final int CAST_TIME = 10;
    private static final EntityDataAccessor<Boolean> FED = SynchedEntityData.defineId(CrucibleLord.class, EntityDataSerializers.BOOLEAN);
    /** Tipping its crucible, or stoking its feeds: it stands, arms raised. */
    private static final EntityDataAccessor<Boolean> STANDING = SynchedEntityData.defineId(CrucibleLord.class, EntityDataSerializers.BOOLEAN);
    /** Ticks between the valves lighting as it calls its order; ticks to shut them all, with one player; the least, with more. */
    public static final int CALL_STEP = 25, WINDOW = 320, WINDOW_PER_PLAYER = 60, WINDOW_LEAST = 140;

    private final List<BlockPos> valves = new ArrayList<>();
    /** The order it called (indexes into its valves), how many have been shut right, the call's show and the time left. */
    private int @org.jspecify.annotations.Nullable [] order;
    private int next, calling, window;
    private boolean[] wasOpen = new boolean[0];
    private net.minecraft.server.level.@org.jspecify.annotations.Nullable ServerBossEvent feedsBar;
    private int nextCast = 60, nextPour = 200, tip, stoke, exposed;
    /** The rings running out from it: how far each has got (negative: not started yet), and whom each has caught. */
    private final List<double[]> rings = new ArrayList<>();
    private final List<Set<UUID>> caught = new ArrayList<>();
    private double ringFloor;
    /** Client side: ticks left of its casting swing. */
    private int castTicks;

    public CrucibleLord(EntityType<? extends CrucibleLord> type, Level level) {
        super(type, level, BODY, BossEvent.BossBarColor.RED);
        this.xpReward = 200;
        setPathfindingMalus(PathType.LAVA, 0.0F);
        setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 0.0F);
        setPathfindingMalus(PathType.FIRE, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FED, false);
        builder.define(STANDING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new StandGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new HomeGoal());
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** The feed valves that feed it, in its fortress's walls; with none, it's never fed. */
    public void setValves(List<BlockPos> positions) {
        valves.clear();
        for (BlockPos pos : positions) valves.add(pos.immutable());
    }

    /** Whether any of its feed valves is open: then every hit glances off it. */
    public boolean isFed() {
        return entityData.get(FED);
    }

    public boolean isStanding() {
        return entityData.get(STANDING);
    }

    @Override
    protected boolean busy() {
        return tip > 0 || stoke > 0 || !rings.isEmpty();
    }

    // --- Fed: hits glance off

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (isFed() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            level.playSound(null, blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 1.5F, 1.4F);
            level.sendParticles(ParticleTypes.LAVA, getX(), getY(0.7), getZ(), 6, 0.5, 0.4, 0.5, 0.0);
            if (source.getEntity() instanceof ServerPlayer player) {
                player.sendOverlayMessage(Component.translatable("message.eternalblade2.crucible_lord.glances"));
                Ada.feedsOnLord(player);
            }
            return false;
        }
        return super.hurtServer(level, source, damage);
    }

    // --- Its trial: the order

    @Override
    protected Trial openTrial(ServerLevel level, AABB arena) {
        Trial trial = Trial.start(level, arena, this);
        feedsBar = trial.bar(Component.translatable("trial.eternalblade2.feeds"), BossEvent.BossBarColor.RED);
        feedsBar.setVisible(false);
        order = null;
        return trial;
    }

    private boolean open(ServerLevel level, int i) {
        BlockState state = level.getBlockState(valves.get(i));
        return state.is(ModBlocks.FEED_VALVE.get()) && state.getValue(FeedValveBlock.OPEN);
    }

    private void setCall(ServerLevel level, int i, int call) {
        BlockPos pos = valves.get(i);
        BlockState state = level.getBlockState(pos);
        if (state.is(ModBlocks.FEED_VALVE.get()) && state.getValue(FeedValveBlock.CALL) != call) {
            level.setBlock(pos, state.setValue(FeedValveBlock.CALL, call), Block.UPDATE_CLIENTS);
        }
    }

    /** A new order, called as its feeds open: every valve open, then lit one after another. */
    private void startCall(ServerLevel level) {
        List<Integer> shuffled = new ArrayList<>();
        for (int i = 0; i < valves.size(); i++) shuffled.add(i);
        java.util.Collections.shuffle(shuffled, new java.util.Random(getRandom().nextLong()));
        order = shuffled.stream().mapToInt(Integer::intValue).toArray();
        next = 0;
        calling = CALL_STEP * valves.size() + 10;
        window = 0;
        wasOpen = new boolean[valves.size()];
        for (int i = 0; i < valves.size(); i++) {
            BlockState state = level.getBlockState(valves.get(i));
            if (state.is(ModBlocks.FEED_VALVE.get()) && !state.getValue(FeedValveBlock.OPEN)) {
                level.setBlock(valves.get(i), state.setValue(FeedValveBlock.OPEN, true), Block.UPDATE_ALL);
            }
            wasOpen[i] = true;
        }
        tellNear(level, "message.eternalblade2.crucible_lord.calling");
    }

    /** One tick of its call: the show, then shutting the valves against the time. */
    private void orderTick(ServerLevel level) {
        Trial trial = trial();
        if (trial == null || valves.isEmpty() || feedsBar == null) return;
        // With nobody taking part, its call waits where it is.
        if (trial.inside().isEmpty()) return;
        if (order == null) {
            if (stoke == 0 && isFed()) startCall(level);
            return;
        }
        if (calling > 0) {
            int step = (CALL_STEP * valves.size() + 10 - calling) / CALL_STEP;
            if ((CALL_STEP * valves.size() + 10 - calling) % CALL_STEP == 0 && step < order.length) {
                int valve = order[step];
                for (int i = 0; i < valves.size(); i++) setCall(level, i, i == valve ? step + 1 : 0);
                BlockPos pos = valves.get(valve);
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 3.0F, 0.6F + 0.25F * step);
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 1.2F);
                Vec3 from = Vec3.atCenterOf(pos), to = home() != null ? Vec3.atBottomCenterOf(home()) : position();
                for (int k = 0; k <= 24; k++) {
                    Vec3 at = from.lerp(to, k / 24.0);
                    level.sendParticles(ParticleTypes.FLAME, at.x, Math.min(at.y, to.y + 0.3), at.z, 3, 0.15, 0.1, 0.15, 0.01);
                }
            }
            if (--calling == 0) {
                for (int i = 0; i < valves.size(); i++) setCall(level, i, 0);
                window = Math.max(WINDOW_LEAST, WINDOW - WINDOW_PER_PLAYER * trial.extra());
                feedsBar.setVisible(true);
            }
        } else if (window > 0) {
            int total = Math.max(WINDOW_LEAST, WINDOW - WINDOW_PER_PLAYER * trial.extra());
            feedsBar.setProgress(Math.max(0.0F, window / (float) total));
            feedsBar.setName(Component.translatable("trial.eternalblade2.feeds_left", next, valves.size(), (window + 19) / 20));
            if (--window == 0 && next < valves.size()) flood(level, "message.eternalblade2.crucible_lord.too_slow");
        }
        if (order == null) return;
        // Which valves were shut, and whether in the order called.
        for (int i = 0; i < valves.size(); i++) {
            boolean now = open(level, i);
            if (wasOpen[i] && !now) {
                if (next < order.length && order[next] == i) {
                    next++;
                    level.playSound(null, valves.get(i), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 2.0F, 0.8F + 0.2F * next);
                    if (next == order.length) {
                        order = null;
                        feedsBar.setVisible(false);
                    }
                } else {
                    flood(level, "message.eternalblade2.crucible_lord.wrong");
                    return;
                }
            }
            if (order != null) wasOpen[i] = now;
        }
    }

    /** A wrong valve, or too slow: the floor floods with molten metal, and it stokes the feeds open again. */
    private void flood(ServerLevel level, String why) {
        tellNear(level, why);
        ringFloor = home() != null ? home().getY() : getY();
        rings.add(new double[] {0.5});
        caught.add(new HashSet<>());
        level.playSound(null, blockPosition(), SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.HOSTILE, 4.0F, 0.5F);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5F, 0.6F);
        order = null;
        window = 0;
        if (feedsBar != null) feedsBar.setVisible(false);
        for (int i = 0; i < valves.size(); i++) setCall(level, i, 0);
        if (stoke == 0) {
            stoke = STOKE_TIME;
            entityData.set(STANDING, true);
            getNavigation().stop();
        }
    }

    /** Whether any valve is open, a valve gone (as by an operator) counting as shut. */
    private boolean anyOpen(ServerLevel level) {
        for (BlockPos pos : valves) {
            BlockState state = level.getBlockState(pos);
            if (state.is(ModBlocks.FEED_VALVE.get()) && state.getValue(FeedValveBlock.OPEN)) return true;
        }
        return false;
    }

    /** Its feeds: whether it's fed, and opening them again once they've stayed shut long enough. */
    private void feedTick(ServerLevel level) {
        boolean fed = anyOpen(level);
        if (fed != isFed()) {
            entityData.set(FED, fed);
            if (!fed) {
                level.playSound(null, blockPosition(), SoundEvents.LAVA_EXTINGUISH, SoundSource.HOSTILE, 3.0F, 0.5F);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(0.8), getZ(), 40, 0.8, 0.6, 0.8, 0.03);
                tellNear(level, "message.eternalblade2.crucible_lord.exposed");
            }
        }
        if (fed || valves.isEmpty()) {
            exposed = 0;
            return;
        }
        if (stoke == 0 && ++exposed >= (stoked() ? EXPOSED_TIME_STOKED : EXPOSED_TIME)) {
            stoke = STOKE_TIME;
            entityData.set(STANDING, true);
            getNavigation().stop();
            level.playSound(null, blockPosition(), SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 3.0F, 0.4F);
            tellNear(level, "message.eternalblade2.crucible_lord.stoking");
        }
    }

    /** Stoking: flames gather at each valve, then they all open. */
    private void stokeTick(ServerLevel level) {
        stoke--;
        for (BlockPos pos : valves) {
            level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.4, 0.4, 0.4, 0.01);
        }
        if (stoke > 0) return;
        for (BlockPos pos : valves) {
            BlockState state = level.getBlockState(pos);
            if (!state.is(ModBlocks.FEED_VALVE.get())) continue;
            level.setBlock(pos, state.setValue(FeedValveBlock.OPEN, true), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.5F, 0.5F);
            level.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 1.5F, 0.6F);
        }
        exposed = 0;
        entityData.set(STANDING, tip > 0);
        tellNear(level, "message.eternalblade2.crucible_lord.fed");
        if (trial() != null) startCall(level);
    }

    private void tellNear(ServerLevel level, String key) {
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(LEASH), player -> !player.isSpectator())) {
            player.sendOverlayMessage(Component.translatable(key));
        }
    }

    // --- Fighting

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (stoked() && getAttributeBaseValue(Attributes.MOVEMENT_SPEED) < STOKED_SPEED) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(STOKED_SPEED);
            level.playSound(null, blockPosition(), SoundEvents.BLAZE_DEATH, SoundSource.HOSTILE, 2.0F, 0.4F);
        }
        feedTick(level);
        if (stoke > 0) stokeTick(level);
        orderTick(level);
        ringTick(level);
        if (tip > 0) {
            tipTick(level);
            return;
        }
        if (stoke > 0 || !rings.isEmpty()) return;
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;
        if (--nextPour <= 0) {
            tip = TIP_TIME;
            entityData.set(STANDING, true);
            getNavigation().stop();
            level.playSound(null, blockPosition(), SoundEvents.BUCKET_FILL_LAVA, SoundSource.HOSTILE, 3.0F, 0.5F);
            return;
        }
        if (--nextCast <= 0 && hasLineOfSight(target) && distanceToSqr(target) > 16.0) {
            cast(level, target, stoked() ? 3 : 1);
            nextCast = stoked() ? CAST_GAP_STOKED : CAST_GAP;
        }
    }

    /** Tipping its crucible: lava welling over its rim, then the rings run out. */
    private void tipTick(ServerLevel level) {
        tip--;
        level.sendParticles(ParticleTypes.LAVA, getX(), getY(0.55), getZ(), 2, 0.6, 0.1, 0.6, 0.0);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY(0.6), getZ(), 4, 0.7, 0.2, 0.7, 0.02);
        if (tip > 0) return;
        ringFloor = home() != null ? home().getY() : getY();
        rings.add(new double[] {0.5});
        caught.add(new HashSet<>());
        if (stoked()) {
            rings.add(new double[] {-12 * RING_SPEED});
            caught.add(new HashSet<>());
        }
        level.playSound(null, blockPosition(), SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.HOSTILE, 4.0F, 0.5F);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5F, 0.6F);
        entityData.set(STANDING, stoke > 0);
        nextPour = stoked() ? POUR_GAP_STOKED : POUR_GAP;
        nextCast = 30;
    }

    /**
     * Each ring runs out a little further: molten metal across the floor, catching anyone on the ground in its band
     * (once a ring), hurting them and throwing them back. It's weight and heat together, not fire, so the Ember Core
     * doesn't stop it: a jump does.
     */
    private void ringTick(ServerLevel level) {
        for (int i = rings.size() - 1; i >= 0; i--) {
            double[] ring = rings.get(i);
            ring[0] += RING_SPEED;
            double r = ring[0];
            if (r > RING_REACH) {
                rings.remove(i);
                caught.remove(i);
                continue;
            }
            if (r <= 0.0) continue;
            int points = Math.max(8, (int) (Math.PI * 2 * r));
            for (int p = 0; p < points; p++) {
                double angle = Math.PI * 2 * p / points;
                double x = getX() + Math.cos(angle) * r, z = getZ() + Math.sin(angle) * r;
                level.sendParticles(p % 3 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, x, ringFloor + 0.15, z, 1, 0.1, 0.05, 0.1, 0.01);
            }
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(r + 1.0, 3.0, r + 1.0),
                    player -> !player.isSpectator() && !player.isCreative() && player.isAlive())) {
                double dx = player.getX() - getX(), dz = player.getZ() - getZ();
                double d = Math.sqrt(dx * dx + dz * dz);
                if (Math.abs(d - r) > RING_BAND || player.getY() > ringFloor + 0.75 || !caught.get(i).add(player.getUUID())) continue;
                if (player.hurtServer(level, damageSources().mobAttack(this), RING_DAMAGE)) {
                    Vec3 away = d < 1.0E-3 ? Vec3.ZERO : new Vec3(dx / d, 0.0, dz / d);
                    player.push(away.x * 0.9, 0.45, away.z * 0.9);
                    player.hurtMarked = true;
                }
            }
        }
    }

    /** Slag cast at the target from its ladle, the first aimed and the rest spread round it. */
    private void cast(ServerLevel level, LivingEntity target, int globs) {
        Vec3 from = new Vec3(getX(), getY() + getBbHeight() * 0.75, getZ());
        for (int i = 0; i < globs; i++) {
            Vec3 aim = target.getEyePosition().subtract(from);
            if (i > 0) aim = aim.add(getRandom().triangle(0.0, 3.0), getRandom().triangle(0.0, 1.5), getRandom().triangle(0.0, 3.0));
            Slag slag = new Slag(level, this, aim.normalize());
            slag.setPos(from);
            level.addFreshEntity(slag);
        }
        level.broadcastEntityEvent(this, CAST_EVENT);
        level.playSound(null, blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.5F, 0.5F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == CAST_EVENT) {
            castTicks = CAST_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How far through its casting swing it is, from 1 as it starts to 0; 0 when it isn't casting. Client side. */
    public float getCastAnim(float partialTicks) {
        return castTicks <= 0 ? 0.0F : Math.max(0.0F, (castTicks - partialTicks) / CAST_TIME);
    }

    /** Flames and smoke off it while it's fed, a little smoke while it isn't; client-side swing timing. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide()) return;
        if (castTicks > 0) castTicks--;
        double x = getX() + (getRandom().nextDouble() - 0.5) * 1.2, y = getY() + getBbHeight() * (0.55 + getRandom().nextDouble() * 0.4),
                z = getZ() + (getRandom().nextDouble() - 0.5) * 1.2;
        if (isFed()) {
            if (getRandom().nextFloat() < 0.5F) level().addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.03, 0.0);
            if (getRandom().nextFloat() < 0.1F) level().addParticle(ParticleTypes.LAVA, x, y, z, 0.0, 0.0, 0.0);
        } else if (getRandom().nextFloat() < 0.3F) {
            level().addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.04, 0.0);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.LAVA, getX(), getY(0.6), getZ(), 60, 1.0, 1.0, 1.0, 0.0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(0.6), getZ(), 80, 1.0, 1.0, 1.0, 0.05);
        level.playSound(null, blockPosition(), SoundEvents.LAVA_EXTINGUISH, SoundSource.HOSTILE, 4.0F, 0.4F);
        // Only the Crucible's own Lord, which it woke with its feeds, wins the Crucible: not one summoned elsewhere.
        if (valves.isEmpty()) return;
        FortressSites sites = FortressSites.get(level.getServer());
        sites.markLordDefeated();
        spawnAtLocation(level, new ItemStack(ModItems.CRUCIBLE_ORDERS.get()));
        sites.crucibleCanvas(level).map(Crucible::programDisk).filter(disk -> !disk.isEmpty()).ifPresent(disk -> spawnAtLocation(level, disk));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("valves", BlockPos.CODEC.listOf(), valves);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setValves(input.read("valves", BlockPos.CODEC.listOf()).orElse(List.of()));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.LAVA_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BLAZE_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 0.6F);
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }

    /** While it tips its crucible or stokes its feeds, it stands still and fights no one. */
    private final class StandGoal extends Goal {
        StandGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return tip > 0 || stoke > 0;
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
