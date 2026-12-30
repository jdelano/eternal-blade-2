package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.eternalblade2.fold.RemakeTable;
import dev.ironvault.crafting.GhostChemical;
import dev.ironvault.crafting.GhostFluid;
import dev.ironvault.bus.CableBusBlockEntity;
import dev.ironvault.bus.InterfacePart;
import dev.ironvault.bus.PartType;
import dev.ironvault.iface.InterfaceLogic;
import dev.ironvault.item.ChemicalDiskItem;
import dev.ironvault.item.EnergyDiskItem;
import dev.ironvault.item.FluidDiskItem;
import dev.ironvault.setup.ModComponents;
import dev.ironvault.storage.ChemicalDiskSavedData;
import dev.ironvault.storage.ChemicalResource;
import dev.ironvault.storage.EnergyDiskSavedData;
import dev.ironvault.storage.FluidDiskSavedData;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

/**
 * Eternal Hall's ore works (DESIGN.md, "Home"): its machines built into a wall along the back of the room, each standing
 * on an Iron Vault slim Advanced Interface that joins it to the network, and the rest of the room a workshop. Each
 * Interface sits on a cable behind a steel facade, so the wall shows only steel panels and machines; each
 * carries an FE Card, powering the machine over it from the network's FE disk, and pushes in what that machine needs
 * from the network's disks; whatever a machine makes for the network it hands back down into its Interface.
 * <ul>
 *   <li>Three metal lines, one above another: Mekanism's processing at its full five times. A chemical dissolution
 *       chamber, its Interface pushing in every ore, raw ore and raw block of the metals Mekanism knows and sulfuric
 *       acid; a washer (water); a crystallizer; then ultimate injecting (hydrogen chloride), purifying (oxygen),
 *       crushing, enriching and smelting factories, each machine pushing into the next, and the ingots down into the
 *       smelting factory's Interface.</li>
 *   <li>Three gem factories, one above another: ultimate enriching factories doubling the gem ores (diamond, emerald,
 *       redstone, lapis, coal, quartz, fluorite).</li>
 *   <li>The Remaker, the Fold's unmaking run backwards, its Interface pushing in the network's ash and pulling out what
 *       it makes; and a crafting terminal, at the height of a hand.</li>
 * </ul>
 * The chemicals and the water are on Iron Vault disks in the server room (home/ServerRoom), stocked full; the cables
 * joining the Interfaces to the room's wireless client run inside the wall, behind the face, the rest of which is solid.
 * Every machine carries eight speed upgrades and eight energy upgrades.
 */
public final class OreWorks {
    /** The machine wall: its face (local z), the service run behind it, then solid to the outer wall. */
    private static final int FACE = Hall.DEPTH - 3, SERVICE = Hall.DEPTH - 2, SOLID = Hall.DEPTH - 1;
    /** The machines' heights in the wall, each with its Interface beneath it. */
    private static final int[] TIERS = {2, 4, 6};
    /** The first metal machine's column; the riser inside the wall joining the rows; the gem factories, Remaker, terminal. */
    private static final int START = -30, RISER = -22, GEMS_X = -21, REMAKER_X = -19, TERMINAL_X = -16, HAND = 2;
    /** The metal line, left to right. */
    private static final String[] METAL_LINE = {"chemical_dissolution_chamber", "chemical_washer", "chemical_crystallizer",
            "ultimate_injecting_factory", "ultimate_purifying_factory", "ultimate_crushing_factory", "ultimate_enriching_factory",
            "ultimate_smelting_factory"};
    private static final int DISSOLVE = 0, WASH = 1, INJECT = 3, PURIFY = 4, SMELT = 7;
    private static final String[] METALS = {"iron", "gold", "copper", "osmium", "tin", "lead", "uranium"};
    private static final String[] GEMS = {"diamond", "emerald", "redstone", "lapis", "coal", "quartz", "fluorite"};
    /** The chemicals the metal lines take, each on a disk of its own (home/ServerRoom). */
    private static final String ACID = "mekanism:sulfuric_acid", CHLORIDE = "mekanism:hydrogen_chloride", OXYGEN = "mekanism:oxygen";
    /** Where the room's wireless client stands: inside the wall, atop the riser (home/ServerRoom). */
    static final int[] CLIENT = {RISER, 6, SERVICE};

