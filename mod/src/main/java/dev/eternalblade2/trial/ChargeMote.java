package dev.eternalblade2.trial;

import dev.eternalblade2.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A charge on the ground ({@link Charges}): a spark hovering where a foe fell, picked up by walking into it if there's
 * room, gone after {@link #LIFE} ticks. Drawn as its item, glowing.
 */
public class ChargeMote extends Entity implements ItemSupplier {
    private static final int LIFE = 600;
    private static final double REACH = 1.4;

    public ChargeMote(EntityType<? extends ChargeMote> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        // It floats down slowly and comes to rest a little over the floor.
        Vec3 motion = getDeltaMovement().scale(0.88);
        if (!onGround()) motion = motion.add(0.0, -0.012, 0.0);
        setDeltaMovement(motion);
        move(MoverType.SELF, motion);
        if (level().isClientSide()) {
            if (random.nextInt(4) == 0) {
                level().addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5) * 0.4, getY() + 0.3,
                        getZ() + (random.nextDouble() - 0.5) * 0.4, 0.0, 0.02, 0.0);
            }
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (tickCount > LIFE) {
            level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.3, getZ(), 6, 0.1, 0.1, 0.1, 0.01);
            discard();
            return;
        }
        if (tickCount < 10) return;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(REACH), p -> p.isAlive() && !p.isSpectator())) {
            if (Charges.add(player)) {
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 1.5F);
                level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.3, getZ(), 8, 0.2, 0.2, 0.2, 0.05);
                discard();
                return;
            }
        }
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(ModItems.CHARGE.get());
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
