package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.eternalblade2.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Eternal Hall (DESIGN.md, "Home"), at the middle of home: a great house round a courtyard, symmetrical, three floors
 * and a cellar, laid out to be learned at a glance, and the great glasshouse behind it. Four ranges, each thirteen deep
 * under pitched roofs of deepslate tile (the side wings' gables showing front and back), round a courtyard garden with
 * a fountain. Local x runs to the right of the front door, z back from it, y up from the ground floor.
 * <p>
 * The rooms ({@link #ROOMS}, each named as a player walks in): the front range holds the gate room (home's gate back
 * into the Fold), the great hall and the travel hall on the ground floor, the map room over the travel hall, and four
 * bedrooms off a corridor on the top floor. The west wing is the power hall, two floors high; the east wing the lab,
 * with the armory over it. The back range holds the ore works, the kitchen and dining hall and the factory floor, then
 * the library, Ada's study and a spare room, then the long gallery the length of the top floor; the server room is the
 * operations floor of the data center under the courtyard (home/ServerRoom). A stair hall at the back of each wing
 * climbs from the cellar to the top floor. This is the house; each room's machines come in later steps (drafts, as is
 * the plan of rooms).
 */
public final class Hall {
    public static final int HALF = 32, DEPTH = 56, RANGE = 12, WING = 20, INNER = 12, STAIRS = 37;
    public static final int STOREY = 7, CELLAR = -7, TOP = 21, EAVE = 22;
    public static final int GLASS_Z0 = 60, GLASS_Z1 = 104, GLASS_HALF = 24;
    /** The grounds: levelled and cleared this far round the house and glasshouse, then sloping into the land round them. */
    public static final int SITE_X = 46, SITE_Z0 = -14, SITE_Z1 = 110, CLEAR = 48, SLOPE = 28;
    /** The corner towers' half-width, and the heights of their lookouts' floors and caps. */
    static final int TOWER = 4, LOOKOUT = 31, CAP = 36;

    private static final BlockState WALL = Blocks.QUARTZ_BRICKS.defaultBlockState();
    private static final BlockState PLINTH = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState GROUND_FLOOR = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState UPPER_FLOOR = Blocks.SPRUCE_PLANKS.defaultBlockState();
    private static final BlockState CELLAR_WALL = Blocks.WHITE_CONCRETE.defaultBlockState();
    private static final BlockState GLASS = Blocks.GLASS.defaultBlockState();
    private static final BlockState BRICK = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState HANGING = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);

    private Hall() {}

    /** A room: what it's called (room.eternalblade2.&lt;id&gt;) and the space inside it, in local blocks. */
    public record Room(String id, int x0, int x1, int y0, int y1, int z0, int z1) {
        boolean contains(int x, int y, int z) {
            return x >= x0 && x <= x1 && y >= y0 && y <= y1 && z >= z0 && z <= z1;
        }
    }

    /** Every room; the first that holds a place names it. */
    public static final List<Room> ROOMS = List.of(
            new Room("stair_hall", -31, -21, -6, 20, 38, 43), new Room("stair_hall", 21, 31, -6, 20, 38, 43),
            new Room("server_room", -31, 31, -6, -1, 45, 55), new Room("data_hall", -19, 19, -6, -2, 13, 43),
            new Room("gate_room", -31, -13, 1, 13, 1, 11), new Room("great_hall", -11, 11, 1, 13, 1, 11),
            new Room("travel_hall", 13, 31, 1, 6, 1, 11), new Room("map_room", 13, 31, 8, 13, 1, 11),
            new Room("bedroom", -31, -23, 15, 20, 1, 7), new Room("bedroom", -21, -13, 15, 20, 1, 7),
            new Room("bedroom", 13, 21, 15, 20, 1, 7), new Room("bedroom", 23, 31, 15, 20, 1, 7),
            new Room("spare_room", -11, 11, 15, 20, 1, 7), new Room("corridor", -31, 31, 15, 20, 9, 11),
            new Room("power_hall", -31, -21, 1, 13, 13, 36), new Room("spare_room", -31, -21, 15, 20, 13, 36),
            new Room("lab", 21, 31, 1, 6, 13, 36), new Room("armory", 21, 31, 8, 13, 13, 36), new Room("spare_room", 21, 31, 15, 20, 13, 36),
            new Room("ore_works", -31, -13, 1, 6, 45, 55), new Room("dining_hall", -11, 11, 1, 6, 45, 55), new Room("factory_floor", 13, 31, 1, 6, 45, 55),
            new Room("library", -31, -13, 8, 13, 45, 55), new Room("study", -11, 11, 8, 13, 45, 55), new Room("spare_room", 13, 31, 8, 13, 45, 55),
            new Room("long_gallery", -31, 31, 15, 20, 45, 55),
            // The front towers' lookouts: the right one's (home/Wards).
            new Room("ward_room", HALF - TOWER + 1, HALF + TOWER - 1, LOOKOUT, CAP - 2, -TOWER + 1, TOWER - 1),
            // The front left tower's (home/Observatory).
            new Room("observatory", -HALF - TOWER + 1, -HALF + TOWER - 1, LOOKOUT, CAP - 2, -TOWER + 1, TOWER - 1),
            // Out on the lawns beside the glasshouse (home/Stables).
            new Room("stables", 30, 42, 1, 5, 67, 95), new Room("pens", -43, -30, 1, 4, 61, 102),
            new Room("courtyard", -19, 19, 1, 24, 13, 43),
            new Room("glasshouse", -23, 23, 1, 20, GLASS_Z0 + 1, GLASS_Z1 - 1));

    /** The room at a local place, or null outside them all. */
    public static Room roomAt(int x, int y, int z) {
        for (Room room : ROOMS) if (room.contains(x, y, z)) return room;
        return null;
    }

    /** Where a player comes home: in the gate room, a few steps in front of the gate, facing into the house. */
    public static BlockPos arrival(Canvas c) {
        return c.pos(-26, 1, 6);
    }

    /** Facing into the house, as a respawn point can hold it (-180 to 180). */
    public static float arrivalYaw(Canvas c) {
        return Mth.wrapDegrees(c.right.toYRot());
    }

    public static void build(Canvas c) {
        long start = System.nanoTime();
        site(c);
        cellar(c);
        shell(c);
        doors(c);
        stairs(c, -1);
        stairs(c, 1);
        roofs(c);
        towers(c);
        portico(c);
        chimneys(c);
        courtyard(c);
        greatHall(c);
        gateRoom(c);
        glasshouse(c);
        PowerHall.build(c);
        ServerRoom.build(c);
        Glasshouse.build(c);
        OreWorks.build(c);
        FactoryFloor.build(c);
        Lab.build(c);
        Armory.build(c);
        TravelHall.build(c);
        Wards.build(c);
        Observatory.build(c);
        Stables.build(c);
        Trophies.build(c);
        Study.build(c);
        Furnishings.build(c);
        lights(c);
        EternalBlade2.LOGGER.info("Built Eternal Hall at {} in {} ms", c.origin, (System.nanoTime() - start) / 1_000_000);
    }

    // ---- The plan ----

    /** The four ranges, inclusive: x0, x1, z0, z1. */
    private static final int[][] RANGES = {{-HALF, HALF, 0, RANGE}, {-HALF, HALF, DEPTH - RANGE, DEPTH},
            {-HALF, -WING, RANGE, DEPTH - RANGE}, {WING, HALF, RANGE, DEPTH - RANGE}};

    static boolean inside(int x, int z) {
        for (int[] r : RANGES) if (x >= r[0] && x <= r[1] && z >= r[2] && z <= r[3]) return true;
        return false;
    }

    private static boolean outer(int x, int z) {
        return inside(x, z) && (!inside(x + 1, z) || !inside(x - 1, z) || !inside(x, z + 1) || !inside(x, z - 1));
    }

    /** Whether (x, y, z) is wall, on the house's floors above ground. */
    private static boolean wall(int x, int y, int z) {
        if (!inside(x, z)) return false;
        int ax = Math.abs(x);
        if (ax == HALF || z == 0 || z == DEPTH || z == RANGE || z == DEPTH - RANGE) return true;
        if (ax == WING && z > RANGE && z < DEPTH - RANGE) return true;
        if (ax > WING && z == STAIRS) return true;
        boolean second = y > 2 * STOREY;
        if (z < RANGE) {
            // The front range: on the top floor, a corridor at the back and rooms in front of it.
            if (second) return z == 8 || z < 8 && (ax == INNER || ax == 22);
            return ax == INNER;
        }
        // The back range: one long gallery on the top floor.
        if (z > DEPTH - RANGE) return ax == INNER && !second;
        return false;
    }

    /** Two floors high, without a first floor: the gate room, the great hall and the power hall. */
    private static boolean tall(int x, int z) {
        return (z > 0 && z < RANGE && x > -HALF && x < INNER) || (x > -HALF && x < -WING && z > RANGE && z < STAIRS);
    }

    /** The cellar: under the back range and the stair halls. */
    private static boolean underground(int x, int z) {
        int ax = Math.abs(x);
        return ax <= HALF && (z >= DEPTH - RANGE && z <= DEPTH || ax >= WING && z >= STAIRS && z <= DEPTH - RANGE);
    }

    // ---- The building ----

    /** The grounds levelled: grass at the house's floor, earth under it, the air cleared over it. */
    private static void site(Canvas c) {
        BlockState dirt = Blocks.DIRT.defaultBlockState(), grass = Blocks.GRASS_BLOCK.defaultBlockState();
        for (int x = -SITE_X; x <= SITE_X; x++) {
            for (int z = SITE_Z0; z <= SITE_Z1; z++) {
                for (int y = -1; y >= -24 && !c.get(x, y, z).isSolidRender(); y--) c.set(x, y, z, dirt);
                c.set(x, 0, z, grass);
                for (int y = 1; y <= CLEAR; y++) if (!c.get(x, y, z).isAir()) c.air(x, y, z);
            }
        }
        // Round the lawns, the land cut down or built up to slope away from them, so the grounds sit in it.
        for (int x = -SITE_X - SLOPE; x <= SITE_X + SLOPE; x++) {
            for (int z = SITE_Z0 - SLOPE; z <= SITE_Z1 + SLOPE; z++) {
                int dx = Math.max(0, Math.abs(x) - SITE_X), dz = Math.max(0, Math.max(SITE_Z0 - z, z - SITE_Z1));
                if (dx == 0 && dz == 0) continue;
                int d = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
                if (d > SLOPE) continue;
                boolean cut = false;
                for (int y = CLEAR; y > d; y--) {
                    if (!c.get(x, y, z).isAir()) {
                        c.air(x, y, z);
                        cut = true;
                    }
                }
                int y = d;
                while (y > -d - 24 && !c.get(x, y, z).isSolidRender()) y--;
                if (y < -d) {
                    for (int fill = y + 1; fill < -d; fill++) c.set(x, fill, z, dirt);
                    c.set(x, -d, z, grass);
                } else if (cut) {
                    c.set(x, y, z, grass);
                }
            }
        }
        for (int z = SITE_Z0; z < 0; z++) for (int x = -1; x <= 1; x++) c.set(x, 0, z, Blocks.DIRT_PATH.defaultBlockState());
    }

    private static void cellar(Canvas c) {
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = STAIRS; z <= DEPTH; z++) {
                if (!underground(x, z)) continue;
                boolean edge = !underground(x + 1, z) || !underground(x - 1, z) || !underground(x, z + 1) || !underground(x, z - 1)
                        || z == DEPTH - RANGE;
                for (int y = CELLAR; y < 0; y++) {
                    c.set(x, y, z, y == CELLAR ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState() : edge ? CELLAR_WALL : AIR);
                }
            }
        }
    }

    /** Walls, floors and windows, storey by storey. */
    private static void shell(Canvas c) {
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                if (!inside(x, z)) continue;
                boolean outer = outer(x, z);
                boolean corner = (Math.abs(x) == HALF || Math.abs(x) == WING) && (z == 0 || z == DEPTH || z == RANGE || z == DEPTH - RANGE);
                c.set(x, 0, z, wall(x, 1, z) ? PLINTH : GROUND_FLOOR);
                for (int y = 1; y < TOP; y++) {
                    boolean band = outer && (y == STOREY || y == 2 * STOREY);
                    boolean floor = y == 2 * STOREY || y == STOREY && !tall(x, z);
                    // An inner wall that stops at a floor leaves the floor whole above it.
                    boolean wall = wall(x, y, z) && (outer || !floor || wall(x, y + 1, z));
                    if (wall) c.set(x, y, z, outer && (y <= 2 || corner || band) ? PLINTH : window(x, z, y, outer) ? GLASS : WALL);
                    else if (floor) c.set(x, y, z, UPPER_FLOOR);
                    else c.air(x, y, z);
                }
                c.set(x, TOP, z, wall(x, TOP - 1, z) ? TILES : UPPER_FLOOR);
            }
        }
    }

    private static boolean window(int x, int z, int y, boolean outer) {
        if (!outer) return false;
        int row = y % STOREY;
        if (row < 2 || row > 4) return false;
        boolean xWall = Math.abs(x) == HALF || Math.abs(x) == WING;
        int along = xWall ? z : x;
        for (int j : xWall ? new int[] {0, RANGE, STAIRS, DEPTH - RANGE, DEPTH} : new int[] {-HALF, -22, -WING, -INNER, INNER, 22, WING, HALF}) {
            if (Math.abs(along - j) <= 1) return false;
        }
        // Not behind the corner towers or the portico, nor round the back door.
        if (Math.abs(x) == HALF && (z <= TOWER || z >= DEPTH - TOWER)) return false;
        if ((z == 0 || z == DEPTH) && Math.abs(x) >= HALF - TOWER) return false;
        if (z == 0 && Math.abs(x) <= 6 && y < 2 * STOREY || z == DEPTH && Math.abs(x) <= 3 && y < STOREY) return false;
        return Math.floorMod(along, 4) == 1 || Math.floorMod(along, 4) == 2;
    }

    /** An opening: x0, x1, z0, z1, the floor it's on (-1 the cellar, 0 ground, 1 first, 2 top), and its height. */
    private static final int[][] DOORS = {
            // The ground floor: the front door, the great hall's doors, the courtyard, the glasshouse and the wings.
            {-1, 1, 0, 0, 0, 4}, {-INNER, -INNER, 5, 7, 0, 4}, {INNER, INNER, 5, 7, 0, 4}, {-1, 1, RANGE, RANGE, 0, 4},
            {-1, 1, DEPTH - RANGE, DEPTH - RANGE, 0, 4}, {-1, 1, DEPTH, DEPTH, 0, 4},
            {-27, -25, RANGE, RANGE, 0, 3}, {25, 27, RANGE, RANGE, 0, 3}, {-WING, -WING, 27, 29, 0, 3}, {WING, WING, 27, 29, 0, 3},
            {-INNER, -INNER, 49, 51, 0, 3}, {INNER, INNER, 49, 51, 0, 3},
            // The stair halls: into the wing, the back range and (on the ground floor) the courtyard, at each landing.
            {-22, -21, STAIRS, STAIRS, 0, 3}, {21, 22, STAIRS, STAIRS, 0, 3}, {-22, -21, DEPTH - RANGE, DEPTH - RANGE, 0, 3},
            {21, 22, DEPTH - RANGE, DEPTH - RANGE, 0, 3}, {-WING, -WING, 40, 41, 0, 3}, {WING, WING, 40, 41, 0, 3},
            {-31, -30, DEPTH - RANGE, DEPTH - RANGE, -1, 3}, {30, 31, DEPTH - RANGE, DEPTH - RANGE, -1, 3},
            {-31, -30, DEPTH - RANGE, DEPTH - RANGE, 1, 3}, {30, 31, DEPTH - RANGE, DEPTH - RANGE, 1, 3}, {30, 31, STAIRS, STAIRS, 1, 3},
            {-22, -21, STAIRS, STAIRS, 2, 3}, {21, 22, STAIRS, STAIRS, 2, 3}, {-22, -21, DEPTH - RANGE, DEPTH - RANGE, 2, 3},
            {21, 22, DEPTH - RANGE, DEPTH - RANGE, 2, 3},
            // The first floor: the armory into the map room, and along the back range.
            {25, 27, RANGE, RANGE, 1, 3}, {-INNER, -INNER, 49, 51, 1, 3}, {INNER, INNER, 49, 51, 1, 3},
            // The top floor: from the wings into the front corridor, and the corridor into each room.
            {-27, -25, RANGE, RANGE, 2, 3}, {25, 27, RANGE, RANGE, 2, 3},
            {-27, -27, 8, 8, 2, 2}, {-17, -17, 8, 8, 2, 2}, {0, 0, 8, 8, 2, 2}, {17, 17, 8, 8, 2, 2}, {27, 27, 8, 8, 2, 2}};

    private static void doors(Canvas c) {
        for (int[] d : DOORS) {
            int base = d[4] == -1 ? CELLAR : d[4] * STOREY;
            c.fill(d[0], base + 1, d[2], d[1], base + d[5], d[3], AIR);
        }
        // A window from the west stair hall's first floor down into the power hall.
        c.fill(-31, STOREY + 1, STAIRS, -30, STOREY + 3, STAIRS, GLASS);
        // A step up to the front door.
        c.fill(-2, 0, -1, 2, 0, -1, PLINTH);
    }

    /**
     * A stair hall's flights, at the back of a wing ({@code side} -1 west, 1 east): straight runs of seven, turning back
     * at each floor, from the cellar to the top floor. Run A (the rows by the wing) climbs inward from the cellar and from
     * the first floor; run B (the rows by the back range) climbs outward from the ground floor. Railings guard the wells.
     */
    private static void stairs(Canvas c, int side) {
        BlockState fence = Blocks.DARK_OAK_FENCE.defaultBlockState();
        for (int storey = -1; storey <= 1; storey++) {
            int base = storey * STOREY;
            boolean runA = storey != 0;
            int[] rows = runA ? new int[] {38, 39} : new int[] {42, 43};
            int startX = runA ? 29 : 23, step = runA ? -1 : 1;
            Direction up = side * step > 0 ? c.right : c.left;
            for (int z : rows) {
                for (int i = 0; i < STOREY; i++) {
                    int x = side * (startX + step * i);
                    for (int y = base + 1; y < base + 1 + i; y++) c.set(x, y, z, GROUND_FLOOR);
                    c.set(x, base + 1 + i, z, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up));
                    if (i < STOREY - 1) c.air(x, base + STOREY, z);
                }
            }
            int railZ = runA ? 40 : 41, endX = side * (startX - step);
            for (int i = 0; i < STOREY - 1; i++) c.set(side * (startX + step * i), base + STOREY + 1, railZ, fence);
            for (int z : rows) c.set(endX, base + STOREY + 1, z, fence);
        }
        // A lantern over each landing's walkway.
        for (int storey = -1; storey <= 2; storey++) c.set(side * 26, storey * STOREY + STOREY - 1, 40, HANGING);
    }

    /** The roof's height over (x, z): each range a gable rising from its eaves to a ridge; 0 where there's none. */
    private static int roofHeight(int x, int z) {
        int h = 0, ax = Math.abs(x);
        if (ax <= HALF + 1) {
            if (z >= -1 && z <= RANGE + 1) h = Math.max(h, EAVE + Math.min(z + 1, RANGE + 1 - z));
            if (z >= DEPTH - RANGE - 1 && z <= DEPTH + 1) h = Math.max(h, EAVE + Math.min(z - (DEPTH - RANGE - 1), DEPTH + 1 - z));
            if (z >= -1 && z <= DEPTH + 1 && ax >= WING - 1) h = Math.max(h, EAVE + Math.min(ax - (WING - 1), HALF + 1 - ax));
        }
        return h;
    }

    private static void roofs(Canvas c) {
        BlockState stairs = Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState();
        for (int x = -HALF - 1; x <= HALF + 1; x++) {
            for (int z = -1; z <= DEPTH + 1; z++) {
                int h = roofHeight(x, z);
                if (h == 0) continue;
                // Solid under the roof (no dark attic to spawn in), wall-faced where it shows.
                for (int y = EAVE; y < h; y++) c.set(x, y, z, inside(x, z) ? WALL : TILES);
                Direction up = null;
                int ups = 0;
                for (Direction d : new Direction[] {c.right, c.left, c.back, c.front}) {
                    int nx = x + (d == c.right ? 1 : d == c.left ? -1 : 0), nz = z + (d == c.back ? 1 : d == c.front ? -1 : 0);
                    if (roofHeight(nx, nz) > h) {
                        up = d;
                        ups++;
                    }
                }
                c.set(x, h, z, ups == 1 ? stairs.setValue(StairBlock.FACING, up) : TILES);
            }
        }
    }

    /**
     * A tower at each outer corner of the house: solid where it stands out from the walls, banded at each floor like
     * them, rising past the eaves to an open lookout (where the observatory and the ward room will be) under a pyramid
     * cap of tile.
     */
    private static void towers(Canvas c) {
        BlockState stairs = Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState();
        for (int cx : new int[] {-HALF, HALF}) {
            for (int cz : new int[] {0, DEPTH}) {
                for (int dx = -TOWER; dx <= TOWER; dx++) {
                    for (int dz = -TOWER; dz <= TOWER; dz++) {
                        int x = cx + dx, z = cz + dz;
                        boolean ring = Math.abs(dx) == TOWER || Math.abs(dz) == TOWER, post = Math.abs(dx) == TOWER && Math.abs(dz) == TOWER;
                        for (int y = 0; y < CAP; y++) {
                            if (y < EAVE && inside(x, z)) continue;
                            BlockState state;
                            if (y < LOOKOUT) {
                                state = y <= 2 || post || y % STOREY == 0 || y == LOOKOUT - 1 ? PLINTH : WALL;
                            } else if (y < CAP - 1) {
                                state = post ? PLINTH : ring && y == LOOKOUT ? Blocks.STONE_BRICK_WALL.defaultBlockState() : AIR;
                            } else {
                                state = TILES;
                            }
                            c.set(x, y, z, state);
                        }
                    }
                }
                c.set(cx, CAP - 2, cz, HANGING);
                for (int k = 0; k <= TOWER + 1; k++) {
                    int half = TOWER + 1 - k;
                    for (int dx = -half; dx <= half; dx++) {
                        for (int dz = -half; dz <= half; dz++) {
                            Direction up = Math.abs(dx) == half && Math.abs(dz) < half ? (dx < 0 ? c.right : c.left)
                                    : Math.abs(dz) == half && Math.abs(dx) < half ? (dz < 0 ? c.back : c.front) : null;
                            c.set(cx + dx, CAP + k, cz + dz, up != null && half > 0 ? stairs.setValue(StairBlock.FACING, up) : TILES);
                        }
                    }
                }
            }
        }
    }

    /** A portico before the front door: four pillars under a pedimented gable of tile, on a step of deepslate. */
    private static void portico(Canvas c) {
        BlockState stairs = Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState();
        for (int x = -6; x <= 6; x++) for (int z = -5; z <= -1; z++) c.set(x, 0, z, PLINTH);
        for (int x : new int[] {-5, -2, 2, 5}) for (int y = 1; y < STOREY; y++) c.set(x, y, -4, Blocks.QUARTZ_PILLAR.defaultBlockState());
        for (int x = -6; x <= 6; x++) {
            int h = STOREY + 6 - Math.abs(x);
            for (int z = -5; z <= -1; z++) {
                c.set(x, STOREY, z, PLINTH);
                for (int y = STOREY + 1; y < h; y++) c.set(x, y, z, z == -5 ? WALL : TILES);
                c.set(x, h, z, x == 0 ? TILES : stairs.setValue(StairBlock.FACING, x < 0 ? c.right : c.left));
            }
        }
    }

    /** Chimneys on the front and back ranges' ridges, smoke rising from them: the house is lived in. */
    private static void chimneys(Canvas c) {
        for (int x0 : new int[] {-17, 16}) {
            for (int z0 : new int[] {5, DEPTH - 7}) {
                for (int x = x0; x <= x0 + 1; x++) {
                    for (int z = z0; z <= z0 + 1; z++) {
                        for (int y = EAVE; y <= EAVE + 10; y++) c.set(x, y, z, Blocks.BRICKS.defaultBlockState());
                        c.set(x, EAVE + 11, z, Blocks.CAMPFIRE.defaultBlockState());
                    }
                }
            }
        }
    }

    /** The courtyard: lawns crossed by paths, a fountain at its middle, flowers, and lamps so nothing spawns there. */
    private static void courtyard(Canvas c) {
        int z0 = RANGE + 1, z1 = DEPTH - RANGE - 1, mid = (z0 + z1) / 2;
        List<BlockState> flowers = List.of(Blocks.POPPY.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState(),
                Blocks.OXEYE_DAISY.defaultBlockState(), Blocks.ALLIUM.defaultBlockState());
        for (int x = -WING + 1; x <= WING - 1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean path = Math.abs(x) <= 1 || Math.abs(z - mid) <= 1 || (Math.abs(x) >= WING - 2 && Math.abs(z - 40) <= 1);
                c.set(x, 0, z, path ? BRICK : Blocks.GRASS_BLOCK.defaultBlockState());
                if (!path && Math.floorMod(x + z, 5) == 0) c.set(x, 1, z, flowers.get(Math.floorMod(x * 7 + z, 4)));
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = mid - 3; z <= mid + 3; z++) {
                boolean rim = Math.abs(x) == 3 || Math.abs(z - mid) == 3;
                c.set(x, 0, z, BRICK);
                c.set(x, 1, z, rim ? Blocks.STONE_BRICK_WALL.defaultBlockState() : Blocks.WATER.defaultBlockState());
            }
        }
        c.set(0, 1, mid, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        c.set(0, 2, mid, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        c.set(0, 3, mid, Blocks.LANTERN.defaultBlockState());
        for (int x = -15; x <= 15; x += 10) {
            for (int z = z0 + 3; z <= z1 - 3; z += 8) {
                c.set(x, 1, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
                c.set(x, 2, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
                c.set(x, 3, z, Blocks.LANTERN.defaultBlockState());
            }
        }
    }

    /** The great hall: a checkered floor, pillars down both sides, a chandelier, a runner to the courtyard. */
    private static void greatHall(Canvas c) {
        for (int x = -INNER + 1; x <= INNER - 1; x++) {
            for (int z = 1; z < RANGE; z++) {
                c.set(x, 0, z, Math.floorMod(x + z, 2) == 0 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : Blocks.QUARTZ_BLOCK.defaultBlockState());
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int z = 2; z <= 10; z += 4) {
                for (int y = 1; y < 2 * STOREY; y++) c.set(side * 8, y, z, Blocks.QUARTZ_PILLAR.defaultBlockState());
            }
        }
        for (int y = 2 * STOREY - 1; y >= 10; y--) c.set(0, y, 6, Blocks.IRON_CHAIN.defaultBlockState());
        c.set(0, 9, 6, Blocks.GOLD_BLOCK.defaultBlockState());
        c.set(0, 8, 6, HANGING);
        // The carpet up the middle, round the Herald's bay under the chandelier (home/Trophies).
        for (int z = 1; z < RANGE; z++) for (int x = -1; x <= 1; x++) if (x != 0 || z < 5 || z > 7) c.set(x, 1, z, Blocks.RED_CARPET.defaultBlockState());
    }

    /** The gate room: home's gate at its west end, its light leading back into the Fold, a runner up to it. */
    private static void gateRoom(Canvas c) {
        BlockState bricks = Blocks.DEEPSLATE_BRICKS.defaultBlockState(), amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
        int ax = -29;
        for (int y = 1; y <= 7; y++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean leg = Math.abs(dz) == 3, lintel = y == 7, shoulder = y == 6 && Math.abs(dz) == 2;
                c.set(ax, y, 6 + dz, leg || lintel || shoulder ? ((lintel && dz == 0) || (leg && y % 3 == 0) ? amethyst : bricks)
                        : ModBlocks.GATE_LIGHT.get().defaultBlockState());
                c.set(ax - 1, y, 6 + dz, bricks);
            }
        }
        for (int x = ax + 1; x <= -13; x++) for (int z = 5; z <= 7; z++) c.set(x, 1, z, Blocks.PURPLE_CARPET.defaultBlockState());
    }

    /** Every seed Mystical Agriculture has that this pack can grow, in the glasshouse's beds (Mekanism's metals too). */
    static final List<String> CROPS = List.of("inferium", "air", "earth", "water", "fire", "dirt", "wood", "stone",
            "ice", "deepslate", "nature", "dye", "nether", "coal", "coral", "honey", "amethyst", "iron", "copper", "gold",
            "lapis_lazuli", "redstone", "glowstone", "nether_quartz", "obsidian", "end", "experience", "prismarine",
            "diamond", "emerald", "netherite", "sculk", "basalt", "zombie", "pig", "chicken", "cow", "sheep", "squid",
            "fish", "slime", "turtle", "armadillo", "rabbit", "skeleton", "creeper", "spider", "blaze", "breeze", "ghast",
            "enderman", "wither_skeleton", "phantom", "osmium", "tin", "lead", "uranium", "bronze", "steel", "fluorite",
            "refined_glowstone", "refined_obsidian");

    /** The great glasshouse: a vault of glass between brick ribs, its beds planted, a glazed passage from the house. */
    private static void glasshouse(Canvas c) {
        int[] top = new int[2 * GLASS_HALF + 3];
        for (int x = -GLASS_HALF - 1; x <= GLASS_HALF + 1; x++) {
            top[x + GLASS_HALF + 1] = Math.abs(x) > GLASS_HALF ? 0 : 5 + (int) Math.round(Math.sqrt(GLASS_HALF * GLASS_HALF - (double) x * x) * 0.5);
        }
        for (int z = GLASS_Z0; z <= GLASS_Z1; z++) {
            boolean rib = (z - GLASS_Z0) % 6 == 0, end = z == GLASS_Z0 || z == GLASS_Z1;
            for (int x = -GLASS_HALF; x <= GLASS_HALF; x++) {
                int h = top[x + GLASS_HALF + 1];
                int low = Math.max(1, Math.min(h, Math.min(top[x + GLASS_HALF], top[x + GLASS_HALF + 2])));
                c.set(x, 0, z, BRICK);
                for (int y = end ? 1 : low; y <= h; y++) {
                    boolean frame = end ? Math.floorMod(x, 6) == 0 || y == h || Math.abs(x) == GLASS_HALF : rib || Math.abs(x) == GLASS_HALF;
                    c.set(x, y, z, frame ? BRICK : GLASS);
                }
            }
        }
        for (int z = DEPTH + 1; z < GLASS_Z0; z++) {
            for (int x = -2; x <= 2; x++) {
                c.set(x, 0, z, BRICK);
                for (int y = 1; y <= 5; y++) c.set(x, y, z, Math.abs(x) == 2 ? (y == 1 || y == 5 ? BRICK : GLASS) : y == 5 ? BRICK : AIR);
            }
        }
        c.fill(-1, 1, GLASS_Z0, 1, 4, GLASS_Z0, AIR);
        // The beds: farmland in long rows, water between, a path down every sixth.
        BlockState farmland = farmland();
        for (int x = -GLASS_HALF + 4; x <= GLASS_HALF - 4; x++) {
            int lane = Math.floorMod(x + GLASS_HALF, 6);
            for (int z = GLASS_Z0 + 2; z <= GLASS_Z1 - 2; z++) {
                if (Math.abs(x) <= Glasshouse.CLEAR) {
                    // The middle is the planters' (home/Glasshouse): a brick floor, lit down the walk.
                    c.set(x, 0, z, x == 0 && Math.floorMod(z - GLASS_Z0, 8) == 4 ? Blocks.GLOWSTONE.defaultBlockState() : BRICK);
                } else if (lane == 0) {
                    c.set(x, 0, z, Math.floorMod(z - GLASS_Z0, 8) == 4 ? Blocks.GLOWSTONE.defaultBlockState() : BRICK);
                } else if (lane == 3) {
                    c.set(x, 0, z, Blocks.WATER.defaultBlockState());
                } else {
                    c.set(x, 0, z, farmland);
                    int bed = (x + GLASS_HALF) / 6, row = (z - GLASS_Z0 - 2) / 4;
                    c.set(x, 1, z, ripe(CROPS.get((bed * 11 + row) % CROPS.size())));
                }
            }
        }
    }

    private static BlockState farmland() {
        BlockState farmland = Canvas.modBlock("mysticalagriculture:inferium_farmland");
        if (farmland == null) farmland = Blocks.FARMLAND.defaultBlockState();
        Property<?> moisture = farmland.getBlock().getStateDefinition().getProperty("moisture");
        return moisture instanceof IntegerProperty wet ? farmland.setValue(wet, 7) : farmland;
    }

    private static BlockState ripe(String crop) {
        BlockState plant = Canvas.modBlock("mysticalagriculture:" + crop + "_crop");
        if (plant == null) plant = Blocks.WHEAT.defaultBlockState();
        return plant.getBlock() instanceof CropBlock block ? block.getStateForAge(block.getMaxAge()) : plant;
    }

    /** Whether a lantern's chain can drop from the ceiling of a two-floor room to halfway down without going through anything. */
    private static boolean clearBelow(Canvas c, int x, int z) {
        for (int y = STOREY; y < 2 * STOREY - 1; y++) if (!c.get(x, y, z).isAir()) return false;
        return true;
    }

    /** The places a monster could spawn in the rooms, with no light on them: local x, y, z (for /eternalblade2 home dark). */
    public static List<int[]> darkSpots(Canvas c) {
        List<int[]> dark = new java.util.ArrayList<>();
        for (Room room : ROOMS) {
            for (int x = room.x0(); x <= room.x1(); x++) {
                for (int y = room.y0(); y <= room.y1(); y++) {
                    for (int z = room.z0(); z <= room.z1(); z++) {
                        BlockPos pos = c.pos(x, y, z);
                        if (!c.level.getBlockState(pos).isAir() || !c.level.getBlockState(pos.below()).isValidSpawn(c.level, pos.below(), EntityType.ZOMBIE)) continue;
                        if (c.level.getBrightness(LightLayer.BLOCK, pos) == 0 && c.level.getBrightness(LightLayer.SKY, pos) < 8) dark.add(new int[] {x, y, z});
                    }
                }
            }
        }
        return dark;
    }

    /** Lanterns under every ceiling, so no room is dark enough to spawn in. */
    private static void lights(Canvas c) {
        for (int x = -HALF + 5; x <= HALF - 5; x += 6) {
            for (int z = 3; z <= DEPTH - 3; z += 6) {
                if (!inside(x, z) && !underground(x, z)) continue;
                for (int ceiling : new int[] {-1, STOREY - 1, 2 * STOREY - 1, TOP - 1}) {
                    if (c.get(x, ceiling, z).isAir() && c.get(x, ceiling + 1, z).isSolidRender()) c.set(x, ceiling, z, HANGING);
                }
                // The two-floor rooms' lanterns hang low on chains, or their floors would be dark enough to spawn on.
                if (tall(x, z) && clearBelow(c, x, z) && c.get(x, 2 * STOREY - 1, z).is(Blocks.LANTERN)) {
                    for (int y = STOREY + 1; y < 2 * STOREY; y++) c.set(x, y, z, Blocks.IRON_CHAIN.defaultBlockState());
                    c.set(x, STOREY, z, HANGING);
                }
            }
        }
    }
}
