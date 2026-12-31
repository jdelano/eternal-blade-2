package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.RotationSegment;

/**
 * Eternal Hall's stables and pens (DESIGN.md, "Home"): the Fold's eternal animals, brought home, on the lawns either
 * side of the glasshouse, reached by a door out of each side of the glazed passage and a path round the back towers.
 * On the east lawn the stables, a timber barn under a tiled roof: three stalls down one side of a lantern-lit aisle
 * under a hayloft, each with a door, a hay bale, a water trough and a hanging sign, for the Ashgrazers, the cinder
 * goats and the Glassbacks; the feed store across the aisle. On the west lawn the pens along a walk: a pond for the
 * Tideskates; an aviary of iron bars round a tree for the Stormfinches; and a moth house of glass, with flowers,
 * firefly bushes and a hive, for the Lanternmoths; both roofed with glass. The eternal animals aren't made yet, so each is stood in for by a
 * vanilla one (sheep, goats, armadillos, nautiluses, parrots, bees) until it is: each place takes its eternal animal by
 * id the moment one is registered. The wards (home/Wards) let nothing spawn on the grounds, so the animals are put in
 * by hand, each time the hall is built.
 */
public final class Stables {
    /** The barn: its walls (local x, z, inclusive), the aisle's middle, the wall's height and the roof's ridge. */
    private static final int BX0 = 29, BX1 = 43, BZ0 = 66, BZ1 = 96, AISLE = 36, EAVE = 6, RIDGE = 14;
    /** The stalls down the barn's west side: each runs nine blocks from here, its gate in the middle. */
    private static final int[] STALLS = {67, 77, 87};
    private static final int STALL_FRONT = 34;
    /** The pens: their fences (local x), each pen's run along z, and the walk past their gates. */
    private static final int PX0 = -43, PX1 = -33, WALK = -32;
    private static final int[][] PENS = {{63, 75}, {78, 88}, {91, 101}};
    /** The glazed passage's side doors (local z), and how far the paths run before turning past the back towers. */
    private static final int PASSAGE_Z = 58, TURN = 26;

    /**
     * An eternal animal: its sign's key, its id once it's made, the vanilla animal standing in for it, how many, and
     * whether its name takes two lines of a hanging sign (its keys then end .1 and .2).
     */
    private record Animal(String key, String eternal, String standIn, int count, boolean twoLines) {
        Animal(String key, String eternal, String standIn, int count) {
            this(key, eternal, standIn, count, false);
        }
    }

    private static final Animal[] BARN = {
            new Animal("ashgrazer", "eternalblade2:ashgrazer", "minecraft:sheep", 2),
            new Animal("cinder_goat", "eternalblade2:cinder_goat", "minecraft:goat", 2, true),
            new Animal("glassback", "eternalblade2:glassback", "minecraft:armadillo", 2)};
    private static final Animal TIDESKATE = new Animal("tideskate", "eternalblade2:tideskate", "minecraft:nautilus", 2);
    private static final Animal STORMFINCH = new Animal("stormfinch", "eternalblade2:stormfinch", "minecraft:parrot", 3);
    private static final Animal LANTERNMOTH = new Animal("lanternmoth", "eternalblade2:lanternmoth", "minecraft:bee", 3);

    private Stables() {}

    /** The paths, the barn and the pens (home/Hall's one pass). */
    static void build(Canvas c) {
        List<BlockPos> joins = new ArrayList<>();
        paths(c, joins);
        barn(c, joins);
        pens(c, joins);
        // Fences, panes and gates set in code don't join what was there before them: join them all at the end.
        for (BlockPos pos : joins) {
            BlockState state = c.level.getBlockState(pos);
            c.level.setBlock(pos, Block.updateFromNeighbourShapes(state, c.level, pos), Canvas.FLAGS);
        }
    }

    // ---- The way out ----