    private OreWorks() {}

    static BlockState block(String id) {
        BlockState state = Canvas.modBlock(id);
        return state == null ? Blocks.AIR.defaultBlockState() : state;
    }

    static ItemStack item(String id) {
        Identifier key = Identifier.parse(id);
        return BuiltInRegistries.ITEM.containsKey(key) ? new ItemStack(BuiltInRegistries.ITEM.getValue(key)) : ItemStack.EMPTY;
    }

    /** The wall and the workshop, placed (home/Hall's one pass). */
    static void build(Canvas c) {
        BlockState cable = block("ironvault:cable");
        BlockState panel = block("mekanism:steel_casing"), wall = Blocks.QUARTZ_BRICKS.defaultBlockState();
        int x0 = -Hall.HALF + 1, x1 = -Hall.INNER - 1;
        // The wall: steel panels in its face, solid behind; the machines and their Interfaces go in after.
        for (int x = x0; x <= x1; x++) {
            for (int y = 1; y < Hall.STOREY; y++) {
                c.set(x, y, FACE, panel);
                c.set(x, y, SERVICE, wall);
                c.set(x, y, SOLID, wall);
            }
        }
        for (int y : TIERS) {
            for (int i = 0; i < METAL_LINE.length; i++) {
                c.set(START + i, y, FACE, Canvas.facing(block("mekanism:" + METAL_LINE[i]), c.front));
                c.set(START + i, y - 1, FACE, cable);
            }
            c.set(GEMS_X, y, FACE, Canvas.facing(block("mekanism:ultimate_enriching_factory"), c.front));
            c.set(GEMS_X, y - 1, FACE, cable);
            // Inside the wall: each row of Interfaces joined to the riser.
            c.set(START + METAL_LINE.length - 1, y - 1, SERVICE, cable);
            c.set(GEMS_X, y - 1, SERVICE, cable);
        }
        c.set(REMAKER_X, HAND, FACE, Canvas.facing(block("eternalblade2:remaker"), c.front));
        c.set(REMAKER_X, HAND - 1, FACE, cable);
        c.set(TERMINAL_X, HAND, FACE, Canvas.facing(block("ironvault:crafting_terminal"), c.front));
        c.fill(RISER, 1, SERVICE, RISER, 5, SERVICE, cable);
        c.fill(GEMS_X, 1, SERVICE, TERMINAL_X, 1, SERVICE, cable);
        c.set(TERMINAL_X, HAND, SERVICE, cable);
        // The room's wireless client, atop the riser (the wall went up over where home/ServerRoom put it).
        c.set(CLIENT[0], CLIENT[1], CLIENT[2], block("ironvault:advanced_wireless_client"));
        workshop(c);
    }

