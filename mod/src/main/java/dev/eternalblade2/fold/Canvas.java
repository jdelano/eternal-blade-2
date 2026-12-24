package dev.eternalblade2.fold;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Where a fortress is drawn: a corner of the world turned to face one way, so each is laid out once, in local
 * coordinates, and can be built facing any direction (from The Eternal Blade's vaults).
 *
 * <p>Local x runs to the right, y up and z away from the entrance ({@link #back}): a player walking in
 * walks toward +z. {@link #front} is the way out.
 */
public final class Canvas {
    /** Tell clients, but don't wake neighbors (no falling sand or flowing water) or spill replaced containers. */
    public static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

    public final ServerLevel level;
    public final BlockPos origin;
    public final Direction back;
    public final Direction front;
    public final Direction right;
    public final Direction left;
    /** Whether air becomes water, and blocks that can hold water do. */
    public boolean flood;

    public Canvas(ServerLevel level, BlockPos origin, Direction back) {
        this.level = level;
        this.origin = origin;
        this.back = back;
        this.front = back.getOpposite();
        this.right = back.getClockWise();
        this.left = right.getOpposite();
    }

    /** A canvas placed so that local (x, y, z) is pos. */
    public static Canvas at(ServerLevel level, BlockPos pos, Direction back, int x, int y, int z) {
        Direction right = back.getClockWise();
        return new Canvas(level, pos.relative(right, -x).below(y).relative(back, -z), back);
    }

    public BlockPos pos(int x, int y, int z) {
        return origin.relative(right, x).above(y).relative(back, z);
    }

    public BlockState get(int x, int y, int z) {
        return level.getBlockState(pos(x, y, z));
    }

    public void set(int x, int y, int z, BlockState state) {
        place(level, pos(x, y, z), state, flood);
    }

    public void air(int x, int y, int z) {
        set(x, y, z, Blocks.AIR.defaultBlockState());
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    set(x, y, z, state);
                }
            }
        }
    }

    /** A hollow box: its floor, ceiling and walls, with air inside. */
    public void room(int x1, int y1, int z1, int x2, int y2, int z2, BlockState walls, BlockState floor, BlockState ceiling) {
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) {
                    if (y == y1) set(x, y, z, floor);
                    else if (y == y2) set(x, y, z, ceiling);
                    else if (x == x1 || x == x2 || z == z1 || z == z2) set(x, y, z, walls);
                    else air(x, y, z);
                }
            }
        }
    }

    /** Another mod's block by name; null if that mod isn't loaded. */
    public static BlockState modBlock(String id) {
        Identifier key = Identifier.parse(id);
        return BuiltInRegistries.BLOCK.containsKey(key) ? BuiltInRegistries.BLOCK.getValue(key).defaultBlockState() : null;
    }

    /** The state turned to face {@code direction}, if it has a facing that can. */
    public static BlockState facing(BlockState state, Direction direction) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals("facing") && property.getValueClass() == Direction.class) {
                @SuppressWarnings("unchecked") Property<Direction> facing = (Property<Direction>) property;
                if (facing.getPossibleValues().contains(direction)) return state.setValue(facing, direction);
            }
        }
        return state;
    }

    public static void place(ServerLevel level, BlockPos pos, BlockState state, boolean flood) {
        if (flood) {
            if (state.isAir()) state = Blocks.WATER.defaultBlockState();
            else if (state.hasProperty(BlockStateProperties.WATERLOGGED)) state = state.setValue(BlockStateProperties.WATERLOGGED, true);
        }
        level.setBlock(pos, state, FLAGS);
    }
}
