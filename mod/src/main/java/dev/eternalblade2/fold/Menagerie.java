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
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Menagerie, the sixth fortress (DESIGN.md, "The nine fortresses"): Entropy's beast-house in the Endless Gale,
 * where what still lived in the Fold was penned and studied. Laid out on a {@link Canvas}, the gate at local z 0, up a
 * flight of steps:
 *
 * <ul>
 *   <li>The lab: Hostile Neural Networks' machines, four simulation chambers down one wall and four loot fabricators
 *       down the other, each on a Mekanism cable under the floor, the cables running to a stub by the door where a Flux
 *       Point brings power; and a chest of blank data models and prediction matrices. The deep learner that trains the
 *       models the Beastmaster carries.</li>
 *   <li>The pens hall, the Beastmaster's ({@link Beastmaster}): five pens down each side behind fences, each with a
 *       gate onto the hall, a hay bale and a trough; an open floor of trampled earth down the middle, with pillars of
 *       Fold stone to dodge round; and a dais at the back.</li>
 * </ul>
 */
public final class Menagerie {
    public static final int HALF_WIDTH = 17;
    public static final int DEPTH = 54;
    public static final int HEIGHT = 12;
    public static final int MAX_STEPS = 16;
    public static final int LAB_BACK = 12;
    public static final int BEASTMASTER_SPAWN = 48;
    /** The pens' fence line, at this x and its mirror, and the z each pen runs from (six blocks deep). */
    private static final int PEN_FENCE = 9;
    private static final int[] PEN_Z = {14, 21, 28, 35, 42};
    /** The pillars down the hall, at these x and their mirror. */
    private static final int PILLAR_X = 5;
    private static final int[] PILLAR_Z = {20, 32, 44};
    private static final int DOOR_HALF = 2, DOOR_HEIGHT = 6;
    private static final int TRUNK_Z = 10, SOCKET_X = 3;
    /** The lab's chest (drafts). */
    private static final Map<String, Integer> STORES = Map.of(
            "hostilenetworks:blank_data_model", 6,
            "hostilenetworks:prediction_matrix", 32,
            "hostilenetworks:overworld_prediction", 16);

    private Menagerie() {}

