package dev.eternalblade2.construct;

import dev.eternalblade2.item.EternalBladeItem;
import dev.eternalblade2.story.Ada;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * One of Entropy's constructs (DESIGN.md, "Entropy's constructs"), brought over from The Eternal Blade: stone split
 * with violet light, and copper. They're allies: their bolts and arcs pass through one another, and none turns on
 * another.
 *
 * <p>Each has a <b>body</b>, as the generals do, so only the charged Blade (10,000 a hit) really harms one; any other
 * hit lands (it knocks it back and draws it) but does at most {@link #OTHER_HIT}, and an empty Blade's brings Ada's word
 * to charge it. Vanilla stops max health at 1,024, so its health shows the share of its body that's left. Stone doesn't
 * mend: nothing heals them. Damage that bypasses invulnerability ({@code /kill}) goes through whole.
 *
 * <p>They grow with the player's progress: each is made at a <b>stage</b>, the number of generals fallen when it came
 * (0 to 9), and its body and its hits scale with it ({@link #share}), from half its first-pack body and about a
 * zombie's hit to five-quarters of that body and a little under a general's hit (drafts). The stage is kept with it.
 *
 * <p>In the failsafe's waves (fold/Waves) they make for the struck fortress's vault rather than for players, unless a
 * player hits them (then that player, for {@link #PROVOKED} ticks); Resonators hunt players there as everywhere. One
 * whose wave is over falls to dust. A turned sentry's bolt, Entropy's own weapon, does {@link #SENTRY_HIT}.
 */
public abstract class Construct extends Monster {
    /** The most any hit but the charged Blade's does. */
    public static final float OTHER_HIT = 20.0F;
    /** What a turned sentry's bolt does to one: a quarter of a charged Blade hit (draft). */
    public static final float SENTRY_HIT = 2_500.0F;
    /** How long one in a wave goes after a player who hit it before it goes back for the vault, in ticks. */
    public static final int PROVOKED = 200;
    /** The last stage: every general fallen. */
    public static final int LAST_STAGE = 9;
    private static final DustParticleOptions DUST = new DustParticleOptions(0xA664EC, 1.6F);

    /** Its body in The Eternal Blade, which its body here is a share of. */
    private final float fullBody;
    /** Its hit at the first stage and at the last. */
    private final float firstHit, lastHit;
    private int stage;
    private float maxBody;
    private float body;
    /** The failsafe's wave it came in (fold/Waves): its fortress's general, the wave, and its vault; null outside one. */
    private @Nullable String waveOf;
    private long waveId;
    private @Nullable BlockPos vault;
    /** Game time until which one in a wave goes after the player who last hit it. */
    private long provokedUntil;

    protected Construct(EntityType<? extends Construct> type, Level level, float fullBody, float firstHit, float lastHit) {
        super(type, level);
        this.fullBody = fullBody;
        this.firstHit = firstHit;
        this.lastHit = lastHit;
        this.maxBody = bodyAt(0);
        this.body = maxBody;
    }

    /** Its body at a stage: from half its first-pack body to five-quarters of it. */
    private float bodyAt(int stage) {
        return fullBody * (0.5F + stage / 12.0F);
    }

    /** Where between its first stage's {@code first} and its last stage's {@code last} it is. */
    public float share(float first, float last) {
        return first + (last - first) * stage / (float) LAST_STAGE;
    }

    public int stage() {
        return stage;
    }

    /** Makes it as a construct of {@code stage}: its body and its hit. */
    public void setStage(int stage) {
        this.stage = Mth.clamp(stage, 0, LAST_STAGE);
        this.maxBody = bodyAt(this.stage);
        AttributeInstance maxHealth = getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) maxHealth.setBaseValue(maxBody);
        AttributeInstance attack = getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) attack.setBaseValue(share(firstHit, lastHit));
        setBody(maxBody);
    }

    /** Made as the world stands: at the stage of how many generals have fallen. */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
            @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        setStage(Constructs.stage(level.getLevel().getServer()));
        return result;
    }

    @Override
    protected boolean considersEntityAsAlly(Entity other) {
        return other instanceof Construct || super.considersEntityAsAlly(other);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        // In a wave, a player's blow turns it on them for a while; set before the blow lands, so the hurt goal takes them.
        if (waveOf != null && source.getEntity() instanceof net.minecraft.world.entity.player.Player player && !player.isCreative()
                && !player.isSpectator()) {
            provokedUntil = level.getGameTime() + PROVOKED;
        }
        // A turned sentry's bolt: Entropy's own weapon, so it bites as the Blade does.
        if (source.getDirectEntity() instanceof dev.eternalblade2.fold.SentryBolt bolt && bolt.turned()) {
            return super.hurtServer(level, source, SENTRY_HIT);
        }
        if (!source.is(EternalBladeItem.DAMAGE_TYPE) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            damage = Math.min(damage, OTHER_HIT);
            if (source.getEntity() instanceof ServerPlayer player && player.getMainHandItem().getItem() instanceof EternalBladeItem) {
                Ada.emptyBladeOnGeneral(player);
            }
        }
        return super.hurtServer(level, source, damage);
    }

    // --- In a wave

    /** It came in the failsafe's wave {@code id} at {@code general}'s fortress, to wear down the vault at {@code vault}. */
    public void joinWave(String general, long id, net.minecraft.core.BlockPos vault) {
        this.waveOf = general;
        this.waveId = id;
        this.vault = vault.immutable();
        setPersistenceRequired();
    }

    public @Nullable String waveOf() {
        return waveOf;
    }

    public long waveId() {
        return waveId;
    }

    public @Nullable BlockPos vault() {
        return vault;
    }

    /** Whether it hunts players even in a wave, as Resonators do. */
    protected boolean huntsInWave() {
        return false;
    }

    /** Whether it's in a wave and making for the vault: not a hunter, and not after a player who hit it. */
    public boolean goesForVault() {
        return waveOf != null && vault != null && !huntsInWave() && level().getGameTime() >= provokedUntil;
    }

    /** In a wave, a player is a target only for a hunter, or for one that player has just hit. */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target instanceof net.minecraft.world.entity.player.Player && goesForVault()) return;
        super.setTarget(target);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (waveOf == null || tickCount % 20 != 0) return;
        // Its wave is over (broken, or gone while it lay unloaded): it falls to dust.
        if (!dev.eternalblade2.fold.Waves.holds(level, waveOf, waveId)) {
            crumble(level);
            return;
        }
        if (getTarget() instanceof net.minecraft.world.entity.player.Player && goesForVault()) super.setTarget(null);
    }

    @Override
    public boolean requiresCustomPersistence() {
        return waveOf != null || super.requiresCustomPersistence();
    }

    /** For walkers in a wave: make for the vault while no one they're after is in the way. */
    protected static final class VaultGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private final Construct mob;
        private int recalc;

        public VaultGoal(Construct mob) {
            this.mob = mob;
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean far() {
            net.minecraft.core.BlockPos at = mob.vault;
            return at != null && mob.distanceToSqr(at.getX() + 0.5, at.getY(), at.getZ() + 0.5) > 2.5 * 2.5;
        }

        @Override
        public boolean canUse() {
            return mob.goesForVault() && mob.getTarget() == null && far();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            recalc = 0;
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            net.minecraft.core.BlockPos at = mob.vault;
            if (at == null) return;
            mob.getLookControl().setLookAt(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5);
            if (--recalc <= 0) {
                recalc = 20;
                mob.getNavigation().moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 1.0);
            }
        }
    }

    /** Falls to dust, as when what sent it is gone. */
    public void crumble(ServerLevel level) {
        double y = getY() + getBbHeight() / 2;
        level.sendParticles(DUST, getX(), y, getZ(), 30, getBbWidth() / 2, getBbHeight() / 3, getBbWidth() / 2, 0.0);
        level.sendParticles(ParticleTypes.WHITE_ASH, getX(), y, getZ(), 40, getBbWidth() / 2, getBbHeight() / 3, getBbWidth() / 2, 0.02);
        level.playSound(null, getX(), y, getZ(), SoundEvents.SAND_BREAK, SoundSource.HOSTILE, 1.5F, 0.6F);
        discard();
    }

    public float getBody() {
        return body;
    }

    public float getMaxBody() {
        return maxBody;
    }

    /** Takes the damage, after its armor and resistances, from its body rather than its health. */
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

    private void setBody(float value) {
        body = Mth.clamp(value, 0.0F, maxBody);
        float max = getMaxHealth();
        super.setHealth(body <= 0.0F ? 0.0F : max == maxBody ? body : Math.max(0.01F, max * body / maxBody));
    }

    /** Health set from outside (a command, another mod) sets the body to the same share. */
    @Override
    public void setHealth(float health) {
        super.setHealth(health);
        if (maxBody <= 0.0F) return;
        float max = getMaxHealth();
        body = max == maxBody ? getHealth() : maxBody * getHealth() / max;
    }

    @Override
    public void heal(float amount) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("stage", stage);
        output.putFloat("body", body);
        if (waveOf != null && vault != null) {
            output.putString("wave_of", waveOf);
            output.putLong("wave_id", waveId);
            output.store("vault", net.minecraft.core.BlockPos.CODEC, vault);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        float share = getHealth() / getMaxHealth();
        int saved = input.getIntOr("stage", 0);
        float kept = input.getFloatOr("body", -1.0F);
        setStage(saved);
        setBody(kept >= 0.0F ? kept : maxBody * share);
        waveOf = input.getString("wave_of").orElse(null);
        waveId = input.getLongOr("wave_id", 0L);
        vault = input.read("vault", net.minecraft.core.BlockPos.CODEC).orElse(null);
    }
}
