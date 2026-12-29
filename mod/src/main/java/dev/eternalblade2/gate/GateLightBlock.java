package dev.eternalblade2.gate;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The gate's light, filling the arch once the gate has opened wide (DESIGN.md, "The way out"): Ada's side showing
 * through. Nothing stops in it; it can't be broken. Walking into it takes a player home, and the gate at home leads back
 * ({@link SteppingOut}).
 */
public class GateLightBlock extends Block {
    public static final MapCodec<GateLightBlock> CODEC = simpleCodec(GateLightBlock::new);

    public GateLightBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.Entity entity,
            net.minecraft.world.entity.InsideBlockEffectApplier effects, boolean precise) {
        if (level instanceof net.minecraft.server.level.ServerLevel server && entity instanceof net.minecraft.server.level.ServerPlayer player && !player.isSpectator()) {
            SteppingOut.enter(server, player);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(2) != 0) return;
        level.addParticle(ParticleTypes.END_ROD, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(),
                0.0, 0.02, 0.0);
    }
}
