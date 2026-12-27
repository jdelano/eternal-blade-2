package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Bastion, the seventh fortress (DESIGN.md, "The nine fortresses"): Entropy's stronghold in the dark of the
 * Lightless, a walled keep that held the Fold's roads. Laid out on a {@link Canvas}, the gate at local z 0, up a flight
 * of steps:
 *
 * <ul>
 *   <li>The curtain wall: thick walls of Fold brick, a walk along the top behind merlons, corner towers with soul
 *       lanterns burning on them (seen from far off in the dark), a passage through each tower joining the walks, and
 *       a flight of steps up to each side wall from the courtyard. Eight sentries ({@link SentryBlock}) stand on the
 *       walks' inner edge, looking into the courtyard.</li>
 *   <li>The courtyard, the Siegebreaker's ({@link Siegebreaker}): a paved yard lit by soul lanterns on posts, with a
 *       few low breastworks of Fold stone for cover from the sentries' bolts.</li>
 *   <li>The keep at the back, with the ward room: Modular Force Field Systems' machines (a coercion deriver on a
 *       Mekanism cable running under the floor to a stub by the door, where a Flux Point brings power, a fortron
 *       capacitor, a force field projector, an interdiction matrix and a biometric identifier), the deriver and the
 *       capacitor left running, and a chest of the cards, modes and modules Entropy pulled out of them (drafts).</li>
 * </ul>
 */
public final class Bastion {
    public static final int HALF_WIDTH = 18;
    public static final int DEPTH = 44;
    public static final int HEIGHT = 13;
    public static final int MAX_STEPS = 16;
    public static final int SIEGEBREAKER_SPAWN = 20;
    /** The wall's top, where the walk is: a player stands on it at WALK + 1. */
    private static final int WALK = 6;
    private static final int WALL = 3, TOWER = 5;
    private static final int GATE_HALF = 2, GATE_HEIGHT = 4;
    private static final int KEEP_HALF = 11, KEEP_FRONT = 30, KEEP_TOP = 12;
    private static final int[] SIDE_SENTRY_Z = {10, 20, 30};
    private static final int FRONT_SENTRY_X = 8;
    private static final int TRUNK_Z = 32, SOCKET_X = 3;
    /** The ward room's chest (drafts). */
    private static final Map<String, Integer> STORES = Map.of(
            "mffs:frequency_card", 4,
            "mffs:cube_mode", 1,
            "mffs:dome_module", 1,
            "mffs:scale_module", 24,
            "mffs:anti_hostile_module", 1,
            "mffs:warn_module", 1,
            "mffs:focus_matrix", 8);

    private Bastion() {}

