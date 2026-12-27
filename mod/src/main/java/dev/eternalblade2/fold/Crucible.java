package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.compat.SfmDisk;
import dev.eternalblade2.compat.ironvault.HoardStores;
import dev.eternalblade2.registry.ModBlocks;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

/**
 * The Crucible, the fourth fortress (DESIGN.md, "The nine fortresses"): Entropy's works in the Cinderfields, where it
 * smelted and made. Laid out on a {@link Canvas}, the gate at local z 0, up a flight of steps:
 *
 * <ul>
 *   <li>The works hall. Down its left wall, a smelting line run by a Super Factory Manager: the manager, an intake chest
 *       and a fuel chest, four blast furnaces and a store chest, joined by SFM cable. The manager stands empty: the
 *       Crucible Lord carries the line's program ({@link #programDisk}). Down its right wall, Iron Vault's autocrafting:
 *       a power cell, a drive with an empty disk, a crafting terminal, a pattern terminal, a crafting status terminal,
 *       a pattern provider and two autocrafters, cabled under the floor, dead until it has power. A chest by the gate
 *       holds blank patterns and a Flux Point.</li>
 *   <li>The crucible hall, the Crucible Lord's ({@link CrucibleLord}): the crucible, a pool of lava in a brick rim, with
 *       channels of magma running to it from four feed valves in the walls ({@link FeedValveBlock}), and two smokestacks
 *       over it, smoking.</li>
 * </ul>
 *
 * <p>Its walls of Fold brick are buttressed with Fold stone, slit with glowing magma, and banded with it across the
 * front.
 */
public final class Crucible {
    public static final int HALF_WIDTH = 16;
    public static final int DEPTH = 46;
    public static final int HEIGHT = 11;
    public static final int MAX_STEPS = 16;
    public static final int LORD_SPAWN = 33;
    private static final int WORKS_BACK = 20, DOOR_HALF = 2, DOOR_HEIGHT = 5;
    /** The top of the smokestacks over the crucible. */
    private static final int STACK_TOP = HEIGHT + 20;
    /** The feed valves, in the crucible hall's side walls: local (x, y, z). */
    public static final int[][] VALVES = {{-HALF_WIDTH, 3, 27}, {HALF_WIDTH, 3, 27}, {-HALF_WIDTH, 3, 39}, {HALF_WIDTH, 3, 39}};
    /** The smelting line, down the works hall's left wall: local x of the inventories and of the cable beside them. */
    private static final int LINE_X = -HALF_WIDTH + 2, CABLE_X = -HALF_WIDTH + 3;
    private static final int MANAGER_Z = 3, INTAKE_Z = 5, FUEL_Z = 7, STORE_Z = 18;
    private static final int[] FURNACE_Z = {10, 12, 14, 16};
    /**
     * The program the Crucible Lord carries for the line (a draft, after SFM's own furnace template): ore shared out
     * into the furnaces' tops, eight to each, a couple of fuel kept in each, and the metal taken out below to the store.
     */
    public static final String PROGRAM = """
            NAME "The Crucible's line"

            EVERY 20 TICKS DO
                INPUT FROM intake
                OUTPUT RETAIN 8 TO EACH furnaces TOP SIDE
            FORGET
                INPUT FROM fuel
                OUTPUT RETAIN 2 TO EACH furnaces BOTTOM SIDE
            FORGET
                INPUT FROM furnaces BOTTOM SIDE
                OUTPUT TO store
            END
            """;

    private Crucible() {}

