package dev.eternalblade2.fold;

import net.minecraft.world.item.Items;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;
import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.trial.Trial;
import dev.eternalblade2.item.EternalBladeItem;
import dev.eternalblade2.registry.ModItems;
import dev.eternalblade2.story.Ada;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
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
import net.minecraft.world.entity.ai.goal.FloatGoal;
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
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * The Quartermaster, the Hoard's general (DESIGN.md, "The generals"): the keeper of Entropy's stores, a strongbox on
 * legs with a pack of crates on its back, a great key in one hand and its ledger in the other. It comes out of its
 * counting room the first time a player walks into the Hoard ({@link FortressSites}), and it keeps to the Hoard: it gives
 * up on anyone more than {@link #LEASH} blocks from where it woke, and walks back.
 *
 * <p>It's the first general built on the Eternal scale (drafts, to be tuned in play): a <b>body</b> of {@link #BODY}
 * points, so only the charged Blade really harms it, six landed hits at 10,000 each. Any other hit does at most
 * {@link #OTHER_HIT}; an empty Blade's hit brings Ada's word that it needs charging. Vanilla stops max health at 1,024,
 * so its health shows the share of its body that's left, as the first pack's constructs' does without AttributeFix.
 * Nothing heals it, so the power spent on it stays spent.
 *
 * <p>It swings its key, and hurls {@link Crate}s at anyone it can see out of reach. Every so often it stops to take its
 * <b>count</b>: it opens its ledger and stands still for {@link #COUNT_TIME} ticks while crates fall from the roof round
 * every player near, marked where they'll land; it doesn't fight back meanwhile, so the count is the time to hit it.
 * Below half its body it's <b>stocked up</b>: faster, throwing three crates at once, counting more often, and dropping
 * two crates at a time.
 *
 * <p>Its trial is the books (DESIGN.md, "The trials"): while its books balance, every blow glances off it and the Blade's
 * charge isn't spent (Ada says so the first time). Its {@link Clerk}s, {@link #CLERKS} at a time (one more for each
 * more player), work among the vault hall's barrel racks, hiding from whoever comes; each one killed drops a tally (a
 * charge). Three tallies banked in a ledger stand in the counting room (two more for each more player) throw its books
 * out: it stands dazed over its torn ledger for {@link #DAZE_TIME} ticks, when every blow lands. Its count is no longer
 * a time to hit it, only crates to dodge.
 *
 * <p>When it falls it drops Entropy's orders to it and its key, which opens the strongbox in its counting room, and the
 * Tidewalker's Astrolabe wakes in every player's Crown ({@link FortressSites}).
 */
public class Quartermaster extends EternalGeneral {
    public static final float BODY = 60_000.0F;
    /** Ticks between throws, then between counts, how long a count lasts and how often crates fall in one. */
    private static final int TOSS_GAP = 100, TOSS_GAP_STOCKED = 60;
    private static final int COUNT_GAP = 500, COUNT_GAP_STOCKED = 320, COUNT_TIME = 100, RAIN_GAP = 12, RAIN_GAP_STOCKED = 9;
    private static final double STOCKED_SPEED = 0.3;
    /** The entity event that tells clients it's throwing (LivingEntity doesn't use 62). */
    public static final byte THROW_EVENT = 62;
    public static final int THROW_TIME = 12;
    private static final EntityDataAccessor<Boolean> COUNTING = SynchedEntityData.defineId(Quartermaster.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions MARK = new DustParticleOptions(0xE8B840, 1.4F);
    private static final EntityDataAccessor<Boolean> DAZED = SynchedEntityData.defineId(Quartermaster.class, EntityDataSerializers.BOOLEAN);
    /** Clerks at work at once with one player; how long after one falls the next comes out; how long it stays dazed. */
    public static final int CLERKS = 2, CLERK_GAP = 100, DAZE_TIME = 120;
    /** Tallies to throw its books out with one player, and how many more for each more. */
    public static final int TALLIES = 3, TALLIES_PER_PLAYER = 2;

    private int nextToss = 60, nextCount = 300, count;
    private int dazed, nextClerk;
    private List<BlockPos> ledgers = List.of(), clerkSpots = List.of();
    /** Client side: ticks left of its throwing swing. */
    private int throwTicks;

    public Quartermaster(EntityType<? extends Quartermaster> type, Level level) {
        super(type, level, BODY, BossEvent.BossBarColor.YELLOW);
        this.xpReward = 100;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COUNTING, false);
        builder.define(DAZED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CountGoal());
        goalSelector.addGoal(1, new DazedGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new HomeGoal());
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean isCounting() {
        return entityData.get(COUNTING);
    }

    /** Stocked up: below half its body. */
    private boolean stocked() {
        return stoked();
    }

    @Override
    protected boolean busy() {
        return count > 0 || dazed > 0;
    }

    public boolean isDazed() {
        return entityData.get(DAZED);
    }

    // --- Its trial: the books

    /** Its trial: the Hoard, the ledger stands that take tallies, and where its clerks come out to work. */
    public void setTrialSite(AABB arena, List<BlockPos> ledgers, List<BlockPos> clerkSpots) {
        setTrialArena(arena);
        this.ledgers = List.copyOf(ledgers);
        this.clerkSpots = List.copyOf(clerkSpots);
    }

    @Override
    protected Trial openTrial(ServerLevel level, AABB arena) {
        return Trial.start(level, arena, this).bank(Component.translatable("trial.eternalblade2.ledger"), ledgers, TALLIES, TALLIES_PER_PLAYER);
    }

    /** While its books balance, every blow glances off (and the Blade's charge isn't spent). */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (hasTrial() && dazed <= 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            struck();
            level.playSound(null, blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 1.5F, 0.6F);
            level.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.6F, 1.6F);
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, getX(), getY(0.6), getZ(), 10, 0.6, 0.6, 0.6, 0.1);
            if (source.getEntity() instanceof ServerPlayer player) {
                player.sendOverlayMessage(Component.translatable("message.eternalblade2.quartermaster.balanced"));
                Ada.books(player);
            }
            return false;
        }
        return super.hurtServer(level, source, damage);
    }

    /** The ledger stands took enough tallies: its books are out, and it stands dazed over its torn ledger. */
    @Override
    public void onBankFilled(ServerLevel level, Trial trial, ServerPlayer by) {
        dazed = DAZE_TIME;
        count = 0;
        entityData.set(COUNTING, false);
        entityData.set(DAZED, true);
        getNavigation().stop();
        level.playSound(null, blockPosition(), SoundEvents.BOOK_PUT, SoundSource.HOSTILE, 3.0F, 0.5F);
        level.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.HOSTILE, 3.0F, 0.6F);
        tear(level, 40);
        for (ServerPlayer player : trial.inside()) {
            player.sendOverlayMessage(Component.translatable("message.eternalblade2.quartermaster.books_out"));
        }
    }

    /** Torn pages flying off its ledger. */
    private void tear(ServerLevel level, int pages) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.PAPER), getX(), getY(0.7), getZ(),
                pages, 0.6, 0.5, 0.6, 0.12);
    }

    private void dazedTick(ServerLevel level) {
        dazed--;
        if (dazed % 10 == 0) tear(level, 3);
        if (dazed <= 0) {
            entityData.set(DAZED, false);
            nextCount = Math.max(nextCount, 80);
            nextToss = 30;
            level.playSound(null, blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 3.0F, 0.8F);
        }
    }

    /** Keeps its clerks at work while anyone is in the Hoard: as many as the players ask for, one at a time. */
    private void tendClerks(ServerLevel level) {
        Trial trial = trial();
        if (trial == null || clerkSpots.isEmpty() || trial.inside().isEmpty()) return;
        int working = level.getEntitiesOfClass(Clerk.class, trial.arena(), Clerk::isAlive).size();
        if (working >= CLERKS + trial.extra()) {
            nextClerk = CLERK_GAP;
            return;
        }
        if (--nextClerk > 0) return;
        nextClerk = CLERK_GAP;
        BlockPos at = clerkSpots.get(getRandom().nextInt(clerkSpots.size()));
        Clerk clerk = ModEntities.CLERK.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (clerk == null) return;
        clerk.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, getRandom().nextFloat() * 360.0F, 0.0F);
        level.addFreshEntity(clerk);
        level.sendParticles(ParticleTypes.POOF, clerk.getX(), clerk.getY(0.5), clerk.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
        level.playSound(null, at, SoundEvents.CHEST_OPEN, SoundSource.HOSTILE, 1.0F, 1.6F);
    }

    /** Its clerks go with it. */
    private void dismissClerks(ServerLevel level) {
        Trial trial = trial();
        AABB around = trial != null ? trial.arena() : getBoundingBox().inflate(LEASH);
        for (Clerk clerk : level.getEntitiesOfClass(Clerk.class, around)) {
            level.sendParticles(ParticleTypes.POOF, clerk.getX(), clerk.getY(0.5), clerk.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
            clerk.discard();
        }
    }

    @Override
    public void onWipe(ServerLevel level, Trial trial) {
        dismissClerks(level);
        super.onWipe(level, trial);
    }

    // --- How it fights

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        tendClerks(level);
        if (dazed > 0) {
            dazedTick(level);
            return;
        }
        if (stocked() && getAttributeBaseValue(Attributes.MOVEMENT_SPEED) < STOCKED_SPEED) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(STOCKED_SPEED);
            level.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.0F, 0.7F);
        }
        LivingEntity target = getTarget();
        if (count > 0) {
            countTick(level);
            return;
        }
        if (target == null || !target.isAlive()) return;
        if (--nextCount <= 0) {
            count = COUNT_TIME;
            entityData.set(COUNTING, true);
            getNavigation().stop();
            level.playSound(null, blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 3.0F, 0.6F);
            level.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.HOSTILE, 2.0F, 0.5F);
            return;
        }
        if (--nextToss <= 0 && hasLineOfSight(target) && distanceToSqr(target) > 16.0) {
            toss(level, target, stocked() ? 3 : 1);
            nextToss = stocked() ? TOSS_GAP_STOCKED : TOSS_GAP;
        }
    }

    /** One tick of its count: crates fall round every player near, then it closes its ledger. */
    private void countTick(ServerLevel level) {
        count--;
        int gap = stocked() ? RAIN_GAP_STOCKED : RAIN_GAP;
        if (count > 15 && count % gap == 0) {
            List<ServerPlayer> near = level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(24.0),
                    player -> !player.isSpectator() && !player.isCreative() && player.isAlive());
            for (ServerPlayer player : near) {
                for (int i = 0; i < (stocked() ? 2 : 1); i++) dropCrate(level, player, i == 0);
            }
        }
        if (count == 0) {
            entityData.set(COUNTING, false);
            nextCount = stocked() ? COUNT_GAP_STOCKED : COUNT_GAP;
            nextToss = 30;
        }
    }

    /**
     * A crate let fall from up to the roof over a spot near {@code player} (where they're headed, for the first), with
     * a ring of gold dust marking where it'll land.
     */
    private void dropCrate(ServerLevel level, ServerPlayer player, boolean aimed) {
        double x = player.getX(), z = player.getZ();
        if (aimed) {
            x += player.getDeltaMovement().x * 8.0;
            z += player.getDeltaMovement().z * 8.0;
        } else {
            x += getRandom().triangle(0.0, 3.0);
            z += getRandom().triangle(0.0, 3.0);
        }
        BlockPos floor = BlockPos.containing(x, player.getY(), z);
        int rise = 1;
        while (rise < 8 && level.getBlockState(floor.above(rise + 1)).getCollisionShape(level, floor.above(rise + 1)).isEmpty()) rise++;
        if (rise < 4) return;
        Crate crate = new Crate(level, x, floor.getY() + rise - 0.5, z, this);
        crate.setDeltaMovement(0.0, -0.05, 0.0);
        level.addFreshEntity(crate);
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6.0;
            level.sendParticles(MARK, x + Math.cos(angle) * 1.2, floor.getY() + 0.1, z + Math.sin(angle) * 1.2, 1, 0.0, 0.0, 0.0, 0.0);
        }
        level.playSound(null, x, floor.getY() + rise, z, SoundEvents.BARREL_OPEN, SoundSource.HOSTILE, 1.0F, 0.6F);
    }

    /** Crates hurled at the target in an arc, the first aimed and the rest spread round it. */
    private void toss(ServerLevel level, LivingEntity target, int crates) {
        for (int i = 0; i < crates; i++) {
            Crate crate = new Crate(level, this);
            crate.setPos(getX(), getY() + getBbHeight() * 0.8, getZ());
            double dx = target.getX() - getX(), dz = target.getZ() - getZ(), dy = target.getY(0.33) - crate.getY();
            double flat = Math.sqrt(dx * dx + dz * dz);
            crate.shoot(dx, dy + flat * 0.2, dz, 1.4F, i == 0 ? 3.0F : 14.0F);
            level.addFreshEntity(crate);
        }
        level.broadcastEntityEvent(this, THROW_EVENT);
        level.playSound(null, blockPosition(), SoundEvents.WITCH_THROW, SoundSource.HOSTILE, 2.0F, 0.5F);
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

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() && throwTicks > 0) throwTicks--;
    }

    // --- Its end, its sounds, its boss bar

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        FortressSites.get(level.getServer()).markQuartermasterDefeated();
        giveCores(level, dev.eternalblade2.vault.General.QUARTERMASTER, source);
        dismissClerks(level);
        BlockState barrel = Blocks.BARREL.defaultBlockState();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, barrel), getX(), getY(1.0), getZ(), 120, 0.8, 0.8, 0.8, 0.2);
        level.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_DEATH, SoundSource.HOSTILE, 4.0F, 0.5F);
        if (!isEcho()) spawnAtLocation(level, new ItemStack(ModItems.QUARTERMASTER_ORDERS.get()));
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
        playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 0.6F);
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("ledgers", BlockPos.CODEC.listOf(), ledgers);
        output.store("clerk_spots", BlockPos.CODEC.listOf(), clerkSpots);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        ledgers = input.read("ledgers", BlockPos.CODEC.listOf()).orElse(List.of());
        clerkSpots = input.read("clerk_spots", BlockPos.CODEC.listOf()).orElse(List.of());
    }

    /** Dazed, it stands slumped over its torn ledger and fights no one. */
    private final class DazedGoal extends Goal {
        DazedGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return dazed > 0;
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

    /** While it counts it stands still, ledger open, and fights no one. */
    private final class CountGoal extends Goal {
        CountGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return count > 0;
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