    public static void build(Canvas c) {
        BlockState bricks = ModBlocks.FOLD_BRICKS.get().defaultBlockState();
        BlockState stone = ModBlocks.FOLD_STONE.get().defaultBlockState();
        BlockState tiles = ModBlocks.FOLD_TILES.get().defaultBlockState();

        // The plinth, and clear air over it.
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                for (int y = -1; y >= -16 && !c.get(x, y, z).isSolidRender(); y--) c.set(x, y, z, stone);
                for (int y = 1; y <= HEIGHT + 4; y++) c.air(x, y, z);
            }
        }
        // Steps down from the gate until they meet the ground.
        for (int step = 1; step <= MAX_STEPS; step++) {
            boolean grounded = c.get(0, -step, -step).isSolidRender();
            for (int x = -GATE_HALF; x <= GATE_HALF; x++) {
                c.set(x, 1 - step, -step, stone);
                for (int y = -step; y >= -16 && !c.get(x, y, -step).isSolidRender(); y--) c.set(x, y, -step, stone);
                for (int y = 2 - step; y <= GATE_HEIGHT + 1; y++) c.air(x, y, -step);
            }
            if (grounded) break;
        }
        courtyard(c, stone);
        walls(c, bricks, stone, tiles);
        List<BlockPos> wake = new ArrayList<>();
        keep(c, bricks, stone, tiles, wake);
        for (BlockPos pos : sentries(c)) {
            c.level.scheduleTick(pos, ModBlocks.SENTRY.get(), 40);
        }
        for (BlockPos pos : wake) c.level.updateNeighborsAt(pos, c.level.getBlockState(pos).getBlock());
        EternalBlade2.LOGGER.info("Built the Bastion at {}", c.origin);
    }

    /** The paved yard: polished deepslate with paths of tiles, lamp posts, and breastworks for cover. */
    private static void courtyard(Canvas c, BlockState stone) {
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                int n = Math.floorMod(x * 13 + z * 7, 9);
                BlockState floor = Math.abs(x) <= 1 || z == 14 || z == 24 ? Blocks.DEEPSLATE_TILES.defaultBlockState()
                        : n == 0 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                c.set(x, 0, z, floor);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int z : new int[] {8, 18, 26}) {
                for (int y = 1; y <= 3; y++) c.set(side * 9, y, z, Blocks.DEEPSLATE_TILE_WALL.defaultBlockState());
                c.set(side * 9, 4, z, Blocks.SOUL_LANTERN.defaultBlockState());
            }
            // Breastworks: low walls of Fold stone to duck behind.
            for (int x = 3; x <= 6; x++) {
                for (int y = 1; y <= 2; y++) c.set(side * x, y, 12, stone);
            }
            for (int z = 20; z <= 22; z++) {
                for (int y = 1; y <= 2; y++) c.set(side * 12, y, z, stone);
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int y = 1; y <= 2; y++) c.set(x, y, 17, stone);
        }
    }

    /** The curtain wall, its walks, towers, steps, gate and sentries. */
    private static void walls(Canvas c, BlockState bricks, BlockState stone, BlockState tiles) {
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                boolean wall = Math.abs(x) > HALF_WIDTH - WALL || z < WALL || z > DEPTH - WALL;
                if (!wall) continue;
                for (int y = 1; y <= WALK; y++) c.set(x, y, z, y == WALK ? tiles : y == WALK - 1 && outer(x, z) ? tiles : bricks);
                if (outer(x, z) && (x + z) % 2 == 0) c.set(x, WALK + 1, z, bricks);
            }
        }
        // Corner towers, a passage through each at the walk joining the side walk to the front or back one.
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = 0; sz <= 1; sz++) {
                int x0 = sx * (HALF_WIDTH - TOWER + 1), z0 = sz == 0 ? 0 : DEPTH - TOWER + 1;
                for (int dx = 0; dx < TOWER; dx++) {
                    for (int dz = 0; dz < TOWER; dz++) {
                        int x = x0 + sx * dx, z = z0 + dz;
                        for (int y = 1; y <= WALK + 3; y++) c.set(x, y, z, bricks);
                        boolean rim = dx == 0 || dx == TOWER - 1 || dz == 0 || dz == TOWER - 1;
                        if (rim && (dx + dz) % 2 == 0) c.set(x, WALK + 4, z, bricks);
                        c.set(x, WALK + 3, z, tiles);
                    }
                }
                int mx = sx * (HALF_WIDTH - TOWER / 2), mz = z0 + TOWER / 2;
                c.set(mx, WALK + 4, mz, Blocks.SOUL_LANTERN.defaultBlockState());
                int walkX = sx * (HALF_WIDTH - 1), walkZ = sz == 0 ? 1 : DEPTH - 1;
                for (int dz = 0; dz < TOWER; dz++) {
                    for (int y = WALK + 1; y <= WALK + 2; y++) c.air(walkX, y, z0 + dz);
                }
                for (int dx = 0; dx < TOWER; dx++) {
                    for (int y = WALK + 1; y <= WALK + 2; y++) c.air(x0 + sx * dx, y, walkZ);
                }
            }
        }
        // The gate, its top row barred, and braziers either side over it.
        for (int x = -GATE_HALF; x <= GATE_HALF; x++) {
            for (int z = 0; z < WALL; z++) {
                for (int y = 1; y <= GATE_HEIGHT; y++) c.air(x, y, z);
            }
            c.set(x, GATE_HEIGHT, 0, Blocks.IRON_BARS.defaultBlockState());
        }
        for (int x : new int[] {-GATE_HALF - 1, GATE_HALF + 1}) {
            c.set(x, WALK + 1, 1, Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        }
        // Steps up to each side walk, rising toward the back against the wall.
        for (int side = -1; side <= 1; side += 2) {
            int x = side * (HALF_WIDTH - WALL);
            for (int i = 0; i < WALK; i++) {
                int z = 7 + i;
                for (int y = 1; y < 1 + i; y++) c.set(x, y, z, bricks);
                c.set(x, 1 + i, z, Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, c.back));
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            Direction in = side < 0 ? c.right : c.left;
            for (int z : SIDE_SENTRY_Z) c.set(side * (HALF_WIDTH - WALL + 1), WALK + 1, z, sentry(in));
            c.set(side * FRONT_SENTRY_X, WALK + 1, WALL - 1, sentry(c.back));
        }
    }

    private static boolean outer(int x, int z) {
        return Math.abs(x) == HALF_WIDTH || z == 0 || z == DEPTH;
    }

    private static BlockState sentry(Direction facing) {
        return ModBlocks.SENTRY.get().defaultBlockState().setValue(SentryBlock.FACING, facing).setValue(SentryBlock.TURNED, false);
    }

    /** The sentries, in world terms. */
    public static List<BlockPos> sentries(Canvas c) {
        List<BlockPos> list = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) {
            for (int z : SIDE_SENTRY_Z) list.add(c.pos(side * (HALF_WIDTH - WALL + 1), WALK + 1, z));
            list.add(c.pos(side * FRONT_SENTRY_X, WALK + 1, WALL - 1));
        }
        return list;
    }

    /**
     * The keep, and the ward room in it: the coercion deriver on a cable down into a channel under the floor running to
     * a stub by the door, where a Flux Point goes; the capacitor, projector, interdiction matrix and biometric
     * identifier round the room; the chest by the door. MFFS's machines link by the frequency cards in them, which
     * Entropy pulled out: they're in the chest.
     */
    private static void keep(Canvas c, BlockState bricks, BlockState stone, BlockState tiles, List<BlockPos> wake) {
        c.room(-KEEP_HALF, 0, KEEP_FRONT, KEEP_HALF, KEEP_TOP, DEPTH - 1, bricks, stone, bricks);
        for (int x = -KEEP_HALF; x <= KEEP_HALF; x++) {
            for (int z = KEEP_FRONT; z < DEPTH; z++) {
                boolean rim = Math.abs(x) == KEEP_HALF || z == KEEP_FRONT || z == DEPTH - 1;
                if (rim && (x + z) % 2 == 0) c.set(x, KEEP_TOP + 1, z, bricks);
            }
            c.set(x, 8, KEEP_FRONT, tiles);
        }
        for (int x : new int[] {-KEEP_HALF, KEEP_HALF}) c.set(x, KEEP_TOP + 1, KEEP_FRONT, Blocks.SOUL_LANTERN.defaultBlockState());
        for (int x = -GATE_HALF; x <= GATE_HALF; x++) {
            for (int y = 1; y <= GATE_HEIGHT; y++) c.air(x, y, KEEP_FRONT);
        }
        c.fill(-1, 0, KEEP_FRONT, 1, 0, DEPTH - 2, tiles);

        BlockState deriver = Canvas.modBlock("mffs:coercion_deriver");
        BlockState capacitor = Canvas.modBlock("mffs:fortron_capacitor");
        BlockState projector = Canvas.modBlock("mffs:projector");
        BlockState matrix = Canvas.modBlock("mffs:interdiction_matrix");
        BlockState identifier = Canvas.modBlock("mffs:biometric_identifier");
        BlockState cable = Canvas.modBlock("mekanism:basic_universal_cable");
        if (deriver == null || capacitor == null || projector == null || matrix == null || identifier == null || cable == null) {
            EternalBlade2.LOGGER.warn("Modular Force Field Systems or Mekanism is missing: the Bastion was built without its ward room");
        } else {
            // The deriver on its cable, the channel under the floor to the stub by the door.
            c.set(-6, 1, 36, deriver);
            c.set(-6, 0, 36, cable);
            wake.add(c.pos(-6, 1, 36));
            wake.add(c.pos(-6, 0, 36));
            for (int z = TRUNK_Z; z <= 36; z++) {
                c.set(-6, -1, z, cable);
                wake.add(c.pos(-6, -1, z));
            }
            for (int x = -6; x <= SOCKET_X; x++) {
                c.set(x, -1, TRUNK_Z, cable);
                wake.add(c.pos(x, -1, TRUNK_Z));
            }
            for (int y = 0; y <= 1; y++) {
                c.set(SOCKET_X, y, TRUNK_Z, cable);
                wake.add(c.pos(SOCKET_X, y, TRUNK_Z));
            }
            c.set(-6, 1, 39, capacitor);
            c.fill(-1, 0, 39, 1, 0, 41, tiles);
            c.set(0, 1, 40, projector);
            c.set(6, 1, 39, matrix);
            c.set(6, 1, 36, Canvas.facing(identifier, c.left));
            for (int[] at : new int[][] {{-6, 39}, {0, 40}, {6, 39}, {6, 36}}) wake.add(c.pos(at[0], 1, at[1]));
            // Entropy left the deriver and the capacitor running: they only want power.
            switchOn(c, c.pos(-6, 1, 36));
            switchOn(c, c.pos(-6, 1, 39));
        }
        c.set(-3, 1, TRUNK_Z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, c.front));
        if (c.level.getBlockEntity(c.pos(-3, 1, TRUNK_Z)) instanceof ChestBlockEntity chest) stock(chest);
        for (int x = -6; x <= 6; x += 6) {
            for (int z = 34; z <= 40; z += 6) lantern(c, x, z);
        }
    }

    /**
     * Switches an MFFS machine on, as its screen's button does (it takes power only while on). MFFS is only run here,
     * not built against, so this goes by name.
     */
    private static void switchOn(Canvas c, BlockPos pos) {
        BlockEntity entity = c.level.getBlockEntity(pos);
        if (entity == null) return;
        try {
            entity.getClass().getMethod("setActive", boolean.class).invoke(entity, true);
            entity.setChanged();
        } catch (ReflectiveOperationException e) {
            EternalBlade2.LOGGER.warn("Couldn't switch on the Bastion's {}", BuiltInRegistries.BLOCK.getKey(c.level.getBlockState(pos).getBlock()), e);
        }
    }

    private static void stock(ChestBlockEntity chest) {
        int slot = 0;
        for (Map.Entry<String, Integer> entry : new TreeMap<>(STORES).entrySet()) {
            Identifier key = Identifier.parse(entry.getKey());
            if (!BuiltInRegistries.ITEM.containsKey(key) || slot >= chest.getContainerSize()) continue;
            ItemStack stock = new ItemStack(BuiltInRegistries.ITEM.getValue(key));
            for (int left = entry.getValue(); left > 0 && slot < chest.getContainerSize(); slot++) {
                int count = Math.min(left, stock.getMaxStackSize());
                chest.setItem(slot, stock.copyWithCount(count));
                left -= count;
            }
        }
        chest.setChanged();
    }

    /** A lantern hung on a chain from the keep's roof. */
    private static void lantern(Canvas c, int x, int z) {
        for (int y = KEEP_TOP - 1; y > 8; y--) c.set(x, y, z, Blocks.IRON_CHAIN.defaultBlockState());
        c.set(x, 8, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** The Bastion inside its walls, courtyard, walks and keep: the Siegebreaker's trial's arena, in world terms. */
    public static net.minecraft.world.phys.AABB arena(Canvas c) {
        BlockPos a = c.pos(-HALF_WIDTH, 0, 0), b = c.pos(HALF_WIDTH, HEIGHT + 1, DEPTH);
        return new net.minecraft.world.phys.AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }
}