    public static void build(Canvas c) {
        BlockState bricks = ModBlocks.FOLD_BRICKS.get().defaultBlockState();
        BlockState stone = ModBlocks.FOLD_STONE.get().defaultBlockState();
        BlockState tiles = ModBlocks.FOLD_TILES.get().defaultBlockState();

        // The plinth, and clear air over it.
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                for (int y = -1; y >= -16 && !c.get(x, y, z).isSolidRender(); y--) c.set(x, y, z, stone);
                for (int y = 1; y <= STACK_TOP; y++) c.air(x, y, z);
            }
        }
        // Steps down from the gate until they meet the ground.
        for (int step = 1; step <= MAX_STEPS; step++) {
            boolean grounded = c.get(0, -step, -step).isSolidRender();
            for (int x = -DOOR_HALF; x <= DOOR_HALF; x++) {
                c.set(x, 1 - step, -step, stone);
                for (int y = -step; y >= -16 && !c.get(x, y, -step).isSolidRender(); y--) c.set(x, y, -step, stone);
                for (int y = 2 - step; y <= DOOR_HEIGHT + 1; y++) c.air(x, y, -step);
            }
            if (grounded) break;
        }

        // The shell; the wall between the halls; the doors; a lit aisle.
        c.room(-HALF_WIDTH, 0, 0, HALF_WIDTH, HEIGHT + 1, DEPTH, bricks, stone, bricks);
        c.fill(-HALF_WIDTH, 1, WORKS_BACK, HALF_WIDTH, HEIGHT, WORKS_BACK, bricks);
        for (int z : new int[] {0, WORKS_BACK}) c.fill(-DOOR_HALF, 1, z, DOOR_HALF, DOOR_HEIGHT, z, Blocks.AIR.defaultBlockState());
        c.fill(-1, 0, 1, 1, 0, DEPTH - 1, tiles);
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                boolean edge = Math.abs(x) == HALF_WIDTH || z == 0 || z == DEPTH;
                if (edge && (x + z) % 2 == 0) c.set(x, HEIGHT + 2, z, bricks);
            }
        }

        dress(c, bricks, stone);

        List<BlockPos> wake = new ArrayList<>();
        smeltingLine(c, wake);
        autocrafting(c, wake);
        supplies(c, 4, 1, 2);
        crucibleHall(c, bricks);
        // Lanterns down the aisle, and lower ones over the machines along each wall.
        for (int z = 4; z < WORKS_BACK; z += 5) {
            lantern(c, 0, z, HEIGHT - 4);
            lantern(c, -HALF_WIDTH + 4, z, 4);
            lantern(c, HALF_WIDTH - 4, z, 4);
        }
        for (BlockPos pos : wake) c.level.updateNeighborsAt(pos, c.level.getBlockState(pos).getBlock());
        EternalBlade2.LOGGER.info("Built the Crucible at {}", c.origin);
    }

    /**
     * A fortress's dressing: buttresses of Fold stone down the side walls, from the ground to the roof; glowing slits of
     * magma in the walls between them; and a glowing band across the front, broken by the door.
     */
    private static void dress(Canvas c, BlockState bricks, BlockState stone) {
        BlockState magma = Blocks.MAGMA_BLOCK.defaultBlockState();
        for (int side = -1; side <= 1; side += 2) {
            int wall = side * HALF_WIDTH, out = side * (HALF_WIDTH + 1);
            for (int z = 2; z <= DEPTH - 2; z += 6) {
                for (int y = HEIGHT; y >= 0; y--) c.set(out, y, z, stone);
                for (int y = -1; y >= -16 && !c.get(out, y, z).isSolidRender(); y--) c.set(out, y, z, stone);
                c.set(out, HEIGHT + 1, z, bricks);
            }
            for (int z = 5; z <= DEPTH - 5; z += 6) c.fill(wall, 4, z, wall, 6, z, magma);
        }
        c.fill(-HALF_WIDTH, 7, 0, -DOOR_HALF - 2, 7, 0, magma);
        c.fill(DOOR_HALF + 2, 7, 0, HALF_WIDTH, 7, 0, magma);
    }

    /** The smelting line: the manager, its chests and furnaces, and the SFM cable down the wall joining them. */
    private static void smeltingLine(Canvas c, List<BlockPos> wake) {
        BlockState manager = Canvas.modBlock("sfm:manager");
        BlockState cable = Canvas.modBlock("sfm:cable");
        if (manager == null || cable == null) {
            EternalBlade2.LOGGER.warn("Super Factory Manager is missing: the Crucible was built without its smelting line");
            return;
        }
        BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, c.right);
        BlockState furnace = Blocks.BLAST_FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, c.right);
        c.set(CABLE_X, 1, MANAGER_Z, manager);
        c.fill(CABLE_X, 1, MANAGER_Z + 1, CABLE_X, 1, STORE_Z, cable);
        for (int z = MANAGER_Z; z <= STORE_Z; z++) wake.add(c.pos(CABLE_X, 1, z));
        c.set(LINE_X, 1, INTAKE_Z, chest);
        c.set(LINE_X, 1, FUEL_Z, chest);
        c.set(LINE_X, 1, STORE_Z, chest);
        for (int z : FURNACE_Z) c.set(LINE_X, 1, z, furnace);
        // Something to smelt and something to burn, to show the line working (drafts).
        if (c.level.getBlockEntity(c.pos(LINE_X, 1, INTAKE_Z)) instanceof ChestBlockEntity intake) {
            stock(intake, Map.of("minecraft:raw_iron", 64, "minecraft:raw_copper", 64, "minecraft:raw_gold", 16));
        }
        if (c.level.getBlockEntity(c.pos(LINE_X, 1, FUEL_Z)) instanceof ChestBlockEntity fuel) {
            stock(fuel, Map.of("minecraft:coal", 64));
        }
    }

    /** The labels the line's program names, at their blocks in the world. */
    public static Map<String, List<BlockPos>> labels(Canvas c) {
        Map<String, List<BlockPos>> labels = new LinkedHashMap<>();
        labels.put("intake", List.of(c.pos(LINE_X, 1, INTAKE_Z)));
        labels.put("fuel", List.of(c.pos(LINE_X, 1, FUEL_Z)));
        List<BlockPos> furnaces = new ArrayList<>();
        for (int z : FURNACE_Z) furnaces.add(c.pos(LINE_X, 1, z));
        labels.put("furnaces", furnaces);
        labels.put("store", List.of(c.pos(LINE_X, 1, STORE_Z)));
        return labels;
    }

    /** The line's program on a disk, its labels set to this Crucible's chests and furnaces; empty without SFM. */
    public static ItemStack programDisk(Canvas c) {
        return SfmDisk.of(c.level.registryAccess(), PROGRAM, labels(c));
    }

    /**
     * Iron Vault's autocrafting down the right wall, each device on a cable under the floor, joined by a run below it:
     * the same way as the Hoard's network, and like it dead until it has power.
     */
    private static void autocrafting(Canvas c, List<BlockPos> wake) {
        BlockState cable = Canvas.modBlock("ironvault:cable");
        if (cable == null || !ModList.get().isLoaded("ironvault")) return;
        String[] devices = {"power_cell", "disk_drive", "crafting_terminal", "pattern_terminal", "crafting_status_terminal",
                "pattern_provider", "autocrafter", "autocrafter"};
        int x = HALF_WIDTH - 2, z0 = 3;
        for (int i = 0; i < devices.length; i++) {
            BlockState device = Canvas.modBlock("ironvault:" + devices[i]);
            if (device == null) continue;
            int z = z0 + i * 2;
            c.set(x, 1, z, Canvas.facing(device, c.left));
            c.set(x, 0, z, cable);
            wake.add(c.pos(x, 1, z));
            wake.add(c.pos(x, 0, z));
            if (devices[i].equals("disk_drive") && c.level.getBlockEntity(c.pos(x, 1, z)) instanceof dev.ironvault.block.entity.DiskDriveBlockEntity drive) {
                ItemStack disk = HoardStores.disk(c.level.getServer(), Map.of());
                if (!disk.isEmpty()) {
                    Container disks = drive.getDisks();
                    disks.setItem(0, disk);
                    drive.setChanged();
                }
            }
        }
        c.fill(x, -1, z0, x, -1, z0 + (devices.length - 1) * 2, cable);
        for (int z = z0; z <= z0 + (devices.length - 1) * 2; z++) wake.add(c.pos(x, -1, z));
    }

    /** A chest by the gate: blank patterns for the autocrafting, and a Flux Point to bring it power (drafts). */
    private static void supplies(Canvas c, int x, int y, int z) {
        c.set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, c.left));
        if (c.level.getBlockEntity(c.pos(x, y, z)) instanceof ChestBlockEntity chest) {
            stock(chest, Map.of("ironvault:blank_pattern", 32, "fluxnetworks:flux_point", 1));
        }
    }

    /**
     * The crucible hall: the crucible in the middle, a pool of lava in a brick rim, with the Lord in it; magma channels
     * from each feed valve to it; two smokestacks rising over it from the roof, their mouths glowing.
     */
    private static void crucibleHall(Canvas c, BlockState bricks) {
        int cz = LORD_SPAWN;
        for (int x = -4; x <= 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) {
                boolean rim = Math.abs(x) == 4 || Math.abs(z - cz) == 4;
                if (rim) {
                    c.fill(x, 1, z, x, 2, z, bricks);
                } else {
                    c.set(x, 0, z, Blocks.LAVA.defaultBlockState());
                    c.set(x, 1, z, Blocks.LAVA.defaultBlockState());
                }
            }
        }
        for (int[] valve : VALVES) {
            int side = Integer.signum(valve[0]);
            c.set(valve[0], valve[1], valve[2], ModBlocks.FEED_VALVE.get().defaultBlockState()
                    .setValue(FeedValveBlock.FACING, side < 0 ? c.right : c.left).setValue(FeedValveBlock.OPEN, true));
            // Its channel: out from the wall, then along to the crucible's rim.
            for (int x = side * (HALF_WIDTH - 1); Math.abs(x) >= 5; x -= side) c.set(x, 0, valve[2], Blocks.MAGMA_BLOCK.defaultBlockState());
            int toward = Integer.signum(cz - valve[2]);
            for (int z = valve[2]; Math.abs(z - cz) > 4; z += toward) c.set(side * 5, 0, z, Blocks.MAGMA_BLOCK.defaultBlockState());
        }
        // The smokestacks: hollow, a signal fire smoking at the foot of each (on hay, which keeps it a signal fire),
        // their mouths ringed with magma.
        for (int side = -1; side <= 1; side += 2) {
            int sx = side * 6;
            for (int y = HEIGHT + 2; y <= STACK_TOP; y++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx != 0 || dz != 0) c.set(sx + dx, y, cz + dz, y >= STACK_TOP - 1 ? Blocks.MAGMA_BLOCK.defaultBlockState() : bricks);
                    }
                }
            }
            c.set(sx, HEIGHT + 2, cz, Blocks.HAY_BLOCK.defaultBlockState());
            c.set(sx, HEIGHT + 3, cz, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        }
        for (int z = WORKS_BACK + 5; z < DEPTH - 2; z += 6) {
            for (int x : new int[] {-10, 10}) lantern(c, x, z, HEIGHT - 4);
        }
    }

    private static void stock(Container chest, Map<String, Integer> contents) {
        int slot = 0;
        for (Map.Entry<String, Integer> entry : new java.util.TreeMap<>(contents).entrySet()) {
            Identifier key = Identifier.parse(entry.getKey());
            if (!BuiltInRegistries.ITEM.containsKey(key) || slot >= chest.getContainerSize()) continue;
            ItemStack stock = new ItemStack(BuiltInRegistries.ITEM.getValue(key));
            for (int left = entry.getValue(); left > 0 && slot < chest.getContainerSize(); slot++) {
                int count = Math.min(left, stock.getMaxStackSize());
                chest.setItem(slot, stock.copyWithCount(count));
                left -= count;
            }
        }
        if (chest instanceof BlockEntity entity) entity.setChanged();
    }

    /** A lantern hung on a chain from the roof, at height {@code y}. */
    private static void lantern(Canvas c, int x, int z, int y) {
        for (int chain = HEIGHT; chain > y; chain--) c.set(x, chain, z, Blocks.IRON_CHAIN.defaultBlockState());
        c.set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Which way the feed valve at {@code valve} faces, into the hall. */
    static Direction valveFacing(Canvas c, int[] valve) {
        return valve[0] < 0 ? c.right : c.left;
    }

    /** The Crucible inside its walls, works to crucible hall: the Crucible Lord's trial's arena, in world terms. */
    public static net.minecraft.world.phys.AABB arena(Canvas c) {
        BlockPos a = c.pos(-HALF_WIDTH, 0, 0), b = c.pos(HALF_WIDTH, HEIGHT + 1, DEPTH);
        return new net.minecraft.world.phys.AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }
}