    private static void paths(Canvas c, List<BlockPos> joins) {
        BlockState path = Blocks.DIRT_PATH.defaultBlockState();
        for (int side : new int[] {1, -1}) {
            Direction out = side > 0 ? c.right : c.left;
            // A door out of the glazed passage's side.
            c.set(2 * side, 1, PASSAGE_Z, door(out, DoubleBlockHalf.LOWER));
            c.set(2 * side, 2, PASSAGE_Z, door(out, DoubleBlockHalf.UPPER));
            for (int x = 3; x <= TURN; x++) c.set(side * x, 0, PASSAGE_Z, path);
            for (int x : new int[] {8, 20}) lamp(c, joins, side * x, PASSAGE_Z - 1);
        }
        // East: round the back tower to the barn's door.
        for (int z = PASSAGE_Z; z <= 63; z++) c.set(TURN, 0, z, path);
        for (int x = TURN; x <= AISLE; x++) c.set(x, 0, 63, path);
        for (int z = 63; z < BZ0; z++) c.set(AISLE, 0, z, path);
        lamp(c, joins, TURN + 1, 64);
        lamp(c, joins, AISLE + 1, 64);
        // West: round the other to the walk past the pens' gates.
        for (int z = PASSAGE_Z; z <= 61; z++) c.set(-TURN, 0, z, path);
        for (int x = WALK; x <= -TURN; x++) c.set(x, 0, 61, path);
        for (int z = 61; z <= PENS[2][1] + 1; z++) for (int x = WALK; x <= WALK + 1; x++) c.set(x, 0, z, path);
        lamp(c, joins, -TURN - 1, 62);
        for (int z : new int[] {69, 83, 96}) lamp(c, joins, WALK + 2, z);
    }