    /** Each pen's gate onto the hall, and a spot inside it: what the Beastmaster opens and lets its beasts out of. */
    public record Pen(BlockPos gate, BlockPos inside) {}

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
            for (int x = -DOOR_HALF; x <= DOOR_HALF; x++) {
                c.set(x, 1 - step, -step, stone);
                for (int y = -step; y >= -16 && !c.get(x, y, -step).isSolidRender(); y--) c.set(x, y, -step, stone);
                for (int y = 2 - step; y <= DOOR_HEIGHT + 1; y++) c.air(x, y, -step);
            }
            if (grounded) break;
        }

        c.room(-HALF_WIDTH, 0, 0, HALF_WIDTH, HEIGHT + 1, DEPTH, bricks, stone, bricks);
        c.fill(-HALF_WIDTH, 1, LAB_BACK, HALF_WIDTH, HEIGHT, LAB_BACK, bricks);
        for (int z : new int[] {0, LAB_BACK}) c.fill(-DOOR_HALF, 1, z, DOOR_HALF, DOOR_HEIGHT, z, Blocks.AIR.defaultBlockState());
        c.fill(-1, 0, 1, 1, 0, LAB_BACK, tiles);
        // Merlons, buttresses down the sides, and a band of tiles across the front.
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                boolean edge = Math.abs(x) == HALF_WIDTH || z == 0 || z == DEPTH;
                if (edge && (x + z) % 2 == 0) c.set(x, HEIGHT + 2, z, bricks);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            int out = side * (HALF_WIDTH + 1);
            for (int z = 3; z <= DEPTH - 3; z += 7) {
                for (int y = HEIGHT; y >= 0; y--) c.set(out, y, z, stone);
                for (int y = -1; y >= -16 && !c.get(out, y, z).isSolidRender(); y--) c.set(out, y, z, stone);
            }
        }
        c.fill(-HALF_WIDTH, 8, 0, -DOOR_HALF - 2, 8, 0, tiles);
        c.fill(DOOR_HALF + 2, 8, 0, HALF_WIDTH, 8, 0, tiles);

        List<BlockPos> wake = new ArrayList<>();
        lab(c, wake);
        pensHall(c, stone, bricks);
        for (BlockPos pos : wake) c.level.updateNeighborsAt(pos, c.level.getBlockState(pos).getBlock());
        EternalBlade2.LOGGER.info("Built the Menagerie at {}", c.origin);
    }

    /**
     * The lab: simulation chambers down the left wall and loot fabricators down the right, each on a cable down into a
     * channel under the floor; the channels run along the walls and across by the door to a stub standing up from the
     * floor, where a Flux Point goes. A Mekanism machine placed by code would get no side configuration, but these are
     * Hostile Neural Networks' and take power from any side.
     */
    private static void lab(Canvas c, List<BlockPos> wake) {
        BlockState chamber = Canvas.modBlock("hostilenetworks:sim_chamber");
        BlockState fabricator = Canvas.modBlock("hostilenetworks:loot_fabricator");
        BlockState cable = Canvas.modBlock("mekanism:basic_universal_cable");
        if (chamber == null || fabricator == null || cable == null) {
            EternalBlade2.LOGGER.warn("Hostile Neural Networks or Mekanism is missing: the Menagerie was built without its lab");
        } else {
            int x = HALF_WIDTH - 2;
            for (int z = 2; z <= 8; z += 2) {
                machine(c, -x, z, Canvas.facing(chamber, c.right), cable, wake);
                machine(c, x, z, Canvas.facing(fabricator, c.left), cable, wake);
            }
            channel(c, -x, 2, TRUNK_Z, cable, wake);
            channel(c, x, 2, TRUNK_Z, cable, wake);
            for (int cx = -x; cx <= x; cx++) {
                c.set(cx, -1, TRUNK_Z, cable);
                wake.add(c.pos(cx, -1, TRUNK_Z));
            }
            for (int y = 0; y <= 1; y++) {
                c.set(SOCKET_X, y, TRUNK_Z, cable);
                wake.add(c.pos(SOCKET_X, y, TRUNK_Z));
            }
        }
        c.set(-4, 1, TRUNK_Z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, c.back.getOpposite()));
        if (c.level.getBlockEntity(c.pos(-4, 1, TRUNK_Z)) instanceof ChestBlockEntity chest) stock(chest, STORES);
        for (int x = -8; x <= 8; x += 8) lantern(c, x, 6, HEIGHT - 4);
    }

    private static void machine(Canvas c, int x, int z, BlockState state, BlockState cable, List<BlockPos> wake) {
        c.set(x, 1, z, state);
        c.set(x, 0, z, cable);
        wake.add(c.pos(x, 1, z));
        wake.add(c.pos(x, 0, z));
    }

    /** A cable channel under the floor along local x = {@code x}, from z1 to z2. */
    private static void channel(Canvas c, int x, int z1, int z2, BlockState cable, List<BlockPos> wake) {
        for (int z = z1; z <= z2; z++) {
            c.set(x, -1, z, cable);
            wake.add(c.pos(x, -1, z));
        }
    }

    /**
     * The pens hall: five pens down each side, an open floor of trampled earth down the middle with pillars on it, and
     * the dais at the back, hung with lanterns.
     */
    private static void pensHall(Canvas c, BlockState stone, BlockState bricks) {
        BlockState fence = Blocks.DARK_OAK_FENCE.defaultBlockState();
        // The hall's floor: coarse earth and gravel, trampled.
        for (int x = -PEN_FENCE + 1; x <= PEN_FENCE - 1; x++) {
            for (int z = LAB_BACK + 1; z < DEPTH; z++) {
                int n = Math.floorMod(x * 31 + z * 17, 7);
                c.set(x, 0, z, n < 3 ? Blocks.COARSE_DIRT.defaultBlockState() : n < 5 ? Blocks.PACKED_MUD.defaultBlockState()
                        : Blocks.GRAVEL.defaultBlockState());
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            Direction toHall = side < 0 ? c.right : c.left;
            for (int z0 : PEN_Z) {
                int zMid = z0 + 2;
                for (int z = z0; z <= z0 + 5; z++) {
                    // The fence onto the hall, its gate in the middle; the hay-strewn floor behind it.
                    if (z == zMid) {
                        c.set(side * PEN_FENCE, 1, z, Blocks.DARK_OAK_FENCE_GATE.defaultBlockState()
                                .setValue(FenceGateBlock.FACING, toHall).setValue(FenceGateBlock.OPEN, false));
                    } else {
                        c.set(side * PEN_FENCE, 1, z, fence);
                    }
                    for (int ax = PEN_FENCE + 1; ax < HALF_WIDTH; ax++) {
                        c.set(side * ax, 0, z, Math.floorMod(ax + z, 4) == 0 ? Blocks.HAY_BLOCK.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState());
                    }
                }
                // The partition at the pen's far end, a hay bale and a trough.
                for (int ax = PEN_FENCE; ax < HALF_WIDTH; ax++) c.set(side * ax, 1, z0 + 6, fence);
                c.set(side * (HALF_WIDTH - 1), 1, z0 + 1, Blocks.HAY_BLOCK.defaultBlockState());
                c.set(side * (HALF_WIDTH - 1), 1, z0 + 4, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
                lantern(c, side * 13, zMid, HEIGHT - 5);
            }
            // The first pen's near end against the lab wall is the wall itself; close the gap by the hall door.
            for (int ax = PEN_FENCE; ax < HALF_WIDTH; ax++) c.set(side * ax, 1, PEN_Z[0] - 1, fence);
        }
        // Pillars of Fold stone down the hall, floor to roof: something to dodge the Beastmaster's charge round.
        for (int side = -1; side <= 1; side += 2) {
            for (int z : PILLAR_Z) {
                for (int y = 1; y <= HEIGHT; y++) {
                    for (int d = 0; d <= 1; d++) {
                        for (int e = 0; e <= 1; e++) c.set(side * PILLAR_X + d * side, y, z + e, stone);
                    }
                }
            }
        }
        // The dais at the back, a step up, and bones and banners of the hunt.
        c.fill(-PEN_FENCE + 1, 0, DEPTH - 5, PEN_FENCE - 1, 0, DEPTH - 1, bricks);
        c.fill(-PEN_FENCE + 1, 1, DEPTH - 5, PEN_FENCE - 1, 1, DEPTH - 1, ModBlocks.FOLD_TILES.get().defaultBlockState());
        for (int x = -6; x <= 6; x += 4) c.set(x, 2, DEPTH - 1, Blocks.BONE_BLOCK.defaultBlockState());
        for (int z = LAB_BACK + 4; z < DEPTH - 4; z += 8) lantern(c, 0, z, HEIGHT - 4);
    }

    /** The pens, in world terms: each one's gate onto the hall and a spot inside it. */
    public static List<Pen> pens(Canvas c) {
        return pens(c, false);
    }

    /**
     * The pens the Beastmaster (or an echo of it) can throw open: all of them, or once the eternal animals are in
     * ({@link #stock}), only the four left empty.
     */
    public static List<Pen> pens(Canvas c, boolean stocked) {
        List<Pen> pens = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < PEN_Z.length; i++) {
                if (stocked && stockedPen(side, i) != null) continue;
                int z0 = PEN_Z[i];
                pens.add(new Pen(c.pos(side * PEN_FENCE, 1, z0 + 2), c.pos(side * (PEN_FENCE + 4), 1, z0 + 2)));
            }
        }
        return pens;
    }

    /**
     * What the pens hold once the Beastmaster has fallen: the Fold's eternal animals it kept, a pair of each (three of
     * the birds and the moths), the beasts of the field down the west side, the rest down the east. Drafts.
     */
    private record Stocked(int side, int pen, String animal, int count) {}

    private static final List<Stocked> STOCKED = List.of(
            new Stocked(-1, 0, "ashgrazer", 2), new Stocked(-1, 1, "cinder_goat", 2), new Stocked(-1, 2, "glassback", 2),
            new Stocked(1, 0, "tideskate", 2), new Stocked(1, 1, "stormfinch", 3), new Stocked(1, 2, "lanternmoth", 3));

    private static @org.jspecify.annotations.Nullable Stocked stockedPen(int side, int pen) {
        for (Stocked stocked : STOCKED) {
            if (stocked.side() == side && stocked.pen() == pen) return stocked;
        }
        return null;
    }

    /**
     * Puts the eternal animals in their pens: the Tideskates' dug out into a pool, the Stormfinches' and the
     * Lanternmoths' caged with iron bars to the roof and given a door (the moths' strewn with flowers), a sign at each
     * gate. Gives how many went in.
     */
    public static int stock(Canvas c) {
        int put = 0;
        for (Stocked stocked : STOCKED) {
            int side = stocked.side(), z0 = PEN_Z[stocked.pen()];
            switch (stocked.animal()) {
                case "tideskate" -> pool(c, side, z0);
                case "stormfinch" -> cage(c, side, z0);
                case "lanternmoth" -> {
                    cage(c, side, z0);
                    flowers(c, side, z0);
                }
                default -> {}
            }
            sign(c, side, z0, stocked.animal());
            put += release(c, stocked, side, z0);
        }
        // Bars and fences set one by one don't join the ones set before them: join them all up.
        for (Stocked stocked : STOCKED) {
            int z0 = PEN_Z[stocked.pen()];
            for (int ax = PEN_FENCE - 1; ax <= HALF_WIDTH; ax++) {
                for (int z = z0 - 1; z <= z0 + 6; z++) {
                    for (int y = 1; y <= HEIGHT; y++) {
                        BlockPos pos = c.pos(stocked.side() * ax, y, z);
                        BlockState state = c.level.getBlockState(pos);
                        BlockState joined = net.minecraft.world.level.block.Block.updateFromNeighbourShapes(state, c.level, pos);
                        if (joined != state) c.level.setBlock(pos, joined, 2);
                    }
                }
            }
        }
        return put;
    }

    /** The Tideskates' pen dug into a pool two deep, a strip of floor left inside the gate, weed on its bed. */
    private static void pool(Canvas c, int side, int z0) {
        for (int ax = PEN_FENCE + 2; ax <= HALF_WIDTH - 2; ax++) {
            for (int z = z0; z <= z0 + 5; z++) {
                c.set(side * ax, -2, z, Blocks.CLAY.defaultBlockState());
                boolean weed = Math.floorMod(ax * 5 + z * 3, 7) == 0;
                c.set(side * ax, -1, z, weed ? Blocks.SEAGRASS.defaultBlockState() : Blocks.WATER.defaultBlockState());
                c.set(side * ax, 0, z, Blocks.WATER.defaultBlockState());
            }
        }
    }

    /** A pen closed in with iron bars from its fences to the roof, and a door in place of its gate. */
    private static void cage(Canvas c, int side, int z0) {
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        for (int y = 2; y <= HEIGHT; y++) {
            for (int z = z0 - 1; z <= z0 + 6; z++) {
                if (z == z0 + 2 && y == 2) continue;
                c.set(side * PEN_FENCE, y, z, bars);
            }
            for (int ax = PEN_FENCE + 1; ax < HALF_WIDTH; ax++) {
                c.set(side * ax, y, z0 - 1, bars);
                c.set(side * ax, y, z0 + 6, bars);
            }
        }
        Direction toHall = side < 0 ? c.right : c.left;
        BlockState door = Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, toHall);
        c.set(side * PEN_FENCE, 1, z0 + 2, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        c.set(side * PEN_FENCE, 2, z0 + 2, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
    }

    /** Flowers for the moths, on the earth between the hay. */
    private static void flowers(Canvas c, int side, int z0) {
        BlockState[] kinds = {Blocks.POPPY.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState(),
                Blocks.ALLIUM.defaultBlockState(), Blocks.AZURE_BLUET.defaultBlockState()};
        for (int ax = PEN_FENCE + 2; ax < HALF_WIDTH - 1; ax++) {
            for (int z = z0; z <= z0 + 5; z++) {
                if (Math.floorMod(ax + z, 4) == 0 || Math.floorMod(ax * 3 + z * 5, 3) != 0) continue;
                c.set(side * ax, 1, z, kinds[Math.floorMod(ax * 7 + z, kinds.length)]);
            }
        }
    }

    /** A standing sign on the hall side of the pen's gate, facing the hall, naming what's in it. */
    private static void sign(Canvas c, int side, int z0, String animal) {
        Direction toHall = side < 0 ? c.right : c.left;
        BlockPos pos = c.pos(side * (PEN_FENCE - 1), 1, z0 + 1);
        c.level.setBlock(pos, Blocks.DARK_OAK_SIGN.defaultBlockState().setValue(net.minecraft.world.level.block.StandingSignBlock.ROTATION,
                net.minecraft.world.level.block.state.properties.RotationSegment.convertToSegment(toHall)), 2);
        if (!(c.level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.SignBlockEntity entity)) return;
        String name = "sign.eternalblade2." + animal;
        boolean twoLines = animal.equals("cinder_goat");
        var text = new net.minecraft.world.level.block.entity.SignText().setColor(net.minecraft.world.item.DyeColor.WHITE).setHasGlowingText(true);
        text = twoLines ? text.setMessage(1, net.minecraft.network.chat.Component.translatable(name + ".1"))
                .setMessage(2, net.minecraft.network.chat.Component.translatable(name + ".2"))
                : text.setMessage(1, net.minecraft.network.chat.Component.translatable(name));
        entity.setText(text, true);
        entity.setText(text, false);
        entity.setWaxed(true);
        entity.setChanged();
    }

    /** The pen's animals, let in: on its floor, in its pool, or on the wing in its cage. */
    private static int release(Canvas c, Stocked stocked, int side, int z0) {
        Identifier id = EternalBlade2.id(stocked.animal());
        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) return 0;
        net.minecraft.world.entity.EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
        int y = switch (stocked.animal()) {
            case "tideskate" -> -1;
            case "stormfinch", "lanternmoth" -> 3;
            default -> 1;
        };
        int made = 0;
        for (int n = 0; n < stocked.count(); n++) {
            net.minecraft.world.entity.Entity entity = type.create(c.level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
            if (entity == null) continue;
            BlockPos at = c.pos(side * (PEN_FENCE + 3 + (n % 2) * 2), y, z0 + 1 + n * 2 % 5);
            entity.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, c.level.getRandom().nextFloat() * 360.0F, 0.0F);
            if (entity instanceof net.minecraft.world.entity.Mob mob) {
                mob.finalizeSpawn(c.level, c.level.getCurrentDifficultyAt(at), net.minecraft.world.entity.EntitySpawnReason.EVENT, null);
                mob.setPersistenceRequired();
            }
            if (c.level.addFreshEntity(entity)) made++;
        }
        return made;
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
    private static void lantern(Canvas c, int x, int z, int y) {
        for (int chain = HEIGHT; chain > y; chain--) c.set(x, chain, z, Blocks.IRON_CHAIN.defaultBlockState());
        c.set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** The Menagerie inside its walls, lab to dais: the Beastmaster's trial's arena, in world terms. */
    public static net.minecraft.world.phys.AABB arena(Canvas c) {
        BlockPos a = c.pos(-HALF_WIDTH, 0, 0), b = c.pos(HALF_WIDTH, HEIGHT + 1, DEPTH);
        return new net.minecraft.world.phys.AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }
}
