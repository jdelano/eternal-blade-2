package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.ArrayList;
import java.util.List;

/**
 * The Stokehold, the first fortress (DESIGN.md, "The nine fortresses"): one of Entropy's installations, a power plant
 * gone cold. Laid out on a {@link Canvas}, entrance at local z 0:
 *
 * <ul>
 *   <li>A walled forecourt, open to the sky, through a gate in the front wall.</li>
 *   <li>The boiler hall: five Heat Generators down each side, cold, cabled to Ada's relay at the far end, and two
 *       bunkers of coal by the door. Three smokestacks rise from its roof, tall enough to see from the world
 *       spawn.</li>
 *   <li>The furnace core behind it, where the Stoker keeps its great furnace, with four vent grates in its floor: the
 *       wards of the Stoker's trial ({@link Stoker}).</li>
 * </ul>
 *
 * <p>Its walls are Fold brick, which can't be broken. The generators, cables and chests are Mekanism's and
 * Minecraft's own, the player's to use and take. A Heat Generator gives its power only out of its front, so they face
 * the walls, into the cable that runs along them. Blocks are placed without waking their neighbors (so no ash falls),
 * so the machines and cables are woken once at the end, to find each other.
 */
public final class Stokehold {
    public static final int HALF_WIDTH = 16;
    public static final int DEPTH = 40;
    /** The boiler hall runs from here to the core's wall, across this half-width. */
    private static final int HALL_FRONT = 9, HALL_BACK = 30, HALL_HALF = 13, HALL_HEIGHT = 11;
    private static final int CORE_HALF = 10, CORE_HEIGHT = 12;
    private static final int[] GENERATOR_ROWS = {13, 16, 19, 22, 25};
    private static final int CABLE_ROW = 29;
    private static final int STACK_TOP = 46;
    /** Where the Stoker comes out: in the core, just past the door from the hall. */
    public static final int STOKER_SPAWN = HALL_BACK + 3;
    /** The vent grates: this far either side of the middle, in these rows. */
    private static final int VENT_X = 6;
    private static final int[] VENT_ROWS = {HALL_BACK + 3, DEPTH - 4};

    private Stokehold() {}