    private static BlockState door(Direction facing, DoubleBlockHalf half) {
        return Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, facing).setValue(DoorBlock.HALF, half);
    }

    /** A lantern on a post. */
    private static void lamp(Canvas c, List<BlockPos> joins, int x, int z) {
        join(c, joins, x, 1, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
        join(c, joins, x, 2, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
        c.set(x, 3, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
    }

    private static void join(Canvas c, List<BlockPos> joins, int x, int y, int z, BlockState state) {
        c.set(x, y, z, state);
        joins.add(c.pos(x, y, z));
    }

    // ---- The stables ----

    private static void barn(Canvas c, List<BlockPos> joins) {
        BlockState plinth = Blocks.STONE_BRICKS.defaultBlockState(), planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState post = log(Direction.Axis.Y), alongZ = log(c.back.getAxis()), alongX = log(c.right.getAxis());
        BlockState tiles = Blocks.DEEPSLATE_TILES.defaultBlockState(), stairs = Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState();
        BlockState pane = Blocks.GLASS_PANE.defaultBlockState();
        for (int x = BX0; x <= BX1; x++) {
            for (int z = BZ0; z <= BZ1; z++) {
                boolean side = x == BX0 || x == BX1, end = z == BZ0 || z == BZ1;
                if (!side && !end) {
                    // The floor: grass in the stalls, trodden mud down the aisle, boards in the store; open to the rafters.
                    c.set(x, 0, z, x <= STALL_FRONT ? Blocks.GRASS_BLOCK.defaultBlockState()
                            : x <= AISLE + 1 ? Blocks.PACKED_MUD.defaultBlockState() : planks);
                    for (int y = 1; y < RIDGE; y++) c.air(x, y, z);
                    continue;
                }
                c.set(x, 0, z, plinth);
                boolean isPost = side ? Math.floorMod(z - BZ0, 5) == 0 : x == BX0 || x == BX1 || x == AISLE - 2 || x == AISLE + 2;
                boolean door = end && Math.abs(x - AISLE) <= 1;
                for (int y = 1; y < EAVE; y++) {
                    if (door && y <= 3) c.air(x, y, z);
                    else if (door && y == 4) c.set(x, y, z, alongX);
                    else if (y == 1) c.set(x, y, z, plinth);
                    else if (isPost) c.set(x, y, z, post);
                    else if (side && y == 3 && Math.floorMod(z - BZ0, 5) >= 2 && Math.floorMod(z - BZ0, 5) <= 3) join(c, joins, x, y, z, pane);
                    else c.set(x, y, z, planks);
                }
                c.set(x, EAVE, z, side ? alongZ : alongX);
            }
        }
        // The roof: tile stairs up both sides to a tiled ridge, overhanging a block all round; the gables boarded.
        for (int z = BZ0 - 1; z <= BZ1 + 1; z++) {
            for (int k = 0; k <= RIDGE - EAVE - 1; k++) {
                c.set(BX0 - 1 + k, EAVE + k, z, stairs.setValue(StairBlock.FACING, c.right));
                c.set(BX1 + 1 - k, EAVE + k, z, stairs.setValue(StairBlock.FACING, c.left));
            }
            c.set(AISLE, RIDGE, z, tiles);
        }
        for (int z : new int[] {BZ0, BZ1}) {
            for (int y = EAVE + 1; y < RIDGE; y++) {
                for (int x = BX0 + (y - EAVE); x <= BX1 - (y - EAVE); x++) {
                    boolean window = x == AISLE && (y == EAVE + 3 || y == EAVE + 4);
                    if (window) join(c, joins, x, y, z, pane);
                    else c.set(x, y, z, planks);
                }
            }
        }
        // Lanterns down the aisle on chains from a ridge beam.
        for (int z = BZ0 + 1; z < BZ1; z++) c.set(AISLE, RIDGE - 1, z, alongZ);
        for (int z = BZ0 + 3; z < BZ1; z += 6) {
            for (int y = EAVE; y < RIDGE - 1; y++) c.set(AISLE, y, z, Blocks.IRON_CHAIN.defaultBlockState());
            c.set(AISLE, EAVE - 1, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        // The stalls: two fences high along the aisle under a beam, a door into each between posts, the same between
        // stalls, and a hayloft over them, so nothing climbs or leaps out (a goat leaps several blocks).
        BlockState fence = Blocks.SPRUCE_FENCE.defaultBlockState(), hay = Blocks.HAY_BLOCK.defaultBlockState();
        for (int z = BZ0 + 1; z < BZ1; z++) {
            for (int y = 1; y <= 2; y++) join(c, joins, STALL_FRONT, y, z, fence);
            c.set(STALL_FRONT, 4, z, alongZ);
            for (int x = BX0 + 1; x < STALL_FRONT; x++) c.set(x, 4, z, planks);
        }
        for (int i = 0; i < STALLS.length; i++) {
            int z0 = STALLS[i], gate = z0 + 4;
            if (i > 0) {
                for (int x = BX0 + 1; x < STALL_FRONT; x++) for (int y = 1; y <= 2; y++) join(c, joins, x, y, z0 - 1, fence);
                for (int y = 1; y <= 3; y++) c.set(STALL_FRONT, y, z0 - 1, post);
            }
            // The door, between posts (a fence doesn't join a door).
            for (int y = 1; y <= 3; y++) for (int dz : new int[] {-1, 1}) c.set(STALL_FRONT, y, gate + dz, post);
            c.set(STALL_FRONT, 1, gate, door(c.right, DoubleBlockHalf.LOWER));
            c.set(STALL_FRONT, 2, gate, door(c.right, DoubleBlockHalf.UPPER));
            // Hay and water by the back wall, clear of the fences between stalls: from on top of either, anything could
            // step over one.
            c.set(BX0 + 1, 1, z0 + 2, hay);
            c.set(BX0 + 1, 1, z0 + 6, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
            c.set(BX0 + 2, 3, gate, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            c.set(STALL_FRONT, 3, gate, Blocks.DARK_OAK_HANGING_SIGN.defaultBlockState()
                    .setValue(CeilingHangingSignBlock.ROTATION, RotationSegment.convertToSegment(c.right)));
            write(c, c.pos(STALL_FRONT, 3, gate), BARN[i].key(), BARN[i].twoLines());
        }
        // The loft's hay.
        for (int z = BZ0 + 2; z < BZ1 - 1; z += 4) {
            c.set(BX0 + 1, 5, z, hay);
            c.set(BX0 + 2, 5, z, hay);
            c.set(BX0 + 1, 6, z, hay);
        }
        // The feed store across the aisle: hay stacked by the wall, barrels of feed, a trough.
        for (int z = BZ0 + 1; z <= BZ0 + 6; z++) {
            for (int x = BX1 - 2; x < BX1; x++) for (int y = 1; y <= (x == BX1 - 1 ? 3 : 2); y++) c.set(x, y, z, hay);
        }
        for (int z = BZ0 + 9; z <= BZ0 + 11; z++) c.set(BX1 - 1, 1, z, Canvas.facing(Blocks.BARREL.defaultBlockState(), Direction.UP));
        c.set(BX1 - 1, 2, BZ0 + 10, Canvas.facing(Blocks.BARREL.defaultBlockState(), Direction.UP));
        for (int z = BZ0 + 14; z <= BZ0 + 16; z++) c.set(BX1 - 1, 1, z, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        for (int z = BZ1 - 7; z < BZ1; z++) for (int y = 1; y <= 2; y++) c.set(BX1 - 1, y, z, hay);
    }

    private static BlockState log(Direction.Axis axis) {
        return Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    // ---- The pens ----

    private static void pens(Canvas c, List<BlockPos> joins) {
        BlockState fence = Blocks.DARK_OAK_FENCE.defaultBlockState(), post = log(Direction.Axis.Y);
        BlockState gate = Blocks.DARK_OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, c.right);
        String[] keys = {TIDESKATE.key(), STORMFINCH.key(), LANTERNMOTH.key()};
        for (int p = 0; p < PENS.length; p++) {
            int z0 = PENS[p][0], z1 = PENS[p][1], mid = (z0 + z1) / 2;
            // The pond is fenced; the cages walled with iron bars (the aviary) or glass (the moth house) and roofed with
            // glass, with a door between posts (bars and panes don't join a door).
            boolean caged = p > 0;
            int top = caged ? 4 : 1;
            BlockState wall = p == 1 ? Blocks.IRON_BARS.defaultBlockState() : p == 2 ? Blocks.GLASS_PANE.defaultBlockState() : fence;
            for (int x = PX0; x <= PX1; x++) {
                for (int z = z0; z <= z1; z++) {
                    boolean rim = x == PX0 || x == PX1 || z == z0 || z == z1;
                    boolean corner = (x == PX0 || x == PX1) && (z == z0 || z == z1);
                    for (int y = 1; y <= top + 1; y++) {
                        if (corner) {
                            c.set(x, y, z, post);
                            continue;
                        }
                        if (!rim || y > top) continue;
                        boolean way = x == PX1 && z == mid;
                        if (caged && x == PX1 && Math.abs(z - mid) == 1) c.set(x, y, z, post);
                        else if (way && caged && y <= 2) c.set(x, y, z, door(c.right, y == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
                        else join(c, joins, x, y, z, way && !caged ? gate : wall);
                    }
                    if (caged && !corner) c.set(x, top + 1, z, Blocks.GLASS.defaultBlockState());
                }
            }
            // Its sign on the corner post by the walk.
            c.set(PX1 + 1, 2, z0, Blocks.DARK_OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, c.right));
            write(c, c.pos(PX1 + 1, 2, z0), keys[p], false);
        }
        // The Tideskates' pond: three deep, sand at the bottom, a little seagrass, lily pads.
        int[] pond = PENS[0];
        for (int x = PX0 + 2; x <= PX1 - 2; x++) {
            for (int z = pond[0] + 2; z <= pond[1] - 2; z++) {
                c.set(x, -3, z, Blocks.SAND.defaultBlockState());
                for (int y = -2; y <= 0; y++) c.set(x, y, z, Blocks.WATER.defaultBlockState());
                if (Math.floorMod(x * 7 + z * 3, 11) == 0) c.set(x, -2, z, Blocks.SEAGRASS.defaultBlockState());
                if (Math.floorMod(x * 5 + z * 11, 13) == 0) c.set(x, 1, z, Blocks.LILY_PAD.defaultBlockState());
            }
        }
        // The Stormfinches' aviary: an oak to perch in.
        int ax = (PX0 + PX1) / 2, az = (PENS[1][0] + PENS[1][1]) / 2;
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                c.set(ax + dx, 3, az + dz, leaves);
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) c.set(ax + dx, 4, az + dz, leaves);
            }
        }
        for (int y = 1; y <= 3; y++) c.set(ax, y, az, Blocks.OAK_LOG.defaultBlockState());
        // The Lanternmoths' house: a hive on a stump among flowers, firefly bushes in the corners.
        int mx = ax, mz = (PENS[2][0] + PENS[2][1]) / 2;
        c.set(mx, 1, mz, Blocks.OAK_LOG.defaultBlockState());
        c.set(mx, 2, mz, Canvas.facing(Blocks.BEEHIVE.defaultBlockState(), c.right));
        BlockState[] flowers = {Blocks.POPPY.defaultBlockState(), Blocks.DANDELION.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState(),
                Blocks.ALLIUM.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState(), Blocks.AZURE_BLUET.defaultBlockState()};
        for (int x = PX0 + 1; x < PX1; x++) {
            for (int z = PENS[2][0] + 1; z < PENS[2][1]; z++) {
                boolean cornerBush = (x == PX0 + 1 || x == PX1 - 1) && (z == PENS[2][0] + 1 || z == PENS[2][1] - 1);
                if (cornerBush) c.set(x, 1, z, Blocks.FIREFLY_BUSH.defaultBlockState());
                else if (Math.floorMod(x * 3 + z * 5, 4) == 0 && (x != mx || z != mz)) c.set(x, 1, z, flowers[Math.floorMod(x + z, flowers.length)]);
            }
        }
    }

    /** A sign's name for its animal, on both its faces (over two lines, where a hanging sign is too narrow for it). */
    private static void write(Canvas c, BlockPos pos, String key, boolean twoLines) {
        if (!(c.level.getBlockEntity(pos) instanceof SignBlockEntity sign)) return;
        String name = "sign.eternalblade2." + key;
        SignText text = new SignText().setColor(DyeColor.WHITE).setHasGlowingText(true);
        text = twoLines ? text.setMessage(1, Component.translatable(name + ".1")).setMessage(2, Component.translatable(name + ".2"))
                : text.setMessage(1, Component.translatable(name));
        sign.setText(text, true);
        sign.setText(text, false);
        sign.setWaxed(true);
        sign.setChanged();
    }

    // ---- The animals ----

    /** The animals put in, once the hall is built: a pair in each stall and the pond, a flock in each cage. */
    static void run(Canvas c) {
        int stocked = 0;
        for (int i = 0; i < STALLS.length; i++) stocked += stock(c, BARN[i], BX0 + 3, 1, STALLS[i] + 4);
        int ax = (PX0 + PX1) / 2;
        stocked += stock(c, TIDESKATE, ax, -1, (PENS[0][0] + PENS[0][1]) / 2);
        stocked += stock(c, STORMFINCH, ax + 2, 1, PENS[1][0] + 2);
        stocked += stock(c, LANTERNMOTH, ax + 2, 2, PENS[2][0] + 2);
        EternalBlade2.LOGGER.info("The stables and pens stocked: {} animals", stocked);
    }

    private static int stock(Canvas c, Animal animal, int x, int y, int z) {
        Identifier eternal = Identifier.parse(animal.eternal());
        Identifier id = BuiltInRegistries.ENTITY_TYPE.containsKey(eternal) ? eternal : Identifier.parse(animal.standIn());
        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) return 0;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
        ServerLevel level = c.level;
        int made = 0;
        for (int n = 0; n < animal.count(); n++) {
            Entity entity = type.create(level, EntitySpawnReason.EVENT);
            if (entity == null) continue;
            BlockPos at = c.pos(x + (n % 2) * 2 - 1, y, z + (n / 2) * 2 - 1 + n % 2);
            entity.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
            if (entity instanceof Mob mob) {
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.EVENT, null);
                mob.setPersistenceRequired();
            }
            if (level.addFreshEntity(entity)) made++;
        }
        return made;
    }
}
