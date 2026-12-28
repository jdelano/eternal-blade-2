package dev.eternalblade2.fold;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.phys.AABB;
import dev.eternalblade2.trial.WardBlock;
import dev.eternalblade2.trial.Trial;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.registry.ModItems;
import dev.eternalblade2.story.Ada;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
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
import org.jspecify.annotations.Nullable;
import java.util.EnumSet;

/**
 * The Wayfinder, the Waystation's general (DESIGN.md, "The generals"): a tall gaunt figure in a travelling cloak, its
 * face lost in its hood but for two pale lights, a staff in its hand with a lantern burning at its head. It steps out
 * of nowhere onto the Waystation's deck the first time a player lands there ({@link FortressSites}), and keeps to it
 * ({@link EternalGeneral}).
 *
 * <p>An Eternal-scale general (drafts, to be tuned in play): a body of {@link #BODY}, eighteen charged Blade hits.
 * <ul>
 *   <li>Its <b>staff</b> at anyone close.</li>
 *   <li>Its <b>blink</b>: every few seconds it raises its staff and marks the ground under its target with a ring of
 *       light; a moment later it steps through nothing onto the mark and brings the staff down, hurting and throwing
 *       everyone on it. Off the mark is safe. It won't mark the air: over the void it waits.</li>
 *   <li>Its <b>echoes</b>: every so often it splits, it and two echoes ({@link WayfinderEcho}) stepping out round its
 *       target, all alike but that only its lantern burns. An echo is gone at a touch; it lasts a while and strikes
 *       weakly. Stoked, it splits into three.</li>
 * </ul>
 * Below half its body it's stoked: faster, blinking more often with less warning, splitting more often and into more.
 *
 * <p>When it falls it drops Entropy's orders to it and Waystones' warp stone it carried; a waystone rises at every
 * fortress the player holds, all open to everyone (the Waystation's network, compat/WaystoneNetwork), and the Dynamo
 * Heart wakes in every player's Crown ({@link FortressSites}).
 */
