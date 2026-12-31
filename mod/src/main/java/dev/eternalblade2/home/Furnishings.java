package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.eternalblade2.fold.FortressSites;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Eternal Hall's plainer rooms, furnished (DESIGN.md, "Home"):
 * <ul>
 *   <li>The library, on the first floor of the back range: bookshelves lining every wall (down to one high under the
 *       windows, clear of the doors), an enchanting table in the middle in its ring of shelves, a reading table with
 *       chairs, lecterns, and a runner to Ada's study.</li>
 *   <li>The kitchen and dining hall, on the ground floor between the courtyard and the glasshouse, the aisle down the
 *       middle left clear: a long table with chairs and candles to the west; to the east the kitchen, a counter along
 *       the back (smoker, furnace, a sink, a crafting table, cupboards), a pantry by the side wall, and an island with
 *       a cake on it.</li>
 *   <li>The map room, over the travel hall: a table that's a map of this world's Fold in blocks, a block for each
 *       stretch of it in the colour of the biome most of it is (sampled from the Fold's own biome source, so no chunk is
 *       loaded), scaled to
 *       take in every fortress the world has chosen, north toward the back of the house as it is in the Fold; each
 *       general's Core lying on its fortress; the biomes' colours named on the wall; lecterns and a cartography
 *       table.</li>
 *   <li>The four bedrooms, red, blue, green and yellow: a bed under the window, nightstands with a candle and a plant,
 *       a rug, a wardrobe and a desk with a lamp, the towers' ladders left clear.</li>
 * </ul>
 */
public final class Furnishings {
    private Furnishings() {}

    static void build(Canvas c) {
        library(c);
        diningHall(c);
        mapRoom(c);
        bedrooms(c);
    }

    /** The map room's Cores on their fortresses (entities, so once the hall is built). */
    static void run(Canvas c) {
        markers(c);
    }

    // ---- Helpers ----

    private static BlockState stairs(Block block, Direction back) {
        return block.defaultBlockState().setValue(StairBlock.FACING, back);
    }

