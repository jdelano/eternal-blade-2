package dev.eternalblade2.fold;

import com.mojang.serialization.MapCodec;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * One of the Bastion's sentries (fold/Bastion): a bolt-thrower set on the inner edge of its wall walk, looking into the
 * courtyard. Entropy's, it wakes only with the Siegebreaker ({@link Siegebreaker}), and then looses a {@link SentryBolt}
 * every couple of seconds at whoever it can see in front of it. A player can turn it by hand, coming at it from behind
 * or braving its bolts: turned, it shoots at the Siegebreaker instead, each bolt that lands breaking its guard for a few
 * seconds, until a siege shell knocks it back into Entropy's hand ({@link SiegeShell}). Once the Siegebreaker has
 * fallen, every sentry is the player's for good and shoots at any monster that comes in sight: the Bastion's defences.
 * Like the Fold's stone, it can't be broken. Sentries salvaged from the failsafe's broken waves (fold/Waves) are
 * placed by players: theirs from the start, and taken down as a dispenser is. A turned sentry's bolt bites Entropy's
 * constructs as the Blade does (construct/Construct).
 */
public class SentryBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<SentryBlock> CODEC = simpleCodec(SentryBlock::new);
    public static final BooleanProperty TURNED = BooleanProperty.create("turned");
    /** Set by a player (salvaged from a broken wave, fold/Waves): theirs from the start, and it can be taken down. */
    public static final BooleanProperty PLACED = BooleanProperty.create("placed");
    /** How hard a placed one is to take down, as a dispenser. */
    private static final float PLACED_HARDNESS = 3.5F;
    /** How far it sees, and how often it shoots (drafts). */
    public static final double RANGE = 28.0;
    private static final int GAP = 40;
    private static final float SPEED = 2.4F;

    public SentryBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TURNED, false).setValue(PLACED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TURNED, PLACED);
    }

    /** A player's own: turned to their side, facing away from them. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(TURNED, true).setValue(PLACED, true);
    }

    /** The Bastion's can't be broken, like the Fold's stone; a player's own comes down as a dispenser would. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        if (!state.getValue(PLACED)) return 0.0F;
        float speed = player.getDestroySpeed(state);
        return player.hasCorrectToolForDrops(state) || speed > 1.0F ? speed / PLACED_HARDNESS / 30.0F : speed / PLACED_HARDNESS / 100.0F;
    }

    /** A player's own, taken down, drops itself. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (state.getValue(PLACED) && level instanceof ServerLevel server && !player.isCreative()) {
            popResource(server, pos, new net.minecraft.world.item.ItemStack(this));
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (level instanceof ServerLevel server && !server.getBlockTicks().hasScheduledTick(pos, this)) server.scheduleTick(pos, this, GAP);
    }

    /** Turned by hand: from now on it shoots at its maker's general. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (state.getValue(TURNED)) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            setTurned(server, pos, true);
            if (player instanceof ServerPlayer serverPlayer) serverPlayer.sendOverlayMessage(Component.translatable("message.eternalblade2.sentry.turned"));
        }
        return InteractionResult.SUCCESS;
    }

    /** Turns it to the player's side or back to Entropy's, with a clank and a puff of sparks. */
    public static void setTurned(ServerLevel level, BlockPos pos, boolean turned) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SentryBlock) || state.getValue(TURNED) == turned) return;
        level.setBlock(pos, state.setValue(TURNED, turned), Block.UPDATE_ALL);
        level.playSound(null, pos, turned ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.5F, 0.6F);
        level.playSound(null, pos, SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.BLOCKS, 1.2F, 0.7F);
        level.sendParticles(turned ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                14, 0.3, 0.3, 0.3, 0.05);
        if (!level.getBlockTicks().hasScheduledTick(pos, state.getBlock())) level.scheduleTick(pos, state.getBlock(), GAP);
    }

    /** Every couple of seconds: a bolt at whatever it's set against, if it can see one. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, GAP + random.nextInt(12));
        Vec3 muzzle = muzzle(state, pos);
        Direction facing = state.getValue(FACING);
        AABB sight = new AABB(pos).inflate(RANGE);
        List<Siegebreaker> breakers = level.getEntitiesOfClass(Siegebreaker.class, sight, LivingEntity::isAlive);
        LivingEntity target;
        if (!state.getValue(TURNED)) {
            // Entropy's: only while its general is awake, at the nearest player it can see.
            if (breakers.isEmpty()) return;
            target = nearestSeen(level, muzzle, facing, level.getEntitiesOfClass(Player.class, sight,
                    player -> player.isAlive() && !player.isSpectator() && !player.isCreative()));
        } else if (!breakers.isEmpty()) {
            target = nearestSeen(level, muzzle, facing, breakers);
        } else {
            target = nearestSeen(level, muzzle, facing, level.getEntitiesOfClass(LivingEntity.class, sight,
                    entity -> entity instanceof Enemy && entity.isAlive() && !(entity instanceof EternalGeneral)));
        }
        if (target == null) return;
        Vec3 aim = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0).subtract(muzzle);
        SentryBolt bolt = SentryBolt.create(level, muzzle, state.getValue(TURNED));
        bolt.shoot(aim.x, aim.y, aim.z, SPEED, state.getValue(TURNED) ? 0.4F : 2.5F);
        level.addFreshEntity(bolt);
        level.playSound(null, pos, SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 1.6F, 0.6F);
    }

    /** Just in front of its face. */
    private static Vec3 muzzle(BlockState state, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return Vec3.atCenterOf(pos).add(facing.getStepX() * 0.7, 0.1, facing.getStepZ() * 0.7);
    }

    /** The nearest of these in front of it, in range and with nothing solid between. */
    private static <T extends LivingEntity> @Nullable T nearestSeen(ServerLevel level, Vec3 muzzle, Direction facing, List<T> candidates) {
        return candidates.stream()
                .filter(entity -> {
                    Vec3 at = entity.position().add(0.0, entity.getBbHeight() * 0.6, 0.0);
                    Vec3 to = at.subtract(muzzle);
                    if (to.lengthSqr() > RANGE * RANGE || to.x * facing.getStepX() + to.z * facing.getStepZ() <= 0.0) return false;
                    return level.clip(new ClipContext(muzzle, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()))
                            .getType() == HitResult.Type.MISS;
                })
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(muzzle)))
                .orElse(null);
    }

    /** Entropy's glows red at its slit; turned, a steady blue. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) != 0) return;
        Vec3 at = muzzle(state, pos);
        level.addParticle(state.getValue(TURNED) ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMALL_FLAME, at.x, at.y + 0.2, at.z, 0.0, 0.01, 0.0);
    }
}
