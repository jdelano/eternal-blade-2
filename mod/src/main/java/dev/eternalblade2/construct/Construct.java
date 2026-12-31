package dev.eternalblade2.construct;

import dev.eternalblade2.item.EternalBladeItem;
import dev.eternalblade2.story.Ada;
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
 */
public abstract class Construct extends Monster {
    /** The most any hit but the charged Blade's does. */
    public static final float OTHER_HIT = 20.0F;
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
        if (!source.is(EternalBladeItem.DAMAGE_TYPE) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            damage = Math.min(damage, OTHER_HIT);
            if (source.getEntity() instanceof ServerPlayer player && player.getMainHandItem().getItem() instanceof EternalBladeItem) {
                Ada.emptyBladeOnGeneral(player);
            }
        }
        return super.hurtServer(level, source, damage);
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
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        float share = getHealth() / getMaxHealth();
        int saved = input.getIntOr("stage", 0);
        float kept = input.getFloatOr("body", -1.0F);
        setStage(saved);
        setBody(kept >= 0.0F ? kept : maxBody * share);
    }
}
