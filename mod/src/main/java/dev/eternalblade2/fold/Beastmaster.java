package dev.eternalblade2.fold;

import net.minecraft.world.phys.AABB;
import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.story.Ada;
import dev.eternalblade2.trial.Trial;
import dev.eternalblade2.registry.ModItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Beastmaster, the Menagerie's general (DESIGN.md, "The generals"): a huge hunched keeper in furs and leather, a
 * wolf's skull for a helm with horns curling from it, a long whip in its fist. It comes out of its dais the first time a
 * player walks into the Menagerie ({@link FortressSites}), and keeps to it ({@link EternalGeneral}).
 *
 * <p>An Eternal-scale general (drafts, to be tuned in play): a body of {@link #BODY}, fourteen charged Blade hits. It
 * lashes its whip at anyone close. Every so often it cracks it and throws open a pen ({@link Menagerie.Pen}) near
 * whoever it's after, letting out its beasts: a pack of three Gale hounds (wolves, set on that player), or now and then
 * a ravager, never more than six of them about at once. And it <b>charges</b>: it stamps and lowers its horns for a
 * moment, then thunders straight at where its target was, trampling whoever is in its way. If its charge ends in a wall,
 * a pillar or a fence, it's stunned for a few seconds, dazed and fighting no one: the time to hit it. A charge that
 * misses everything just runs out. Below half its body it's stoked: faster, letting a ravager out more often, charging
 * more often and dazed for less.
 *
 * <p>Its trial is the brands (DESIGN.md, "The trials"): its hide turns every blow but while it's dazed (**to confirm**:
 * the design had its blows land any time). Each time it throws a pen open, a {@link BrandedStag} for each player bolts
 * out with its beasts, and while any lives its charges into a wall don't daze it. A stag driven into a pen has the gate
 * swing shut behind it; killed in a pen, its brand breaks clean and the Beastmaster reels, dazed for {@link #PEN_DAZE}
 * ticks. Killed out in the hall, its brand bursts into another hound and the Beastmaster rages, stoked for
 * {@link #RAGE} ticks.
 *
 * <p>When it falls it drops Entropy's orders to it and Hostile Neural Networks' deep learner it carried, and the
 * Lumen Lens wakes in every player's Crown ({@link FortressSites}).
 */
public class Beastmaster extends EternalGeneral {
    public static final float BODY = 140_000.0F;
    private static final int RELEASE_GAP = 500, RELEASE_GAP_STOKED = 340, MOST_BEASTS = 6;
    private static final int CHARGE_GAP = 300, CHARGE_GAP_STOKED = 200;
    private static final int WINDUP = 24, CHARGE_TIME = 40, DAZE = 70, DAZE_STOKED = 50;
    private static final double CHARGE_SPEED = 0.75;
    private static final float TRAMPLE = 14.0F;
    private static final double STOKED_SPEED = 0.32;
    /** Its beasts carry this tag, so it counts them and the Menagerie knows them. */
    public static final String BEAST = "eternalblade2.beast";
    public static final byte CRACK_EVENT = 102;
    public static final int CRACK_TIME = 12;
    public static final int NONE = 0, WINDING = 1, CHARGING = 2, DAZED = 3;
    private static final EntityDataAccessor<Integer> CHARGE = SynchedEntityData.defineId(Beastmaster.class, EntityDataSerializers.INT);
    /** How long a stag killed in a pen dazes it, and how long one killed in the hall has it rage. */
    public static final int PEN_DAZE = 100, RAGE = 200;
    private int rage;

    private final List<Menagerie.Pen> pens = new ArrayList<>();
    private int nextRelease = 160, nextCharge = 140, phase, releases;
    private Vec3 heading = Vec3.ZERO;
    private final Set<UUID> trampled = new HashSet<>();
    /** Client side: ticks left of its whip crack. */
    private int crackTicks;

    public Beastmaster(EntityType<? extends Beastmaster> type, Level level) {
        super(type, level, BODY, BossEvent.BossBarColor.YELLOW);
        this.xpReward = 300;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.ENTITY_INTERACTION_RANGE, 4.0)
                .add(Attributes.ARMOR, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHARGE, NONE);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new ChargeGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new HomeGoal());
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** The pens it lets its beasts out of. */
    public void setPens(List<Menagerie.Pen> list) {
        pens.clear();
        pens.addAll(list);
    }

    // --- Its trial: the brands

    @Override
    protected Trial openTrial(ServerLevel level, AABB arena) {
        List<AABB> marks = new ArrayList<>();
        for (Menagerie.Pen pen : pens) marks.add(penBox(pen));
        return Trial.start(level, arena, this).marks(marks);
    }

    private static AABB penBox(Menagerie.Pen pen) {
        return new AABB(pen.inside()).inflate(3.0, 0.0, 3.0).expandTowards(0.0, 2.0, 0.0);
    }

    /** The pen {@code at} is in, if any. */
    public Menagerie.@org.jspecify.annotations.Nullable Pen penAt(Vec3 at) {
        for (Menagerie.Pen pen : pens) {
            if (penBox(pen).contains(at)) return pen;
        }
        return null;
    }

    private boolean brandsLive(ServerLevel level) {
        Trial trial = trial();
        return trial != null && !level.getEntitiesOfClass(BrandedStag.class, trial.arena(), BrandedStag::isAlive).isEmpty();
    }

    /** Raging, it fights as it does below half its body. */
    @Override
    public boolean stoked() {
        return super.stoked() || rage > 0;
    }

    /** Its hide turns every blow but while it's dazed. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (hasTrial() && charge() != DAZED && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            struck();
            level.playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.HOSTILE, 2.0F, 0.5F);
            level.sendParticles(ParticleTypes.CRIT, getX(), getY(0.6), getZ(), 6, 0.6, 0.6, 0.6, 0.1);
            if (source.getEntity() instanceof ServerPlayer player) {
                player.sendOverlayMessage(Component.translatable("message.eternalblade2.beastmaster.hide"));
                Ada.brands(player);
            }
            return false;
        }
        return super.hurtServer(level, source, damage);
    }

    /** A branded stag died: in a pen it reels; out in the hall, the brand bursts into a hound and it rages. */
    @Override
    public void onWandererKilled(ServerLevel level, Trial trial, net.minecraft.world.entity.Entity wanderer, boolean onMark) {
        if (onMark) {
            entityData.set(CHARGE, DAZED);
            phase = PEN_DAZE;
            setDeltaMovement(Vec3.ZERO);
            getNavigation().stop();
            level.playSound(null, blockPosition(), SoundEvents.RAVAGER_STUNNED, SoundSource.HOSTILE, 3.0F, 0.6F);
            level.sendParticles(ParticleTypes.CRIT, getX(), getY(1.05), getZ(), 30, 0.6, 0.3, 0.6, 0.3);
            for (ServerPlayer player : trial.inside()) player.sendOverlayMessage(Component.translatable("message.eternalblade2.beastmaster.reels"));
        } else {
            rage = RAGE;
            Mob hound = hound(level);
            if (hound != null) {
                hound.snapTo(wanderer.getX(), wanderer.getY(), wanderer.getZ(), wanderer.getYRot(), 0.0F);
                hound.addTag(BEAST);
                hound.setPersistenceRequired();
                ServerPlayer near = level.getNearestPlayer(wanderer.getX(), wanderer.getY(), wanderer.getZ(), 32.0,
                        entity -> entity instanceof ServerPlayer p && !p.isSpectator() && !p.isCreative()) instanceof ServerPlayer p ? p : null;
                if (near != null) hound.setTarget(near);
                level.addFreshEntity(hound);
            }
            level.sendParticles(ParticleTypes.FLAME, wanderer.getX(), wanderer.getY(0.5), wanderer.getZ(), 30, 0.4, 0.4, 0.4, 0.05);
            level.playSound(null, wanderer.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.0F, 0.9F);
            for (ServerPlayer player : trial.inside()) player.sendOverlayMessage(Component.translatable("message.eternalblade2.beastmaster.rages"));
        }
    }

    /** Its beasts and stags go with it. */
    private void dismissBeasts(ServerLevel level) {
        Trial trial = trial();
        AABB around = trial != null ? trial.arena() : getBoundingBox().inflate(LEASH);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, around, mob -> mob.entityTags().contains(BEAST) || mob instanceof BrandedStag)) {
            level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY(0.5), mob.getZ(), 8, 0.3, 0.3, 0.3, 0.02);
            mob.discard();
        }
    }

    @Override
    public void onWipe(ServerLevel level, Trial trial) {
        dismissBeasts(level);
        super.onWipe(level, trial);
    }

    /** {@link #NONE}, {@link #WINDING}, {@link #CHARGING} or {@link #DAZED}. */
    public int charge() {
        return entityData.get(CHARGE);
    }

    @Override
    protected boolean busy() {
        return charge() != NONE;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (rage > 0) {
            rage--;
            if (rage % 10 == 0) level.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY(1.0), getZ(), 2, 0.5, 0.3, 0.5, 0.0);
            if (rage == 0 && !super.stoked()) getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.26);
        }
        if (stoked() && getAttributeBaseValue(Attributes.MOVEMENT_SPEED) < STOKED_SPEED) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(STOKED_SPEED);
            level.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.0F, 0.6F);
        }
        if (charge() != NONE) {
            chargeTick(level);
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;
        if (--nextCharge <= 0 && hasLineOfSight(target) && distanceToSqr(target) > 25.0) {
            entityData.set(CHARGE, WINDING);
            phase = WINDUP;
            getNavigation().stop();
            level.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.0F, 0.7F);
            return;
        }
        if (--nextRelease <= 0) {
            release(level, target);
            nextRelease = stoked() ? RELEASE_GAP_STOKED : RELEASE_GAP;
        }
    }

    /** The charge: stamping and lowering its horns, then thundering straight ahead; dazed if it ends in something solid. */
    private void chargeTick(ServerLevel level) {
        phase--;
        LivingEntity target = getTarget();
        switch (charge()) {
            case WINDING -> {
                if (target != null) getLookControl().setLookAt(target, 30.0F, 30.0F);
                BlockState ground = level.getBlockState(blockPosition().below());
                if (!ground.isAir() && phase % 4 == 0) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1, getZ(), 8, 0.6, 0.1, 0.6, 0.1);
                    level.playSound(null, blockPosition(), SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 1.5F, 0.6F);
                }
                if (phase > 0) return;
                Vec3 to = (target != null ? target.position() : position().add(getLookAngle())).subtract(position()).multiply(1.0, 0.0, 1.0);
                heading = to.lengthSqr() < 1.0E-4 ? getLookAngle().multiply(1.0, 0.0, 1.0).normalize() : to.normalize();
                setYRot((float) Math.toDegrees(Math.atan2(-heading.x, heading.z)));
                trampled.clear();
                entityData.set(CHARGE, CHARGING);
                phase = CHARGE_TIME;
            }
            case CHARGING -> {
                setDeltaMovement(heading.x * CHARGE_SPEED, getDeltaMovement().y, heading.z * CHARGE_SPEED);
                setYRot((float) Math.toDegrees(Math.atan2(-heading.x, heading.z)));
                yBodyRot = getYRot();
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.6),
                        entity -> entity != this && entity.isAlive() && !entity.entityTags().contains(BEAST)
                                && !(entity instanceof ServerPlayer player && player.isSpectator()))) {
                    if (!trampled.add(near.getUUID())) continue;
                    if (near.hurtServer(level, damageSources().mobAttack(this), TRAMPLE)) {
                        near.push(heading.x * 1.2, 0.6, heading.z * 1.2);
                        near.hurtMarked = true;
                    }
                }
                if (phase % 3 == 0) level.playSound(null, blockPosition(), SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 2.0F, 0.5F);
                if (horizontalCollision && phase < CHARGE_TIME - 2 && brandsLive(level)) {
                    // A brand still burning holds it steady: the charge just stops.
                    setDeltaMovement(Vec3.ZERO);
                    level.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.0F, 0.8F);
                    tellNear(level, "message.eternalblade2.beastmaster.steady");
                    done();
                    return;
                }
                if (horizontalCollision && phase < CHARGE_TIME - 2) {
                    // Into a wall, a pillar or a fence: dazed.
                    entityData.set(CHARGE, DAZED);
                    phase = stoked() ? DAZE_STOKED : DAZE;
                    setDeltaMovement(Vec3.ZERO);
                    level.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 3.0F, 0.5F);
                    level.playSound(null, blockPosition(), SoundEvents.RAVAGER_STUNNED, SoundSource.HOSTILE, 3.0F, 0.7F);
                    level.sendParticles(ParticleTypes.CRIT, getX(), getY(1.05), getZ(), 30, 0.6, 0.3, 0.6, 0.3);
                    return;
                }
                if (phase > 0) return;
                setDeltaMovement(Vec3.ZERO);
                done();
            }
            case DAZED -> {
                setDeltaMovement(getDeltaMovement().multiply(0.0, 1.0, 0.0));
                if (phase % 8 == 0) level.sendParticles(ParticleTypes.CRIT, getX(), getY(1.05), getZ(), 4, 0.4, 0.1, 0.4, 0.05);
                if (phase > 0) return;
                done();
            }
            default -> entityData.set(CHARGE, NONE);
        }
    }

    private void done() {
        entityData.set(CHARGE, NONE);
        nextCharge = stoked() ? CHARGE_GAP_STOKED : CHARGE_GAP;
        nextRelease = Math.max(nextRelease, 40);
    }

    /**
     * A crack of the whip, and the pen nearest the target thrown open: three Gale hounds (wolves, set on the target),
     * or every third time (every other, stoked) a ravager; never more than six of its beasts about at once.
     */
    private void release(ServerLevel level, LivingEntity target) {
        level.broadcastEntityEvent(this, CRACK_EVENT);
        level.playSound(null, blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 2.5F, 0.6F);
        if (pens.isEmpty()) return;
        List<Mob> beasts = level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(LEASH * 2), mob -> mob.entityTags().contains(BEAST) && mob.isAlive());
        int room = MOST_BEASTS - beasts.size();
        if (room <= 0) return;
        Menagerie.Pen pen = pens.stream().min(Comparator.comparingDouble(p -> p.gate().distSqr(target.blockPosition()))).orElseThrow();
        BlockState gate = level.getBlockState(pen.gate());
        if (gate.getBlock() instanceof FenceGateBlock) {
            level.setBlockAndUpdate(pen.gate(), gate.setValue(FenceGateBlock.OPEN, true));
            level.playSound(null, pen.gate(), SoundEvents.FENCE_GATE_OPEN, SoundSource.BLOCKS, 2.0F, 0.7F);
        }
        releases++;
        boolean ravager = releases % (stoked() ? 2 : 3) == 0;
        int count = ravager ? 1 : Math.min(3, room);
        for (int i = 0; i < count; i++) {
            Mob beast = ravager ? ravager(level) : hound(level);
            if (beast == null) continue;
            beast.snapTo(pen.inside().getX() + 0.5 + (i - 1) * 0.8, pen.inside().getY(), pen.inside().getZ() + 0.5, getYRot(), 0.0F);
            beast.addTag(BEAST);
            beast.setPersistenceRequired();
            beast.setTarget(target);
            if (beast instanceof Wolf wolf) {
                wolf.startPersistentAngerTimer();
                wolf.setPersistentAngerTarget(net.minecraft.world.entity.EntityReference.of(target));
            }
            level.addFreshEntity(beast);
        }
        level.playSound(null, pen.inside(), ravager ? SoundEvents.RAVAGER_ROAR : SoundEvents.RAVAGER_AMBIENT, SoundSource.HOSTILE, 2.5F, 0.8F);
        // Its branded stags, one for each player, bolt out with them: never more than two for each player about.
        Trial trial = trial();
        if (trial != null) {
            int stags = level.getEntitiesOfClass(BrandedStag.class, trial.arena(), BrandedStag::isAlive).size();
            for (int i = 0; i < Math.min(trial.players(), 2 * trial.players() - stags); i++) {
                BrandedStag stag = ModEntities.BRANDED_STAG.get().create(level, EntitySpawnReason.MOB_SUMMONED);
                if (stag == null) continue;
                stag.snapTo(pen.inside().getX() + 0.5, pen.inside().getY(), pen.inside().getZ() + 0.5 + (i - 0.5) * 0.8, getRandom().nextFloat() * 360.0F, 0.0F);
                stag.setPersistenceRequired();
                level.addFreshEntity(stag);
            }
        }
    }

    private void tellNear(ServerLevel level, String key) {
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(LEASH), p -> !p.isSpectator())) {
            player.sendOverlayMessage(Component.translatable(key));
        }
    }

    private static Mob hound(ServerLevel level) {
        Wolf wolf = EntityType.WOLF.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (wolf == null) return null;
        wolf.setCustomName(Component.translatable("entity.eternalblade2.gale_hound"));
        // Fold-bred: tougher than a wild wolf.
        wolf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20.0);
        wolf.setHealth(20.0F);
        wolf.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(5.0);
        return wolf;
    }

    private static Mob ravager(ServerLevel level) {
        return BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("minecraft:ravager")).create(level, EntitySpawnReason.MOB_SUMMONED) instanceof Mob mob ? mob : null;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == CRACK_EVENT) {
            crackTicks = CRACK_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How far through its whip crack it is, from 1 as it starts to 0; 0 when it isn't cracking. Client side. */
    public float getCrackAnim(float partialTicks) {
        return crackTicks <= 0 ? 0.0F : Math.max(0.0F, (crackTicks - partialTicks) / CRACK_TIME);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() && crackTicks > 0) crackTicks--;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        level.playSound(null, blockPosition(), SoundEvents.RAVAGER_DEATH, SoundSource.HOSTILE, 4.0F, 0.5F);
        if (hasTrial()) dismissBeasts(level);
        // Only the Menagerie's own Beastmaster, woken with its pens, wins the Menagerie: not one summoned elsewhere.
        if (pens.isEmpty()) return;
        FortressSites.get(level.getServer()).markBeastmasterDefeated();
        spawnAtLocation(level, new ItemStack(ModItems.BEASTMASTER_ORDERS.get()));
        BuiltInRegistries.ITEM.getOptional(Identifier.parse("hostilenetworks:deep_learner"))
                .ifPresent(learner -> spawnAtLocation(level, new ItemStack(learner)));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("pen_gates", BlockPos.CODEC.listOf(), pens.stream().map(Menagerie.Pen::gate).toList());
        output.store("pen_insides", BlockPos.CODEC.listOf(), pens.stream().map(Menagerie.Pen::inside).toList());
        output.putInt("releases", releases);
        // Not read back: a charge in progress starts over. Saved so a command can see where it is in one.
        output.putInt("charge", charge());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        List<BlockPos> gates = input.read("pen_gates", BlockPos.CODEC.listOf()).orElse(List.of());
        List<BlockPos> insides = input.read("pen_insides", BlockPos.CODEC.listOf()).orElse(List.of());
        List<Menagerie.Pen> list = new ArrayList<>();
        for (int i = 0; i < Math.min(gates.size(), insides.size()); i++) list.add(new Menagerie.Pen(gates.get(i), insides.get(i)));
        setPens(list);
        releases = input.getIntOr("releases", 0);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.RAVAGER_STEP, 1.0F, 0.7F);
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }

    /** While it winds up, charges or is dazed, it goes nowhere else and fights no one. */
    private final class ChargeGoal extends Goal {
        ChargeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return charge() != NONE;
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
