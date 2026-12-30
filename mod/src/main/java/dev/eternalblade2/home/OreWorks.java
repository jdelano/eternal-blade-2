package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.ironvault.bus.CableBusBlockEntity;
import dev.ironvault.bus.Part;
import dev.ironvault.bus.PartType;
import dev.ironvault.bus.TransferPart;
import java.util.List;
import mekanism.api.MekanismAPI;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.TileEntityFluidTank;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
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
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Eternal Hall's ore works (DESIGN.md, "Home"), fed from the network and back into it: its machines built into a wall
 * along the back of the room, the rest of the room a workshop. Set into the wall's face, each line runs left to right
 * from an Iron Vault exporter port to an interface, each machine pushing into the next:
 * <ul>
 *   <li>Three metal lines, one above another: Mekanism's processing at its full five times. The exporter feeds each
 *       every ore, raw ore and raw block of the metals Mekanism knows from the network; a chemical dissolution chamber,
 *       a washer and a crystallizer, then ultimate injecting, purifying, crushing, enriching and smelting factories;
 *       and the ingots go back into the network through the interface. In the bands between the lines, creative tanks
 *       give the sulfuric acid, hydrogen chloride and oxygen to the machines above and below them, and the water to the
 *       washer below.</li>
 *   <li>The gem line: an ultimate enriching factory doubling the gem ores (diamond, emerald, redstone, lapis, coal,
 *       quartz, fluorite); the Remaker, the Fold's unmaking run backwards, fed the network's ash and its makings taken
 *       back; and a crafting terminal, at the height of a hand.</li>
 * </ul>
 * Behind the face, inside the wall, Mekanism cables bring the power from the Flux network to every machine (Iron Vault
 * has no card to carry power), and Iron Vault cables join the ports to the room's wireless client; the rest of the wall
 * is solid. Every machine carries eight speed upgrades and eight energy upgrades.
 */
public final class OreWorks {
    /** The machine wall: its face (local z), the service run behind it, then solid to the outer wall. */
    private static final int FACE = Hall.DEPTH - 3, SERVICE = Hall.DEPTH - 2, SOLID = Hall.DEPTH - 1;
    /** The metal lines' heights in the wall, and where they run (the exporter port at START, the interface at END). */
    private static final int[] TIERS = {1, 3, 5};
    private static final int START = -30, END = -21, EAST = -19, GEM_Y = 1, REMAKER_Y = 3, TERMINAL_X = -15, TERMINAL_Y = 2;
    /** The metal line, left to right after its exporter; the gem line's one machine. */
    private static final String[] METAL_LINE = {"chemical_dissolution_chamber", "chemical_washer", "chemical_crystallizer",
            "ultimate_injecting_factory", "ultimate_purifying_factory", "ultimate_crushing_factory", "ultimate_enriching_factory",
            "ultimate_smelting_factory"};
    /** What each line's exporter takes from the network. */
    private static final String METAL_TAGS = "c:raw_materials c:ores/iron c:ores/gold c:ores/copper c:ores/osmium c:ores/tin c:ores/lead c:ores/uranium";
    /** The raw blocks the metal line takes too, by name (a filter's tags only run to 200 letters). */
    private static final String[] RAW_BLOCKS = {"minecraft:raw_iron_block", "minecraft:raw_gold_block", "minecraft:raw_copper_block",
            "mekanism:block_raw_osmium", "mekanism:block_raw_tin", "mekanism:block_raw_lead", "mekanism:block_raw_uranium"};
    private static final String GEM_TAGS = "c:ores/diamond c:ores/emerald c:ores/redstone c:ores/lapis c:ores/coal c:ores/quartz c:ores/fluorite";
    /** The creative tanks over the metal line: which machine (index), and what. */
    private static final String[][] TANKS = {{"0", "mekanism:sulfuric_acid"}, {"3", "mekanism:hydrogen_chloride"}, {"4", "mekanism:oxygen"}};
    private static final int WATER = 1;
    /** The Flux Points powering the wall's cables, inside the wall (home/PowerHall joins them to the network). */
    static final List<int[]> FEEDS = List.of(new int[] {-25, 3, SOLID}, new int[] {EAST + 1, 2, SOLID});
    /** Where the room's wireless client stands: inside the wall, on the cable joining the ports (home/ServerRoom). */
    static final int[] CLIENT = {-20, 6, SERVICE};