    /**
     * The workshop in front of the wall: a workbench island with stools, barrels along the front wall either side of
     * the door, shelves by the dining hall's door, a lectern and a cauldron by the west wall, a runner before the wall.
     */
    private static void workshop(Canvas c) {
        BlockState stool = Blocks.SPRUCE_STAIRS.defaultBlockState(), barrel = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
        for (int x = -30; x <= -14; x++) c.set(x, 1, FACE - 1, Blocks.GRAY_CARPET.defaultBlockState());
        BlockState[] bench = {Blocks.CRAFTING_TABLE.defaultBlockState(), Blocks.SMITHING_TABLE.defaultBlockState(),
                Blocks.FLETCHING_TABLE.defaultBlockState(), Blocks.STONECUTTER.defaultBlockState().setValue(StonecutterBlock.FACING, c.front),
                Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, c.right),
                Blocks.SPRUCE_PLANKS.defaultBlockState()};
        int bz = 49;
        for (int i = 0; i < bench.length; i++) c.set(-27 + i, 1, bz, bench[i]);
        c.set(-23, 2, bz, Blocks.LANTERN.defaultBlockState());
        c.set(-21, 2, bz, Blocks.FLOWER_POT.defaultBlockState());
        for (int x = -27; x <= -21; x += 2) {
            c.set(x, 1, bz - 1, stool.setValue(StairBlock.FACING, c.front));
            c.set(x, 1, bz + 1, stool.setValue(StairBlock.FACING, c.back));
        }
        for (int x : new int[] {-31, -30, -29, -28, -27, -26, -18, -17, -16, -15, -14}) {
            c.set(x, 1, Hall.DEPTH - Hall.RANGE + 1, barrel);
            if (x % 2 == 0) c.set(x, 2, Hall.DEPTH - Hall.RANGE + 1, barrel);
        }
        for (int z = Hall.DEPTH - Hall.RANGE + 2; z <= Hall.DEPTH - Hall.RANGE + 4; z++) {
            for (int y = 1; y <= 2; y++) c.set(-Hall.INNER - 1, y, z, Blocks.BOOKSHELF.defaultBlockState());
            c.set(-Hall.INNER - 1, 3, z, Blocks.FLOWER_POT.defaultBlockState());
        }
        c.set(-31, 1, 48, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, c.right));
        c.set(-31, 1, 50, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        c.set(-31, 1, 51, Blocks.GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE, AttachFace.FLOOR).setValue(GrindstoneBlock.FACING, c.right));
    }

    /** The works switched on, once placed: each Interface carded and listed, each machine configured and upgraded. */
    static void run(Canvas c) {
        List<ItemStack> ores = tagged(METALS, "c:ores/", "c:raw_materials/", "c:storage_blocks/raw_");
        List<ItemStack> gems = tagged(GEMS, "c:ores/");
        for (int y : TIERS) {
            for (int i = 0; i < METAL_LINE.length; i++) {
                List<ItemStack> push = new ArrayList<>();
                switch (i) {
                    case DISSOLVE -> {
                        push.add(chemical(ACID));
                        push.addAll(ores);
                    }
                    case WASH -> push.add(GhostFluid.stack(FluidResource.of(Fluids.WATER), 1000));
                    case INJECT -> push.add(chemical(CHLORIDE));
                    case PURIFY -> push.add(chemical(OXYGEN));
                    default -> { }
                }
                port(c, START + i, y - 1, push, List.of());
            }
            line(c, y);
            port(c, GEMS_X, y - 1, gems, List.of());
            if (c.level.getBlockEntity(c.pos(GEMS_X, y, FACE)) instanceof TileEntityConfigurableMachine factory) {
                TileComponentConfig config = factory.getConfig();
                // Ores in from the Interface under it, gems back out into it.
                if (!set(config, TransmissionType.ITEM, c.front, Direction.DOWN, DataType.INPUT_OUTPUT)) {
                    EternalBlade2.LOGGER.warn("The ore works' gem factory at {} won't both take and give through one side", factory.getBlockPos());
                }
                switchOn(c.level, factory, config);
            }
        }
        List<ItemStack> makes = new ArrayList<>();
        for (Item made : RemakeTable.makes()) makes.add(new ItemStack(made));
        port(c, REMAKER_X, HAND - 1, List.of(item("eternalblade2:ash")), makes);
    }

    /** Every item in some tags, a tag for each name after each prefix (c:ores/iron, c:raw_materials/iron...). */
    private static List<ItemStack> tagged(String[] names, String... prefixes) {
        Set<Item> items = new LinkedHashSet<>();
        for (String name : names) {
            for (String prefix : prefixes) {
                TagKey<Item> tag = TagKey.create(Registries.ITEM, Identifier.parse(prefix + name));
                for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) items.add(holder.value());
            }
        }
        List<ItemStack> stacks = new ArrayList<>();
        for (Item item : items) stacks.add(new ItemStack(item));
        return stacks;
    }

    private static ItemStack chemical(String id) {
        return GhostChemical.stack(ChemicalResource.of(Identifier.parse(id)), 1000);
    }

    /**
     * A machine's Interface: a slim Advanced Interface on the cable under it, facing up into it, behind a steel facade;
     * an FE Card to power the machine, Stack Upgrades for room, and its entries (what it pushes into the machine from
     * the network, then what it pulls out of the machine into the network).
     */
    private static void port(Canvas c, int x, int y, List<ItemStack> push, List<ItemStack> pull) {
        if (!(c.level.getBlockEntity(c.pos(x, y, FACE)) instanceof CableBusBlockEntity bus)) {
            EternalBlade2.LOGGER.warn("The ore works' cable at {} is missing", c.pos(x, y, FACE));
            return;
        }
        if (bus.getPart(Direction.UP) == null && bus.canAddPart(Direction.UP)) bus.addPart(Direction.UP, PartType.ADVANCED_INTERFACE);
        if (!(bus.getPart(Direction.UP) instanceof InterfacePart port)) {
            EternalBlade2.LOGGER.warn("The ore works' Interface at {} wouldn't go on", bus.getBlockPos());
            return;
        }
        bus.setFacade(c.front, block("mekanism:steel_casing"));
        InterfaceLogic logic = port.logic();
        logic.energy().card().setItem(0, item("ironvault:energy_card"));
        int wanted = push.size() + pull.size(), entries = Math.min(wanted, InterfaceLogic.MAX_ENTRIES);
        if (wanted > entries) EternalBlade2.LOGGER.warn("The ore works' Interface at {} only had room for {} of {} entries", bus.getBlockPos(), entries, wanted);
        for (int slot = 0; slot < (entries + InterfaceLogic.COLUMNS - 1) / InterfaceLogic.COLUMNS - 1; slot++) {
            logic.upgrades().setItem(slot, item("ironvault:stack_upgrade"));
        }
        int entry = 0;
        for (ItemStack target : push) {
            if (entry >= entries) break;
            logic.setTarget(entry, target);
            logic.cycleMode(entry++);
        }
        for (ItemStack target : pull) {
            if (entry >= entries) break;
            logic.setTarget(entry, target);
            logic.cycleMode(entry);
            logic.cycleMode(entry++);
        }
        bus.setChanged();
        c.level.sendBlockUpdated(bus.getBlockPos(), bus.getBlockState(), bus.getBlockState(), 3);
    }

    /**
     * One metal line switched on: each machine taking what it needs from the Interface under it and from the machine
     * before it, and giving to the one after; the smelting factory's ingots down into its Interface.
     */
    private static void line(Canvas c, int y) {
        ServerLevel level = c.level;
        Direction down = Direction.DOWN, facing = c.front;
        for (int i = 0; i < METAL_LINE.length; i++) {
            if (!(level.getBlockEntity(c.pos(START + i, y, FACE)) instanceof TileEntityConfigurableMachine machine)) continue;
            TileComponentConfig config = machine.getConfig();
            switch (i) {
                case DISSOLVE -> {
                    set(config, TransmissionType.ITEM, facing, down, DataType.INPUT);
                    set(config, TransmissionType.CHEMICAL, facing, down, DataType.INPUT);
                    set(config, TransmissionType.CHEMICAL, facing, c.right, DataType.OUTPUT);
                }
                case WASH -> {
                    set(config, TransmissionType.FLUID, facing, down, DataType.INPUT);
                    set(config, TransmissionType.CHEMICAL, facing, c.left, DataType.INPUT);
                    set(config, TransmissionType.CHEMICAL, facing, c.right, DataType.OUTPUT);
                }
                case 2 -> {
                    set(config, TransmissionType.CHEMICAL, facing, c.left, DataType.INPUT);
                    set(config, TransmissionType.ITEM, facing, c.right, DataType.OUTPUT);
                }
                default -> {
                    set(config, TransmissionType.ITEM, facing, c.left, DataType.INPUT);
                    set(config, TransmissionType.ITEM, facing, i == SMELT ? down : c.right, DataType.OUTPUT);
                    if (i == INJECT || i == PURIFY) {
                        set(config, TransmissionType.CHEMICAL, facing, down, DataType.INPUT);
                    }
                }
            }
            switchOn(level, machine, config);
        }
    }

    /** A machine's power taken from every side, its upgrades in, its outputs pushing. */
    private static void switchOn(ServerLevel level, TileEntityMekanism machine, TileComponentConfig config) {
        switchOn(level, machine, config, true);
    }

    /** A machine's power taken from every side and its upgrades in; its outputs pushing, or left for something to take. */
    static void switchOn(ServerLevel level, TileEntityMekanism machine, TileComponentConfig config, boolean eject) {
        ConfigInfo energy = config.getConfig(TransmissionType.ENERGY);
        if (energy != null) for (RelativeSide side : RelativeSide.values()) energy.setDataType(DataType.INPUT, side);
        for (TransmissionType type : new TransmissionType[] {TransmissionType.ITEM, TransmissionType.CHEMICAL}) {
            ConfigInfo info = config.getConfig(type);
            if (info != null) info.setEjecting(eject);
        }
        if (machine.supportsUpgrades()) {
            for (Upgrade upgrade : new Upgrade[] {Upgrade.SPEED, Upgrade.ENERGY}) {
                if (machine.getComponent().supports(upgrade)) machine.getComponent().addUpgrades(upgrade, upgrade.getMax());
            }
        }
        level.invalidateCapabilities(machine.getBlockPos());
        machine.setChanged();
    }

    static boolean set(TileComponentConfig config, TransmissionType type, Direction facing, Direction side, DataType data) {
        ConfigInfo info = config.getConfig(type);
        return info != null && info.supports(data) && info.setDataType(data, RelativeSide.fromDirections(facing, side));
    }

    /**
     * The disks the works run on, for the server room's first drive (home/ServerRoom): an FE disk (a network on
     * creative power keeps its FE disks full) and full cosmic disks of sulfuric acid, hydrogen chloride, oxygen and water.
     */
    static List<ItemStack> disks(MinecraftServer server) {
        List<ItemStack> disks = new ArrayList<>();
        if (item("ironvault:cosmic_energy_disk").getItem() instanceof EnergyDiskItem power) {
            disks.add(disk(power, id -> EnergyDiskSavedData.get(server).set(id, power.capacity())));
        }
        if (item("ironvault:cosmic_chemical_disk").getItem() instanceof ChemicalDiskItem chemicals) {
            ChemicalDiskSavedData files = ChemicalDiskSavedData.get(server);
            for (String chemical : new String[] {ACID, CHLORIDE, OXYGEN}) {
                disks.add(disk(chemicals, id -> files.getOrCreate(id).insert(ChemicalResource.of(Identifier.parse(chemical)),
                        chemicals.capacity(), chemicals.capacity(), chemicals.maxTypes(), false)));
            }
            files.setDirty();
        }
        if (item("ironvault:cosmic_fluid_disk").getItem() instanceof FluidDiskItem fluids) {
            FluidDiskSavedData files = FluidDiskSavedData.get(server);
            disks.add(disk(fluids, id -> files.getOrCreate(id).insert(FluidResource.of(Fluids.WATER), fluids.capacity(), fluids.capacity(),
                    fluids.maxTypes(), false)));
            files.setDirty();
        }
        if (disks.size() < 5) EternalBlade2.LOGGER.warn("Only {} of the ore works' 5 disks could be made", disks.size());
        return disks;
    }

    private static ItemStack disk(Item item, java.util.function.Consumer<UUID> fill) {
        ItemStack stack = new ItemStack(item);
        UUID id = UUID.randomUUID();
        stack.set(ModComponents.DISK_ID.get(), id);
        fill.accept(id);
        return stack;
    }
}
