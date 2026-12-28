package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModBlocks;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Waystation, the eighth fortress (DESIGN.md, "The nine fortresses"): Entropy's way-house hung in the sky of the
 * Shattered Heights, over the void, where the roads between its fortresses were kept. Nothing reaches it but flight.
 * Laid out on a {@link Canvas} at a fixed height, its gate the end of a landing pier at local z 0:
 *
 * <ul>
 *   <li>The deck, the Wayfinder's ({@link Wayfinder}): a round platform of Fold tiles ringed with brick, a low broken
 *       parapet round its rim and nothing beyond it, six way-pillars with soul lanterns on them, and its underside
 *       tapering to a point, hung with chains and lanterns. Iron chains rise from its rim into the sky.</li>
 *   <li>The station house at the back: a round tower with a pointed roof, its hub a dais where the Waystation's own
 *       waystone stands once the Wayfinder has fallen (fold/FortressSites, compat/WaystoneNetwork), and a chest of
 *       Waystones' scrolls and shards (drafts).</li>
 * </ul>
 */
public final class Waystation {
    /** How high its deck is: in the middle of the Heights' islands. */
    public static final int DECK_Y = 112;
    public static final int HALF_WIDTH = 18;
    public static final int DEPTH = 45;
    public static final int HEIGHT = 15;
    public static final int CENTER_Z = 22;
    public static final int RADIUS = 17;
    /** The station house, round, at the back. */
    private static final int HOUSE_Z = 38, HOUSE_R = 6, HOUSE_WALL = 10;
    /** Where the hub's waystone stands, local. */
    public static final int HUB_X = 0, HUB_Y = 1, HUB_Z = 38;
    private static final Map<String, Integer> STORES = Map.of(
            "waystones:warp_scroll", 6,
            "waystones:return_scroll", 4,
            "waystones:blank_scroll", 8,
            "waystones:dormant_shard", 4);

    private Waystation() {}

    public static void build(Canvas c) {
        BlockState bricks = ModBlocks.FOLD_BRICKS.get().defaultBlockState();
        BlockState stone = ModBlocks.FOLD_STONE.get().defaultBlockState();
        BlockState tiles = ModBlocks.FOLD_TILES.get().defaultBlockState();
        // Clear the sky it hangs in, islands and all.
        for (int x = -HALF_WIDTH - 2; x <= HALF_WIDTH + 2; x++) {
            for (int z = -2; z <= DEPTH + 2; z++) {
                for (int y = -9; y <= HEIGHT + 12; y++) c.air(x, y, z);
            }
        }
        deck(c, bricks, stone, tiles);
        house(c, bricks, stone, tiles);
        EternalBlade2.LOGGER.info("Built the Waystation at {}", c.origin);
    }

    private static double dist(int x, int z, int cz) {
        return Math.sqrt(x * x + (double) (z - cz) * (z - cz));
    }

