package dev.eternalblade2.vault;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A vault's door (DESIGN.md, "The Cores and the vaults"): a Core lock set in a sealed room of Fold brick, keyed to one
 * general. Like the Fold's stone it can't be broken. Using it is {@link Vaults#use}: with the general's Core, it opens
 * once for each player.
 */
public class CoreLockBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<CoreLockBlock> CODEC = simpleCodec(CoreLockBlock::new);
    public static final EnumProperty<General> GENERAL = EnumProperty.create("general", General.class);

    public CoreLockBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(GENERAL, General.STOKER));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, GENERAL);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) Vaults.use(server, pos, state, serverPlayer, stack);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) Vaults.use(server, pos, state, serverPlayer, ItemStack.EMPTY);
        return InteractionResult.SUCCESS;
    }

    /** Its socket glimmers. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) != 0) return;
        Direction facing = state.getValue(FACING);
        double x = pos.getX() + 0.5 + facing.getStepX() * 0.55, z = pos.getZ() + 0.5 + facing.getStepZ() * 0.55;
        level.addParticle(ParticleTypes.ENCHANT, x, pos.getY() + 0.5, z, facing.getStepX() * 0.3, 0.1, facing.getStepZ() * 0.3);
    }
}
