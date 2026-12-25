package dev.eternalblade2.fold;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Thornbriar, sprouted where the Gardener's seed pods land ({@link SeedPod}): a knot of thorny briar with crystal
 * thorns. Anyone but the Gardener wading through it is slowed, and hurt while they move, as by a berry bush. It withers
 * by itself after {@link #LIFE} ticks or so, and anything cuts it at a blow. It drops nothing.
 */
public class ThornbriarBlock extends Block {
    public static final MapCodec<ThornbriarBlock> CODEC = simpleCodec(ThornbriarBlock::new);
    public static final int LIFE = 400;
    private static final float DAMAGE = 2.0F;
    private static final VoxelShape SHAPE = Block.column(14.0, 0.0, 12.0);

    public ThornbriarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** It takes root on anything with a top to stand on, farmland included. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean movedByPiston) {
        if (!old.is(this)) level.scheduleTick(pos, this, LIFE + level.getRandom().nextInt(100));
    }

    /** It withers. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.removeBlock(pos, false);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5,
                8, 0.3, 0.2, 0.3, 0.0);
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_BREAK, SoundSource.BLOCKS, 0.6F, 0.7F);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean past) {
        if (!(entity instanceof LivingEntity living) || entity instanceof Gardener) return;
        entity.makeStuckInBlock(state, new Vec3(0.7, 0.75, 0.7));
        if (!(level instanceof ServerLevel server)) return;
        Vec3 moved = entity.getKnownMovement();
        if (moved.x * moved.x + moved.z * moved.z > 1.0E-4) living.hurtServer(server, level.damageSources().sweetBerryBush(), DAMAGE);
    }
}
