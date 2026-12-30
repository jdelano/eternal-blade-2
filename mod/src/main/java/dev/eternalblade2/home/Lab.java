package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.ironvault.bus.CableBusBlockEntity;
import dev.ironvault.bus.InterfacePart;
import dev.ironvault.bus.Part;
import dev.ironvault.bus.PartType;
import dev.ironvault.bus.TransferPart;
import dev.ironvault.iface.InterfaceLogic;
import dev.shadowsoffire.hostilenetworks.Hostile;
import dev.shadowsoffire.hostilenetworks.block.DataCenterIOPortBlock;
import dev.shadowsoffire.hostilenetworks.data.DataModel;
import dev.shadowsoffire.hostilenetworks.data.DataModelRegistry;
import dev.shadowsoffire.hostilenetworks.data.ModelTier;
import dev.shadowsoffire.hostilenetworks.data.ModelTierRegistry;
import dev.shadowsoffire.hostilenetworks.item.DataModelItem;
import dev.shadowsoffire.hostilenetworks.tile.DataCenterTileEntity;
import dev.shadowsoffire.hostilenetworks.util.IOPortMode;
import dev.shadowsoffire.placebo.dynreg.DynamicHolder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Eternal Hall's lab (DESIGN.md, "Home"): Hostile Neural Networks at its top tier. Two Data Centers stand along the east
 * side, each a 7x7x7 shell of black glass on an obsidian floor round its controller, which faces the walkway; between
 * them they run every data model there is, each Self Aware, 25 to a shell, every model's fabricator drops queued so it
 * makes each in turn. In each shell's ceiling three IO ports: power, from a slim Interface with an FE Card; prediction
 * matrices, kept topped up by a slim Interface whose Autocrafting Card has the network craft more when it runs short;
 * and the outputs, taken into the network by an Importer. Those parts sit on Iron Vault cables inside the armory's floor,
 * faced on both sides as its planks, so nothing shows in either room, and the cables run on under the floor to the
 * armory's wireless client. A lab bench, shelves and a lectern furnish the rest.
 */
public final class Lab {
    /** The shells: their west wall (local x, the controller's wall) and north wall (local z) each; 7 a side. */
    private static final int SHELL_X = 25, SIZE = 7;
    private static final int[] SHELL_Z = {15, 28};
    /** The ports' column, the middle of each shell's ceiling, and the floor above it they're served from. */
    private static final int PORT_X = SHELL_X + 3, CEILING = SIZE - 1, ABOVE = Hall.STOREY;
    /** Where the cables under the armory floor meet its wireless client (home/ServerRoom), from under it. */
    private static final int CLIENT_X = 31, CLIENT_Z = 25;
    /** The ports, north to south along each shell's middle. */
    private static final IOPortMode[] PORTS = {IOPortMode.ENERGY, IOPortMode.INPUTS, IOPortMode.OUTPUTS};

    private Lab() {}

    /** The shells, their ports, the cables over them and the room, placed (home/Hall's one pass, before its lanterns). */
    static void build(Canvas c) {
        BlockState glass = Blocks.BLACK_STAINED_GLASS.defaultBlockState(), obsidian = Blocks.OBSIDIAN.defaultBlockState();
        BlockState cable = OreWorks.block("ironvault:cable"), controller = OreWorks.block("hostilenetworks:data_center");
        BlockState port = OreWorks.block("hostilenetworks:data_center_io_port");
        for (int z0 : SHELL_Z) {
            for (int x = SHELL_X; x < SHELL_X + SIZE; x++) {
                for (int z = z0; z < z0 + SIZE; z++) {
                    for (int y = 0; y < SIZE; y++) {
                        boolean edge = x == SHELL_X || x == SHELL_X + SIZE - 1 || z == z0 || z == z0 + SIZE - 1 || y == CEILING;
                        if (y == 0) c.set(x, y, z, obsidian);
                        else if (edge) c.set(x, y, z, glass);
                        else c.air(x, y, z);
                    }
                }
            }
            if (controller.hasProperty(HorizontalDirectionalBlock.FACING)) {
                c.set(SHELL_X, 1, z0 + 3, controller.setValue(HorizontalDirectionalBlock.FACING, c.left));
            }
            for (int i = 0; i < PORTS.length; i++) {
                if (port.hasProperty(DataCenterIOPortBlock.MODE)) c.set(PORT_X, CEILING, z0 + 2 + i, port.setValue(DataCenterIOPortBlock.MODE, PORTS[i]));
            }
        }
        // Under the armory floor: a cable over each port, joined down the middle and on to the armory's client.
        for (int z = SHELL_Z[0] + 2; z <= SHELL_Z[1] + 4; z++) c.set(PORT_X, ABOVE, z, cable);
        for (int x = PORT_X + 1; x <= CLIENT_X; x++) c.set(x, ABOVE, CLIENT_Z, cable);
        room(c);
    }

