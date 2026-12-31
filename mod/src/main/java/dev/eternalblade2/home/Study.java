package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.story.Ada;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Ada's study (DESIGN.md, "Home"), on the first floor of the back range between the library and the spare room, and
 * Ada in it, home at last ({@link AdaAtHome}). Her desk stands before the window wall: drawers either side of its
 * kneehole, a lantern and a lit candle on it, her notebook open on the top; her chair behind it, and the Meridian's
 * violet banner on the wall at her back. Bookshelves by both doors, a drafting corner (a cartography table and a
 * lectern), two chairs at a little table, a pale blue rug under the desk, plants in the corners.
 *
 * <p>She has something to say about each room the first time a player walks into it ({@link #greet}, from home/Home
 * as each room's name shows): her lines are drafts in the lang file, {@code ada.eternalblade2.room.<room>}.
 */
public final class Study {
    /** The desk's middle (local x, z), her chair behind it, the floor's height (the first floor's). */
    private static final int DESK_X = 0, DESK_Z = 53, CHAIR_Z = 54, FLOOR = Hall.STOREY + 1;
    /** The study's walls inside (local x, z). */
    private static final int X0 = -Hall.INNER + 1, X1 = Hall.INNER - 1, Z0 = Hall.DEPTH - Hall.RANGE + 1, Z1 = Hall.DEPTH - 1;

    private Study() {}

    /** The furniture (home/Hall's one pass). */
    static void build(Canvas c) {
        BlockState drawers = Canvas.facing(Blocks.BARREL.defaultBlockState(), c.back);
        // The desk: drawers either side of a kneehole, its top at the drawers' height; the chair behind it.
        c.set(DESK_X - 1, FLOOR, DESK_Z, drawers);
        c.set(DESK_X + 1, FLOOR, DESK_Z, drawers);
        c.set(DESK_X, FLOOR, DESK_Z, Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        c.set(DESK_X - 1, FLOOR + 1, DESK_Z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        c.set(DESK_X + 1, FLOOR + 1, DESK_Z, Blocks.WHITE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
        c.set(DESK_X, FLOOR, CHAIR_Z, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, c.back));
        // The Meridian's banner on the wall behind her.
        c.set(DESK_X, FLOOR + 2, Z1, Blocks.PURPLE_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING, c.front));
        // A pale blue rug under it all.
        for (int x = DESK_X - 3; x <= DESK_X + 3; x++) {
            for (int z = DESK_Z - 3; z <= Z1; z++) if (c.get(x, FLOOR, z).isAir()) c.set(x, FLOOR, z, Blocks.LIGHT_BLUE_CARPET.defaultBlockState());
        }
        // Bookshelves by both doors (in the side walls, three wide in the middle).
        for (int x : new int[] {X0, X1}) {
            for (int z = Z0; z <= Z1; z++) {
                if (Math.abs(z - (Z0 + Z1) / 2) <= 2) continue;
                for (int y = FLOOR; y < FLOOR + 3; y++) c.set(x, y, z, Blocks.BOOKSHELF.defaultBlockState());
            }
        }
        // The drafting corner, west of the desk.
        c.set(-7, FLOOR, Z1 - 1, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        c.set(-5, FLOOR, Z1 - 1, Canvas.facing(Blocks.LECTERN.defaultBlockState(), c.front));
        // Two chairs at a little table, east of it.
        c.set(6, FLOOR, Z0 + 2, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, c.left));
        c.set(7, FLOOR, Z0 + 2, Blocks.DARK_OAK_FENCE.defaultBlockState());
        c.set(7, FLOOR + 1, Z0 + 2, Blocks.LIGHT_BLUE_CARPET.defaultBlockState());
        c.set(8, FLOOR, Z0 + 2, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, c.right));
        // Plants in the corners by the courtyard windows.
        for (int x : new int[] {X0 + 1, X1 - 1}) c.set(x, FLOOR, Z0, Blocks.POTTED_FLOWERING_AZALEA.defaultBlockState());
    }

    /** Ada at her desk, and her notebook open on it, once the hall is built. */
    static void run(Canvas c) {
        ServerLevel level = c.level;
        BlockPos a = c.pos(X0, FLOOR, Z0), b = c.pos(X1, FLOOR + 5, Z1);
        AABB room = new AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
        for (AdaAtHome old : level.getEntitiesOfClass(AdaAtHome.class, room)) old.discard();
        AdaAtHome ada = ModEntities.ADA.get().create(level, EntitySpawnReason.EVENT);
        if (ada != null) {
            BlockPos chair = c.pos(DESK_X, FLOOR, CHAIR_Z);
            // Sat on the chair's step (half a block up), her hips at the seat: they're three quarters up her.
            ada.snapTo(chair.getX() + 0.5, chair.getY() + 0.5 - 0.75, chair.getZ() + 0.5, c.front.toYRot(), 0.0F);
            ada.seat(c.front.toYRot());
            level.addFreshEntity(ada);
        }
        // Her notebook, open on the desk: a frame no one sees, lying on the desktop.
        BlockPos top = c.pos(DESK_X, FLOOR + 1, DESK_Z);
        ItemFrame notebook = new GlowItemFrame(level, top, Direction.UP);
        notebook.setItem(new ItemStack(Items.WRITABLE_BOOK), false);
        notebook.setInvisible(true);
        notebook.setInvulnerable(true);
        // Fixed, as a map-maker's frame is: it stays put and can't be turned or emptied.
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        notebook.saveWithoutId(out);
        CompoundTag tag = out.buildResult();
        tag.putBoolean("Fixed", true);
        notebook.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        if (notebook.survives()) level.addFreshEntity(notebook);
        EternalBlade2.LOGGER.info("Ada is at her desk");
    }

    /** Ada's word about a room, the first time a player walks into it. */
    static void greet(ServerPlayer player, String room) {
        List<String> heard = player.getData(ModAttachments.ADA_ROOMS);
        if (heard.contains(room)) return;
        List<String> next = new ArrayList<>(heard);
        next.add(room);
        player.setData(ModAttachments.ADA_ROOMS, List.copyOf(next));
        Ada.say(player, "ada.eternalblade2.room." + room, false);
    }
}
