package dev.eternalblade2.trial;

import com.mojang.serialization.MapCodec;
import dev.eternalblade2.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A burden's pedestal ({@link BurdenItem}): it holds the sun lamp, full, until a player takes it up in both hands; the
 * lamp comes back to it when it goes out, or when its carrier puts it back (using the pedestal with it), and fills
 * again there. Like the Fold's stone, it can't be broken.
 */
public class PedestalBlock extends Block {
    public static final MapCodec<PedestalBlock> CODEC = simpleCodec(PedestalBlock::new);
    public static final BooleanProperty FULL = BooleanProperty.create("full");

    public PedestalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FULL, true));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FULL);
    }

    /** Putting the lamp back. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof BurdenItem)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (state.getValue(FULL)) return InteractionResult.FAIL;
        if (level instanceof ServerLevel server) {
            stack.setCount(0);
            fill(server, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Taking it up. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(FULL)) return InteractionResult.PASS;
        if (level instanceof ServerLevel server && player instanceof ServerPlayer carrier) {
            if (Burdens.carrying(carrier)) return InteractionResult.FAIL;
            if (Burdens.giveToHands(carrier, BurdenItem.fresh(ModItems.SUN_LAMP.get(), pos))) {
                server.setBlock(pos, state.setValue(FULL, false), Block.UPDATE_ALL);
                server.playSound(null, pos, SoundEvents.LANTERN_HIT, SoundSource.BLOCKS, 1.0F, 0.8F);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** The lamp is back. */
    public static void fill(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof PedestalBlock) || state.getValue(FULL)) return;
        level.setBlock(pos, state.setValue(FULL, true), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.05);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(FULL) && random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 1.1,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.03, 0.0);
        }
    }
}
