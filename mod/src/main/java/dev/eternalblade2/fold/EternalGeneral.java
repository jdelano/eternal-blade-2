package dev.eternalblade2.fold;

import dev.eternalblade2.item.EternalBladeItem;
import dev.eternalblade2.story.Ada;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A general on the Eternal scale (DESIGN.md, "The generals"): the Quartermaster ({@link Quartermaster}), the Drowned
 * Smith ({@link DrownedSmith}) and those after them, as against the Stoker, which is fought with the empty gear.
 *
 * <ul>
 *   <li>A <b>body</b> of tens of thousands of points, so only the charged Blade, 10,000 a hit, really harms one; any
 *       other hit does at most {@link #OTHER_HIT}, and the first empty-Blade hit brings Ada's word to charge it.
 *       Vanilla stops max health at 1,024, so its health shows the share of its body that's left. Nothing heals it
 *       unless its trial says it mends ({@link #setMending}): then, left unhurt for a while, it mends a little of its
 *       body a second, until any blow (even an empty Blade's) stops it.</li>
 *   <li>Its body scales with the players fighting it ({@link #scaleBody}, DESIGN.md "One player or four"), keeping the
 *       share that's left.</li>
 *   <li>It goes after anyone carrying a trial's charges ({@link dev.eternalblade2.trial.Charges}).</li>
 *   <li>Its trial (DESIGN.md, "The trials"): given its fortress as an arena ({@link #setTrialArena}), it runs the trial
 *       its kind opens ({@link #openTrial}) over it, scaling its body to the players in it; a wipe sends it back where
 *       it came from, gone until someone walks in again.</li>
 *   <li>It keeps to its fortress: it gives up on anyone more than {@link #LEASH} blocks from where it woke, and with no
 *       one to fight walks back there.</li>
 *   <li>A boss bar, seen by whoever can see it; it never despawns.</li>
 * </ul>
 *
 * <p>Below half its body it's "stoked" ({@link #stoked}), which each general takes its own way.
 */
public abstract class EternalGeneral extends Monster implements dev.eternalblade2.trial.Trial.Host {
    /** The most any hit but the charged Blade's does. */
    public static final float OTHER_HIT = 20.0F;
    /** How far from where it woke it will follow anyone. */
    public static final double LEASH = 32.0;

    private final float baseBody;
    private final BossEvent.BossBarColor color;
    private final ServerBossEvent bossEvent;
    private float maxBody, scale = 1.0F;
    private float body;
    private @Nullable BlockPos home;
    /** Mending: after this many ticks unhurt (0: never), this share of its body a second; the sun lamp's light may stop it. */
    private int mendDelay;
    private float mendRate;
    private boolean mendStoppedByLight;
    private long lastStruck;
    private boolean mending;
    /** The fortress its trial runs over, kept; and the trial running now, made again after a reload. */
    private net.minecraft.world.phys.@Nullable AABB trialArena;
    private dev.eternalblade2.trial.@Nullable Trial trial;

    protected EternalGeneral(EntityType<? extends EternalGeneral> type, Level level, float maxBody, BossEvent.BossBarColor color) {
        super(type, level);
        this.baseBody = maxBody;
        this.maxBody = maxBody;
        this.body = maxBody;
        this.color = color;
        this.bossEvent = new ServerBossEvent(UUID.randomUUID(), Component.translatable(type.getDescriptionId()), color,
                BossEvent.BossBarOverlay.NOTCHED_10);
        setPersistenceRequired();
    }

    /** Where it woke, which it keeps to. */
    public void setHome(BlockPos home) {
        this.home = home.immutable();
    }

    public @Nullable BlockPos home() {
        return home;
    }

    public float getBody() {
        return body;
    }

    /** Where it keeps to. */
    public @Nullable BlockPos getHome() {
        return home;
    }

    public float getMaxBody() {
        return maxBody;
    }

    /** Its body for this many times one player's ({@link dev.eternalblade2.trial.Trial#bodyScale}), keeping the share left. */
    public void scaleBody(float scale) {
        if (scale <= 0.0F || scale == this.scale) return;
        float share = body / maxBody;
        this.scale = scale;
        maxBody = baseBody * scale;
        setBody(share * maxBody);
    }

    /** Mending, as its trial has it: after {@code delay} ticks unhurt, {@code rate} of its body a second. */
    public void setMending(int delay, float rate, boolean stoppedByLight) {
        this.mendDelay = delay;
        this.mendRate = rate;
        this.mendStoppedByLight = stoppedByLight;
    }

    /** A blow landed, or was turned: either way, mending stops and starts counting again. */
    public void struck() {
        lastStruck = level().getGameTime();
    }

    /** Whether it can mend now: each general's trial may add its own conditions. */
    protected boolean canMend() {
        return !mendStoppedByLight || !dev.eternalblade2.trial.Burdens.lightNear(level(), position());
    }

    public boolean isMending() {
        return mending;
    }

    /** Gives it its trial's arena: its fortress, or the part of it the trial runs over. */
    public void setTrialArena(net.minecraft.world.phys.AABB arena) {
        this.trialArena = arena;
    }

    public boolean hasTrial() {
        return trialArena != null;
    }

    /** The trial running now, if any. */
    public dev.eternalblade2.trial.@Nullable Trial trial() {
        return trial != null && !trial.ended() ? trial : null;
    }

    /** Starts its kind's trial over {@code arena}: each general adds its own pieces. */
    protected dev.eternalblade2.trial.@Nullable Trial openTrial(ServerLevel level, net.minecraft.world.phys.AABB arena) {
        return null;
    }

    @Override
    public boolean alive() {
        return isAlive() && !isRemoved();
    }

    /** Its trial was lost: it goes back where it came from, to come out whole for whoever walks in next. */
    @Override
    public void onWipe(ServerLevel level, dev.eternalblade2.trial.Trial trial) {
        discard();
    }

    /** Half again its body for each more player in its trial, up to four times. */
    @Override
    public void onPlayers(ServerLevel level, dev.eternalblade2.trial.Trial trial, int players) {
        scaleBody(dev.eternalblade2.trial.Trial.bodyScale(players));
    }

    /** Below half its body. */
    public boolean stoked() {
        return body < maxBody / 2;
    }

    /** Whether it's in the middle of something it won't leave to walk home (a count, an undertow). */
    protected boolean busy() {
        return false;
    }

    // --- Its body

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.getEntity() instanceof net.minecraft.world.entity.player.Player) struck();
        if (!source.is(EternalBladeItem.DAMAGE_TYPE) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            damage = Math.min(damage, OTHER_HIT);
            if (source.getEntity() instanceof ServerPlayer player && player.getMainHandItem().getItem() instanceof EternalBladeItem) {
                Ada.emptyBladeOnGeneral(player);
            }
        }
        return super.hurtServer(level, source, damage);
    }

    /** Takes the damage, after its armor, from its body; its health follows. */
    @Override
    protected void actuallyHurt(ServerLevel level, DamageSource source, float damage) {
        if (isInvulnerableTo(level, source)) return;
        damage = getDamageAfterMagicAbsorb(source, getDamageAfterArmorAbsorb(source, damage));
        if (damage <= 0.0F) return;
        float health = getHealth();
        setBody(body - damage);
        getCombatTracker().recordDamage(source, health - getHealth());
        gameEvent(GameEvent.ENTITY_DAMAGE);
    }

    protected void setBody(float value) {
        body = Mth.clamp(value, 0.0F, maxBody);
        super.setHealth(body <= 0.0F ? 0.0F : Math.max(0.01F, getMaxHealth() * body / maxBody));
    }

    /** Nothing mends it. */
    @Override
    public void heal(float amount) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("body", body);
        output.putFloat("body_scale", scale);
        output.putInt("mend_delay", mendDelay);
        output.putFloat("mend_rate", mendRate);
        output.putBoolean("mend_light", mendStoppedByLight);
        if (trialArena != null) {
            output.store("trial_from", net.minecraft.world.phys.Vec3.CODEC, new net.minecraft.world.phys.Vec3(trialArena.minX, trialArena.minY, trialArena.minZ));
            output.store("trial_to", net.minecraft.world.phys.Vec3.CODEC, new net.minecraft.world.phys.Vec3(trialArena.maxX, trialArena.maxY, trialArena.maxZ));
        }
        if (home != null) output.store("home", BlockPos.CODEC, home);
        output.store("fought", net.minecraft.core.UUIDUtil.CODEC.listOf(), java.util.List.copyOf(fought));
        output.putBoolean("echo", echo);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        home = input.read("home", BlockPos.CODEC).orElse(null);
        fought.clear();
        input.read("fought", net.minecraft.core.UUIDUtil.CODEC.listOf()).ifPresent(fought::addAll);
        echo = input.getBooleanOr("echo", false);
        bossEvent.setName(barName());
        scale = input.getFloatOr("body_scale", 1.0F);
        maxBody = baseBody * scale;
        mendDelay = input.getIntOr("mend_delay", 0);
        mendRate = input.getFloatOr("mend_rate", 0.0F);
        mendStoppedByLight = input.getBooleanOr("mend_light", false);
        var from = input.read("trial_from", net.minecraft.world.phys.Vec3.CODEC);
        var to = input.read("trial_to", net.minecraft.world.phys.Vec3.CODEC);
        trialArena = from.isPresent() && to.isPresent() ? new net.minecraft.world.phys.AABB(from.get(), to.get()) : null;
        setBody(input.getFloatOr("body", maxBody));
    }

    // --- Its Core (vault/Vaults)

    /** An echo, called up at a vault by someone without its Core: no orders, its Core only for those who lack one. */
    private boolean echo;
    /** How long an echo has had no one in its trial; it fades after {@link #ECHO_FADE}. */
    private int echoAlone;
    public static final int ECHO_FADE = 1200;

    public boolean isEcho() {
        return echo;
    }

    public void setEcho(boolean value) {
        echo = value;
        bossEvent.setName(barName());
    }

    /** Its name on its bar: an echo's says so. */
    protected Component barName() {
        return echo ? Component.translatable("general.eternalblade2.echo", getType().getDescription()) : getType().getDescription();
    }

    /** Every player who took part in its trial, and so gets its Core when it falls. */
    private final java.util.Set<java.util.UUID> fought = new java.util.HashSet<>();

    /** Gives its Core to everyone who fought it, the killer included. */
    protected void giveCores(ServerLevel level, dev.eternalblade2.vault.General general, net.minecraft.world.damagesource.DamageSource source) {
        if (source.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) fought.add(player.getUUID());
        dev.eternalblade2.trial.Trial trial = trial();
        if (trial != null) for (net.minecraft.server.level.ServerPlayer player : trial.inside()) fought.add(player.getUUID());
        dev.eternalblade2.vault.Vaults.giveCores(level, general, fought);
    }

    // --- Keeping to its fortress

    /** Mending, which goes on whether or not it's thinking (so even a general frozen for a test mends). */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) return;
        dev.eternalblade2.trial.Trial current = trial();
        if (current != null && tickCount % 20 == 0) for (net.minecraft.server.level.ServerPlayer player : current.inside()) fought.add(player.getUUID());
        // An echo left alone fades.
        if (echo && isAlive()) {
            echoAlone = current == null || current.inside().isEmpty() ? echoAlone + 1 : 0;
            if (echoAlone > ECHO_FADE) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, getX(), getY(0.5), getZ(), 60, 0.6, 1.0, 0.6, 0.1);
                if (current != null) {
                    onWipe(level, current);
                    current.end();
                } else {
                    discard();
                }
                return;
            }
        }
        boolean now = mendDelay > 0 && isAlive() && body < maxBody && level.getGameTime() - lastStruck > mendDelay && canMend();
        if (now != mending) {
            mending = now;
            bossEvent.setColor(now ? BossEvent.BossBarColor.GREEN : color);
            bossEvent.setName(now ? Component.translatable("trial.eternalblade2.mending", barName()) : barName());
        }
        if (mending && tickCount % 20 == 0) {
            setBody(body + maxBody * mendRate);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, getX(), getY(0.6), getZ(), 8,
                    getBbWidth() * 0.5, getBbHeight() * 0.3, getBbWidth() * 0.5, 0.0);
        }
        bossEvent.setProgress(body / maxBody);
    }

    /** Its boss bar, giving up on a target that has gone too far from its fortress, and going after charge carriers. */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bossEvent.setProgress(body / maxBody);
        if (trialArena != null && (trial == null || trial.ended())) trial = openTrial(level, trialArena);
        if (tickCount % 20 == 0) {
            LivingEntity current = getTarget();
            if (!(current instanceof net.minecraft.world.entity.player.Player held) || dev.eternalblade2.trial.Charges.count(held) == 0) {
                ServerPlayer carrier = null;
                for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(24.0),
                        p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && dev.eternalblade2.trial.Charges.count(p) > 0)) {
                    if (carrier == null || distanceToSqr(player) < distanceToSqr(carrier)) carrier = player;
                }
                if (carrier != null) setTarget(carrier);
            }
        }
        LivingEntity target = getTarget();
        if (target != null && home != null && target.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5) > LEASH * LEASH) {
            setTarget(null);
        }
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

    /** With no one to fight, it walks back to where it woke. */
    protected final class HomeGoal extends Goal {
        private int recalc;

        public HomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean away() {
            return home != null && distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5) > 9.0;
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && !busy() && away();
        }

        @Override
        public void start() {
            recalc = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (home != null && --recalc <= 0) {
                recalc = 40;
                getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0.9);
            }
        }
    }
}
