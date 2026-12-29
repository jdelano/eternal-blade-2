package dev.eternalblade2.gate;

import com.mojang.serialization.MapCodec;
import dev.eternalblade2.registry.ModItems;
import dev.eternalblade2.vault.General;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One of the gate's nine pylon sockets (DESIGN.md, "The gate"), round the Signal Spire's ring of rift, keyed to one
 * general. Empty, it takes its fortress's pylon; built, it takes its general's Core and lights. The gate burns the Core
 * when it opens. Like the Fold's stone it can't be broken, and what's set in it stays.
 */
public class PylonSocketBlock extends Block {
    public static final MapCodec<PylonSocketBlock> CODEC = simpleCodec(PylonSocketBlock::new);
    public static final EnumProperty<General> GENERAL = EnumProperty.create("general", General.class);
    public static final EnumProperty<Stage> STAGE = EnumProperty.create("stage", Stage.class);
    private static final VoxelShape PLATE = Block.box(0.0, 0.0, 0.0, 16.0, 3.0, 16.0);
    private static final VoxelShape PYLON = Shapes.or(PLATE, Block.box(3.0, 3.0, 3.0, 13.0, 16.0, 13.0));

    public enum Stage implements StringRepresentable {
        EMPTY("empty"), BUILT("built"), LIT("lit");

        private final String name;

        Stage(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public PylonSocketBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(GENERAL, General.STOKER).setValue(STAGE, Stage.EMPTY));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GENERAL, STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(STAGE) == Stage.EMPTY ? PLATE : PYLON;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.SUCCESS;
        General general = state.getValue(GENERAL);
        Component pylon = Component.translatable(ModItems.PYLONS.get(general).get().getDescriptionId());
        Component core = Component.translatable(general.core().getDescriptionId());
        switch (state.getValue(STAGE)) {
            case EMPTY -> {
                if (!stack.is(ModItems.PYLONS.get(general).get())) {
                    serverPlayer.sendOverlayMessage(Component.translatable("gate.eternalblade2.socket_wants", pylon));
                    return InteractionResult.SUCCESS;
                }
                stack.consume(1, player);
                level.setBlock(pos, state.setValue(STAGE, Stage.BUILT), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS, 1.5F, 0.8F);
                serverPlayer.sendOverlayMessage(Component.translatable("gate.eternalblade2.pylon_set", pylon, core));
            }
            case BUILT -> {
                if (!stack.is(general.core())) {
                    serverPlayer.sendOverlayMessage(Component.translatable("gate.eternalblade2.pylon_wants", core));
                    return InteractionResult.SUCCESS;
                }
                stack.consume(1, player);
                level.setBlock(pos, state.setValue(STAGE, Stage.LIT), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.5F, 1.0F);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2.0F, 0.6F);
                server.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 30, 0.2, 0.4, 0.2, 0.05);
                int lit = Gate.litPylons(server);
                serverPlayer.sendSystemMessage(Component.translatable("gate.eternalblade2.pylon_lit", pylon, lit).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            case LIT -> serverPlayer.sendOverlayMessage(Component.translatable("gate.eternalblade2.pylon_burning", pylon, core));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return useItemOn(ItemStack.EMPTY, state, level, pos, player, InteractionHand.MAIN_HAND, hit);
    }

    /** A lit pylon burns with its Core's light. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) != Stage.LIT || random.nextInt(2) != 0) return;
        level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 1.05, pos.getZ() + 0.3 + random.nextDouble() * 0.4,
                0.0, 0.03, 0.0);
    }
}