    private static void deck(Canvas c, BlockState bricks, BlockState stone, BlockState tiles) {
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = CENTER_Z - RADIUS; z <= CENTER_Z + RADIUS; z++) {
                double d = dist(x, z, CENTER_Z);
                if (d > RADIUS + 0.4) continue;
                int ring = (int) Math.round(d);
                c.set(x, 0, z, ring == 6 || ring == 12 || d > RADIUS - 0.6 ? bricks : tiles);
                c.set(x, -1, z, stone);
                // The underside, tapering to a point.
                for (int depth = 2; depth <= 7; depth++) {
                    if (d <= RADIUS - (depth - 1) * 2.9) c.set(x, -depth, z, stone);
                }
                // A low parapet round the rim, broken here and there, open at the pier.
                if (d > RADIUS - 0.6) {
                    double angle = Math.toDegrees(Math.atan2(x, -(z - CENTER_Z)));
                    boolean pier = Math.abs(x) <= 2 && z < CENTER_Z;
                    if (!pier && Math.floorMod((int) Math.round(angle), 45) > 6) c.set(x, 1, z, bricks);
                }
            }
        }
        // The landing pier out to the gate, lanterns on posts at its end.
        for (int x = -2; x <= 2; x++) {
            for (int z = 0; z < CENTER_Z - RADIUS + 1; z++) {
                c.set(x, 0, z, Math.abs(x) == 2 ? bricks : tiles);
                c.set(x, -1, z, stone);
            }
        }
        for (int x : new int[] {-2, 2}) {
            c.set(x, 1, 0, bricks);
            c.set(x, 2, 0, Blocks.SOUL_LANTERN.defaultBlockState());
        }
        // Six way-pillars, soul lanterns burning on them.
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(30 + 60 * i);
            int x = (int) Math.round(Math.sin(a) * 12), z = CENTER_Z - (int) Math.round(Math.cos(a) * 12);
            for (int y = 1; y <= 4; y++) c.set(x, y, z, stone);
            c.set(x, 5, z, Blocks.SOUL_LANTERN.defaultBlockState());
        }
        // Chains rising from the rim into the sky, and hanging from the underside with lanterns at their ends.
        for (int i = 0; i < 4; i++) {
            double a = Math.toRadians(45 + 90 * i);
            int x = (int) Math.round(Math.sin(a) * (RADIUS - 2)), z = CENTER_Z - (int) Math.round(Math.cos(a) * (RADIUS - 2));
            for (int y = 1; y <= 26; y++) c.set(x, y, z, Blocks.IRON_CHAIN.defaultBlockState());
            int hx = (int) Math.round(Math.sin(a) * 7), hz = CENTER_Z - (int) Math.round(Math.cos(a) * 7);
            int bottom = lowest(c, hx, hz);
            for (int y = bottom - 1; y > bottom - 6; y--) c.set(hx, y, hz, Blocks.IRON_CHAIN.defaultBlockState());
            c.set(hx, bottom - 6, hz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        placeWards(c);
        int tip = lowest(c, 0, CENTER_Z);
        for (int y = tip - 1; y > tip - 4; y--) c.set(0, y, CENTER_Z, Blocks.IRON_CHAIN.defaultBlockState());
        c.set(0, tip - 4, CENTER_Z, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** The lowest block of the underside under local (x, z). */
    private static int lowest(Canvas c, int x, int z) {
        int y = 0;
        while (y > -8 && !c.get(x, y - 1, z).isAir()) y--;
        return y;
    }

    private static void house(Canvas c, BlockState bricks, BlockState stone, BlockState tiles) {
        for (int x = -HOUSE_R - 1; x <= HOUSE_R + 1; x++) {
            for (int z = HOUSE_Z - HOUSE_R - 1; z <= HOUSE_Z + HOUSE_R + 1; z++) {
                double d = dist(x, z, HOUSE_Z);
                if (d > HOUSE_R + 0.4) continue;
                c.set(x, 0, z, d < 1.6 ? bricks : tiles);
                for (int y = -1; y >= -4; y--) {
                    if (d <= HOUSE_R - (-y - 1) * 1.6 && c.get(x, y, z).isAir()) c.set(x, y, z, stone);
                }
                boolean wall = d > HOUSE_R - 1.0;
                for (int y = 1; y <= HOUSE_WALL; y++) c.set(x, y, z, wall ? (y == 7 ? tiles : bricks) : Blocks.AIR.defaultBlockState());
                // The pointed roof.
                for (int y = HOUSE_WALL + 1; y <= HOUSE_WALL + 6; y++) {
                    double r = HOUSE_R - (y - HOUSE_WALL) * 1.1;
                    if (d <= r) c.set(x, y, z, d > r - 1.2 ? bricks : Blocks.AIR.defaultBlockState());
                }
            }
        }
        c.set(0, HOUSE_WALL + 7, HOUSE_Z, Blocks.SOUL_LANTERN.defaultBlockState());
        // The door onto the deck, and windows.
        int doorZ = HOUSE_Z - HOUSE_R;
        for (int x = -1; x <= 1; x++) {
            for (int y = 1; y <= 3; y++) {
                c.air(x, y, doorZ);
                c.air(x, y, doorZ + 1);
            }
        }
        for (int[] w : new int[][] {{-HOUSE_R, HOUSE_Z}, {HOUSE_R, HOUSE_Z}, {0, HOUSE_Z + HOUSE_R}}) {
            for (int y = 4; y <= 5; y++) c.set(w[0], y, w[1], Blocks.GLASS_PANE.defaultBlockState());
        }
        // The hub: a dais where the waystone will stand, the chest, lanterns.
        for (int x = -1; x <= 1; x++) {
            for (int z = HUB_Z - 1; z <= HUB_Z + 1; z++) c.set(x, 0, z, bricks);
        }
        c.set(3, 1, HOUSE_Z + 2, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, c.left));
        if (c.level.getBlockEntity(c.pos(3, 1, HOUSE_Z + 2)) instanceof ChestBlockEntity chest) stock(chest);
        for (int x : new int[] {-3, 3}) {
            for (int y = HOUSE_WALL; y > 6; y--) c.set(x, y, HOUSE_Z, Blocks.IRON_CHAIN.defaultBlockState());
            c.set(x, 6, HOUSE_Z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }

    /** The hub's waystone spot, in world terms. */
    public static BlockPos hub(Canvas c) {
        return c.pos(HUB_X, HUB_Y, HUB_Z);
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

    /** The way-pillars' wards, in world terms, rune by rune: laid on the deck before each pillar, toward the hub. */
    public static java.util.List<BlockPos> wards(Canvas c) {
        java.util.List<BlockPos> list = new java.util.ArrayList<>();
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(30 + 60 * i);
            list.add(c.pos((int) Math.round(Math.sin(a) * 9), 1, CENTER_Z - (int) Math.round(Math.cos(a) * 9)));
        }
        return list;
    }

    /** Lays the wards into the deck (again, in a Waystation built before it had them). */
    public static void placeWards(Canvas c) {
        java.util.List<BlockPos> list = wards(c);
        for (int i = 0; i < list.size(); i++) {
            if (c.level.getBlockState(list.get(i)).getBlock() instanceof dev.eternalblade2.trial.WardBlock) continue;
            c.level.setBlock(list.get(i), dev.eternalblade2.registry.ModBlocks.WARD.get().defaultBlockState()
                    .setValue(dev.eternalblade2.trial.WardBlock.KIND, dev.eternalblade2.trial.WardBlock.Kind.rune(i)), net.minecraft.world.level.block.Block.UPDATE_ALL);
        }
    }

    /** The deck and the station house, with room above and below: the Wayfinder's trial's arena, in world terms. */
    public static net.minecraft.world.phys.AABB arena(Canvas c) {
        BlockPos a = c.pos(-HALF_WIDTH, -3, 0), b = c.pos(HALF_WIDTH, HEIGHT + 2, DEPTH);
        return new net.minecraft.world.phys.AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }
}
