package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The Drowned Foundry, the third fortress (DESIGN.md, "The nine fortresses"): Entropy's ore works on the floor of the
 * Static Sea, flooded, its chimney rising out of the still water as the way to find it. Laid out on a {@link Canvas},
 * the gate at local z 0:
 *
 * <ul>
 *   <li>The gate, hung with a tide veil ({@link TideVeilBlock}) that lets players through but holds the sea back.</li>
 *   <li>The sluice, with the ore bins: chests of raw ore to process (drafts).</li>
 *   <li>The ore hall: Mekanism's Enrichment Chambers and Energized Smelters down its walls, a Crusher and a
 *       Metallurgic Infuser, cold, cabled under the floor to a cable stub by the door, where a Flux Point brings the
 *       Stokehold's power; and at the back, on its own cable, the Remaker ({@link RemakerBlockEntity}).</li>
 *   <li>The forge hall, the Drowned Smith's ({@link DrownedSmith}): its great forge with the anvil beside it, quench
 *       troughs, and vents in the floor that drag the water down.</li>
 * </ul>
 *
 * <p>All of it is built underwater, the halls full of the sea; when the Smith falls the Foundry drains
 * ({@link FortressSites}), and the veil keeps it dry.
 */
public final class Foundry {
    public static final int HALF_WIDTH = 16;
    public static final int DEPTH = 46;
    public static final int HEIGHT = 12;
    public static final int SMITH_SPAWN = 39;
    private static final int SLUICE_BACK = 7, HALL_BACK = 28, DOOR_HALF = 2, DOOR_HEIGHT = 5;
    private static final int[] MACHINE_ROWS = {11, 15, 19};
    private static final int SOCKET_X = 3, TRUNK_Z = 9, REMAKER_Z = 25;
    /** The ore bins' stock (drafts): raw ore for the machines to work, a head start. */
    private static final List<Map.Entry<String, Integer>> BINS = List.of(
            Map.entry("minecraft:raw_iron", 64), Map.entry("minecraft:raw_copper", 64), Map.entry("minecraft:raw_gold", 24),
            Map.entry("mekanism:raw_osmium", 48), Map.entry("mekanism:raw_tin", 32), Map.entry("mekanism:raw_lead", 24),
            Map.entry("minecraft:coal", 32), Map.entry("eternalblade2:ash", 64));

    private Foundry() {}

