package dev.eternalblade2.trial;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A ward ({@link Trial}): a plate in an arena's floor, two pixels thick, that lights while a player stands on it. The
 * trial running over it decides whether it counts and lights it; on its own it's only a plate. Each fortress's wards
 * look like that fortress: a plain plate of Fold stone, or the Stokehold's vent grates. Like the Fold's stone, a ward
 * can't be broken.
 */
public class WardBlock extends Block {
    public static final MapCodec<WardBlock> CODEC = simpleCodec(WardBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final EnumProperty<Kind> KIND = EnumProperty.create("kind", Kind.class);
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);

    /** What a ward looks like. */
    public enum Kind implements StringRepresentable {
        PLATE("plate"), VENT("vent"),
        /** The Waystation's six way-pillars' wards, each with its rune (fold/Wayfinder's trial). */
        RUNE_1("rune_1"), RUNE_2("rune_2"), RUNE_3("rune_3"), RUNE_4("rune_4"), RUNE_5("rune_5"), RUNE_6("rune_6");

        /** The ward carved with rune {@code i}, counted from 0. */
        public static Kind rune(int i) {
            return values()[RUNE_1.ordinal() + i];
        }

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public WardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(KIND, Kind.PLATE));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, KIND);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Lit, a ward glows; a vent grate held vents steam, and one left empty smoulders. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + random.nextDouble(), y = pos.getY() + 0.15, z = pos.getZ() + random.nextDouble();
        if (state.getValue(KIND) == Kind.VENT) {
            if (state.getValue(LIT)) {
                level.addParticle(ParticleTypes.CLOUD, x, y, z, 0.0, 0.12, 0.0);
            } else if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.03, 0.0);
            }
        } else if (state.getValue(LIT) && random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0, 0.04, 0.0);
        }
    }
}
