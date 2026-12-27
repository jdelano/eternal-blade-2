package dev.eternalblade2.fold;

import com.mojang.serialization.MapCodec;
import dev.eternalblade2.trial.Trial;
import dev.eternalblade2.trial.Trials;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A rivet of glowing iron, driven into the floor by the Drowned Smith's slam (DESIGN.md, "The trials": the rivets). It
 * heats over {@link #STAGES} steps of {@link #STEP} ticks, glowing brighter, and then sets. A rivet someone stands in as
 * it sets shatters, burning them a little, and a shard of cold iron flies into the Smith ({@link DrownedSmith#shard});
 * one nobody stood in sets into a magma vent ({@link DrownedSmith#vent}). Outside a running trial it just goes. It
 * keeps the water it was driven into, and it can't be broken.
 */
public class RivetBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<RivetBlock> CODEC = simpleCodec(RivetBlock::new);
    public static final int STAGES = 4, STEP = 30;
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, STAGES - 1);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final float BURN = 2.0F;
    private static final VoxelShape PLATE = Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);
    private static final VoxelShape SHAPE = Shapes.or(PLATE, Block.box(5.0, 1.0, 5.0, 11.0, 4.0, 11.0));

    public RivetBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE, WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Only the plate stops a foot: walking over the stud is easy. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return PLATE;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide() && !old.is(this)) level.scheduleTick(pos, this, STEP);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int stage = state.getValue(STAGE);
        if (stage < STAGES - 1) {
            level.setBlock(pos, state.setValue(STAGE, stage + 1), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, this, STEP);
            level.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.6F + 0.2F * stage, 0.8F + 0.2F * stage);
        } else {
            set(level, pos, state);
        }
    }

    /** What's left where a rivet was: the water it was driven into, or air. */
    public static BlockState after(BlockState state) {
        return state.hasProperty(WATERLOGGED) && state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    /** It sets: shattered by whoever stands in it, or into a vent. */
    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        Trial trial = Trials.at(level, pos);
        DrownedSmith smith = trial != null && trial.host() instanceof DrownedSmith s ? s : null;
        List<ServerPlayer> standing = level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos),
                player -> player.isAlive() && !player.isSpectator() && !player.isCreative());
        if (!standing.isEmpty()) {
            level.setBlock(pos, after(state), Block.UPDATE_ALL);
            for (ServerPlayer player : standing) player.hurtServer(level, level.damageSources().hotFloor(), BURN);
            level.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 20, 0.3, 0.2, 0.3, 0.3);
            level.playSound(null, pos, SoundEvents.ANVIL_BREAK, SoundSource.BLOCKS, 1.0F, 1.4F);
            if (smith != null) smith.shard(level, pos);
        } else if (smith != null) {
            smith.vent(level, pos);
        } else {
            level.setBlock(pos, after(state), Block.UPDATE_ALL);
        }
    }

    /** Heat shimmering off it, more the hotter it gets. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int stage = state.getValue(STAGE);
        for (int i = 0; i <= stage; i++) {
            double x = pos.getX() + 0.3 + random.nextDouble() * 0.4, z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
            level.addParticle(state.getValue(WATERLOGGED) ? ParticleTypes.BUBBLE_COLUMN_UP : ParticleTypes.SMOKE, x, pos.getY() + 0.3, z,
                    0.0, 0.05, 0.0);
        }
        if (stage >= 2 && random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 0.0, 0.02, 0.0);
        }
    }
}