    public static void build(Canvas c, int seaLevel) {
        BlockState bricks = ModBlocks.FOLD_BRICKS.get().defaultBlockState();
        BlockState stone = ModBlocks.FOLD_STONE.get().defaultBlockState();
        BlockState tiles = ModBlocks.FOLD_TILES.get().defaultBlockState();
        c.flood = true;

        // The plinth, down to the sea floor, and a lit path out from the gate.
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = -6; z <= DEPTH; z++) {
                if (z < 0 && Math.abs(x) > 3) continue;
                for (int y = -1; y >= -16 && !c.get(x, y, z).isSolidRender(); y--) c.set(x, y, z, stone);
                if (z < 0) {
                    c.set(x, 0, z, Math.abs(x) <= 1 ? tiles : stone);
                    for (int y = 1; y <= DOOR_HEIGHT + 1; y++) c.air(x, y, z);
                }
            }
        }

        // The shell, full of the sea; the inner walls with their doors; the gate and its veil.
        c.room(-HALF_WIDTH, 0, 0, HALF_WIDTH, HEIGHT + 1, DEPTH, bricks, stone, bricks);
        c.fill(-HALF_WIDTH, 1, SLUICE_BACK, HALF_WIDTH, HEIGHT, SLUICE_BACK, bricks);
        c.fill(-HALF_WIDTH, 1, HALL_BACK, HALF_WIDTH, HEIGHT, HALL_BACK, bricks);
        for (int z : new int[] {SLUICE_BACK, HALL_BACK}) c.fill(-DOOR_HALF, 1, z, DOOR_HALF, DOOR_HEIGHT, z, Blocks.AIR.defaultBlockState());
        c.fill(-DOOR_HALF, 1, 0, DOOR_HALF, DOOR_HEIGHT, 0, ModBlocks.TIDE_VEIL.get().defaultBlockState());
        c.fill(-1, 0, 1, 1, 0, DEPTH - 1, tiles);

        oreBins(c);
        List<BlockPos> wake = new ArrayList<>();
        oreHall(c, wake);
        forgeHall(c, bricks, tiles, seaLevel);

        for (int z = SLUICE_BACK + 4; z < HALL_BACK; z += 6) {
            for (int x : new int[] {-8, 8}) lantern(c, x, z);
        }
        for (int z = HALL_BACK + 4; z < DEPTH - 4; z += 5) {
            for (int x : new int[] {-10, 10}) lantern(c, x, z);
        }
        for (BlockPos pos : wake) c.level.updateNeighborsAt(pos, c.level.getBlockState(pos).getBlock());
        EternalBlade2.LOGGER.info("Built the Drowned Foundry at {}", c.origin);
    }

    /** Two chests of raw ore in the sluice, against its wall, half the stock in each. */
    private static void oreBins(Canvas c) {
        BlockState state = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, c.right);
        int perBin = (BINS.size() + 1) / 2;
        for (int bin = 0; bin < 2; bin++) {
            c.set(-HALF_WIDTH + 2, 1, 2 + bin * 2, state);
            if (!(c.level.getBlockEntity(c.pos(-HALF_WIDTH + 2, 1, 2 + bin * 2)) instanceof ChestBlockEntity chest)) continue;
            for (int i = bin * perBin, slot = 0; i < Math.min(BINS.size(), (bin + 1) * perBin); i++, slot += 2) {
                Identifier key = Identifier.parse(BINS.get(i).getKey());
                if (BuiltInRegistries.ITEM.containsKey(key)) chest.setItem(slot, new ItemStack(BuiltInRegistries.ITEM.getValue(key), BINS.get(i).getValue()));
            }
        }
    }

    /**
     * The ore hall's machines, each on a cable down into a channel under the floor; the channel runs across the hall by
     * the door to a cable stub standing up from the floor, where a Flux Point goes, and up the middle to the Remaker.
     */
    private static void oreHall(Canvas c, List<BlockPos> wake) {
        BlockState cable = Canvas.modBlock("mekanism:basic_universal_cable");
        BlockState enricher = Canvas.modBlock("mekanism:enrichment_chamber");
        BlockState smelter = Canvas.modBlock("mekanism:energized_smelter");
        BlockState crusher = Canvas.modBlock("mekanism:crusher");
        BlockState infuser = Canvas.modBlock("mekanism:metallurgic_infuser");
        if (cable == null || enricher == null || smelter == null || crusher == null || infuser == null) {
            EternalBlade2.LOGGER.warn("Mekanism is missing: the Drowned Foundry was built without its ore works");
        } else {
            int x = HALF_WIDTH - 3;
            for (int z : MACHINE_ROWS) {
                machine(c, -x, z, Canvas.facing(enricher, c.right), cable, wake);
                machine(c, x, z, Canvas.facing(smelter, c.left), cable, wake);
            }
            machine(c, -x, 23, Canvas.facing(crusher, c.right), cable, wake);
            machine(c, x, 23, Canvas.facing(infuser, c.left), cable, wake);
            channel(c, -x, -1, TRUNK_Z, -x, -1, 23, cable, wake);
            channel(c, x, -1, TRUNK_Z, x, -1, 23, cable, wake);
            channel(c, -x, -1, TRUNK_Z, x, -1, TRUNK_Z, cable, wake);
            channel(c, 0, -1, TRUNK_Z, 0, -1, REMAKER_Z, cable, wake);
            channel(c, SOCKET_X, 0, TRUNK_Z, SOCKET_X, 1, TRUNK_Z, cable, wake);
        }
        BlockState remaker = ModBlocks.REMAKER.get().defaultBlockState().setValue(RemakerBlock.FACING, c.front);
        c.set(-1, 1, REMAKER_Z, ModBlocks.FOLD_TILES.get().defaultBlockState());
        c.set(1, 1, REMAKER_Z, ModBlocks.FOLD_TILES.get().defaultBlockState());
        if (cable != null) {
            machine(c, 0, REMAKER_Z, remaker, cable, wake);
        } else {
            c.set(0, 1, REMAKER_Z, remaker);
        }
    }

    /**
     * A machine on a cable. A block placed by code gets none of what its item carries, and Mekanism keeps a machine's
     * default side configuration there (without it, nothing goes in or out on any side), so the machine is given a
     * fresh stack's components, as placing it by hand would.
     */
    private static void machine(Canvas c, int x, int z, BlockState state, BlockState cable, List<BlockPos> wake) {
        c.set(x, 1, z, state);
        if (c.level.getBlockEntity(c.pos(x, 1, z)) instanceof BlockEntity entity) {
            entity.applyComponentsFromItemStack(new ItemStack(state.getBlock().asItem()));
            entity.setChanged();
        }
        c.set(x, 0, z, cable);
        wake.add(c.pos(x, 1, z));
        wake.add(c.pos(x, 0, z));
    }

    private static void channel(Canvas c, int x1, int y1, int z1, int x2, int y2, int z2, BlockState cable, List<BlockPos> wake) {
        c.fill(x1, y1, z1, x2, y2, z2, cable);
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) wake.add(c.pos(x, y, z));
            }
        }
    }

    /**
     * The forge hall: the great forge against the back wall, its mouth glowing, its chimney rising through the roof and
     * out of the sea; the anvil before it; quench troughs; vents of magma in the floor, which drag the water down.
     */
    private static void forgeHall(Canvas c, BlockState bricks, BlockState tiles, int seaLevel) {
        c.fill(-5, 1, DEPTH - 4, 5, 8, DEPTH - 1, bricks);
        c.fill(-2, 1, DEPTH - 4, 2, 3, DEPTH - 3, Blocks.AIR.defaultBlockState());
        c.fill(-2, 0, DEPTH - 4, 2, 0, DEPTH - 3, Blocks.MAGMA_BLOCK.defaultBlockState());
        c.fill(-2, 1, DEPTH - 2, 2, 3, DEPTH - 2, tiles);
        // The chimney: up through the roof, out of the sea, its mouth glowing.
        int top = seaLevel + 6 - c.origin.getY();
        c.flood = false;
        for (int y = HEIGHT + 2; y <= top; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = DEPTH - 3; z <= DEPTH - 1; z++) c.set(x, y, z, y >= top - 1 ? tiles : bricks);
            }
        }
        c.flood = true;
        // The anvil beside the forge, out of the Smith's way: it's wide, and an anvil in its path wedges it.
        c.set(-7, 1, DEPTH - 6, Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, c.right));
        for (int side = -1; side <= 1; side += 2) {
            for (int z = SMITH_SPAWN - 1; z <= SMITH_SPAWN; z++) c.set(side * 9, 1, z, Blocks.CAULDRON.defaultBlockState());
            for (int z : new int[] {HALL_BACK + 4, DEPTH - 7}) c.set(side * 6, 0, z, Blocks.MAGMA_BLOCK.defaultBlockState());
        }
    }

    /** A lantern on a chain from the roof, waterlogged while the Foundry is flooded. */
    private static void lantern(Canvas c, int x, int z) {
        for (int y = HEIGHT; y >= HEIGHT - 2; y--) c.set(x, y, z, Blocks.IRON_CHAIN.defaultBlockState());
        c.set(x, HEIGHT - 3, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /**
     * What a block in the Foundry becomes when it drains: air for the sea itself, dry for something waterlogged; null
     * if it holds no water.
     */
    public static BlockState drained(BlockState state) {
        if (state.is(Blocks.WATER) || state.is(Blocks.BUBBLE_COLUMN)) return Blocks.AIR.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED)) {
            return state.setValue(BlockStateProperties.WATERLOGGED, false);
        }
        return null;
    }

    /** The Foundry inside its walls, sluice to forge hall: the Drowned Smith's trial's arena, in world terms. */
    public static net.minecraft.world.phys.AABB arena(Canvas c) {
        BlockPos a = c.pos(-HALF_WIDTH, 0, 0), b = c.pos(HALF_WIDTH, HEIGHT + 1, DEPTH);
        return new net.minecraft.world.phys.AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }

    /** The volume inside the Foundry's walls, for draining: local x, y and z ranges. */
    public static final int INNER_HALF = HALF_WIDTH - 1, INNER_TOP = HEIGHT, INNER_DEPTH = DEPTH - 1;
}
