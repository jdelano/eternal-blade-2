package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.ChatFormatting;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import dev.eternalblade2.trial.Trial;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModItems;
import dev.eternalblade2.story.Ada;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Siegebreaker, the Bastion's general (DESIGN.md, "The generals"): a walking siege engine, a hulk of riveted iron
 * plate with a great tower shield on its left arm, a ram-headed hammer in its right and a mortar on its back, its helm
 * shut but for a slit glowing red. It wakes in the Bastion's courtyard the first time a player walks in
 * ({@link FortressSites}), the wall sentries waking with it ({@link SentryBlock}), and keeps to it
 * ({@link EternalGeneral}).
 *
 * <p>An Eternal-scale general (drafts, to be tuned in play): a body of {@link #BODY}, sixteen charged Blade hits.
 * <ul>
 *   <li>Its <b>guard</b>: its shield turns every blow from in front of it. It turns to face whoever it's after, but
 *       slowly, so a quick player can get round it to its sides and back, where the blows land.</li>
 *   <li>Its <b>hammer</b> at anyone close.</li>
 *   <li>Its <b>mortar</b>: every so often it plants its feet, the mortar rises over its shoulder, and it lobs a shell
 *       high to come down where its target stands, a ring of fire marking the spot ({@link SiegeShell}). Once a
 *       sentry has been turned against it, every other shell goes at the nearest turned sentry instead, knocking it
 *       back into Entropy's hand. Stoked, it lobs two at once.</li>
 *   <li>Its <b>stagger</b>: a bolt from a turned sentry rocks it back and drops its shield for a few seconds, when
 *       every blow lands. Then it steadies itself and won't be rocked again for a few seconds more.</li>
 * </ul>
 * Below half its body it's stoked: it walks and turns faster, fires sooner and twice, and is staggered for less.
 *
 * <p>Its trial is the barrage (DESIGN.md, "The trials"): every {@link #BARRAGE_GAP} ticks it plants its feet, turns its
 * mortar to the sky and, after {@link #BARRAGE_WARNING} ticks' warning, brings shells down over the whole courtyard.
 * Anyone with something solid between them and it is safe; anyone in the open is hurt badly, through armor
 * ({@link #BARRAGE_TYPE}), and thrown, and a turned
 * sentry the barrage catches goes back to Entropy. A bar counts down to the next. Planted, it can't be rocked.
 *
 * <p>When it falls it drops Entropy's orders to it and Modular Force Field Systems' ID card it carried, every sentry
 * on the walls turns for good, and the Skyward Gyroscope wakes in every player's Crown ({@link FortressSites}).
 */
public class Siegebreaker extends EternalGeneral {
    public static final float BODY = 160_000.0F;
    /** Half the arc its shield covers, either side of where it faces. */
    private static final float GUARD_ARC = 75.0F;
    private static final float TURN = 3.0F, TURN_STOKED = 4.2F;
    private static final int STAGGER = 80, STAGGER_STOKED = 60, STEADY = 100;
    private static final int MORTAR_GAP = 150, MORTAR_GAP_STOKED = 110, BRACE = 20;
    private static final double STOKED_SPEED = 0.27;
    public static final int GUARDING = 0, STAGGERED = 1, BRACING = 2, BARRAGE = 3;
    /** The barrage (its trial): how often, stoked, how long its warning, and how hard it hits whoever's in the open. */
    public static final int BARRAGE_GAP = 800, BARRAGE_GAP_STOKED = 600, BARRAGE_WARNING = 60;
    /** Through armor: every player at the Bastion wears the Eternal Armor, which turns most of an ordinary hit. */
    public static final float BARRAGE_DAMAGE = 14.0F;
    public static final ResourceKey<DamageType> BARRAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, EternalBlade2.id("barrage"));
    private int nextBarrage = BARRAGE_GAP;
    private net.minecraft.server.level.@org.jspecify.annotations.Nullable ServerBossEvent barrageBar;
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Siegebreaker.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> GUARD_YAW = SynchedEntityData.defineId(Siegebreaker.class, EntityDataSerializers.FLOAT);

    private final List<BlockPos> sentries = new ArrayList<>();
    private int phase, nextMortar = 100, steady, mortars;

    public Siegebreaker(EntityType<? extends Siegebreaker> type, Level level) {
        super(type, level, BODY, BossEvent.BossBarColor.RED);
        this.xpReward = 320;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.ATTACK_KNOCKBACK, 2.0)
                .add(Attributes.ENTITY_INTERACTION_RANGE, 4.5)
                .add(Attributes.ARMOR, 18.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, GUARDING);
        builder.define(GUARD_YAW, 0.0F);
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

    /** The Bastion's sentries, which wake with it and turn for good when it falls. */
    public void setSentries(List<BlockPos> list) {
        sentries.clear();
        sentries.addAll(list);
    }

    // --- Its trial: the barrage

    @Override
    protected Trial openTrial(ServerLevel level, AABB arena) {
        Trial trial = Trial.start(level, arena, this);
        barrageBar = trial.bar(Component.translatable("trial.eternalblade2.barrage", (nextBarrage + 19) / 20), BossEvent.BossBarColor.YELLOW);
        return trial;
    }

    private int barrageGap() {
        return stoked() ? BARRAGE_GAP_STOKED : BARRAGE_GAP;
    }

    /** Whether something solid stands between it and {@code at}: cover from the barrage. */
    private boolean covered(ServerLevel level, Vec3 at) {
        return level.clip(new ClipContext(getEyePosition(), at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
    }

    /** The countdown to the barrage; true while it's planted for one. */
    private boolean barrageTick(ServerLevel level) {
        Trial trial = trial();
        if (trial == null || barrageBar == null) return false;
        if (state() == BARRAGE) {
            getNavigation().stop();
            barrageBar.setProgress(1.0F);
            barrageBar.setName(Component.translatable("trial.eternalblade2.barrage_now"));
            float yaw = guardYaw() * Mth.DEG_TO_RAD;
            Vec3 muzzle = position().add(Math.cos(yaw) * -0.9 + Math.sin(yaw) * 0.6, getBbHeight() + 0.6, Math.sin(yaw) * -0.9 - Math.cos(yaw) * 0.6);
            if (phase % 6 == 0) {
                level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5F, 1.8F);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, muzzle.x, muzzle.y, muzzle.z, 6, 0.1, 0.4, 0.1, 0.08);
                level.sendParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y + 0.5, muzzle.z, 10, 0.05, 1.5, 0.05, 0.3);
            }
            if (phase % 10 == 0) {
                for (ServerPlayer player : trial.inside()) {
                    boolean safe = covered(level, player.getEyePosition());
                    player.sendOverlayMessage(Component.translatable(safe ? "message.eternalblade2.siegebreaker.cover" : "message.eternalblade2.siegebreaker.open",
                            (phase + 19) / 20).withStyle(safe ? ChatFormatting.GREEN : ChatFormatting.RED));
                }
            }
            if (--phase > 0) return true;
            barrage(level, trial);
            entityData.set(STATE, GUARDING);
            nextBarrage = barrageGap();
            nextMortar = Math.max(nextMortar, 60);
            return true;
        }
        if (trial.inside().isEmpty()) return false;
        if (nextBarrage > 0) nextBarrage--;
        barrageBar.setProgress(1.0F - nextBarrage / (float) barrageGap());
        if (tickCount % 10 == 0) barrageBar.setName(Component.translatable("trial.eternalblade2.barrage", (nextBarrage + 19) / 20));
        if (nextBarrage > 0 || state() != GUARDING) return false;
        // Planted, the mortar to the sky.
        entityData.set(STATE, BARRAGE);
        phase = BARRAGE_WARNING;
        getNavigation().stop();
        level.playSound(null, blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 6.0F, 0.6F);
        level.playSound(null, blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.HOSTILE, 3.0F, 0.4F);
        for (ServerPlayer player : trial.inside()) Ada.barrage(player);
        return true;
    }

    /** The shells come down: everyone in the open hurt and thrown, every turned sentry in the open back to Entropy. */
    private void barrage(ServerLevel level, Trial trial) {
        AABB yard = trial.arena();
        for (int i = 0; i < 48; i++) {
            double x = yard.minX + random.nextDouble() * yard.getXsize(), z = yard.minZ + random.nextDouble() * yard.getZsize();
            level.sendParticles(i % 3 == 0 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, x, yard.minY + 1.2, z, 1, 0.0, 0.0, 0.0, 0.0);
            if (i % 6 == 0) level.playSound(null, BlockPos.containing(x, yard.minY + 1, z), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3.0F, 0.7F + random.nextFloat() * 0.3F);
        }
        for (ServerPlayer player : trial.inside()) {
            if (covered(level, player.getEyePosition())) continue;
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY() + 0.5, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            // The barrage always lands in full, whatever hit them a moment before.
            player.invulnerableTime = 0;
            if (player.hurtServer(level, damageSources().source(BARRAGE_TYPE, this), BARRAGE_DAMAGE)) {
                Vec3 away = player.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                away = away.lengthSqr() < 1.0E-4 ? new Vec3(random.nextGaussian(), 0.0, random.nextGaussian()).normalize() : away.normalize();
                player.push(away.x * 1.4, 0.9, away.z * 1.4);
                player.hurtMarked = true;
            }
        }
        for (BlockPos pos : sentries) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof SentryBlock) || !state.getValue(SentryBlock.TURNED)) continue;
            Vec3 center = Vec3.atCenterOf(pos);
            Vec3 out = center.add(getEyePosition().subtract(center).normalize().scale(0.8));
            if (covered(level, out)) continue;
            level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.6, center.z, 1, 0.0, 0.0, 0.0, 0.0);
            SentryBlock.setTurned(level, pos, false);
        }
    }

    @Override
    public void onWipe(ServerLevel level, Trial trial) {
        for (BlockPos pos : sentries) SentryBlock.setTurned(level, pos, false);
        super.onWipe(level, trial);
    }

    /** {@link #GUARDING}, {@link #STAGGERED} or {@link #BRACING}. */
    public int state() {
        return entityData.get(STATE);
    }

    /** Where its shield faces, in degrees: its body's turn. */
    public float guardYaw() {
        return entityData.get(GUARD_YAW);
    }

    @Override
    protected boolean busy() {
        return state() != GUARDING;
    }

    /** Its body turns only as its guard does, not with where it walks or looks. */
    @Override
    protected void tickHeadTurn(float yBodyRotDiff) {}

    @Override
    public void aiStep() {
        super.aiStep();
        yBodyRot = guardYaw();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (stoked() && getAttributeBaseValue(Attributes.MOVEMENT_SPEED) < STOKED_SPEED) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(STOKED_SPEED);
            level.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_HURT, SoundSource.HOSTILE, 3.0F, 0.4F);
        }
        LivingEntity target = getTarget();
        if (state() != STAGGERED) {
            float want = target != null && target.isAlive()
                    ? (float) Math.toDegrees(Math.atan2(-(target.getX() - getX()), target.getZ() - getZ()))
                    : getYRot();
            entityData.set(GUARD_YAW, Mth.approachDegrees(guardYaw(), want, stoked() ? TURN_STOKED : TURN));
        }
        if (steady > 0) steady--;
        if (barrageTick(level)) return;
        switch (state()) {
            case STAGGERED -> {
                getNavigation().stop();
                if (phase % 10 == 0) level.sendParticles(ParticleTypes.CRIT, getX(), getY(1.0), getZ(), 4, 0.5, 0.1, 0.5, 0.05);
                if (--phase <= 0) {
                    entityData.set(STATE, GUARDING);
                    steady = STEADY;
                    level.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.HOSTILE, 2.0F, 0.5F);
                }
            }
            case BRACING -> {
                getNavigation().stop();
                if (--phase > 0) return;
                fire(level, target);
                entityData.set(STATE, GUARDING);
                nextMortar = stoked() ? MORTAR_GAP_STOKED : MORTAR_GAP;
            }
            default -> {
                if (target == null || !target.isAlive() || --nextMortar > 0) return;
                entityData.set(STATE, BRACING);
                phase = BRACE;
                getNavigation().stop();
                level.playSound(null, blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.HOSTILE, 2.5F, 0.5F);
            }
        }
    }

    /**
     * The mortar: a shell at the target, or every other time, once any sentry has been turned, at the nearest turned
     * one; stoked, a second shell too, at the target (a little off) or the other mark.
     */
    private void fire(ServerLevel level, LivingEntity target) {
        mortars++;
        BlockPos sentry = sentries.stream()
                .filter(pos -> level.getBlockState(pos).getBlock() instanceof SentryBlock && level.getBlockState(pos).getValue(SentryBlock.TURNED))
                .min(Comparator.comparingDouble(pos -> pos.distToCenterSqr(position())))
                .orElse(null);
        List<Vec3> marks = new ArrayList<>();
        boolean atSentry = sentry != null && (mortars % 2 == 0 || target == null);
        if (atSentry) marks.add(Vec3.atCenterOf(sentry));
        if (target != null && (!atSentry || stoked())) marks.add(target.position().add(atSentry ? 0.0 : random.nextGaussian(), 0.0, atSentry ? 0.0 : random.nextGaussian()));
        if (stoked() && marks.size() < 2) {
            if (sentry != null && !atSentry) marks.add(Vec3.atCenterOf(sentry));
            else if (target != null) marks.add(target.position().add(random.nextGaussian() * 3.0, 0.0, random.nextGaussian() * 3.0));
        }
        float yaw = guardYaw() * Mth.DEG_TO_RAD;
        // Its mortar sits over its right shoulder, on its back.
        Vec3 from = position().add(Math.cos(yaw) * -0.9 + Math.sin(yaw) * 0.6, getBbHeight() + 0.4, Math.sin(yaw) * -0.9 - Math.cos(yaw) * 0.6);
        for (Vec3 mark : marks) {
            int ticks = Mth.clamp((int) (from.distanceTo(mark) * 1.3), 26, 50);
            level.addFreshEntity(SiegeShell.lob(level, this, from, mark, ticks));
        }
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 1.6F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, from.x, from.y, from.z, 12, 0.2, 0.3, 0.2, 0.05);
    }

    /** A turned sentry's bolt: its guard drops and it reels, unless it has only just steadied itself. */
    public void boltHit(SentryBolt bolt) {
        if (!(level() instanceof ServerLevel level)) return;
        level.playSound(null, blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.HOSTILE, 2.0F, 0.7F);
        // Planted for the barrage, it can't be rocked.
        if (state() == STAGGERED || state() == BARRAGE || steady > 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, bolt.getX(), bolt.getY(), bolt.getZ(), 6, 0.2, 0.2, 0.2, 0.1);
            return;
        }
        entityData.set(STATE, STAGGERED);
        phase = stoked() ? STAGGER_STOKED : STAGGER;
        getNavigation().stop();
        level.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 3.0F, 0.5F);
        level.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.HOSTILE, 3.0F, 0.5F);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY(0.7), getZ(), 30, 0.7, 0.5, 0.7, 0.3);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(LEASH))) {
            player.sendOverlayMessage(Component.translatable("message.eternalblade2.siegebreaker.staggered"));
        }
    }

    /** Whether a blow comes from in front of it, where its shield is. */
    private boolean fromFront(DamageSource source) {
        Vec3 from = source.getSourcePosition();
        if (from == null) return false;
        double dx = from.x - getX(), dz = from.z - getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < 1.0E-3) return true;
        float yaw = guardYaw() * Mth.DEG_TO_RAD;
        double facing = (-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / d;
        return facing > Math.cos(GUARD_ARC * Mth.DEG_TO_RAD);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.getDirectEntity() instanceof SentryBolt) return false;
        if (state() != STAGGERED && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && fromFront(source)) {
            level.playSound(null, blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.HOSTILE, 2.0F, 0.5F);
            level.playSound(null, blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 1.0F, 1.6F);
            Vec3 from = source.getSourcePosition();
            if (from != null) {
                Vec3 spark = position().add(from.subtract(position()).multiply(1.0, 0.0, 1.0).normalize().scale(1.2)).add(0.0, 1.8, 0.0);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, spark.x, spark.y, spark.z, 10, 0.2, 0.4, 0.2, 0.15);
            }
            if (source.getEntity() instanceof ServerPlayer player) {
                player.sendOverlayMessage(Component.translatable("message.eternalblade2.siegebreaker.glances"));
                shieldHint(player);
            }
            return false;
        }
        return super.hurtServer(level, source, damage);
    }

    /** Once per player: Ada's word the first time a blow glances off its shield. */
    private static void shieldHint(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & Ada.HINT_SHIELD) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | Ada.HINT_SHIELD);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        Ada.say(player, clear ? "ada.eternalblade2.siegebreaker_shield" : "ada.eternalblade2.fragment.siegebreaker_shield", !clear);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        level.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_DEATH, SoundSource.HOSTILE, 4.0F, 0.4F);
        // Only the Bastion's own Siegebreaker, woken with its sentries, wins the Bastion: not one summoned elsewhere.
        if (sentries.isEmpty()) return;
        for (BlockPos pos : sentries) SentryBlock.setTurned(level, pos, true);
        FortressSites.get(level.getServer()).markSiegebreakerDefeated();
        spawnAtLocation(level, new ItemStack(ModItems.SIEGEBREAKER_ORDERS.get()));
        BuiltInRegistries.ITEM.getOptional(Identifier.parse("mffs:id_card")).ifPresent(card -> spawnAtLocation(level, new ItemStack(card)));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("sentries", BlockPos.CODEC.listOf(), List.copyOf(sentries));
        output.putInt("mortars", mortars);
        output.putFloat("guard_yaw", guardYaw());
        // Not read back: a stagger or a brace in progress is dropped. Saved so a command can see what it's doing.
        output.putInt("state", state());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setSentries(input.read("sentries", BlockPos.CODEC.listOf()).orElse(List.of()));
        mortars = input.getIntOr("mortars", 0);
        entityData.set(GUARD_YAW, input.getFloatOr("guard_yaw", getYRot()));
    }

    @Override
    public void snapTo(double x, double y, double z, float yRot, float xRot) {
        super.snapTo(x, y, z, yRot, xRot);
        entityData.set(GUARD_YAW, yRot);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.IRON_GOLEM_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 1.5F, 0.5F);
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }

    /** While it's staggered or bracing to fire, it goes nowhere and fights no one. */
    private final class StandGoal extends Goal {
        StandGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return state() != GUARDING;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            getNavigation().stop();
        }
    }
}
