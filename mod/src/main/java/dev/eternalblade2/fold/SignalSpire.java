package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Signal Spire, the ninth and last fortress (DESIGN.md, "The nine fortresses"): Entropy's broadcast tower in the
 * Seam, the voice its failsafe went out through to its generals. Laid out on a {@link Canvas}, the gate at local z 0,
 * up a flight of steps:
 *
 * <ul>
 *   <li>The broadcast hall, the Herald's ({@link Herald}): a round court of Fold brick open to the Seam's violet sky,
 *       its walls set with windows of rift (home glimpsed through them), a ring of rift glowing in its floor.</li>
 *   <li>The spire, rising from the middle of the hall sixty blocks into the sky, tapering, veined with rift and tipped
 *       with it; at its foot, facing the gate, the transmitter ({@link TransmitterBlock}), on a Mekanism cable running
 *       under the floor to a stub by the gate, where a Flux Point brings power.</li>
 * </ul>
 */
public final class SignalSpire {
    public static final int HALF_WIDTH = 16;
    public static final int DEPTH = 34;
    public static final int HEIGHT = 14;
    public static final int MAX_STEPS = 16;
    public static final int CENTER_Z = 17;
    public static final int RADIUS = 15;
    private static final int WALL = 10, SPIRE = 62;
    private static final int GATE_HALF = 2, GATE_HEIGHT = 5;
    private static final int SOCKET_X = 3, SOCKET_Z = 5;

    private SignalSpire() {}

    private static double dist(int x, int z) {
        return Math.sqrt(x * x + (double) (z - CENTER_Z) * (z - CENTER_Z));
    }

    public static void build(Canvas c) {
        BlockState bricks = ModBlocks.FOLD_BRICKS.get().defaultBlockState();
        BlockState stone = ModBlocks.FOLD_STONE.get().defaultBlockState();
        BlockState tiles = ModBlocks.FOLD_TILES.get().defaultBlockState();
        BlockState rift = ModBlocks.RIFT.get().defaultBlockState();
        BlockState seamstone = ModBlocks.SEAMSTONE.get().defaultBlockState();
        // The plinth, and the sky cleared over the hall (through any shard in the way).
        for (int x = -HALF_WIDTH - 1; x <= HALF_WIDTH + 1; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                if (dist(x, z) > RADIUS + 1.5) continue;
                for (int y = -1; y >= -24 && !c.get(x, y, z).isSolidRender(); y--) c.set(x, y, z, seamstone);
                for (int y = 1; y <= HEIGHT + 30; y++) c.air(x, y, z);
            }
        }
        // Steps down from the gate until they meet the ground.
        for (int step = 1; step <= MAX_STEPS; step++) {
            boolean grounded = c.get(0, -step, -step).isSolidRender();
            for (int x = -GATE_HALF; x <= GATE_HALF; x++) {
                c.set(x, 1 - step, -step, stone);
                for (int y = -step; y >= -24 && !c.get(x, y, -step).isSolidRender(); y--) c.set(x, y, -step, seamstone);
                for (int y = 2 - step; y <= GATE_HEIGHT + 1; y++) c.air(x, y, -step);
            }
            if (grounded) break;
        }
        // The floor: tiles ringed with brick, a ring of rift glowing in it; the walls, set with windows of rift.
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                double d = dist(x, z);
                if (d > RADIUS + 0.5) continue;
                int ring = (int) Math.round(d);
                c.set(x, 0, z, ring == 10 ? rift : ring == 5 || ring == 13 ? bricks : tiles);
                if (d > RADIUS - 1.0) {
                    double angle = Math.toDegrees(Math.atan2(x, -(z - CENTER_Z)));
                    boolean window = Math.floorMod((int) Math.round(angle), 30) < 3;
                    for (int y = 1; y <= WALL; y++) c.set(x, y, z, window && y >= 4 && y <= 7 ? rift : y == WALL - 2 ? tiles : bricks);
                    if ((x + z) % 2 == 0) c.set(x, WALL + 1, z, bricks);
                }
            }
        }
        for (int x = -GATE_HALF; x <= GATE_HALF; x++) {
            for (int z = 0; z <= 2; z++) {
                for (int y = 1; y <= GATE_HEIGHT; y++) c.air(x, y, z);
            }
        }
        // Soul lanterns on posts round the floor.
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(22.5 + 45 * i);
            int x = (int) Math.round(Math.sin(a) * 12), z = CENTER_Z - (int) Math.round(Math.cos(a) * 12);
            for (int y = 1; y <= 3; y++) c.set(x, y, z, Blocks.DEEPSLATE_TILE_WALL.defaultBlockState());
            c.set(x, 4, z, Blocks.SOUL_LANTERN.defaultBlockState());
        }
        spire(c, stone, rift);
        List<BlockPos> wake = new ArrayList<>();
        transmitter(c, wake);
        for (BlockPos pos : wake) c.level.updateNeighborsAt(pos, c.level.getBlockState(pos).getBlock());
        EternalBlade2.LOGGER.info("Built the Signal Spire at {}", c.origin);
    }

    /** The spire: three blocks square, then a cross, then one, sixty blocks up, veined with rift and tipped with it. */
    private static void spire(Canvas c, BlockState stone, BlockState rift) {
        for (int y = 1; y <= SPIRE; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean corner = dx != 0 && dz != 0;
                    boolean in = y <= 24 || (y <= 44 && !corner) || (dx == 0 && dz == 0);
                    if (!in) continue;
                    boolean vein = (dx == 0 || dz == 0) && !(dx == 0 && dz == 0) && y % 5 == 2;
                    c.set(dx, y, CENTER_Z + dz, y > SPIRE - 4 ? rift : vein ? rift : stone);
                }
            }
        }
        c.set(0, SPIRE + 1, CENTER_Z, Blocks.END_ROD.defaultBlockState());
    }

    /** The transmitter at the spire's foot, facing the gate, on a cable down into a channel to a stub by the gate. */
    private static void transmitter(Canvas c, List<BlockPos> wake) {
        int z = CENTER_Z - 2;
        c.set(0, 1, z, ModBlocks.TRANSMITTER.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, c.front));
        wake.add(c.pos(0, 1, z));
        BlockState cable = Canvas.modBlock("mekanism:basic_universal_cable");
        if (cable == null) {
            EternalBlade2.LOGGER.warn("Mekanism is missing: the Signal Spire's transmitter has no cable to its stub");
            return;
        }
        c.set(0, 0, z, cable);
        wake.add(c.pos(0, 0, z));
        for (int cz = SOCKET_Z; cz <= z; cz++) {
            c.set(0, -1, cz, cable);
            wake.add(c.pos(0, -1, cz));
        }
        for (int cx = 0; cx <= SOCKET_X; cx++) {
            c.set(cx, -1, SOCKET_Z, cable);
            wake.add(c.pos(cx, -1, SOCKET_Z));
        }
        for (int y = 0; y <= 1; y++) {
            c.set(SOCKET_X, y, SOCKET_Z, cable);
            wake.add(c.pos(SOCKET_X, y, SOCKET_Z));
        }
    }

    /** The transmitter, in world terms. */
    public static BlockPos transmitter(Canvas c) {
        return c.pos(0, 1, CENTER_Z - 2);
    }

    /** The broadcast hall inside its walls, and the air the Herald circles in: its trial's arena, in world terms. */
    public static net.minecraft.world.phys.AABB arena(Canvas c) {
        BlockPos a = c.pos(-HALF_WIDTH, -1, 0), b = c.pos(HALF_WIDTH, HEIGHT + 4, DEPTH);
        return new net.minecraft.world.phys.AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }
}
