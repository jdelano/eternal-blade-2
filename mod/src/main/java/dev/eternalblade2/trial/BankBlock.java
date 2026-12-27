package dev.eternalblade2.trial;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A trial's bank ({@link Trial}): a font of Fold stone that takes the charges a player carries ({@link Charges}). Used,
 * whatever's in hand, it takes all of them at once (a full hand of five counts as six). It glows while a trial is
 * running with it. Like the Fold's stone, it can't be broken.
 */
public class BankBlock extends Block {
    public static final MapCodec<BankBlock> CODEC = simpleCodec(BankBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public BankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        InteractionResult result = bank(level, pos, player);
        return result == InteractionResult.PASS ? InteractionResult.TRY_WITH_EMPTY_HAND : result;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return bank(level, pos, player);
    }

    private static InteractionResult bank(Level level, BlockPos pos, Player player) {
        if (Charges.count(player) == 0) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.SUCCESS;
        Trial trial = Trials.at(server, pos);
        if (trial == null || !trial.hasBank(pos)) {
            serverPlayer.sendOverlayMessage(Component.translatable("trial.eternalblade2.bank_cold"));
            return InteractionResult.SUCCESS;
        }
        int charges = Charges.takeAll(serverPlayer);
        int worth = trial.bank(serverPlayer, charges);
        server.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 10 * worth, 0.25, 0.4, 0.25, 0.08);
        server.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.2F, 0.8F + 0.1F * worth);
        if (worth > charges) serverPlayer.sendOverlayMessage(Component.translatable("trial.eternalblade2.full_hand"));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT) || random.nextInt(2) != 0) return;
        level.addParticle(ParticleTypes.PORTAL, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5, pos.getY() + 1.0,
                pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5, 0.0, 0.05, 0.0);
    }
}