public class Wayfinder extends EternalGeneral {
    public static final float BODY = 180_000.0F;
    private static final int BLINK_GAP = 120, BLINK_GAP_STOKED = 90, MARK = 24, MARK_STOKED = 16;
    private static final int ECHO_GAP = 400, ECHO_GAP_STOKED = 300;
    private static final float SLAM = 12.0F;
    private static final double SLAM_RADIUS = 2.5, ECHO_RING = 6.0;
    private static final double STOKED_SPEED = 0.33;
    public static final int NONE = 0, MARKING = 1, LOST = 2;
    /** Its trial, the stops: how often it calls one, how long before the deck lurches, how long it stands lost, how hard the lurch hits. */
    public static final int STOP_GAP = 600, STOP_WARNING = 200, LOST_TIME = 100;
    public static final float LURCH_DAMAGE = 14.0F;
    public static final ResourceKey<DamageType> LURCH = ResourceKey.create(Registries.DAMAGE_TYPE, dev.eternalblade2.EternalBlade2.id("lurch"));
    /** The runes it shows at its lantern, one bit each: those it's calling a stop at. */
    private static final EntityDataAccessor<Integer> RUNES = SynchedEntityData.defineId(Wayfinder.class, EntityDataSerializers.INT);
    private final List<BlockPos> wards = new ArrayList<>();
    private int nextStop = STOP_GAP, calling, called;
    private net.minecraft.server.level.@Nullable ServerBossEvent stopBar;
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Wayfinder.class, EntityDataSerializers.INT);

    private boolean station;
    private int phase, nextBlink = 80, nextEcho = 200;
    private Vec3 mark = Vec3.ZERO;

    public Wayfinder(EntityType<? extends Wayfinder> type, Level level) {
        super(type, level, BODY, BossEvent.BossBarColor.BLUE);
        this.xpReward = 340;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0)
                .add(Attributes.ENTITY_INTERACTION_RANGE, 3.5)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, NONE);
        builder.define(RUNES, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MarkGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new HomeGoal());
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** The Waystation's own Wayfinder, whose fall wins it. */
    public void setStation(boolean value) {
        station = value;
    }

    // --- Its trial: the stops

    /** The way-pillars' wards, rune by rune (fold/Waystation). */
    public void setWards(List<BlockPos> list) {
        wards.clear();
        wards.addAll(list);
    }

    /** The runes showing at its lantern, one bit each. */
    public int runes() {
        return entityData.get(RUNES);
    }

    @Override
    protected Trial openTrial(ServerLevel level, AABB arena) {
        Trial trial = Trial.start(level, arena, this);
        stopBar = trial.bar(Component.translatable("trial.eternalblade2.stop_next", (nextStop + 19) / 20), BossEvent.BossBarColor.BLUE);
        calling = 0;
        called = 0;
        entityData.set(RUNES, 0);
        return trial;
    }

    private boolean onWard(Trial trial, BlockPos ward) {
        for (ServerPlayer player : trial.inside()) {
            if (Trial.standsOn(player, ward)) return true;
        }
        return false;
    }

    private boolean onAnyWard(ServerPlayer player) {
        for (BlockPos ward : wards) {
            if (Trial.standsOn(player, ward)) return true;
        }
        return false;
    }

    /** Runes it isn't calling, as many as it is: what an echo's dark lantern shows. */
    private int falseRunes() {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < 6; i++) if ((called & (1 << i)) == 0) free.add(i);
        java.util.Collections.shuffle(free, new java.util.Random(random.nextLong()));
        int mask = 0;
        for (int i = 0; i < Math.min(Integer.bitCount(called), free.size()); i++) mask |= 1 << free.get(i);
        return mask;
    }

    /** The countdown to a stop, the call, and the lurch; the wards lit under whoever stands on them. */
    private void stopTick(ServerLevel level) {
        Trial trial = trial();
        if (trial == null || stopBar == null || wards.size() < 6) return;
        for (BlockPos ward : wards) {
            BlockState state = level.getBlockState(ward);
            if (state.getBlock() instanceof WardBlock && state.getValue(WardBlock.LIT) != onWard(trial, ward)) {
                level.setBlock(ward, state.setValue(WardBlock.LIT, !state.getValue(WardBlock.LIT)), Block.UPDATE_ALL);
            }
        }
        if (calling > 0) {
            calling--;
            stopBar.setProgress(calling / (float) STOP_WARNING);
            if (calling % 10 == 0) stopBar.setName(Component.translatable("trial.eternalblade2.stop_called", (calling + 19) / 20));
            if (calling % 40 == 0 && calling > 0) level.playSound(null, blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2.0F, 0.6F);
            if (calling == 0) lurch(level, trial);
            return;
        }
        if (trial.inside().isEmpty()) return;
        if (nextStop > 0) nextStop--;
        stopBar.setProgress(1.0F - nextStop / (float) STOP_GAP);
        if (tickCount % 10 == 0) stopBar.setName(Component.translatable("trial.eternalblade2.stop_next", (nextStop + 19) / 20));
        if (nextStop > 0) return;
        // A stop for each player, all at once.
        List<Integer> runes = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
        java.util.Collections.shuffle(runes, new java.util.Random(random.nextLong()));
        called = 0;
        for (int i = 0; i < Math.min(trial.players(), 6); i++) called |= 1 << runes.get(i);
        entityData.set(RUNES, called);
        calling = STOP_WARNING;
        for (WayfinderEcho echo : level.getEntitiesOfClass(WayfinderEcho.class, trial.arena())) echo.setRunes(falseRunes());
        level.playSound(null, blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 3.0F, 0.5F);
        level.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2.0F, 0.6F);
        for (ServerPlayer player : trial.inside()) {
            player.sendOverlayMessage(Component.translatable("message.eternalblade2.wayfinder.stop"));
            Ada.stops(player);
        }
    }

    /** The deck lurches: it stands lost if every rune it called is held, and otherwise everyone off the wards is thrown. */
    private void lurch(ServerLevel level, Trial trial) {
        boolean held = true;
        for (int i = 0; i < 6; i++) {
            if ((called & (1 << i)) != 0 && !onWard(trial, wards.get(i))) held = false;
        }
        called = 0;
        entityData.set(RUNES, 0);
        for (WayfinderEcho echo : level.getEntitiesOfClass(WayfinderEcho.class, trial.arena())) echo.setRunes(0);
        nextStop = STOP_GAP;
        level.playSound(null, blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 3.0F, 0.5F);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 0.5F);
        if (held) {
            entityData.set(STATE, LOST);
            phase = LOST_TIME;
            getNavigation().stop();
            level.playSound(null, blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.HOSTILE, 3.0F, 0.5F);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(1.0), getZ(), 60, 0.6, 1.0, 0.6, 0.2);
            for (ServerPlayer player : trial.inside()) player.sendOverlayMessage(Component.translatable("message.eternalblade2.wayfinder.lost"));
            return;
        }
        AABB deck = trial.arena();
        for (int i = 0; i < 30; i++) {
            double x = deck.minX + random.nextDouble() * deck.getXsize(), z = deck.minZ + random.nextDouble() * deck.getZsize();
            level.sendParticles(ParticleTypes.CLOUD, x, getY() + 0.2, z, 2, 0.4, 0.05, 0.4, 0.05);
        }
        for (ServerPlayer player : trial.inside()) {
            if (onAnyWard(player)) continue;
            player.invulnerableTime = 0;
            if (player.hurtServer(level, damageSources().source(LURCH, this), LURCH_DAMAGE)) {
                // A knockback, which the Skyward Gyroscope's steadiness stands against: it holds its wearer on the deck.
                double a = random.nextDouble() * Math.PI * 2;
                player.knockback(1.4, Math.cos(a), Math.sin(a));
                player.hurtMarked = true;
            }
            player.sendOverlayMessage(Component.translatable("message.eternalblade2.wayfinder.lurch"));
        }
    }

    private void unlightWards(ServerLevel level) {
        for (BlockPos ward : wards) {
            BlockState state = level.getBlockState(ward);
            if (state.getBlock() instanceof WardBlock && state.getValue(WardBlock.LIT)) level.setBlock(ward, state.setValue(WardBlock.LIT, false), Block.UPDATE_ALL);
        }
    }

    @Override
    public void onWipe(ServerLevel level, Trial trial) {
        unlightWards(level);
        for (WayfinderEcho echo : level.getEntitiesOfClass(WayfinderEcho.class, trial.arena())) echo.vanish();
        super.onWipe(level, trial);
    }

    /** {@link #NONE}, {@link #MARKING} or {@link #LOST}. */
    public int state() {
        return entityData.get(STATE);
    }

    @Override
    protected boolean busy() {
        return state() != NONE;
    }

    /** Can't be pushed off its deck. */
    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (stoked() && getAttributeBaseValue(Attributes.MOVEMENT_SPEED) < STOKED_SPEED) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(STOKED_SPEED);
            level.playSound(null, blockPosition(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.HOSTILE, 3.0F, 0.6F);
        }
        stopTick(level);
        if (state() == LOST) {
            // Caught in its own lurch: it stands, lost, and fights no one.
            getNavigation().stop();
            if (phase % 10 == 0) level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(1.0), getZ(), 12, 0.5, 0.8, 0.5, 0.05);
            if (--phase <= 0) entityData.set(STATE, NONE);
            return;
        }
        if (state() == MARKING) {
            getNavigation().stop();
            if (phase % 2 == 0) ring(level, mark, SLAM_RADIUS, ParticleTypes.REVERSE_PORTAL, 14);
            if (--phase > 0) return;
            blink(level);
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;
        if (--nextEcho <= 0) {
            split(level, target);
            nextEcho = stoked() ? ECHO_GAP_STOKED : ECHO_GAP;
            nextBlink = Math.max(nextBlink, 40);
            return;
        }
        if (--nextBlink > 0) return;
        Vec3 spot = ground(level, target.position(), 6);
        if (spot == null) {
            nextBlink = 20;
            return;
        }
        mark = spot;
        phase = stoked() ? MARK_STOKED : MARK;
        entityData.set(STATE, MARKING);
        getNavigation().stop();
        level.playSound(null, BlockPos.containing(spot), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.HOSTILE, 2.0F, 0.7F);
    }

    /** Through nothing onto its mark, and the staff brought down on it. */
    private void blink(ServerLevel level) {
        level.sendParticles(ParticleTypes.PORTAL, getX(), getY(1.0), getZ(), 40, 0.4, 0.8, 0.4, 0.4);
        level.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.0F, 0.6F);
        teleportTo(mark.x, mark.y, mark.z);
        level.playSound(null, BlockPos.containing(mark), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.0F, 0.6F);
        level.playSound(null, BlockPos.containing(mark), SoundEvents.MACE_SMASH_GROUND, SoundSource.HOSTILE, 2.5F, 0.7F);
        level.sendParticles(ParticleTypes.EXPLOSION, mark.x, mark.y + 0.2, mark.z, 2, 0.6, 0.1, 0.6, 0.0);
        ring(level, mark, SLAM_RADIUS, ParticleTypes.SOUL_FIRE_FLAME, 24);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SLAM_RADIUS + 1.0),
                entity -> entity != this && entity.isAlive() && !(entity instanceof WayfinderEcho))) {
            double dx = near.getX() - mark.x, dz = near.getZ() - mark.z;
            if (dx * dx + dz * dz > SLAM_RADIUS * SLAM_RADIUS || Math.abs(near.getY() - mark.y) > 2.5) continue;
            // A knockback, which the Skyward Gyroscope's steadiness stands against: it holds its wearer on the deck.
            if (near.hurtServer(level, damageSources().mobAttack(this), SLAM) && dx * dx + dz * dz > 1.0E-6) {
                near.knockback(0.9, -dx, -dz);
                near.hurtMarked = true;
            }
        }
        entityData.set(STATE, NONE);
        nextBlink = stoked() ? BLINK_GAP_STOKED : BLINK_GAP;
    }

    /** It and its echoes step out round the target, at spots with ground under them; only it is real. */
    private void split(ServerLevel level, LivingEntity target) {
        for (WayfinderEcho old : level.getEntitiesOfClass(WayfinderEcho.class, getBoundingBox().inflate(LEASH * 2))) old.vanish();
        int echoes = stoked() ? 3 : 2;
        List<Vec3> spots = new ArrayList<>();
        double start = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 12 && spots.size() < echoes + 1; i++) {
            double a = start + i * Math.PI * 2 / 12 * 5;
            Vec3 spot = ground(level, target.position().add(Math.cos(a) * ECHO_RING, 1.0, Math.sin(a) * ECHO_RING), 5);
            if (spot != null && spots.stream().noneMatch(other -> other.distanceToSqr(spot) < 9.0)) spots.add(spot);
        }
        if (spots.isEmpty()) return;
        level.playSound(null, blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 3.0F, 0.6F);
        level.sendParticles(ParticleTypes.PORTAL, getX(), getY(1.0), getZ(), 40, 0.4, 0.8, 0.4, 0.4);
        int self = random.nextInt(spots.size());
        for (int i = 0; i < spots.size(); i++) {
            Vec3 spot = spots.get(i);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, spot.x, spot.y + 1.0, spot.z, 30, 0.4, 0.8, 0.4, 0.1);
            if (i == self) {
                teleportTo(spot.x, spot.y, spot.z);
                continue;
            }
            WayfinderEcho echo = ModEntities.WAYFINDER_ECHO.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (echo == null) continue;
            echo.snapTo(spot.x, spot.y, spot.z, getYRot(), 0.0F);
            echo.setTarget(target);
            // Calling a stop, an echo's dark lantern shows a false rune.
            if (called != 0) echo.setRunes(falseRunes());
            level.addFreshEntity(echo);
        }
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(LEASH))) echoHint(player);
    }

    /** Once per player: Ada's word the first time it splits. */
    private static void echoHint(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & Ada.HINT_ECHOES) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | Ada.HINT_ECHOES);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        Ada.say(player, clear ? "ada.eternalblade2.echoes" : "ada.eternalblade2.fragment.echoes", !clear);
    }

    /** The first open spot with solid ground under it, from {@code at} down as far as {@code reach} blocks; null over nothing. */
    static @Nullable Vec3 ground(ServerLevel level, Vec3 at, int reach) {
        BlockPos start = BlockPos.containing(at);
        for (int dy = 0; dy <= reach; dy++) {
            BlockPos feet = start.below(dy);
            if (level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                    && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
                return Vec3.atBottomCenterOf(feet);
            }
        }
        return null;
    }

    private static void ring(ServerLevel level, Vec3 at, double radius, net.minecraft.core.particles.ParticleOptions particle, int count) {
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count;
            level.sendParticles(particle, at.x + Math.cos(a) * radius, at.y + 0.1, at.z + Math.sin(a) * radius, 1, 0.0, 0.02, 0.0, 0.0);
        }
    }

    /** Its lantern burns, as an echo's doesn't. Client side. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() || random.nextInt(3) != 0) return;
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        double scale = 1.15;
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw), fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double up = state() == MARKING ? 4.0 : 3.1;
        level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX() + (rx * 0.5 + fx * 0.35) * scale, getY() + up, getZ() + (rz * 0.5 + fz * 0.35) * scale,
                0.0, 0.01, 0.0);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        level.playSound(null, blockPosition(), SoundEvents.ILLUSIONER_DEATH, SoundSource.HOSTILE, 4.0F, 0.5F);
        for (WayfinderEcho echo : level.getEntitiesOfClass(WayfinderEcho.class, getBoundingBox().inflate(LEASH * 2))) echo.vanish();
        unlightWards(level);
        // Only the Waystation's own Wayfinder wins it: not one summoned elsewhere.
        if (!station) return;
        spawnAtLocation(level, new ItemStack(ModItems.WAYFINDER_ORDERS.get()));
        BuiltInRegistries.ITEM.getOptional(Identifier.parse("waystones:warp_stone")).ifPresent(stone -> spawnAtLocation(level, new ItemStack(stone)));
        FortressSites.get(level.getServer()).markWayfinderDefeated(level);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("station", station);
        output.store("way_wards", BlockPos.CODEC.listOf(), List.copyOf(wards));
        // Not read back: a blink in progress is dropped. Saved so a command can see what it's doing.
        output.putInt("state", state());
        output.putInt("runes", runes());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        station = input.getBooleanOr("station", false);
        wards.clear();
        input.read("way_wards", BlockPos.CODEC.listOf()).ifPresent(wards::addAll);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ILLUSIONER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ILLUSIONER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ILLUSIONER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }

    /** While it marks a spot, it stands with its staff raised. */
    private final class MarkGoal extends Goal {
        MarkGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return state() != NONE;
        }

        @Override
        public void tick() {
            getNavigation().stop();
        }
    }
}
