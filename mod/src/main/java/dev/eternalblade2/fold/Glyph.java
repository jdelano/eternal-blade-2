package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.registry.ModItems;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One of the Herald's glyphs ({@link Herald}): a word of the failsafe, spoken at a player. It drifts at them, turning to
 * follow for a few seconds, and strikes for {@link #DAMAGE}. Struck back, as a ghast's fireball can be, it flies off
 * along the striker's aim; one that hits the Herald so strikes it dumb ({@link Herald#silence}).
 */
public class Glyph extends Fireball {
    public static final float DAMAGE = 6.0F;
    private static final double SPEED = 0.5;
    private static final int HOMING = 60, LIFE = 160;

    public Glyph(EntityType<? extends Glyph> type, Level level) {
        super(type, level);
    }

    public static Glyph speak(ServerLevel level, Herald herald, Vec3 at, LivingEntity target) {
        Glyph glyph = new Glyph(ModEntities.GLYPH.get(), level);
        glyph.setOwner(herald);
        glyph.setPos(at);
        glyph.setItem(new ItemStack(ModItems.GLYPH.get()));
        Vec3 to = target.getEyePosition().subtract(at);
        glyph.setDeltaMovement(to.lengthSqr() < 1.0E-4 ? Vec3.ZERO : to.normalize().scale(SPEED));
        glyph.accelerationPower = 0.0;
        return glyph;
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.REVERSE_PORTAL;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || isRemoved()) return;
        if (tickCount > LIFE) {
            discard();
            return;
        }
        // While still the Herald's, it turns to follow its target for a while.
        if (getOwner() instanceof Herald herald && tickCount < HOMING && herald.getTarget() != null && herald.getTarget().isAlive()) {
            Vec3 to = herald.getTarget().getEyePosition().subtract(position());
            if (to.lengthSqr() > 1.0E-4) {
                Vec3 v = getDeltaMovement().scale(0.88).add(to.normalize().scale(SPEED * 0.12));
                setDeltaMovement(v.normalize().scale(SPEED));
            }
        }
    }

    /**
     * Struck by a player, it flies off along their aim (as a player's swing turns any redirectable projectile, which this
     * is, by its entity type tag; this also catches blows that don't come by a swing).
     */
    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float damage) {
        if (source.getEntity() instanceof Player player && getOwner() instanceof Herald) {
            return deflect(net.minecraft.world.entity.projectile.ProjectileDeflection.AIM_DEFLECT, player,
                    net.minecraft.world.entity.EntityReference.<Entity>of(player), true);
        }
        return false;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        boolean spoken = getOwner() instanceof Herald;
        if (spoken && (entity instanceof Herald || entity.entityTags().contains(Herald.UNMADE))) return false;
        if (!spoken && entity instanceof Player) return false;
        return super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(level() instanceof ServerLevel level)) return;
        if (hit.getEntity() instanceof Herald herald) {
            if (!(getOwner() instanceof Herald)) herald.silence(this);
        } else if (hit.getEntity() instanceof LivingEntity target) {
            target.hurtServer(level, damageSources().indirectMagic(this, getOwner()), DAMAGE);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(), getZ(), 20, 0.3, 0.3, 0.3, 0.1);
        level.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.5F, 0.6F);
        discard();
    }
}
