package dev.eternalblade2.fold;

import net.minecraft.world.phys.AABB;
import dev.eternalblade2.trial.Trial;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModBlocks;
import dev.eternalblade2.registry.ModItems;
import dev.eternalblade2.story.Ada;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
 * The Herald, the Signal Spire's general and the last of the nine (DESIGN.md, "The generals"): the voice Entropy's
 * failsafe went out in. A tall, faceless shape in tattered robes trailing to nothing, a crown of antenna spines, a
 * light burning in its chest where it speaks from. It hovers over the broadcast hall, circling the spire, and wakes the
 * first time a player walks in ({@link FortressSites}); it keeps to the hall ({@link EternalGeneral}).
 *
 * <p>An Eternal-scale general (drafts, to be tuned in play): a body of {@link #BODY}, twenty charged Blade hits.
 * <ul>
 *   <li>Its <b>voice</b> is a ward: while it speaks, every blow is turned.</li>
 *   <li>Its <b>glyphs</b> ({@link Glyph}): every few seconds it speaks one at whoever it's after, which drifts after
 *       them. Struck back at it, a glyph strikes it <b>dumb</b>: its voice breaks, it sinks low, and for a few seconds
 *       every blow lands. Then it finds its voice again, and can't be struck dumb again for a moment.</li>
 *   <li>Its <b>tears</b>: every so often it marks the floor under its target, and a pillar of rift bursts up there,
 *       throwing whoever's on it; the pillars stand a while, then close.</li>
 *   <li>Its <b>call</b>: now and then it calls up the Unmade (husks of ash) out of the rifts, never more than four.</li>
 * </ul>
 * Below half its body it's stoked: it speaks faster, two glyphs at a time, tears three pillars in a line, calls more
 * often, and is struck dumb for less. It speaks Entropy's words as it wakes, as it's stoked and as it falls.
 *
 * <p>When it falls it drops Entropy's last order, and the Last Breath Locket wakes in every player's Crown; the
 * transmitter can then be lit ({@link TransmitterBlockEntity}).
 */
public class Herald extends EternalGeneral {
    public static final float BODY = 200_000.0F;
    public static final String UNMADE = "eternalblade2.unmade";
    private static final int GLYPH_GAP = 50, GLYPH_GAP_STOKED = 34;
    private static final int TEAR_GAP = 200, TEAR_GAP_STOKED = 140, TEAR_MARK = 25, PILLAR_LIFE = 160;
    private static final int CALL_GAP = 500, CALL_GAP_STOKED = 360, MOST_UNMADE = 4;
    private static final int SILENCE = 100, SILENCE_STOKED = 70, STEADY = 60;
    private static final float TEAR_DAMAGE = 10.0F;
    private static final double ORBIT = 7.0, HOVER = 5.0, LOW = 1.2;
    public static final int SPEAKING = 0, SILENT = 1, CASTING = 2;
    /**
     * Its trial, the broadcast: how many ticks of its speaking fill the bar for one player (each more player fills it
     * half as fast again), and how much a returned glyph knocks it back.
     */
    public static final int BROADCAST = 1500, KNOCK_BACK = 150;
    private float broadcast;
    private int shownBroadcast = -1;
    private net.minecraft.server.level.@org.jspecify.annotations.Nullable ServerBossEvent broadcastBar;
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Herald.class, EntityDataSerializers.INT);

    private boolean spire;
    private boolean spokeStoked;
    private int phase, steady, nextGlyph = 60, nextTear = 160, nextCall = 300;
    private double orbit;
    private final List<Vec3> marks = new ArrayList<>();
    private final List<BlockPos> pillars = new ArrayList<>();
    private final List<Integer> pillarTimes = new ArrayList<>();

    public Herald(EntityType<? extends Herald> type, Level level) {
        super(type, level, BODY, BossEvent.BossBarColor.PURPLE);
        this.xpReward = 400;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, SPEAKING);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    /** The Signal Spire's own Herald, whose fall wins it. */
    public void setSpire(boolean value) {
        spire = value;
    }

    // --- Its trial: the broadcast

    @Override
    protected Trial openTrial(ServerLevel level, AABB arena) {
        Trial trial = Trial.start(level, arena, this);
        broadcast = 0.0F;
        shownBroadcast = -1;
        broadcastBar = trial.bar(Component.translatable("trial.eternalblade2.broadcast", 0), BossEvent.BossBarColor.PURPLE);
        broadcastBar.setProgress(0.0F);
        return trial;
    }

    /** The broadcast fills while it speaks, faster with more players; full, it unmakes the hall. */
    private void broadcastTick(ServerLevel level) {
        Trial trial = trial();
        if (trial == null || broadcastBar == null || trial.inside().isEmpty() || state() == SILENT) return;
        broadcast += 1.0F + 0.5F * (trial.players() - 1);
        int percent = Math.min(100, (int) (broadcast * 100.0F / BROADCAST));
        if (percent != shownBroadcast) {
            shownBroadcast = percent;
            broadcastBar.setProgress(Math.min(1.0F, broadcast / BROADCAST));
            broadcastBar.setName(Component.translatable("trial.eternalblade2.broadcast", percent));
            broadcastBar.setColor(percent >= 80 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);
        }
        if (percent >= 10) {
            for (ServerPlayer player : trial.inside()) Ada.broadcast(player);
        }
        if (percent >= 80 && tickCount % 40 == 0) {
            level.playSound(null, blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 4.0F, 1.6F);
        }
        if (broadcast < BROADCAST) return;
        // Complete: the hall is unmade with everyone in it.
        speak(level, "message.eternalblade2.herald.broadcast_done");
        level.playSound(null, blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 5.0F, 0.6F);
        trial.wipe();
    }

    /** Its pillars close and its husks go with it. */
    private void clearHall(ServerLevel level) {
        if (level.isClientSide()) return;
        for (BlockPos pos : pillars) closePillar(level, pos);
        pillars.clear();
        pillarTimes.clear();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(LEASH * 2), mob -> mob.entityTags().contains(UNMADE))) mob.discard();
    }

    @Override
    public void onWipe(ServerLevel level, Trial trial) {
        clearHall(level);
        super.onWipe(level, trial);
    }

    /** {@link #SPEAKING}, {@link #SILENT} or {@link #CASTING}. */
    public int state() {
        return entityData.get(STATE);
    }

    @Override
    protected boolean busy() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        LivingEntity target = getTarget();
        hover(target);
        tickPillars(level);
        broadcastTick(level);
        if (steady > 0) steady--;
        if (stoked() && !spokeStoked) {
            spokeStoked = true;
            speak(level, "message.eternalblade2.herald.stoked");
        }
        if (state() == SPEAKING && tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY(1.0) + 0.3, getZ(), 2, 0.15, 0.4, 0.15, 0.02);
        }
        switch (state()) {
            case SILENT -> {
                if (phase % 10 == 0) level.sendParticles(ParticleTypes.SMOKE, getX(), getY(0.7), getZ(), 6, 0.3, 0.3, 0.3, 0.01);
                if (--phase > 0) return;
                entityData.set(STATE, SPEAKING);
                steady = STEADY;
                level.playSound(null, blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 3.0F, 0.5F);
            }
            case CASTING -> {
                if (phase % 2 == 0) {
                    for (Vec3 mark : marks) ring(level, mark, 1.4, ParticleTypes.REVERSE_PORTAL, 12);
                }
                if (--phase > 0) return;
                for (Vec3 mark : marks) tear(level, mark);
                marks.clear();
                entityData.set(STATE, SPEAKING);
            }
            default -> {
                if (target == null || !target.isAlive()) return;
                if (--nextCall <= 0) {
                    call(level, target);
                    nextCall = stoked() ? CALL_GAP_STOKED : CALL_GAP;
                }
                if (--nextTear <= 0 && markTears(level, target)) {
                    entityData.set(STATE, CASTING);
                    phase = TEAR_MARK;
                    nextTear = stoked() ? TEAR_GAP_STOKED : TEAR_GAP;
                    level.playSound(null, blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 3.0F, 0.5F);
                    return;
                }
                if (--nextGlyph <= 0 && hasLineOfSight(target)) {
                    int count = stoked() ? 2 : 1;
                    for (int i = 0; i < count; i++) {
                        Vec3 from = position().add(0.0, getBbHeight() * 0.6, 0.0).add((i - (count - 1) * 0.5) * 1.2, 0.0, 0.0);
                        level.addFreshEntity(Glyph.speak(level, this, from, target));
                    }
                    level.playSound(null, blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 2.5F, 0.6F);
                    nextGlyph = stoked() ? GLYPH_GAP_STOKED : GLYPH_GAP;
                }
            }
        }
    }

    /** Circling the spire over the hall, high while it speaks, low while it's dumb; always facing its target. */
    private void hover(LivingEntity target) {
        BlockPos home = home();
        Vec3 center = home != null ? Vec3.atBottomCenterOf(home) : position();
        if (state() != SILENT) orbit += stoked() ? 0.014 : 0.01;
        double height = state() == SILENT ? LOW : HOVER;
        Vec3 want = center.add(Math.sin(orbit) * ORBIT, height, -Math.cos(orbit) * ORBIT);
        Vec3 to = want.subtract(position());
        double speed = Math.min(0.35, to.length() * 0.08);
        setDeltaMovement(to.lengthSqr() < 1.0E-4 ? Vec3.ZERO : to.normalize().scale(speed));
        if (target != null) {
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            double dx = target.getX() - getX(), dz = target.getZ() - getZ();
            setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
            yBodyRot = getYRot();
        }
    }

    /** The floor under the target (and, stoked, two more spots in a line beyond it) marked for tears; false if none. */
    private boolean markTears(ServerLevel level, LivingEntity target) {
        marks.clear();
        Vec3 first = Wayfinder.ground(level, target.position().add(0.0, 0.5, 0.0), 6);
        if (first == null) return false;
        marks.add(first);
        if (stoked()) {
            Vec3 line = first.subtract(position()).multiply(1.0, 0.0, 1.0);
            line = line.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : line.normalize();
            for (int i = 1; i <= 2; i++) {
                Vec3 next = Wayfinder.ground(level, first.add(line.scale(3.0 * i)).add(0.0, 1.0, 0.0), 4);
                if (next != null) marks.add(next);
            }
        }
        return true;
    }

    /** A pillar of rift bursting up out of the floor, throwing whoever stands there. */
    private void tear(ServerLevel level, Vec3 mark) {
        BlockPos base = BlockPos.containing(mark);
        BlockState rift = ModBlocks.RIFT.get().defaultBlockState();
        level.playSound(null, base, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 3.0F, 0.5F);
        level.playSound(null, base, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, mark.x, mark.y + 1.0, mark.z, 40, 0.4, 1.0, 0.4, 0.2);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(base).inflate(1.2, 2.0, 1.2),
                entity -> entity != this && entity.isAlive() && !entity.entityTags().contains(UNMADE))) {
            if (near.hurtServer(level, damageSources().indirectMagic(this, this), TEAR_DAMAGE)) {
                near.push(0.0, 1.1, 0.0);
                near.hurtMarked = true;
            }
        }
        // Never closing round anyone: where someone stands, they're thrown clear instead.
        for (int y = 0; y < 3; y++) {
            BlockPos pos = base.above(y);
            if (!level.getBlockState(pos).isAir()) continue;
            if (!level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos)).isEmpty()) continue;
            level.setBlockAndUpdate(pos, rift);
            pillars.add(pos);
            pillarTimes.add(PILLAR_LIFE);
        }
    }

    /** Pillars standing their time, then closing. */
    private void tickPillars(ServerLevel level) {
        for (int i = pillars.size() - 1; i >= 0; i--) {
            int left = pillarTimes.get(i) - 1;
            if (left > 0) {
                pillarTimes.set(i, left);
                continue;
            }
            closePillar(level, pillars.get(i));
            pillars.remove(i);
            pillarTimes.remove(i);
        }
    }

    private static void closePillar(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).is(ModBlocks.RIFT.get())) return;
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.05);
    }

    /** The Unmade, called up out of the rifts round the hall's edge, never more than four. */
    private void call(ServerLevel level, LivingEntity target) {
        List<Mob> unmade = level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(LEASH * 2), mob -> mob.entityTags().contains(UNMADE) && mob.isAlive());
        int room = Math.min(stoked() ? 3 : 2, MOST_UNMADE - unmade.size());
        BlockPos home = home();
        if (room <= 0 || home == null) return;
        level.playSound(null, blockPosition(), SoundEvents.EVOKER_PREPARE_WOLOLO, SoundSource.HOSTILE, 3.0F, 0.5F);
        for (int i = 0; i < room; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            Vec3 spot = Wayfinder.ground(level, Vec3.atBottomCenterOf(home).add(Math.sin(a) * 11.0, 2.0, Math.cos(a) * 11.0), 5);
            if (spot == null) continue;
            Mob husk = EntityType.HUSK.create(level, EntitySpawnReason.MOB_SUMMONED);
            if (husk == null) continue;
            husk.snapTo(spot.x, spot.y, spot.z, random.nextFloat() * 360.0F, 0.0F);
            husk.setCustomName(Component.translatable("entity.eternalblade2.unmade"));
            husk.addTag(UNMADE);
            husk.setPersistenceRequired();
            husk.setTarget(target);
            level.addFreshEntity(husk);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, spot.x, spot.y + 1.0, spot.z, 30, 0.3, 0.8, 0.3, 0.2);
        }
    }

    /** A glyph struck back into it: its voice breaks, unless it's only just found it again. */
    public void silence(Glyph glyph) {
        if (!(level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, glyph.getX(), glyph.getY(), glyph.getZ(), 20, 0.3, 0.3, 0.3, 0.2);
        if (state() == SILENT || steady > 0) {
            level.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 2.0F, 0.6F);
            return;
        }
        entityData.set(STATE, SILENT);
        phase = stoked() ? SILENCE_STOKED : SILENCE;
        marks.clear();
        // Struck dumb, its broadcast falls back.
        broadcast = Math.max(0.0F, broadcast - KNOCK_BACK);
        level.playSound(null, blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 3.0F, 0.6F);
        level.playSound(null, blockPosition(), SoundEvents.ILLUSIONER_HURT, SoundSource.HOSTILE, 3.0F, 0.4F);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(LEASH))) {
            player.sendOverlayMessage(Component.translatable("message.eternalblade2.herald.silenced"));
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.getDirectEntity() instanceof Glyph) return false;
        if (state() != SILENT && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            level.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 2.0F, 0.5F);
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY(0.6), getZ(), 8, 0.4, 0.5, 0.4, 0.05);
            if (source.getEntity() instanceof ServerPlayer player) {
                player.sendOverlayMessage(Component.translatable("message.eternalblade2.herald.glances"));
                voiceHint(player);
            }
            return false;
        }
        return super.hurtServer(level, source, damage);
    }

    /** Once per player: Ada's word the first time a blow is turned by its voice. */
    private static void voiceHint(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & Ada.HINT_VOICE) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | Ada.HINT_VOICE);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        Ada.say(player, clear ? "ada.eternalblade2.herald_voice" : "ada.eternalblade2.fragment.herald_voice", !clear);
    }

    /** Entropy's words, in its voice, to everyone in the hall. */
    public void speak(ServerLevel level, String key) {
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(LEASH + 8))) {
            player.sendSystemMessage(Component.translatable(key));
        }
    }

    private static void ring(ServerLevel level, Vec3 at, double radius, ParticleOptions particle, int count) {
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count;
            level.sendParticles(particle, at.x + Math.cos(a) * radius, at.y + 0.1, at.z + Math.sin(a) * radius, 1, 0.0, 0.02, 0.0, 0.0);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        level.playSound(null, blockPosition(), SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 3.0F, 0.6F);
        speak(level, "message.eternalblade2.herald.last_words");
        clearHall(level);
        // Only the Signal Spire's own Herald wins it: not one summoned elsewhere.
        if (!spire) return;
        if (!isEcho()) spawnAtLocation(level, new ItemStack(ModItems.LAST_ORDER.get()));
        FortressSites.get(level.getServer()).markHeraldDefeated();
        giveCores(level, dev.eternalblade2.vault.General.HERALD, source);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        // Not read back (a trial starts over on load). Saved so a command can see it.
        output.putFloat("broadcast", broadcast);
        output.putBoolean("spire", spire);
        output.putBoolean("spoke_stoked", spokeStoked);
        output.store("pillars", BlockPos.CODEC.listOf(), List.copyOf(pillars));
        // Not read back: a cast in progress is dropped. Saved so a command can see what it's doing.
        output.putInt("state", state());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        spire = input.getBooleanOr("spire", false);
        spokeStoked = input.getBooleanOr("spoke_stoked", false);
        pillars.clear();
        pillarTimes.clear();
        for (BlockPos pos : input.read("pillars", BlockPos.CODEC.listOf()).orElse(List.of())) {
            pillars.add(pos);
            pillarTimes.add(20);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.EVOKER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.EVOKER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.EVOKER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }
}
