package dev.eternalblade2.entity;

import dev.eternalblade2.item.EternalBladeItem;
import dev.eternalblade2.registry.ModEntities;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * The Eternal Blade's secondary fire: a spinning crescent that flies straight where the player looked, cuts through
 * every creature in its path for {@link #DAMAGE} Blade damage (each one once), breaks any of Entropy's thrown stones it
 * meets, and breaks on the first solid block.
 * It's never saved; one still in flight when its chunk unloads is simply gone.
 */
public class ArcBlade extends Projectile {
    public static final float DAMAGE = 15_000.0F;
    /** Blocks a tick. */
    public static final double SPEED = 2.0;
    /** Ticks of flight: {@code SPEED * LIFETIME} blocks of range. */
    public static final int LIFETIME = 30;
    /** How far from its path the crescent's edge reaches: it's about a block and a half across. */
    private static final double REACH = 0.75;
    private static final DustParticleOptions GLOW = new DustParticleOptions(0xA664EC, 1.2F);
    private static final DustParticleOptions DEEP = new DustParticleOptions(0x641EB0, 1.6F);

    /** Ids of the creatures already cut, so a creature takes one hit from each Arc Blade. */
    private final IntSet cut = new IntOpenHashSet();

    public ArcBlade(EntityType<? extends ArcBlade> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /** An Arc Blade thrown by {@code thrower}, from just under its eyes along its look. */
    public static ArcBlade thrownBy(Player thrower) {
        ArcBlade blade = new ArcBlade(ModEntities.ARC_BLADE.get(), thrower.level());
        blade.setOwner(thrower);
        Vec3 eyes = thrower.getEyePosition();
        blade.setPos(eyes.x, eyes.y - blade.getBbHeight() / 2 - 0.1, eyes.z);
        blade.shootFromRotation(thrower, thrower.getXRot(), thrower.getYRot(), 0.0F, (float) SPEED, 0.0F);
        // shootFromRotation adds the thrower's own motion; a thrown blade keeps a fixed speed instead.
        blade.setDeltaMovement(blade.getDeltaMovement().normalize().scale(SPEED));
        return blade;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    }

    @Override
    public void tick() {
        super.tick();
        Level level = level();
        // Its path is traced from its middle, where the crescent is drawn.
        Vec3 middle = new Vec3(0, getBbHeight() / 2, 0);
        Vec3 from = position().add(middle);
        Vec3 to = from.add(getDeltaMovement());
        BlockHitResult wall = level.clipIncludingBorder(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean hitWall = wall.getType() != HitResult.Type.MISS;
        if (hitWall) to = wall.getLocation();

        if (level instanceof ServerLevel server) {
            Entity owner = getOwner();
            if (owner == null || owner.isRemoved() || tickCount > LIFETIME) {
                discard();
                return;
            }
            cutAlong(server, owner, from, to);
            if (hitWall) {
                shatter(server, to);
                discard();
                return;
            }
        } else {
            trail(level, from, to);
        }
        setPos(to.subtract(middle));
        if (hitWall) setDeltaMovement(Vec3.ZERO);
    }

    /** Hits each creature the crescent passes through between {@code a} and {@code b}. */
    private void cutAlong(ServerLevel level, Entity owner, Vec3 a, Vec3 b) {
        AABB area = new AABB(a, b).inflate(REACH);
        DamageSource source = damageSources().source(EternalBladeItem.DAMAGE_TYPE, this, owner);
        for (Entity target : level.getEntities(this, area, target -> canCut(target, owner))) {
            AABB box = target.getBoundingBox().inflate(REACH);
            if (!box.contains(a) && box.clip(a, b).isEmpty()) continue;
            Entity creature = target instanceof PartEntity<?> part ? part.getParent() : target;
            if (!cut.add(creature.getId())) continue;
            target.hurtServer(level, source, DAMAGE);
            Vec3 at = target.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            level.sendParticles(GLOW, at.x, at.y, at.z, 12, 0.3, 0.3, 0.3, 0.05);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 1.4F);
        }
    }

    /**
     * Creatures and the parts of big ones like the Ender Dragon, other than the thrower, what it rides and its tamed
     * animals. A player the thrower may not hurt (PvP off, a friendly team) is protected by the hit itself.
     */
    private boolean canCut(Entity target, Entity owner) {
        if (!(target instanceof LivingEntity || target instanceof PartEntity<?>)) return false;
        if (!target.isAlive() || target.isSpectator() || target == owner || target.isPassengerOfSameVehicle(owner)) return false;
        if (target instanceof PartEntity<?> part && part.getParent() == owner) return false;
        return !(target instanceof OwnableEntity pet && pet.getOwner() == owner);
    }

    private void shatter(ServerLevel level, Vec3 c) {
        level.sendParticles(GLOW, c.x, c.y, c.z, 24, 0.35, 0.35, 0.35, 0.1);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 16, 0.2, 0.2, 0.2, 0.15);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /** Client side: violet motes left along the path. */
    private void trail(Level level, Vec3 from, Vec3 to) {
        for (int i = 0; i < 4; i++) {
            Vec3 p = from.lerp(to, i / 4.0);
            double ox = (random.nextDouble() - 0.5) * 0.9, oy = (random.nextDouble() - 0.5) * 0.9, oz = (random.nextDouble() - 0.5) * 0.9;
            level.addParticle(i % 2 == 0 ? GLOW : DEEP, p.x + ox, p.y + oy, p.z + oz, 0, 0, 0);
        }
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.REVERSE_PORTAL, from.x, from.y, from.z, 0, 0, 0);
        }
    }
}
