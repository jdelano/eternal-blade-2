package dev.eternalblade2.fold;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * One of the Crucible's four feed valves (fold/Crucible): set in the crucible hall's walls, each feeding the crucible
 * and the Crucible Lord in it ({@link CrucibleLord}). Open, it glows and spits; a player closes it by hand. Only the
 * Lord opens them again. Like the Fold's stone, it can't be broken.
 */
public class FeedValveBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<FeedValveBlock> CODEC = simpleCodec(FeedValveBlock::new);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /** Its place in the order the Crucible Lord calls (fold/CrucibleLord's trial), lit on its face while it's called; 0 when not. */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty CALL =
            net.minecraft.world.level.block.state.properties.IntegerProperty.create("call", 0, 4);

    public FeedValveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, true).setValue(CALL, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, CALL);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!state.getValue(OPEN)) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            server.setBlock(pos, state.setValue(OPEN, false).setValue(CALL, 0), Block.UPDATE_ALL);
            server.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.5F, 0.5F);
            server.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.8F);
            server.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.02);
        }
        return InteractionResult.SUCCESS;
    }

    /** Open, it spits sparks and drips lava from its spout. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(OPEN)) return;
        Direction facing = state.getValue(FACING);
        double x = pos.getX() + 0.5 + facing.getStepX() * 0.6, y = pos.getY() + 0.4, z = pos.getZ() + 0.5 + facing.getStepZ() * 0.6;
        if (random.nextInt(3) == 0) level.addParticle(ParticleTypes.LAVA, x, y, z, 0.0, 0.0, 0.0);
        level.addParticle(ParticleTypes.DRIPPING_LAVA, x, y - 0.2, z, 0.0, 0.0, 0.0);
        if (random.nextInt(2) == 0) level.addParticle(ParticleTypes.FLAME, x, y + 0.1, z, facing.getStepX() * 0.03, 0.01, facing.getStepZ() * 0.03);
    }
}