    private static BlockState topSlab(Block block) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    private static BlockState candles(int n) {
        return Blocks.WHITE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, n).setValue(CandleBlock.LIT, true);
    }

    private static void sign(Canvas c, int x, int y, int z, Direction facing, String... keys) {
        c.set(x, y, z, Blocks.DARK_OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing));
        if (!(c.level.getBlockEntity(c.pos(x, y, z)) instanceof SignBlockEntity board)) return;
        SignText text = new SignText().setColor(DyeColor.WHITE).setHasGlowingText(true);
        int first = (4 - keys.length) / 2;
        for (int i = 0; i < keys.length; i++) text = text.setMessage(first + i, Component.translatable(keys[i]));
        board.setText(text, true);
        board.setText(text, false);
        board.setWaxed(true);
    }

    /**
     * Bookshelves (or anything) along the inside of a room's walls, {@code height} high from {@code y0}: only against
     * solid wall (so they stop under a window), never in a doorway or beside one.
     */
    private static void lineWalls(Canvas c, int x0, int x1, int z0, int z1, int y0, int height, BlockState block) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                List<int[]> walls = new ArrayList<>();
                if (z == z0) walls.add(new int[] {x, z0 - 1, 1, 0});
                if (z == z1) walls.add(new int[] {x, z1 + 1, 1, 0});
                if (x == x0) walls.add(new int[] {x0 - 1, z, 0, 1});
                if (x == x1) walls.add(new int[] {x1 + 1, z, 0, 1});
                for (int[] w : walls) {
                    // A doorway here or beside: the wall's open at the floor.
                    boolean door = false;
                    for (int d = -1; d <= 1; d++) door |= c.get(w[0] + d * w[2], y0, w[1] + d * w[3]).isAir();
                    if (door) continue;
                    for (int y = y0; y < y0 + height; y++) {
                        BlockState behind = c.get(w[0], y, w[1]);
                        if (!behind.isSolidRender() || behind.is(Blocks.GLASS) || !c.get(x, y, z).isAir()) break;
                        c.set(x, y, z, block);
                    }
                }
            }
        }
    }

    // ---- The library ----

    private static final int LIB_X0 = -Hall.HALF + 1, LIB_X1 = -Hall.INNER - 1, BACK_Z0 = Hall.DEPTH - Hall.RANGE + 1, BACK_Z1 = Hall.DEPTH - 1;

    private static void library(Canvas c) {
        int floor = Hall.STOREY + 1;
        lineWalls(c, LIB_X0, LIB_X1, BACK_Z0, BACK_Z1, floor, 3, Blocks.BOOKSHELF.defaultBlockState());
        // The enchanting table in its ring of shelves, two high, open toward each long wall.
        int cx = -22, cz = 50;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != 2 || dx == 0) continue;
                for (int y = floor; y <= floor + 1; y++) c.set(cx + dx, y, cz + dz, Blocks.BOOKSHELF.defaultBlockState());
            }
        }
        c.set(cx, floor, cz, Blocks.ENCHANTING_TABLE.defaultBlockState());
        // A reading table to the west, chairs either side, a lantern and candles on it.
        for (int x = -29; x <= -27; x++) {
            c.set(x, floor, cz, topSlab(Blocks.DARK_OAK_SLAB));
            c.set(x, floor, cz - 1, stairs(Blocks.DARK_OAK_STAIRS, c.front));
            c.set(x, floor, cz + 1, stairs(Blocks.DARK_OAK_STAIRS, c.back));
        }
        c.set(-29, floor + 1, cz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        c.set(-27, floor + 1, cz, candles(2));
        // Lecterns to the east, and a runner to the study's door.
        c.set(-17, floor, BACK_Z0 + 1, Canvas.facing(Blocks.LECTERN.defaultBlockState(), c.back));
        c.set(-17, floor, BACK_Z1 - 1, Canvas.facing(Blocks.LECTERN.defaultBlockState(), c.front));
        for (int x = cx + 3; x <= LIB_X1; x++) if (c.get(x, floor, cz).isAir()) c.set(x, floor, cz, Blocks.RED_CARPET.defaultBlockState());
    }

    // ---- The kitchen and dining hall ----

    private static void diningHall(Canvas c) {
        int floor = 1, mid = (BACK_Z0 + BACK_Z1) / 2;
        // The long table, to the west, with a chair at each end.
        for (int x = -9; x <= -4; x++) {
            c.set(x, floor, mid, topSlab(Blocks.DARK_OAK_SLAB));
            c.set(x, floor, mid - 1, stairs(Blocks.DARK_OAK_STAIRS, c.front));
            c.set(x, floor, mid + 1, stairs(Blocks.DARK_OAK_STAIRS, c.back));
        }
        c.set(-10, floor, mid, stairs(Blocks.DARK_OAK_STAIRS, c.left));
        c.set(-3, floor, mid, stairs(Blocks.DARK_OAK_STAIRS, c.right));
        c.set(-8, floor + 1, mid, candles(3));
        c.set(-6, floor + 1, mid, Blocks.POTTED_RED_TULIP.defaultBlockState());
        c.set(-5, floor + 1, mid, candles(3));
        // The kitchen, to the east: a counter along the back wall.
        BlockState cupboard = Canvas.facing(Blocks.BARREL.defaultBlockState(), c.front);
        BlockState[] counter = {cupboard, Canvas.facing(Blocks.SMOKER.defaultBlockState(), c.front),
                Canvas.facing(Blocks.FURNACE.defaultBlockState(), c.front),
                Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3), Blocks.CRAFTING_TABLE.defaultBlockState(),
                cupboard, cupboard};
        for (int i = 0; i < counter.length; i++) c.set(4 + i, floor, BACK_Z1, counter[i]);
        // A pantry by the side wall, clear of its door.
        for (int z = BACK_Z0; z <= BACK_Z0 + 2; z++) c.set(Hall.INNER - 1, floor, z, z == BACK_Z0 + 1 ? Canvas.facing(Blocks.CHEST.defaultBlockState(), c.left) : cupboard);
        // An island with a cake on it.
        for (int x = 5; x <= 8; x++) c.set(x, floor, mid, topSlab(Blocks.SPRUCE_SLAB));
        c.set(6, floor + 1, mid, Blocks.CAKE.defaultBlockState());
        c.set(8, floor + 1, mid, Blocks.POTTED_FERN.defaultBlockState());
    }

    // ---- The map room ----

    /** The map's blocks (local x, z of its corner), how many across and deep, at the first floor's table height. */
    private static final int MAP_X = 16, MAP_Z = 3, MAP_W = 13, MAP_H = 7;
    /** Samples across and down each of the map's blocks, for the biome most of it is. */
    private static final int SAMPLES = 8;
    private static final String[] BIOMES = {"ashen_reach", "blight", "static_sea", "cinderfields", "glow", "endless_gale", "lightless",
            "shattered_heights", "seam"};
    private static final Map<String, Block> BIOME_BLOCKS = Map.of(
            "ashen_reach", Blocks.LIGHT_GRAY_CONCRETE, "blight", Blocks.GREEN_TERRACOTTA, "static_sea", Blocks.BLUE_CONCRETE,
            "cinderfields", Blocks.ORANGE_TERRACOTTA, "glow", Blocks.LIME_CONCRETE, "endless_gale", Blocks.CYAN_TERRACOTTA,
            "lightless", Blocks.BLACK_CONCRETE, "shattered_heights", Blocks.WHITE_CONCRETE, "seam", Blocks.PURPLE_CONCRETE);
    /** How many lines each biome's name takes on the legend's signs. */
    private static final Map<String, Integer> BIOME_LINES = Map.of("ashen_reach", 2, "blight", 1, "static_sea", 2, "cinderfields", 2,
            "glow", 1, "endless_gale", 2, "lightless", 1, "shattered_heights", 2, "seam", 1);

    /** A fortress, its general's Core, and where it is in the Fold, if the world has chosen it. */
    private record Fortress(String core, Optional<BlockPos> center) {}

    private static List<Fortress> fortresses(ServerLevel fold) {
        FortressSites sites = FortressSites.get(fold.getServer());
        return List.of(new Fortress("stoker_core", sites.stokeholdCenter(fold)), new Fortress("quartermaster_core", sites.hoardCenter(fold)),
                new Fortress("smith_core", sites.foundryCenter(fold)), new Fortress("crucible_lord_core", sites.crucibleCenter(fold)),
                new Fortress("gardener_core", sites.gardenCenter(fold)), new Fortress("beastmaster_core", sites.menagerieCenter(fold)),
                new Fortress("siegebreaker_core", sites.bastionCenter(fold)), new Fortress("wayfinder_core", sites.waystationCenter(fold)),
                new Fortress("herald_core", sites.spireCenter(fold)));
    }

    /** The map's scale: its middle in the Fold and how many of the Fold's blocks each of its blocks stands for. */
    private record Scale(int x, int z, int step) {}

    private static Scale scale(Canvas c, ServerLevel fold) {
        List<BlockPos> points = new ArrayList<>();
        for (Fortress f : fortresses(fold)) f.center().ifPresent(points::add);
        points.add(fold.getRespawnData().pos());
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos p : points) {
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minZ = Math.min(minZ, p.getZ());
            maxZ = Math.max(maxZ, p.getZ());
        }
        int cx = (minX + maxX) / 2, cz = (minZ + maxZ) / 2;
        // The map's columns run along the house's right, its rows along its back: which of the Fold's axes each is.
        boolean turned = c.right.getAxis() == Direction.Axis.Z;
        int across = turned ? maxZ - minZ : maxX - minX, deep = turned ? maxX - minX : maxZ - minZ;
        // A block to spare round the edge.
        int step = Math.max(across / (MAP_W - 2), deep / (MAP_H - 2));
        step = Math.max(64, (step + 31) / 32 * 32);
        return new Scale(cx, cz, step);
    }

    /** Where in the Fold one of the map's blocks stands for. */
    private static BlockPos foldAt(Canvas c, Scale s, int i, int j) {
        int di = (i - MAP_W / 2) * s.step(), dj = (j - MAP_H / 2) * s.step();
        return new BlockPos(s.x() + c.right.getStepX() * di + c.back.getStepX() * dj, 64, s.z() + c.right.getStepZ() * di + c.back.getStepZ() * dj);
    }

    private static void mapRoom(Canvas c) {
        int floor = Hall.STOREY + 1;
        ServerLevel fold = c.level.getServer().overworld();
        Scale s = scale(c, fold);
        var source = fold.getChunkSource().getGenerator().getBiomeSource();
        var sampler = fold.getChunkSource().randomState().sampler();
        // The rim round the map, then the map.
        for (int x = MAP_X - 1; x <= MAP_X + MAP_W; x++) {
            for (int z = MAP_Z - 1; z <= MAP_Z + MAP_H; z++) c.set(x, floor, z, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        }
        // Each of the map's blocks is the biome most of its stretch of the Fold is: a block's worth of the Fold holds many.
        for (int i = 0; i < MAP_W; i++) {
            for (int j = 0; j < MAP_H; j++) {
                BlockPos at = foldAt(c, s, i, j);
                Map<String, Integer> counts = new java.util.HashMap<>();
                for (int u = 0; u < SAMPLES; u++) {
                    for (int v = 0; v < SAMPLES; v++) {
                        int x = at.getX() + (2 * u + 1 - SAMPLES) * s.step() / (2 * SAMPLES), z = at.getZ() + (2 * v + 1 - SAMPLES) * s.step() / (2 * SAMPLES);
                        Holder<Biome> biome = source.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(at.getY()), QuartPos.fromBlock(z), sampler);
                        counts.merge(biome.unwrapKey().map(key -> key.identifier().getPath()).orElse(""), 1, Integer::sum);
                    }
                }
                String id = counts.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("");
                c.set(MAP_X + i, floor, MAP_Z + j, BIOME_BLOCKS.getOrDefault(id, Blocks.DIRT).defaultBlockState());
            }
        }
        // The legend on the west wall: each biome's block, its name on a sign.
        for (int k = 0; k < BIOMES.length; k++) {
            int z = 2 + k;
            c.set(Hall.INNER + 1, floor + 1, z, BIOME_BLOCKS.get(BIOMES[k]).defaultBlockState());
            String[] keys = new String[BIOME_LINES.get(BIOMES[k])];
            for (int l = 0; l < keys.length; l++) keys[l] = "sign.eternalblade2.biome." + BIOMES[k] + (keys.length > 1 ? "." + (l + 1) : "");
            sign(c, Hall.INNER + 2, floor + 1, z, c.right, keys);
        }
        // Lecterns and a cartography table at the east end.
        c.set(Hall.HALF - 2, floor, 2, Canvas.facing(Blocks.LECTERN.defaultBlockState(), c.left));
        c.set(Hall.HALF - 2, floor, 6, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        c.set(Hall.HALF - 2, floor, 10, Canvas.facing(Blocks.LECTERN.defaultBlockState(), c.left));
        EternalBlade2.LOGGER.info("The map room's map of the Fold: a block for each {} blocks", s.step());
    }

    /** Each general's Core lying on its fortress on the map, in a frame no one sees. */
    private static void markers(Canvas c) {
        ServerLevel level = c.level, fold = level.getServer().overworld();
        int floor = Hall.STOREY + 1;
        BlockPos a = c.pos(MAP_X, floor + 1, MAP_Z), b = c.pos(MAP_X + MAP_W - 1, floor + 1, MAP_Z + MAP_H - 1);
        AABB map = new AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()) + 1, a.getY() + 1,
                Math.max(a.getZ(), b.getZ()) + 1);
        for (ItemFrame old : level.getEntitiesOfClass(ItemFrame.class, map)) old.discard();
        Scale s = scale(c, fold);
        int placed = 0;
        for (Fortress f : fortresses(fold)) {
            if (f.center().isEmpty()) continue;
            Identifier core = EternalBlade2.id(f.core());
            if (!BuiltInRegistries.ITEM.containsKey(core)) continue;
            // The map block nearest the fortress.
            BlockPos p = f.center().get();
            int dx = p.getX() - s.x(), dz = p.getZ() - s.z();
            int i = MAP_W / 2 + Math.round((float) (dx * c.right.getStepX() + dz * c.right.getStepZ()) / s.step());
            int j = MAP_H / 2 + Math.round((float) (dx * c.back.getStepX() + dz * c.back.getStepZ()) / s.step());
            if (i < 0 || i >= MAP_W || j < 0 || j >= MAP_H) continue;
            ItemFrame frame = new GlowItemFrame(level, c.pos(MAP_X + i, floor + 1, MAP_Z + j), Direction.UP);
            frame.setItem(new ItemStack(BuiltInRegistries.ITEM.getValue(core)), false);
            frame.setInvisible(true);
            frame.setInvulnerable(true);
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            frame.saveWithoutId(out);
            CompoundTag tag = out.buildResult();
            tag.putBoolean("Fixed", true);
            frame.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
            if (frame.survives() && level.addFreshEntity(frame)) placed++;
        }
        EternalBlade2.LOGGER.info("The map room's Cores on their fortresses: {}", placed);
    }

    // ---- The bedrooms ----

    private record Bedroom(int x0, int x1, Block bed, Block rug) {}

    private static final Bedroom[] BEDROOMS = {
            new Bedroom(-31, -23, Blocks.RED_BED, Blocks.RED_CARPET), new Bedroom(-21, -13, Blocks.BLUE_BED, Blocks.BLUE_CARPET),
            new Bedroom(13, 21, Blocks.GREEN_BED, Blocks.GREEN_CARPET), new Bedroom(23, 31, Blocks.YELLOW_BED, Blocks.YELLOW_CARPET)};

    private static void bedrooms(Canvas c) {
        int floor = 2 * Hall.STOREY + 1;
        for (Bedroom room : BEDROOMS) {
            int xc = (room.x0() + room.x1()) / 2;
            // Toward the house's end (where the corner rooms' tower ladders are) and toward its middle.
            int outer = xc < 0 ? room.x0() : room.x1(), inner = xc < 0 ? room.x1() : room.x0();
            Direction inward = xc < 0 ? c.right : c.left;
            // The bed, its head under the window.
            BlockState bed = room.bed().defaultBlockState().setValue(BedBlock.FACING, c.front);
            c.set(xc, floor, 2, bed.setValue(BedBlock.PART, BedPart.FOOT));
            c.set(xc, floor, 1, bed.setValue(BedBlock.PART, BedPart.HEAD));
            // Nightstands, a candle on one and a plant on the other.
            BlockState stand = Canvas.facing(Blocks.BARREL.defaultBlockState(), Direction.UP);
            c.set(xc - 1, floor, 1, stand);
            c.set(xc + 1, floor, 1, stand);
            c.set(xc - 1, floor + 1, 1, Blocks.POTTED_AZURE_BLUET.defaultBlockState());
            c.set(xc + 1, floor + 1, 1, candles(1));
            // A rug at the foot.
            for (int x = xc - 1; x <= xc + 1; x++) for (int z = 3; z <= 5; z++) c.set(x, floor, z, room.rug().defaultBlockState());
            // A wardrobe by the inner wall: a chest, shelves above.
            c.set(inner, floor, 5, Canvas.facing(Blocks.CHEST.defaultBlockState(), inward.getOpposite()));
            c.set(inner, floor, 6, Blocks.BOOKSHELF.defaultBlockState());
            c.set(inner, floor + 1, 6, Blocks.BOOKSHELF.defaultBlockState());
            // A desk by the outer wall, clear of a ladder, a lamp on it, its chair.
            c.set(outer, floor, 6, topSlab(Blocks.SPRUCE_SLAB));
            c.set(outer, floor + 1, 6, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
            c.set(outer + (xc < 0 ? 1 : -1), floor, 6, stairs(Blocks.SPRUCE_STAIRS, inward));
        }
    }
}