    private OreWorks() {}

    private static BlockState block(String id) {
        BlockState state = Canvas.modBlock(id);
        return state == null ? Blocks.AIR.defaultBlockState() : state;
    }

    /** The wall and the workshop, placed (home/Hall's one pass). */
    static void build(Canvas c) {
        BlockState cable = block("ironvault:cable"), face = block("ironvault:interface");
        BlockState power = block("mekanism:ultimate_universal_cable"), panel = block("mekanism:steel_casing");
        BlockState wall = Blocks.QUARTZ_BRICKS.defaultBlockState(), chemical = block("mekanism:creative_chemical_tank");
        int x0 = -Hall.HALF + 1, x1 = -Hall.INNER - 1;
        // The wall: steel panels in its face, solid behind; the machines and services go in after.
        for (int x = x0; x <= x1; x++) {
            for (int y = 1; y < Hall.STOREY; y++) {
                c.set(x, y, FACE, panel);
                c.set(x, y, SERVICE, wall);
                c.set(x, y, SOLID, wall);
            }
        }
        // The metal lines, one above another, the tanks in the bands between them.
        for (int y : TIERS) {
            c.set(START, y, FACE, cable);
            for (int i = 0; i < METAL_LINE.length; i++) c.set(START + 1 + i, y, FACE, Canvas.facing(block("mekanism:" + METAL_LINE[i]), c.front));
            c.set(END, y, FACE, face);
        }
        for (int band : new int[] {2, 4}) {
            for (String[] tank : TANKS) c.set(START + 1 + Integer.parseInt(tank[0]), band, FACE, chemical);
        }
        for (int band : new int[] {2, 4, 6}) c.set(START + 1 + WATER, band, FACE, block("mekanism:creative_fluid_tank"));
        // The gem line, the Remaker and the terminal.
        c.set(EAST, GEM_Y, FACE, cable);
        c.set(EAST + 1, GEM_Y, FACE, Canvas.facing(block("mekanism:ultimate_enriching_factory"), c.front));
        c.set(EAST + 2, GEM_Y, FACE, face);
        c.set(EAST, REMAKER_Y, FACE, cable);
        c.set(EAST + 1, REMAKER_Y, FACE, Canvas.facing(block("eternalblade2:remaker"), c.front));
        c.set(EAST + 2, REMAKER_Y, FACE, cable);
        c.set(TERMINAL_X, TERMINAL_Y, FACE, Canvas.facing(block("ironvault:crafting_terminal"), c.front));
        // Inside the wall: power behind every machine, the network behind every port, joined along the top.
        for (int x = START + 1; x < END; x++) for (int y = 1; y <= 5; y++) c.set(x, y, SERVICE, power);
        for (int y = GEM_Y; y <= REMAKER_Y; y++) c.set(EAST + 1, y, SERVICE, power);
        for (int x : new int[] {START, END}) for (int y = 1; y <= 6; y++) c.set(x, y, SERVICE, cable);
        for (int x : new int[] {EAST, EAST + 2}) for (int y = 1; y <= 6; y++) c.set(x, y, SERVICE, cable);
        for (int y = TERMINAL_Y; y <= 6; y++) c.set(TERMINAL_X, y, SERVICE, cable);
        c.fill(START, 6, SERVICE, TERMINAL_X, 6, SERVICE, cable);
        for (int[] at : FEEDS) c.set(at[0], at[1], at[2], block("fluxnetworks:flux_point"));
        // The room's wireless client, on that cable (the wall went up over where home/ServerRoom put it).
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

    /** The lines switched on, once placed: the buses set, the machines configured and upgraded, the tanks filled. */
    static void run(Canvas c) {
        ServerLevel level = c.level;
        for (int y : TIERS) bus(c, START, y, c.right, PartType.EXPORTER, METAL_TAGS, RAW_BLOCKS);
        bus(c, EAST, GEM_Y, c.right, PartType.EXPORTER, GEM_TAGS, null);
        bus(c, EAST, REMAKER_Y, c.right, PartType.EXPORTER, null, new String[] {"eternalblade2:ash"});
        bus(c, EAST + 2, REMAKER_Y, c.left, PartType.IMPORTER, null, null);
        for (int y : TIERS) line(c, y);
        if (level.getBlockEntity(c.pos(EAST + 1, GEM_Y, FACE)) instanceof TileEntityConfigurableMachine factory) {
            set(factory.getConfig(), TransmissionType.ITEM, c.front, c.left, DataType.INPUT);
            set(factory.getConfig(), TransmissionType.ITEM, c.front, c.right, DataType.OUTPUT);
            switchOn(level, factory, factory.getConfig());
        }
        for (int band : new int[] {2, 4}) {
            for (String[] tank : TANKS) {
                if (!(level.getBlockEntity(c.pos(START + 1 + Integer.parseInt(tank[0]), band, FACE)) instanceof TileEntityChemicalTank creative)) continue;
                Chemical chemical = MekanismAPI.CHEMICAL_REGISTRY.getValue(Identifier.parse(tank[1]));
                for (IChemicalTank inside : creative.getChemicalTanks(null)) inside.setStack(new ChemicalStack(chemical, inside.getCapacity()));
                ConfigInfo info = creative.getConfig().getConfig(TransmissionType.CHEMICAL);
                if (info != null) {
                    // Into the machines above and below.
                    info.setDataType(DataType.OUTPUT, RelativeSide.BOTTOM);
                    info.setDataType(DataType.OUTPUT, RelativeSide.TOP);
                    info.setEjecting(true);
                }
                level.invalidateCapabilities(creative.getBlockPos());
                creative.setChanged();
            }
        }
        for (int band : new int[] {2, 4, 6}) {
            if (level.getBlockEntity(c.pos(START + 1 + WATER, band, FACE)) instanceof TileEntityFluidTank water) {
                water.fluidTank.setStack(new FluidStack(Fluids.WATER, water.fluidTank.getCapacity()));
                // A fluid tank only pours into what's below it while it's switched on.
                water.setActive(true);
                water.setChanged();
            }
        }
    }

    /** One metal line switched on: each machine taking from the last and giving to the next, gases from the bands. */
    private static void line(Canvas c, int y) {
        ServerLevel level = c.level;
        for (int i = 0; i < METAL_LINE.length; i++) {
            if (!(level.getBlockEntity(c.pos(START + 1 + i, y, FACE)) instanceof TileEntityConfigurableMachine machine)) continue;
            Direction facing = c.front;
            TileComponentConfig config = machine.getConfig();
            set(config, TransmissionType.ITEM, facing, c.left, DataType.INPUT);
            set(config, TransmissionType.ITEM, facing, c.right, DataType.OUTPUT);
            switch (i) {
                case 0 -> {
                    set(config, TransmissionType.CHEMICAL, facing, Direction.UP, DataType.INPUT);
                    set(config, TransmissionType.CHEMICAL, facing, Direction.DOWN, DataType.INPUT);
                    set(config, TransmissionType.CHEMICAL, facing, c.right, DataType.OUTPUT);
                }
                case 1 -> {
                    set(config, TransmissionType.FLUID, facing, Direction.UP, DataType.INPUT);
                    set(config, TransmissionType.CHEMICAL, facing, c.left, DataType.INPUT);
                    set(config, TransmissionType.CHEMICAL, facing, c.right, DataType.OUTPUT);
                }
                case 2 -> set(config, TransmissionType.CHEMICAL, facing, c.left, DataType.INPUT);
                case 3, 4 -> {
                    set(config, TransmissionType.CHEMICAL, facing, Direction.UP, DataType.INPUT);
                    set(config, TransmissionType.CHEMICAL, facing, Direction.DOWN, DataType.INPUT);
                }
                default -> { }
            }
            switchOn(level, machine, config);
        }
    }

    /** A machine's power taken from every side, its upgrades in, its outputs pushing. */
    private static void switchOn(ServerLevel level, TileEntityMekanism machine, TileComponentConfig config) {
        ConfigInfo energy = config.getConfig(TransmissionType.ENERGY);
        if (energy != null) for (RelativeSide side : RelativeSide.values()) energy.setDataType(DataType.INPUT, side);
        for (TransmissionType type : new TransmissionType[] {TransmissionType.ITEM, TransmissionType.CHEMICAL}) {
            ConfigInfo info = config.getConfig(type);
            if (info != null) info.setEjecting(true);
        }
        if (machine.supportsUpgrades()) {
            for (Upgrade upgrade : new Upgrade[] {Upgrade.SPEED, Upgrade.ENERGY}) {
                if (machine.getComponent().supports(upgrade)) machine.getComponent().addUpgrades(upgrade, upgrade.getMax());
            }
        }
        level.invalidateCapabilities(machine.getBlockPos());
        machine.setChanged();
    }

    private static void set(TileComponentConfig config, TransmissionType type, Direction facing, Direction side, DataType data) {
        ConfigInfo info = config.getConfig(type);
        if (info != null && info.supports(data)) info.setDataType(data, RelativeSide.fromDirections(facing, side));
    }

    /** An exporter or importer on a cable, facing a machine: filtered by tags, by an item, or (importer) taking all. */
    private static void bus(Canvas c, int x, int y, Direction side, PartType type, String tags, String[] items) {
        if (!(c.level.getBlockEntity(c.pos(x, y, FACE)) instanceof CableBusBlockEntity bus)) return;
        if (bus.getPart(side) == null && bus.canAddPart(side)) bus.addPart(side, type);
        Part part = bus.getPart(side);
        if (!(part instanceof TransferPart transfer)) {
            EternalBlade2.LOGGER.warn("The ore works' {} at {} wouldn't go on", type, bus.getBlockPos());
            return;
        }
        // Iron Vault reads a tag in a filter as "#" and its name.
        if (tags != null) transfer.setTags(java.util.Arrays.stream(tags.split(" ")).map(tag -> "#" + tag).collect(java.util.stream.Collectors.joining(" ")));
        if (items != null) {
            int slot = 0;
            for (String item : items) {
                Identifier key = Identifier.parse(item);
                if (BuiltInRegistries.ITEM.containsKey(key) && slot < transfer.getFilter().getContainerSize()) transfer.setFilter(slot++, new ItemStack(BuiltInRegistries.ITEM.getValue(key)));
            }
        }
        if (tags != null || items != null) transfer.setWhitelist(true);
        if (tags != null && !transfer.tags().text().equals(transfer.tags().text().trim()) || tags != null && transfer.tags().isEmpty()) {
            EternalBlade2.LOGGER.warn("The ore works' {} at {} didn't take its tags", type, bus.getBlockPos());
        }
        Container upgrades = transfer.getUpgrades();
        for (int slot = 0; slot < upgrades.getContainerSize(); slot++) {
            String upgrade = slot % 2 == 0 ? "ironvault:speed_upgrade" : "ironvault:stack_upgrade";
            upgrades.setItem(slot, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(upgrade))));
        }
        bus.setChanged();
    }

    /** The metal line's machines, for checking on them. */
    static List<BlockPos> machines(Canvas c) {
        List<BlockPos> machines = new java.util.ArrayList<>();
        for (int y : TIERS) for (int i = 0; i < METAL_LINE.length; i++) machines.add(c.pos(START + 1 + i, y, FACE));
        return machines;
    }
}
