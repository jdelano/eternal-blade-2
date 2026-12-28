package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.compat.ironvault.HoardStores;
import dev.eternalblade2.registry.ModBlocks;
import dev.eternalblade2.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.advancements.criterion.ItemPredicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.LockCode;
import net.minecraft.world.item.Items;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

/**
 * The Hoard, the second fortress (DESIGN.md, "The nine fortresses"): Entropy's stores, a warehouse in the Blight raised
 * on a plinth over the marsh, its floor just above the highest ground under it. Laid out on a {@link Canvas}, the gate
 * at local z 0, up a flight of steps:
 *
 * <ul>
 *   <li>The front office, with the requisition chest: a Flux Plug and a Flux Point, to bring the Stokehold's power
 *       here.</li>
 *   <li>The vault hall, its walls racked with barrels, and against its back wall an Iron Vault network: four drives
 *       full of salvage ({@link HoardStores}), a terminal and a power cell, cabled together under the floor. It's dead
 *       until it has power.</li>
 *   <li>The counting room behind, the Quartermaster's ({@link Quartermaster}) and its arena, with its strongbox, locked to
 *       the key it drops, and its two ledger stands, the banks of its trial.</li>
 * </ul>
 *
 * <p>Walls of Fold brick, which can't be broken; the network, racks and chest are the player's.
 */
public final class Hoard {
    public static final int HALF_WIDTH = 15;
    public static final int DEPTH = 48;
    /** Where the Quartermaster wakes: in its counting room, before its desk. */
    public static final int QUARTERMASTER_SPAWN = 38;
    /** The most steps down from the gate to the marsh. */
    public static final int MAX_STEPS = 16;
    private static final int OFFICE_BACK = 7, HALL_BACK = 28, HEIGHT = 10;
    private static final int NETWORK_ROW = HALL_BACK - 1;
    /** The doors: wide and high enough for the Quartermaster, and for carts of stores. */
    private static final int DOOR_HALF = 2, DOOR_HEIGHT = 5;
    /** The strongbox's stock (drafts): more of Iron Vault and Flux Networks, to grow the network and carry power further. */
    private static final List<Map.Entry<String, Integer>> STRONGBOX = List.of(
            Map.entry("ironvault:crafting_terminal", 1), Map.entry("ironvault:iron_storage_disk", 2),
            Map.entry("fluxnetworks:flux_plug", 1), Map.entry("fluxnetworks:flux_point", 2), Map.entry("fluxnetworks:flux_dust", 32));

    private Hoard() {}