    public static void build(Canvas c) {
        RandomSource random = RandomSource.create(c.origin.asLong());
        BlockState bricks = ModBlocks.FOLD_BRICKS.get().defaultBlockState();
        BlockState stone = ModBlocks.FOLD_STONE.get().defaultBlockState();
        BlockState tiles = ModBlocks.FOLD_TILES.get().defaultBlockState();
        BlockState ash = ModBlocks.ASH.get().defaultBlockState();

        // Clear the ground, and set a foundation wherever the ash dips below the floor.
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                if (!inside(x, z)) continue;
                for (int y = -1; y >= -12 && !c.get(x, y, z).isSolidRender(); y--) c.set(x, y, z, stone);
                for (int y = 1; y <= STACK_TOP; y++) c.air(x, y, z);
            }
        }

        // The forecourt: walls round a floor of Fold stone with ash drifted over it, and the gate.
        c.fill(-HALF_WIDTH, 0, 0, HALF_WIDTH, 0, HALL_FRONT - 1, stone);
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 1; z < HALL_FRONT; z++) {
                if (random.nextInt(5) == 0) c.set(x, 0, z, ash);
            }
        }
        c.fill(-HALF_WIDTH, 1, 0, HALF_WIDTH, 6, 0, bricks);
        c.fill(-HALF_WIDTH, 1, 0, -HALF_WIDTH, 6, HALL_FRONT, bricks);
        c.fill(HALF_WIDTH, 1, 0, HALF_WIDTH, 6, HALL_FRONT, bricks);
        c.fill(-HALF_WIDTH, 1, HALL_FRONT, -HALL_HALF, 6, HALL_FRONT, bricks);
        c.fill(HALL_HALF, 1, HALL_FRONT, HALF_WIDTH, 6, HALL_FRONT, bricks);
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x += 2) c.set(x, 7, 0, bricks);
        c.fill(-1, 1, 0, 1, 4, 0, air());

        // The boiler hall, its aisle and the floor before each row of generators lit by gold tiles, and its door.
        c.room(-HALL_HALF, 0, HALL_FRONT, HALL_HALF, HALL_HEIGHT, HALL_BACK, bricks, stone, bricks);
        c.fill(-1, 0, HALL_FRONT + 1, 1, 0, HALL_BACK - 1, tiles);
        c.fill(-HALL_HALF + 4, 0, HALL_FRONT + 2, -HALL_HALF + 4, 0, HALL_BACK - 3, tiles);
        c.fill(HALL_HALF - 4, 0, HALL_FRONT + 2, HALL_HALF - 4, 0, HALL_BACK - 3, tiles);
        c.fill(-1, 1, HALL_FRONT, 1, 4, HALL_FRONT, air());

        // The furnace core, and the door to it.
        c.room(-CORE_HALF, 0, HALL_BACK, CORE_HALF, CORE_HEIGHT, DEPTH, bricks, tiles, bricks);
        c.fill(-1, 1, HALL_BACK, 1, 4, HALL_BACK, air());
        greatFurnace(c);
        placeVents(c);

        // Generators down both sides, facing the walls, with cable between them and the walls and across the back to
        // the relay. The two runs meet under the floor, so both sides feed it.
        BlockState generator = Canvas.modBlock("mekanismgenerators:heat_generator");
        BlockState cable = Canvas.modBlock("mekanism:basic_universal_cable");
        List<BlockPos> machines = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) {
            Direction inward = side > 0 ? c.left : c.right;
            for (int z : GENERATOR_ROWS) {
                if (generator == null) continue;
                c.set(side * (HALL_HALF - 2), 1, z, Canvas.facing(generator, inward.getOpposite()));
                machines.add(c.pos(side * (HALL_HALF - 2), 1, z));
            }
            if (cable != null) {
                c.fill(side * (HALL_HALF - 1), 1, HALL_FRONT + 2, side * (HALL_HALF - 1), 1, CABLE_ROW, cable);
                c.fill(side * (HALL_HALF - 1), 1, CABLE_ROW, side * 4, 1, CABLE_ROW, cable);
                c.set(side * 4, 0, CABLE_ROW, cable);
                for (int z = HALL_FRONT + 2; z <= CABLE_ROW; z++) machines.add(c.pos(side * (HALL_HALF - 1), 1, z));
                for (int x = 4; x < HALL_HALF - 1; x++) machines.add(c.pos(side * x, 1, CABLE_ROW));
                machines.add(c.pos(side * 4, 0, CABLE_ROW));
            }
            coalBunker(c, side * (HALL_HALF - 2), HALL_FRONT + 1, inward);
        }
        if (cable != null) {
            c.fill(-4, -1, CABLE_ROW, 4, -1, CABLE_ROW, cable);
            for (int x = -4; x <= 4; x++) machines.add(c.pos(x, -1, CABLE_ROW));
        }
        c.set(3, 1, CABLE_ROW, ModBlocks.RELAY.get().defaultBlockState());
        machines.add(c.pos(3, 1, CABLE_ROW));

        // Three smokestacks out of the hall's roof.
        for (int sx = -6; sx <= 6; sx += 6) {
            for (int y = HALL_HEIGHT + 1; y <= STACK_TOP; y++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx != 0 || dz != 0) c.set(sx + dx, y, 19 + dz, y >= STACK_TOP - 1 ? stone : bricks);
                    }
                }
            }
        }
        for (BlockPos pos : machines) c.level.updateNeighborsAt(pos, c.level.getBlockState(pos).getBlock());
        if (generator == null || cable == null) {
            EternalBlade2.LOGGER.warn("Mekanism or Mekanism Generators is missing: the Stokehold was built without its machines");
        }
    }

    /** Whether local (x, z) is under the fortress: the forecourt, the hall or the core. */
    private static boolean inside(int x, int z) {
        if (z < HALL_FRONT) return Math.abs(x) <= HALF_WIDTH;
        if (z <= HALL_BACK) return Math.abs(x) <= HALL_HALF || z == HALL_FRONT && Math.abs(x) <= HALF_WIDTH;
        return Math.abs(x) <= CORE_HALF;
    }

    /** The Stoker's great furnace at the back of the core: a wall of blast furnaces over a bed of magma. */
    private static void greatFurnace(Canvas c) {
        BlockState furnace = Blocks.BLAST_FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, c.front);
        c.fill(-3, 1, DEPTH - 1, 3, 4, DEPTH - 1, furnace);
        c.fill(-4, 0, DEPTH - 2, 4, 0, DEPTH - 2, Blocks.MAGMA_BLOCK.defaultBlockState());
    }

    /** A chest of coal by the hall door: enough to fire the generators the first time. */
    private static void coalBunker(Canvas c, int x, int z, Direction facing) {
        c.set(x, 1, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
        if (c.level.getBlockEntity(c.pos(x, 1, z)) instanceof ChestBlockEntity chest) {
            for (int slot = 0; slot < 6; slot++) chest.setItem(slot, new ItemStack(Items.COAL, 64));
        }
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    /** The furnace core's four vent grates, in world terms: the wards of the Stoker's trial. */
    public static List<BlockPos> vents(Canvas c) {
        List<BlockPos> vents = new ArrayList<>();
        for (int x = -VENT_X; x <= VENT_X; x += 2 * VENT_X) {
            for (int z : VENT_ROWS) vents.add(c.pos(x, 0, z));
        }
        return vents;
    }

    /** Sets the vent grates in the core's floor (again, in a Stokehold built before it had them). */
    public static void placeVents(Canvas c) {
        BlockState vent = ModBlocks.WARD.get().defaultBlockState().setValue(dev.eternalblade2.trial.WardBlock.KIND,
                dev.eternalblade2.trial.WardBlock.Kind.VENT);
        for (BlockPos pos : vents(c)) {
            if (!c.level.getBlockState(pos).is(ModBlocks.WARD.get())) c.level.setBlock(pos, vent, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }

    /** The furnace core, the Stoker's arena, in world terms. */
    public static net.minecraft.world.phys.AABB core(Canvas c) {
        BlockPos a = c.pos(-CORE_HALF, 0, HALL_BACK + 1), b = c.pos(CORE_HALF, CORE_HEIGHT, DEPTH);
        return new net.minecraft.world.phys.AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }

    /** Where Ada's relay stands, in world terms. */
    public static BlockPos relay(Canvas c) {
        return c.pos(3, 1, CABLE_ROW);
    }
}
