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
 *       Vanilla stops max health at 1,024, so its health shows the share of its body that's left. Nothing heals it, so
 *       the power spent on it stays spent.</li>
 *   <li>It keeps to its fortress: it gives up on anyone more than {@link #LEASH} blocks from where it woke, and with no
 *       one to fight walks back there.</li>
 *   <li>A boss bar, seen by whoever can see it; it never despawns.</li>
 * </ul>
 *
 * <p>Below half its body it's "stoked" ({@link #stoked}), which each general takes its own way.
 */
public abstract class EternalGeneral extends Monster {
    /** The most any hit but the charged Blade's does. */
    public static final float OTHER_HIT = 20.0F;
    /** How far from where it woke it will follow anyone. */
    public static final double LEASH = 32.0;

    private final float maxBody;
    private final ServerBossEvent bossEvent;
    private float body;
    private @Nullable BlockPos home;

    protected EternalGeneral(EntityType<? extends EternalGeneral> type, Level level, float maxBody, BossEvent.BossBarColor color) {
        super(type, level);
        this.maxBody = maxBody;
        this.body = maxBody;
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

    public float getMaxBody() {
        return maxBody;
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

    private void setBody(float value) {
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
        if (home != null) output.store("home", BlockPos.CODEC, home);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        home = input.read("home", BlockPos.CODEC).orElse(null);
        setBody(input.getFloatOr("body", maxBody));
    }

    // --- Keeping to its fortress

    /** Its boss bar, and giving up on a target that has gone too far from its fortress. */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bossEvent.setProgress(body / maxBody);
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
