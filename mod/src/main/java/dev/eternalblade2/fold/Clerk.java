package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModItems;
import dev.eternalblade2.trial.Bearer;
import dev.eternalblade2.trial.UnmakingBolt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the Quartermaster's clerks (DESIGN.md, "The trials": the books): a little strongbox on legs, a quill behind
 * its lid. A hider, like the bearers it's kin to: it keeps behind the vault hall's barrel racks and pops out to flick a
 * quill. Killed, it drops a tally, a charge for the ledger stands in the counting room ({@link Quartermaster}).
 */
public class Clerk extends Bearer {
    private static final float QUILL = 3.0F;

    public Clerk(EntityType<? extends Clerk> type, Level level) {
        super(type, level);
        setCharges(1);
        this.xpReward = 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    public void throwAt(LivingEntity target) {
        if (!(level() instanceof ServerLevel level)) return;
        level.addFreshEntity(UnmakingBolt.thrown(level, this, target, new ItemStack(ModItems.QUILL.get()), QUILL));
        level.playSound(null, blockPosition(), SoundEvents.CHEST_OPEN, SoundSource.HOSTILE, 0.6F, 1.8F);
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BOOK_PAGE_TURN;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CHEST_CLOSE;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BARREL_CLOSE;
    }

    @Override
    public float getVoicePitch() {
        return 1.6F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHAIN_STEP, 0.4F, 1.6F);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM,
                    net.minecraft.world.item.Items.PAPER), getX(), getY(0.6), getZ(), 12, 0.2, 0.2, 0.2, 0.08);
        }
    }
}