    /** A lab bench in the gap between the shells, shelves along the walkway, a lectern by the east wall. */
    private static void room(Canvas c) {
        int gap = SHELL_Z[0] + SIZE, bench = gap + 2;
        BlockState top = Blocks.SMOOTH_QUARTZ.defaultBlockState(), stool = Blocks.DARK_OAK_STAIRS.defaultBlockState();
        for (int x = SHELL_X + 1; x <= SHELL_X + 5; x++) {
            c.set(x, 1, bench, top);
            if ((x - SHELL_X) % 2 == 1) c.set(x, 1, bench - 1, stool.setValue(StairBlock.FACING, c.front));
        }
        c.set(SHELL_X + 1, 2, bench, Blocks.BREWING_STAND.defaultBlockState());
        c.set(SHELL_X + 3, 2, bench, Blocks.LANTERN.defaultBlockState());
        c.set(SHELL_X + 5, 2, bench, Blocks.BREWING_STAND.defaultBlockState().setValue(BrewingStandBlock.HAS_BOTTLE[0], true));
        c.set(SHELL_X + 2, 2, bench, Blocks.FLOWER_POT.defaultBlockState());
        c.set(SHELL_X + 4, 2, bench, Blocks.CAULDRON.defaultBlockState());
        for (int z : new int[] {14, 15, 16, 17, 18, 31, 32, 33, 34, 35}) {
            for (int y = 1; y <= 2; y++) c.set(Hall.WING + 1, y, z, Blocks.BOOKSHELF.defaultBlockState());
        }
        c.set(Hall.HALF - 1, 1, bench, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, c.right));
        // Lanterns over the strips at each end, before the first shell and behind the second.
        BlockState lantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        c.set(PORT_X, Hall.STOREY - 1, SHELL_Z[0] - 1, lantern);
        c.set(PORT_X, Hall.STOREY - 1, SHELL_Z[1] + SIZE, lantern);
    }

    /** The shells filled and their ports served, once placed: models in, drops queued, the parts on the cables set. */
    static void run(Canvas c) {
        ModelTier selfAware = ModelTierRegistry.INSTANCE.getValue(Identifier.fromNamespaceAndPath("hostilenetworks", "self_aware"));
        List<DataModel> models = new ArrayList<>(DataModelRegistry.INSTANCE.getValues());
        models.sort(Comparator.comparing(m -> String.valueOf(DataModelRegistry.INSTANCE.holder(m).getId())));
        int capacity = SHELL_Z.length * DataCenterTileEntity.MODEL_SLOTS;
        if (models.size() > capacity) EternalBlade2.LOGGER.warn("The lab's Data Centers have room for {} of {} data models", capacity, models.size());
        int next = 0;
        for (int z0 : SHELL_Z) {
            if (!(c.level.getBlockEntity(c.pos(SHELL_X, 1, z0 + 3)) instanceof DataCenterTileEntity center)) {
                EternalBlade2.LOGGER.warn("The lab's Data Center at {} is missing", c.pos(SHELL_X, 1, z0 + 3));
                continue;
            }
            NonNullList<ItemStack> slots = center.getInventory().getItems();
            for (int slot = 0; slot < DataCenterTileEntity.MODEL_SLOTS && next < models.size() && selfAware != null; slot++) {
                DataModel model = models.get(next++);
                ItemStack stack = new ItemStack(Hostile.Items.DATA_MODEL);
                DataModelItem.setStoredModel(stack, model);
                DataModelItem.setData(stack, model.getRequiredData(selfAware));
                slots.set(slot, stack);
                DynamicHolder<DataModel> holder = DataModelRegistry.INSTANCE.holder(model);
                for (int drop = 0; drop < model.fabDrops().size(); drop++) center.appendToQueue(holder, drop);
            }
            center.setChanged();
            for (int i = 0; i < PORTS.length; i++) serve(c, PORT_X, z0 + 2 + i, PORTS[i]);
        }
        // Every cable under the floor faced as the floor, above and below.
        for (int z = SHELL_Z[0] + 2; z <= SHELL_Z[1] + 4; z++) face(c, PORT_X, z);
        for (int x = PORT_X + 1; x <= CLIENT_X; x++) face(c, x, CLIENT_Z);
    }

    /** The part on the cable over a port: what that port needs. */
    private static void serve(Canvas c, int x, int z, IOPortMode mode) {
        if (!(c.level.getBlockEntity(c.pos(x, ABOVE, z)) instanceof CableBusBlockEntity bus)) return;
        PartType type = mode == IOPortMode.OUTPUTS ? PartType.IMPORTER : PartType.ADVANCED_INTERFACE;
        if (bus.getPart(Direction.DOWN) == null && bus.canAddPart(Direction.DOWN)) bus.addPart(Direction.DOWN, type);
        Part part = bus.getPart(Direction.DOWN);
        if (part instanceof InterfacePart port) {
            InterfaceLogic logic = port.logic();
            if (mode == IOPortMode.ENERGY) {
                logic.energy().card().setItem(0, OreWorks.item("ironvault:energy_card"));
            } else {
                // Four stacks of matrices kept in the Data Center, and more crafted when the network runs short.
                logic.setTarget(0, OreWorks.item("hostilenetworks:prediction_matrix"));
                logic.cycleMode(0);
                logic.edit(0, 4 * 64, 0, 0);
                logic.upgrades().setItem(0, OreWorks.item("ironvault:autocrafting_card"));
            }
        } else if (part instanceof TransferPart importer) {
            Container upgrades = importer.getUpgrades();
            for (int slot = 0; slot < upgrades.getContainerSize(); slot++) {
                upgrades.setItem(slot, OreWorks.item(slot % 2 == 0 ? "ironvault:speed_upgrade" : "ironvault:stack_upgrade"));
            }
        } else {
            EternalBlade2.LOGGER.warn("The lab's {} port's part at {} wouldn't go on", mode, bus.getBlockPos());
        }
        bus.setChanged();
    }

    /** A cable under the armory floor faced as the floor's planks: on top always, underneath where it has no part. */
    private static void face(Canvas c, int x, int z) {
        if (!(c.level.getBlockEntity(c.pos(x, ABOVE, z)) instanceof CableBusBlockEntity bus)) return;
        BlockState floor = Blocks.SPRUCE_PLANKS.defaultBlockState();
        bus.setFacade(Direction.UP, floor);
        if (bus.getPart(Direction.DOWN) == null) bus.setFacade(Direction.DOWN, floor);
        bus.setChanged();
        c.level.sendBlockUpdated(bus.getBlockPos(), bus.getBlockState(), bus.getBlockState(), 3);
    }
}
