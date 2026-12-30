package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.ironvault.bus.CableBusBlockEntity;
import dev.ironvault.bus.InterfacePart;
import dev.ironvault.bus.PartType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.attribute.AttributeHasBounding;
import mekanism.common.item.ItemModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * Eternal Hall's armory (DESIGN.md, "Home"), over the lab: where the Eternal gear is kept, charged and fitted out.
 * <ul>
 *   <li>Four gear bays along the east wall, one for each bedroom: an armor stand to rack a set on, and a Mekanism
 *       chargepad before it, which charges whatever a player standing on it wears and carries.</li>
 *   <li>The module board along the west wall: every MekaSuit and Meka-Tool module there is, each in a glowing frame
 *       (fixed, so it stays), and under it the Modification Station that fits them, with a crafting terminal beside it.
 *       The network starts with each module stocked to the most the gear can take (home/ServerRoom).</li>
 * </ul>
 * The chargepads take their power from slim Interfaces with FE Cards in the floor under them, faced as the floor's
 * planks above and below, and the station (which only takes it from behind) from one in the board behind it, faced as
 * the board; those cables join the lab's under the floor (home/Lab), and so the network.
 */
public final class Armory {
    /** The armory's floor (local y) and the floor's cables' level. */
    private static final int FLOOR = Hall.STOREY + 1, CABLES = Hall.STOREY;
    /** The gear bays: their rows (local z), the stand against the east wall, the chargepad before it. */
    private static final int[] BAYS = {15, 19, 30, 34};
    private static final int STAND_X = Hall.HALF - 1, PAD_X = STAND_X - 1;
    /** The lab's cable run under this floor (home/Lab), the bays' cables meet: its column, and the rows it covers. */
    private static final int RUN_X = 28, RUN_Z0 = 17, RUN_Z1 = 32;
    /** The module board: its column, its rows, the frames' heights; the station and terminal under it. */
    private static final int BOARD_X = Hall.WING + 1, BOARD_Z0 = 17, BOARD_Z1 = 30, FRAME_X = BOARD_X + 1, FRAME_Y0 = FLOOR + 2;
    private static final int COLUMNS = 12, ROWS = 3, STATION_Z = 24, TERMINAL_Z = 26;

    private Armory() {}

