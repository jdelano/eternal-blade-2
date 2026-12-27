package dev.eternalblade2.trial;

import dev.eternalblade2.registry.ModComponents;
import dev.eternalblade2.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A burden set down ({@link BurdenItem}): the lamp where its carrier left it, lighting its block, for {@link #SHINE}
 * ticks; then it goes home to its pedestal. Picked up again (used), it goes back to its carrier's hands with the light
 * it had left.
 */
public class SetBurden extends Entity implements ItemSupplier {
    /** How long it shines set down (10 seconds). */
    public static final int SHINE = 200;
    private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(SetBurden.class, EntityDataSerializers.ITEM_STACK);
    private @Nullable BlockPos lit;

    public SetBurden(EntityType<? extends SetBurden> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ITEM, new ItemStack(ModItems.SUN_LAMP.get()));
    }

    public void setStack(ItemStack stack) {
        entityData.set(ITEM, stack.copy());
    }

    public ItemStack stack() {
        return entityData.get(ITEM);
    }

    @Override
    public ItemStack getItem() {
        return stack();
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = getDeltaMovement().scale(0.8);
        if (!onGround()) motion = motion.add(0.0, -0.04, 0.0);
        setDeltaMovement(motion);
        move(MoverType.SELF, motion);
        if (level().isClientSide()) {
            if (random.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5), getY() + 0.5 + random.nextDouble(),
                        getZ() + (random.nextDouble() - 0.5), 0.0, 0.02, 0.0);
            }
            return;
        }
        ServerLevel level = (ServerLevel) level();
        light(level);
        if (tickCount > SHINE) {
            unlight(level);
            Burdens.goHome(level, stack().get(ModComponents.BURDEN_HOME.get()), position());
            discard();
        }
    }

    /** It lights the block it's in, as a light block does. */
    private void light(ServerLevel level) {
        BlockPos at = blockPosition();
        if (at.equals(lit)) return;
        unlight(level);
        if (level.getBlockState(at).isAir()) {
            level.setBlock(at, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15), 3);
            lit = at;
        }
    }

    private void unlight(ServerLevel level) {
        if (lit != null && level.getBlockState(lit).is(Blocks.LIGHT)) level.removeBlock(lit, false);
        lit = null;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level) unlight(level);
        super.remove(reason);
    }

    /** Picked up again. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (!(level() instanceof ServerLevel level) || !(player instanceof ServerPlayer carrier)) return InteractionResult.SUCCESS;
        if (Burdens.carrying(carrier) || isRemoved()) return InteractionResult.FAIL;
        if (Burdens.giveToHands(carrier, stack().copy())) {
            level.playSound(null, blockPosition(), SoundEvents.LANTERN_HIT, SoundSource.PLAYERS, 1.0F, 1.0F);
            unlight(level);
            discard();
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.read("item", ItemStack.CODEC).ifPresent(this::setStack);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        if (!stack().isEmpty()) output.store("item", ItemStack.CODEC, stack());
    }
}