    public static void build(Canvas c) {
        BlockState bricks = ModBlocks.FOLD_BRICKS.get().defaultBlockState();
        BlockState stone = ModBlocks.FOLD_STONE.get().defaultBlockState();
        BlockState tiles = ModBlocks.FOLD_TILES.get().defaultBlockState();

        // The plinth: Fold stone down to the marsh, and clear air above it.
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                for (int y = -1; y >= -16 && !c.get(x, y, z).isSolidRender(); y--) c.set(x, y, z, stone);
                for (int y = 1; y <= HEIGHT + 4; y++) c.air(x, y, z);
            }
        }
        // Steps down from the gate until they meet the marsh.
        for (int step = 1; step <= MAX_STEPS; step++) {
            boolean grounded = c.get(0, -step, -step).isSolidRender();
            for (int x = -2; x <= 2; x++) {
                c.set(x, 1 - step, -step, stone);
                for (int y = -step; y >= -16 && !c.get(x, y, -step).isSolidRender(); y--) c.set(x, y, -step, stone);
                for (int y = 2 - step; y <= DOOR_HEIGHT + 1; y++) c.air(x, y, -step);
            }
            if (grounded) break;
        }

        // The shell: walls, roof, floor; the office's wall and the hall's, each with a door; the gate.
        c.room(-HALF_WIDTH, 0, 0, HALF_WIDTH, HEIGHT + 1, DEPTH, bricks, stone, bricks);
        c.fill(-HALF_WIDTH, 1, OFFICE_BACK, HALF_WIDTH, HEIGHT, OFFICE_BACK, bricks);
        c.fill(-HALF_WIDTH, 1, HALL_BACK, HALF_WIDTH, HEIGHT, HALL_BACK, bricks);
        for (int z : new int[] {0, OFFICE_BACK, HALL_BACK}) c.fill(-DOOR_HALF, 1, z, DOOR_HALF, DOOR_HEIGHT, z, air());
        c.fill(-1, 0, 1, 1, 0, DEPTH - 1, tiles);
        c.fill(-HALF_WIDTH + 3, 0, OFFICE_BACK + 2, -HALF_WIDTH + 3, 0, HALL_BACK - 2, tiles);
        c.fill(HALF_WIDTH - 3, 0, OFFICE_BACK + 2, HALF_WIDTH - 3, 0, HALL_BACK - 2, tiles);

        // A fortress's dressing: merlons along the roof's edge, a squat tower at each corner, and a band of gold tiles
        // across the front.
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                boolean edge = Math.abs(x) == HALF_WIDTH || z == 0 || z == DEPTH;
                if (edge && (x + z) % 2 == 0) c.set(x, HEIGHT + 2, z, bricks);
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int z : new int[] {0, DEPTH}) {
                int cx = sx * (HALF_WIDTH - 1), cz = z == 0 ? 1 : DEPTH - 1;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int y = HEIGHT + 2; y <= HEIGHT + 5; y++) c.set(cx + dx, y, cz + dz, y == HEIGHT + 5 && (dx == 0) != (dz == 0) ? air() : bricks);
                    }
                }
            }
        }
        c.fill(-HALF_WIDTH, 6, 0, -3, 6, 0, tiles);
        c.fill(3, 6, 0, HALF_WIDTH, 6, 0, tiles);

        requisitionChest(c, -4, 1, 3);

        // Racks of barrels down both walls of the hall, with a gap every five.
        for (int side = -1; side <= 1; side += 2) {
            Direction inward = side > 0 ? c.left : c.right;
            for (int z = OFFICE_BACK + 2; z <= HALL_BACK - 3; z++) {
                if (z % 5 == 0) continue;
                for (int depth = 1; depth <= 2; depth++) {
                    for (int y = 1; y <= 4; y++) {
                        c.set(side * (HALF_WIDTH - depth), y, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, inward));
                    }
                }
            }
        }

        // Freestanding racks down the middle of the hall, two double rows each side, broken halfway along.
        for (int side = -1; side <= 1; side += 2) {
            for (int x : new int[] {4, 5, 8, 9}) {
                for (int z = OFFICE_BACK + 3; z <= HALL_BACK - 5; z++) {
                    if (z == 16 || z == 17) continue;
                    for (int y = 1; y <= 3; y++) c.set(side * x, y, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
                }
            }
        }

        // Lanterns hanging from the roof: over the hall's aisles, and in the office and the counting room.
        for (int z = OFFICE_BACK + 3; z <= HALL_BACK - 2; z += 5) {
            for (int x : new int[] {-11, -2, 2, 11}) lantern(c, x, z);
        }
        for (int x : new int[] {-8, 0, 8}) {
            lantern(c, x, OFFICE_BACK / 2);
            lantern(c, x, HALL_BACK + 5);
            lantern(c, x, DEPTH - 7);
        }

        countingRoom(c, bricks, tiles);

        network(c);
        EternalBlade2.LOGGER.info("Built the Hoard at {}", c.origin);
    }

    /**
     * The Iron Vault network against the hall's back wall: drives, a terminal and a power cell, each on a cable under
     * the floor, the cables joined by a run below it. Woken at the end, as the Stokehold's machines are, to find each
     * other.
     */
    private static void network(Canvas c) {
        BlockState drive = Canvas.modBlock("ironvault:disk_drive");
        BlockState terminal = Canvas.modBlock("ironvault:terminal");
        BlockState cell = Canvas.modBlock("ironvault:power_cell");
        BlockState cable = Canvas.modBlock("ironvault:cable");
        if (drive == null || terminal == null || cell == null || cable == null || !ModList.get().isLoaded("ironvault")) {
            EternalBlade2.LOGGER.warn("Iron Vault is missing: the Hoard was built without its network");
            return;
        }
        List<BlockPos> wake = new ArrayList<>();
        int[] drives = {-9, -8, -7, -6};
        for (int i = 0; i < drives.length; i++) {
            device(c, drives[i], Canvas.facing(drive, c.front), cable, wake);
            stock(c, drives[i], HoardStores.DISKS.get(i));
        }
        device(c, -4, Canvas.facing(terminal, c.front), cable, wake);
        device(c, 6, Canvas.facing(cell, c.front), cable, wake);
        c.fill(drives[0], -1, NETWORK_ROW, 6, -1, NETWORK_ROW, cable);
        for (int x = drives[0]; x <= 6; x++) wake.add(c.pos(x, -1, NETWORK_ROW));
        for (BlockPos pos : wake) c.level.updateNeighborsAt(pos, c.level.getBlockState(pos).getBlock());
    }

    private static void device(Canvas c, int x, BlockState state, BlockState cable, List<BlockPos> wake) {
        c.set(x, 1, NETWORK_ROW, state);
        c.set(x, 0, NETWORK_ROW, cable);
        wake.add(c.pos(x, 1, NETWORK_ROW));
        wake.add(c.pos(x, 0, NETWORK_ROW));
    }

    /** Fills a drive with one disk of stores. */
    private static void stock(Canvas c, int x, Map<String, Integer> contents) {
        BlockEntity entity = c.level.getBlockEntity(c.pos(x, 1, NETWORK_ROW));
        if (!(entity instanceof dev.ironvault.block.entity.DiskDriveBlockEntity drive)) return;
        ItemStack disk = HoardStores.disk(c.level.getServer(), contents);
        if (disk.isEmpty()) return;
        Container disks = drive.getDisks();
        disks.setItem(0, disk);
        drive.setChanged();
    }

    /**
     * The Quartermaster's counting room, its arena: clear floor, barrels racked down its sides, and at the back a dais
     * with its two ledger stands and the strongbox, locked to its key.
     */
    private static void countingRoom(Canvas c, BlockState bricks, BlockState tiles) {
        for (int side = -1; side <= 1; side += 2) {
            Direction inward = side > 0 ? c.left : c.right;
            for (int z = HALL_BACK + 2; z <= DEPTH - 2; z++) {
                if (z % 4 == 0) continue;
                for (int y = 1; y <= 4; y++) c.set(side * (HALF_WIDTH - 1), y, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, inward));
            }
        }
        int dais = DEPTH - 5;
        c.fill(-6, 1, dais, 6, 1, DEPTH - 1, bricks);
        c.fill(-5, 1, dais, 5, 1, DEPTH - 2, tiles);
        c.fill(-2, 1, dais - 1, 2, 1, dais - 1, bricks);
        placeLedgers(c);
        // The strongbox's place is the vault's (vault/Vaults), built there on the first visit.
    }

    /** The counting room's two ledger stands, on the dais, in world terms: the Quartermaster's trial's banks. */
    public static List<BlockPos> ledgers(Canvas c) {
        return List.of(c.pos(-3, 2, DEPTH - 4), c.pos(3, 2, DEPTH - 4));
    }

    /** Sets the ledger stands (again, in a Hoard built before they were the trial's, over the lecterns there were). */
    public static void placeLedgers(Canvas c) {
        for (BlockPos pos : ledgers(c)) {
            if (!c.level.getBlockState(pos).is(ModBlocks.LEDGER.get())) {
                c.level.setBlock(pos, ModBlocks.LEDGER.get().defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Where the Quartermaster's clerks come out to work: the aisles between the vault hall's racks, in world terms. */
    public static List<BlockPos> clerkSpots(Canvas c) {
        List<BlockPos> spots = new java.util.ArrayList<>();
        for (int x : new int[] {-11, -6, 6, 11}) {
            for (int z : new int[] {12, 21}) spots.add(c.pos(x, 1, z));
        }
        return spots;
    }

    /** The Hoard inside its walls, office to counting room: the Quartermaster's trial's arena, in world terms. */
    public static net.minecraft.world.phys.AABB arena(Canvas c) {
        BlockPos a = c.pos(-HALF_WIDTH, 0, 0), b = c.pos(HALF_WIDTH, HEIGHT + 2, DEPTH);
        return new net.minecraft.world.phys.AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }

    /** Where the strongbox stood, in world terms: the Hoard's vault (vault/Vaults). */
    public static BlockPos strongbox(Canvas c) {
        return c.pos(0, 2, DEPTH - 2);
    }

    /** The strongbox: a chest of the Hoard's best stock, which only the Quartermaster's key opens. No longer built. */
    private static void strongbox(Canvas c, int x, int y, int z) {
        c.set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, c.front));
        if (!(c.level.getBlockEntity(c.pos(x, y, z)) instanceof ChestBlockEntity chest)) return;
        ItemStack locked = new ItemStack(Items.CHEST);
        locked.set(DataComponents.LOCK, new LockCode(ItemPredicate.Builder.item().of(BuiltInRegistries.ITEM, ModItems.QUARTERMASTER_KEY.get()).build()));
        locked.set(DataComponents.CUSTOM_NAME, Component.translatable("container.eternalblade2.strongbox"));
        chest.applyComponentsFromItemStack(locked);
        int slot = 0;
        for (Map.Entry<String, Integer> entry : STRONGBOX) {
            Identifier key = Identifier.parse(entry.getKey());
            if (!BuiltInRegistries.ITEM.containsKey(key)) continue;
            ItemStack stock = new ItemStack(BuiltInRegistries.ITEM.getValue(key));
            for (int left = entry.getValue(); left > 0 && slot < chest.getContainerSize(); slot += 2) {
                int count = Math.min(left, stock.getMaxStackSize());
                chest.setItem(slot, stock.copyWithCount(count));
                left -= count;
            }
        }
        chest.setChanged();
    }

    /** The front office's chest: what it takes to bring the Stokehold's power here over a Flux link. */
    private static void requisitionChest(Canvas c, int x, int y, int z) {
        c.set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, c.right));
        if (!(c.level.getBlockEntity(c.pos(x, y, z)) instanceof ChestBlockEntity chest)) return;
        int slot = 0;
        for (String id : new String[] {"fluxnetworks:flux_plug", "fluxnetworks:flux_point"}) {
            Identifier key = Identifier.parse(id);
            if (BuiltInRegistries.ITEM.containsKey(key)) chest.setItem(slot++, new ItemStack(BuiltInRegistries.ITEM.getValue(key)));
        }
    }

    /** A lantern on a long chain from the roof, low enough to light the floor. */
    private static void lantern(Canvas c, int x, int z) {
        for (int y = HEIGHT; y >= HEIGHT - 3; y--) c.set(x, y, z, Blocks.IRON_CHAIN.defaultBlockState());
        c.set(x, HEIGHT - 4, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }
}