    /** The bays, the board and the station, and the cables under the floor, placed (home/Hall's one pass). */
    static void build(Canvas c) {
        BlockState cable = OreWorks.block("ironvault:cable"), pad = OreWorks.block("mekanism:chargepad");
        for (int z : BAYS) {
            c.set(PAD_X, FLOOR, z, Canvas.facing(pad, c.left));
            // The pad's cable, out to the lab's run (extended to meet the end bays).
            for (int x = RUN_X; x <= PAD_X; x++) c.set(x, CABLES, z, cable);
            for (int zz = Math.min(z, RUN_Z0); zz <= Math.max(z, RUN_Z1); zz++) {
                if (zz < RUN_Z0 || zz > RUN_Z1) c.set(RUN_X, CABLES, zz, cable);
            }
        }
        // The board: dark oak, the frames go on its face once the entities can be made.
        for (int z = BOARD_Z0; z <= BOARD_Z1; z++) {
            for (int y = FLOOR; y <= FLOOR + ROWS + 1; y++) c.set(BOARD_X, y, z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        }
        // Behind the station, in the board: the cable its power comes from, and one under the floor joining it up.
        c.set(BOARD_X, FLOOR, STATION_Z, cable);
        c.set(BOARD_X, CABLES, STATION_Z, cable);
        BlockState station = Canvas.facing(OreWorks.block("mekanism:modification_station"), c.right);
        c.set(FRAME_X, FLOOR, STATION_Z, station);
        AttributeHasBounding bounding = Attribute.get(station, AttributeHasBounding.class);
        if (bounding != null) bounding.placeBoundingBlocks(c.level, c.pos(FRAME_X, FLOOR, STATION_Z), c.get(FRAME_X, FLOOR, STATION_Z));
        c.set(FRAME_X, FLOOR, TERMINAL_Z, Canvas.facing(OreWorks.block("ironvault:crafting_terminal"), c.right));
        // Their cables: under the station and the terminal, and across to the lab's run.
        for (int z = STATION_Z; z <= TERMINAL_Z; z++) c.set(FRAME_X, CABLES, z, cable);
        for (int x = FRAME_X + 1; x < RUN_X; x++) c.set(x, CABLES, TERMINAL_Z, cable);
    }

    /** The parts on the cables, the facades over them, the stands and the board's frames, once placed. */
    static void run(Canvas c) {
        for (int z : BAYS) power(c, PAD_X, CABLES, z, Direction.UP);
        power(c, BOARD_X, FLOOR, STATION_Z, c.right);
        if (c.level.getBlockEntity(c.pos(BOARD_X, FLOOR, STATION_Z)) instanceof CableBusBlockEntity behind) {
            for (Direction side : Direction.values()) behind.setFacade(side, Blocks.DARK_OAK_PLANKS.defaultBlockState());
            behind.setChanged();
        }
        face(c, BOARD_X, STATION_Z);
        for (int z : BAYS) {
            for (int x = RUN_X; x <= PAD_X; x++) face(c, x, z);
            for (int zz = Math.min(z, RUN_Z0); zz <= Math.max(z, RUN_Z1); zz++) if (zz < RUN_Z0 || zz > RUN_Z1) face(c, RUN_X, zz);
        }
        for (int z = STATION_Z; z <= TERMINAL_Z; z++) face(c, FRAME_X, z);
        for (int x = FRAME_X + 1; x < RUN_X; x++) face(c, x, TERMINAL_Z);
        ServerLevel level = c.level;
        for (int z : BAYS) {
            BlockPos at = c.pos(STAND_X, FLOOR, z);
            ArmorStand stand = new ArmorStand(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            stand.setYRot(c.left.toYRot());
            stand.setYHeadRot(c.left.toYRot());
            stand.setShowArms(true);
            level.addFreshEntity(stand);
        }
        List<Item> modules = new ArrayList<>(modules().keySet());
        if (modules.size() > COLUMNS * ROWS) EternalBlade2.LOGGER.warn("The armory's board has room for {} of {} modules", COLUMNS * ROWS, modules.size());
        int z0 = BOARD_Z0 + 1;
        for (int i = 0; i < modules.size() && i < COLUMNS * ROWS; i++) {
            BlockPos at = c.pos(FRAME_X, FRAME_Y0 + ROWS - 1 - i / COLUMNS, z0 + i % COLUMNS);
            GlowItemFrame frame = new GlowItemFrame(level, at, c.right);
            frame.setItem(new ItemStack(modules.get(i)), false);
            frame.setInvulnerable(true);
            fix(c, frame);
            level.addFreshEntity(frame);
        }
    }

    /** Every MekaSuit and Meka-Tool module, by name, and the most of it the gear can take. */
    static Map<Item, Integer> modules() {
        List<Item> items = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) if (item instanceof ItemModule) items.add(item);
        items.sort(Comparator.comparing(item -> BuiltInRegistries.ITEM.getKey(item).toString()));
        Map<Item, Integer> modules = new LinkedHashMap<>();
        for (Item item : items) modules.put(item, ((ItemModule) item).getModuleData().value().getMaxStackSize());
        return modules;
    }

    /** A frame made fixed, as a map-maker's is: what's in it stays, and it can't be turned. */
    private static void fix(Canvas c, GlowItemFrame frame) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, c.level.registryAccess());
        frame.saveWithoutId(out);
        CompoundTag tag = out.buildResult();
        tag.putBoolean("Fixed", true);
        frame.load(TagValueInput.create(ProblemReporter.DISCARDING, c.level.registryAccess(), tag));
    }

    /** A slim Interface with an FE Card on a cable beside a machine, facing it. */
    private static void power(Canvas c, int x, int y, int z, Direction toward) {
        if (!(c.level.getBlockEntity(c.pos(x, y, z)) instanceof CableBusBlockEntity bus)) return;
        if (bus.getPart(toward) == null && bus.canAddPart(toward)) bus.addPart(toward, PartType.ADVANCED_INTERFACE);
        if (bus.getPart(toward) instanceof InterfacePart port) {
            port.logic().energy().card().setItem(0, OreWorks.item("ironvault:energy_card"));
        } else {
            EternalBlade2.LOGGER.warn("The armory's Interface at {} wouldn't go on", bus.getBlockPos());
        }
        bus.setChanged();
    }

    /** A cable under the floor faced as the floor's planks, above and below. */
    private static void face(Canvas c, int x, int z) {
        if (!(c.level.getBlockEntity(c.pos(x, CABLES, z)) instanceof CableBusBlockEntity bus)) return;
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        bus.setFacade(Direction.UP, planks);
        bus.setFacade(Direction.DOWN, planks);
        bus.setChanged();
        c.level.sendBlockUpdated(bus.getBlockPos(), bus.getBlockState(), bus.getBlockState(), 3);
    }
}
