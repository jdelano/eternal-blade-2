package dev.eternalblade2.fold;

import net.minecraft.core.BlockPos;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModBlocks;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVinesBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * The Sealed Garden, the fifth fortress (DESIGN.md, "The nine fortresses"): Entropy's glasshouse in the Glow, where
 * the Fold's crops were grown under glass that keeps its light out. Laid out on a {@link Canvas}, the gate at local
 * z 0, up a flight of steps:
 *
 * <ul>
 *   <li>The potting room: Mystical Agriculture's infusion altar on its ring of eight pedestals, and a chest of seeds
 *       and essence.</li>
 *   <li>The glasshouse: beds of inferium farmland down both sides of a tiled aisle, watered by channels between them,
 *       walkways across them. Its walls above the brick and its roof are glass, but sealed: tinted glass, which lets no
 *       light through, so the beds lie bare (a crop can't live in the dark). It's lit only dimly, by glow shards along
 *       the aisle and soul lanterns high up. When the Gardener falls it clears, a row a second, to green glass that
 *       lets the light in ({@link #clearRow}), and each row sprouts Mystical Agriculture's crops as the light reaches
 *       it ({@link #plantRow}).</li>
 *   <li>The arbour, the Gardener's ({@link Gardener}): a great tree in a brick planter, its canopy under the roof hung
 *       with glowing berries and vines, moss and flowers round it.</li>
 * </ul>
 */
public final class Garden {
    public static final int HALF_WIDTH = 15;
    public static final int DEPTH = 50;
    public static final int HEIGHT = 9;
    public static final int MAX_STEPS = 16;
    /** The potting room's back wall, and the glasshouse's. */
    public static final int POTTING_BACK = 10, GLASS_BACK = 38;
    /** The first and last rows of the glasshouse that clear when the Gardener falls. */
    public static final int FIRST_ROW = POTTING_BACK + 1, LAST_ROW = GLASS_BACK - 1;
    public static final int GARDENER_SPAWN = 44;
    private static final int DOOR_HALF = 2, DOOR_HEIGHT = 5, WALL_TOP = 3;
    /** The water channels, at these x (and their mirror), down the glasshouse. */
    private static final int[] CHANNELS = {4, 10};
    /** What each bed grows, row after row (drafts): mostly inferium, which makes the essence the rest are made from. */
    private static final String[] CROPS = {"inferium", "inferium", "coal", "iron", "inferium", "copper", "nature", "inferium",
            "water", "dirt", "inferium", "stone", "wood", "inferium"};
    /** The potting room's chest (drafts). */
    private static final Map<String, Integer> STORES = Map.of(
            "mysticalagriculture:inferium_essence", 64,
            "mysticalagriculture:inferium_seeds", 16,
            "mysticalagriculture:prosperity_shard", 24,
            "mysticalagriculture:prosperity_seed_base", 4,
            "mysticalagriculture:mystical_fertilizer", 16,
            "minecraft:bone_meal", 32);

    private Garden() {}

    public static void build(Canvas c) {
        BlockState bricks = ModBlocks.FOLD_BRICKS.get().defaultBlockState();
        BlockState stone = ModBlocks.FOLD_STONE.get().defaultBlockState();
        BlockState tiles = ModBlocks.FOLD_TILES.get().defaultBlockState();
        BlockState sealed = Blocks.TINTED_GLASS.defaultBlockState();

        // The plinth, and clear air over it.
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                for (int y = -1; y >= -16 && !c.get(x, y, z).isSolidRender(); y--) c.set(x, y, z, stone);
                for (int y = 1; y <= HEIGHT + 8; y++) c.air(x, y, z);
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

        // The shell: brick, but the glasshouse's walls above the brick and its roof are sealed glass, between brick ribs.
        c.room(-HALF_WIDTH, 0, 0, HALF_WIDTH, HEIGHT + 1, DEPTH, bricks, stone, bricks);
        for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
            boolean rib = (z - FIRST_ROW) % 6 == 0 || z == LAST_ROW;
            if (rib) continue;
            for (int x = -HALF_WIDTH + 1; x <= HALF_WIDTH - 1; x++) {
                if (x % 6 != 0) c.set(x, HEIGHT + 1, z, sealed);
            }
            for (int side = -1; side <= 1; side += 2) c.fill(side * HALF_WIDTH, WALL_TOP + 1, z, side * HALF_WIDTH, HEIGHT, z, sealed);
        }
        for (int z : new int[] {POTTING_BACK, GLASS_BACK}) c.fill(-HALF_WIDTH, 1, z, HALF_WIDTH, HEIGHT, z, bricks);
        for (int z : new int[] {0, POTTING_BACK, GLASS_BACK}) c.fill(-DOOR_HALF, 1, z, DOOR_HALF, DOOR_HEIGHT, z, Blocks.AIR.defaultBlockState());
        c.fill(-1, 0, 1, 1, 0, DEPTH - 1, tiles);
        // Merlons, and a band of green glass across the front.
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                boolean edge = Math.abs(x) == HALF_WIDTH || z == 0 || z == DEPTH;
                if (edge && (x + z) % 2 == 0) c.set(x, HEIGHT + 2, z, bricks);
            }
        }
        c.fill(-HALF_WIDTH, 7, 0, -DOOR_HALF - 2, 7, 0, Blocks.GREEN_STAINED_GLASS.defaultBlockState());
        c.fill(DOOR_HALF + 2, 7, 0, HALF_WIDTH, 7, 0, Blocks.GREEN_STAINED_GLASS.defaultBlockState());

        pottingRoom(c);
        glasshouse(c, RandomSource.create(c.origin.asLong()));
        arbour(c, bricks);
        EternalBlade2.LOGGER.info("Built the Sealed Garden at {}", c.origin);
    }

    /** The potting room: the infusion altar on its pedestals to one side, the chest of stores to the other. */
    private static void pottingRoom(Canvas c) {
        BlockState altar = Canvas.modBlock("mysticalagriculture:infusion_altar");
        BlockState pedestal = Canvas.modBlock("mysticalagriculture:infusion_pedestal");
        int ax = -8, az = 5;
        if (altar != null && pedestal != null) {
            c.set(ax, 1, az, altar);
            int[][] ring = {{3, 0}, {0, 3}, {-3, 0}, {0, -3}, {2, 2}, {2, -2}, {-2, 2}, {-2, -2}};
            for (int[] p : ring) c.set(ax + p[0], 1, az + p[1], pedestal);
        } else {
            EternalBlade2.LOGGER.warn("Mystical Agriculture is missing: the Sealed Garden was built without its altar and crops");
        }
        placeLamp(c);
        c.set(8, 1, 3, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, c.left));
        if (c.level.getBlockEntity(c.pos(8, 1, 3)) instanceof ChestBlockEntity chest) stock(chest, STORES);
        // Potted plants and composters along the right wall.
        for (int z = 5; z <= 8; z++) {
            c.set(HALF_WIDTH - 1, 1, z, z % 2 == 0 ? Blocks.COMPOSTER.defaultBlockState() : Blocks.BARREL.defaultBlockState());
            c.set(HALF_WIDTH - 1, 2, z, z % 2 == 0 ? Blocks.POTTED_AZALEA.defaultBlockState() : Blocks.POTTED_FERN.defaultBlockState());
        }
        for (int x = -6; x <= 6; x += 6) lantern(c, x, 5, Blocks.LANTERN, HEIGHT - 3);
    }

    /** Inferium farmland, wet; vanilla farmland if Mystical Agriculture is missing. */
    private static BlockState farmland() {
        BlockState farmland = Canvas.modBlock("mysticalagriculture:inferium_farmland");
        if (farmland == null) farmland = Blocks.FARMLAND.defaultBlockState();
        Property<?> moisture = farmland.getBlock().getStateDefinition().getProperty("moisture");
        return moisture instanceof IntegerProperty wet ? farmland.setValue(wet, 7) : farmland;
    }

    /** Whether local x is in a bed (not the aisle or a channel), and z in a bed row (not a walkway). */
    private static boolean bed(int x, int z) {
        int ax = Math.abs(x);
        if (ax < 2 || ax > HALF_WIDTH - 2 || z <= FIRST_ROW || z >= LAST_ROW || (z - FIRST_ROW) % 6 == 0) return false;
        for (int ch : CHANNELS) {
            if (ax == ch) return false;
        }
        return true;
    }

    /**
     * The glasshouse's beds: inferium farmland down both sides of the aisle, a channel of water every few blocks, all
     * bare. Dim lights: glow shards along the aisle, soul lanterns up high.
     */
    private static void glasshouse(Canvas c, RandomSource random) {
        BlockState farmland = farmland();
        BlockState water = Blocks.WATER.defaultBlockState();
        for (int z = FIRST_ROW + 1; z <= LAST_ROW - 1; z++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int ax = 2; ax <= HALF_WIDTH - 2; ax++) {
                    int x = side * ax;
                    boolean channel = false;
                    for (int ch : CHANNELS) channel |= ax == ch;
                    c.set(x, 0, z, channel ? water : farmland);
                }
            }
            if ((z - FIRST_ROW) % 4 == 2) {
                c.set(-2, 1, z, ModBlocks.GLOW_SHARD.get().defaultBlockState());
                c.set(2, 1, z, ModBlocks.GLOW_SHARD.get().defaultBlockState());
            }
        }
        // Walkways across the beds by each rib, so a player needn't trample the crops.
        for (int z = FIRST_ROW; z <= LAST_ROW; z += 6) c.fill(-HALF_WIDTH + 1, 0, z, HALF_WIDTH - 1, 0, z, ModBlocks.FOLD_TILES.get().defaultBlockState());
        for (int z = FIRST_ROW + 3; z <= LAST_ROW; z += 6) {
            for (int x = -9; x <= 9; x += 9) lantern(c, x, z, Blocks.SOUL_LANTERN, HEIGHT - 1);
        }
    }

    /**
     * Sprouts the beds in row {@code z}, once the light reaches them: its kind of crop on each, young, the farmland
     * under it put back where the fight trampled it to dirt, and any briar there cleared.
     */
    public static void plantRow(Canvas c, int z, RandomSource random) {
        if (z <= FIRST_ROW || z >= LAST_ROW || (z - FIRST_ROW) % 6 == 0) return;
        BlockState plant = Canvas.modBlock("mysticalagriculture:" + CROPS[(z - FIRST_ROW - 1) % CROPS.length] + "_crop");
        if (plant == null) return;
        BlockState farmland = farmland();
        for (int x = -HALF_WIDTH + 2; x <= HALF_WIDTH - 2; x++) {
            if (!bed(x, z)) continue;
            BlockState ground = c.get(x, 0, z), above = c.get(x, 1, z);
            if (ground.is(Blocks.DIRT) || ground.is(Blocks.FARMLAND) || ground.is(farmland.getBlock())) {
                c.level.setBlock(c.pos(x, 0, z), farmland, Block.UPDATE_CLIENTS);
            } else {
                continue;
            }
            if (above.isAir() || above.is(ModBlocks.THORNBRIAR.get())) c.level.setBlock(c.pos(x, 1, z), aged(plant, random), Block.UPDATE_ALL);
        }
    }

    /** A crop at a random young age. */
    private static BlockState aged(BlockState crop, RandomSource random) {
        Property<?> age = crop.getBlock().getStateDefinition().getProperty("age");
        if (!(age instanceof IntegerProperty ages)) return crop;
        return crop.setValue(ages, random.nextInt(4));
    }

    /**
     * The arbour: a brick planter of moss and rooted earth, a great tree in it, a canopy of flowering azalea under the
     * roof hung with glowing berries and vines; flowers round the walls.
     */
    private static void arbour(Canvas c, BlockState bricks) {
        int cz = GARDENER_SPAWN;
        for (int x = -4; x <= 4; x++) {
            for (int z = cz - 3; z <= cz + 3; z++) {
                boolean rim = Math.abs(x) == 4 || Math.abs(z - cz) == 3;
                c.set(x, 0, z, rim ? bricks : Blocks.MOSS_BLOCK.defaultBlockState());
                if (!rim && (x + z) % 3 == 0) c.set(x, 1, z, Blocks.MOSS_CARPET.defaultBlockState());
            }
        }
        // Leave the planter's front open: the Gardener comes out of it.
        c.set(0, 0, cz - 3, Blocks.MOSS_BLOCK.defaultBlockState());
        BlockState log = Blocks.DARK_OAK_LOG.defaultBlockState();
        for (int y = 0; y <= HEIGHT - 2; y++) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) c.set(dx, y + 1, cz + 1 + dz, log);
            }
        }
        BlockState leaves = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = -7; x <= 8; x++) {
            for (int z = cz - 5; z <= cz + 6; z++) {
                double d = Math.hypot(x - 0.5, z - cz - 1.5);
                for (int y = HEIGHT - 2; y <= HEIGHT; y++) {
                    if (d < 7.5 - (HEIGHT - y) * 1.5 && c.get(x, y, z).isAir()) c.set(x, y, z, leaves);
                }
            }
        }
        // Glowing berries hanging from the canopy's underside.
        for (int x = -7; x <= 8; x++) {
            for (int z = cz - 5; z <= cz + 6; z++) {
                if (Math.floorMod(x * 7 + z * 3, 5) != 0) continue;
                for (int y = HEIGHT - 2; y <= HEIGHT; y++) {
                    if (!c.get(x, y, z).is(Blocks.FLOWERING_AZALEA_LEAVES)) continue;
                    if (c.get(x, y - 1, z).isAir()) c.set(x, y - 1, z, Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVinesBlock.BERRIES, true));
                    break;
                }
            }
        }
        for (int z = GLASS_BACK + 2; z < DEPTH; z += 3) {
            for (int side = -1; side <= 1; side += 2) {
                c.set(side * (HALF_WIDTH - 1), 1, z, Blocks.FLOWERING_AZALEA.defaultBlockState());
                c.set(side * (HALF_WIDTH - 1), 2, z + 1, Blocks.VINE.defaultBlockState().setValue(side < 0 ? VineBlock.WEST : VineBlock.EAST, true));
            }
        }
        for (int x = -10; x <= 10; x += 20) lantern(c, x, cz, Blocks.LANTERN, HEIGHT - 3);
    }

    /**
     * Clears the glasshouse's sealed glass in row {@code z} to green glass, letting the light in; false once there's
     * none left in that row.
     */
    public static boolean clearRow(Canvas c, int z) {
        boolean any = false;
        BlockState clear = Blocks.GREEN_STAINED_GLASS.defaultBlockState();
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int y = WALL_TOP + 1; y <= HEIGHT + 1; y++) {
                if (c.get(x, y, z).is(Blocks.TINTED_GLASS)) {
                    c.level.setBlock(c.pos(x, y, z), clear, Block.UPDATE_ALL);
                    any = true;
                }
            }
        }
        return any;
    }

    private static void stock(Container chest, Map<String, Integer> contents) {
        int slot = 0;
        for (Map.Entry<String, Integer> entry : new TreeMap<>(contents).entrySet()) {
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
    private static void lantern(Canvas c, int x, int z, Block lantern, int y) {
        for (int chain = HEIGHT; chain > y; chain--) c.set(x, chain, z, Blocks.IRON_CHAIN.defaultBlockState());
        c.set(x, y, z, lantern.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** The sun lamp's pedestal, beside the infusion altar, in world terms: the burden of the Gardener's trial. */
    public static BlockPos lampPedestal(Canvas c) {
        return c.pos(-8, 1, POTTING_BACK - 1);
    }

    /** Sets the sun lamp on its pedestal (again, in a Garden built before it had one). */
    public static void placeLamp(Canvas c) {
        BlockPos at = lampPedestal(c);
        if (!c.level.getBlockState(at).is(dev.eternalblade2.registry.ModBlocks.PEDESTAL.get())) {
            c.level.setBlock(at, dev.eternalblade2.registry.ModBlocks.PEDESTAL.get().defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_ALL);
        }
    }

    /** The Garden inside its walls, potting room to arbour: the Gardener's trial's arena, in world terms. */
    public static net.minecraft.world.phys.AABB arena(Canvas c) {
        BlockPos a = c.pos(-HALF_WIDTH, 0, 0), b = c.pos(HALF_WIDTH, HEIGHT + 2, DEPTH);
        return new net.minecraft.world.phys.AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }
}
