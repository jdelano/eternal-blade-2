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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Eternal Hall's ore works (DESIGN.md, "Home"), fed from the network and back into it, on an industrial floor. Rows of
 * machines facing the room, each pushing into the next:
 * <ul>
 *   <li>Three metal lines side by side: Mekanism's processing at its full five times. An Iron Vault exporter feeds it every ore, raw
 *       ore and raw block of the metals Mekanism knows from the network; a chemical dissolution chamber, a washer and a
 *       crystallizer, then ultimate injecting, purifying, crushing, enriching and smelting factories; and the ingots go
 *       back into the network through an interface. Creative tanks over the machines give the sulfuric acid, water,
 *       hydrogen chloride and oxygen.</li>
 *   <li>The gem line: an ultimate enriching factory doubling the gem ores (diamond, emerald, redstone, lapis, coal,
 *       quartz, fluorite).</li>
 *   <li>The Remaker, the Fold's unmaking run backwards: fed the network's ash, its makings taken back.</li>
 * </ul>
 * Every machine carries eight speed upgrades and eight energy upgrades. Power comes from the Flux network
 * ({@link #FEEDS}); the lines join the Iron Vault network under the floor, and it through the room's wireless client.
 */
public final class OreWorks {
    /** The three metal lines' rows (local z), each with its power cable behind it; where the lines start. */
    private static final int[] METAL_ROWS = {46, 49, 52};
    private static final int START = -30, EAST = -18, GEM_Z = 46, REMAKER_Z = 52;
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
    /** The Flux Points powering the lines (home/PowerHall joins them to the network). */
    static final List<int[]> FEEDS = List.of(new int[] {START + METAL_LINE.length + 2, 1, METAL_ROWS[0] + 1},
            new int[] {START + METAL_LINE.length + 2, 1, METAL_ROWS[1] + 1}, new int[] {START + METAL_LINE.length + 2, 1, METAL_ROWS[2] + 1},
            new int[] {EAST + 1, 1, GEM_Z + 1}, new int[] {EAST + 1, 1, REMAKER_Z + 1});
    /** Where the room's wireless client stands: beside the middle metal line's output (home/ServerRoom). */
    static final int[] CLIENT = {START + METAL_LINE.length + 2, 1, METAL_ROWS[1]};

    private OreWorks() {}

    private static BlockState block(String id) {
        BlockState state = Canvas.modBlock(id);
        return state == null ? Blocks.AIR.defaultBlockState() : state;
    }

    /** The lines, placed (home/Hall's one pass). */
    static void build(Canvas c) {
        BlockState cable = block("ironvault:cable"), face = block("ironvault:interface");
        BlockState power = block("mekanism:ultimate_universal_cable");
        // An industrial floor, as in the power hall.
        for (int x = -Hall.HALF + 1; x < -Hall.INNER; x++) {
            for (int z = Hall.DEPTH - Hall.RANGE + 1; z < Hall.DEPTH; z++) {
                c.set(x, 0, z, Math.floorMod(x + z, 2) == 0 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
        // The metal lines: exporter, machines, interface; tanks above; power behind; the network beneath.
        int end = START + METAL_LINE.length + 1;
        for (int z : METAL_ROWS) {
            c.set(START, 1, z, cable);
            for (int i = 0; i < METAL_LINE.length; i++) c.set(START + 1 + i, 1, z, Canvas.facing(block("mekanism:" + METAL_LINE[i]), c.front));
            c.set(end, 1, z, face);
            for (String[] tank : TANKS) c.set(START + 1 + Integer.parseInt(tank[0]), 2, z, block("mekanism:creative_chemical_tank"));
            c.set(START + 1 + WATER, 2, z, block("mekanism:creative_fluid_tank"));
            for (int x = START; x <= end; x++) c.set(x, 1, z + 1, power);
            c.fill(START, 0, z, end, 0, z, cable);
        }
        // A conduit along the west wall joining the lines' exporters.
        c.fill(START - 1, 1, METAL_ROWS[0], START - 1, 1, METAL_ROWS[METAL_ROWS.length - 1], cable);
        // The gem line and the Remaker, at the east end, each joined to the nearest metal line's output.
        c.set(EAST, 1, GEM_Z, cable);
        c.set(EAST + 1, 1, GEM_Z, Canvas.facing(block("mekanism:ultimate_enriching_factory"), c.front));
        c.set(EAST + 2, 1, GEM_Z, face);
        c.set(EAST, 1, REMAKER_Z, cable);
        c.set(EAST + 1, 1, REMAKER_Z, Canvas.facing(block("eternalblade2:remaker"), c.front));
        c.set(EAST + 2, 1, REMAKER_Z, cable);
        for (int z : new int[] {GEM_Z, REMAKER_Z}) c.fill(end, 0, z, EAST + 2, 0, z, cable);
        for (int[] at : FEEDS) c.set(at[0], at[1], at[2], block("fluxnetworks:flux_point"));
    }

    /** The lines switched on, once placed: the buses set, the machines configured and upgraded, the tanks filled. */
    static void run(Canvas c) {
        ServerLevel level = c.level;
        for (int z : METAL_ROWS) bus(c, START, z, c.right, PartType.EXPORTER, METAL_TAGS, RAW_BLOCKS);
        bus(c, EAST, GEM_Z, c.right, PartType.EXPORTER, GEM_TAGS, null);
        bus(c, EAST, REMAKER_Z, c.right, PartType.EXPORTER, null, new String[] {"eternalblade2:ash"});
        bus(c, EAST + 2, REMAKER_Z, c.left, PartType.IMPORTER, null, null);
        for (int z : METAL_ROWS) line(c, z);
        if (level.getBlockEntity(c.pos(EAST + 1, 1, GEM_Z)) instanceof TileEntityConfigurableMachine factory) {
            set(factory.getConfig(), TransmissionType.ITEM, c.front, c.left, DataType.INPUT);
            set(factory.getConfig(), TransmissionType.ITEM, c.front, c.right, DataType.OUTPUT);
            switchOn(level, factory, factory.getConfig());
        }
    }

    /** One metal line switched on: each machine taking from the last and giving to the next, its tanks filled. */
    private static void line(Canvas c, int z) {
        ServerLevel level = c.level;
        for (int i = 0; i < METAL_LINE.length; i++) {
            if (!(level.getBlockEntity(c.pos(START + 1 + i, 1, z)) instanceof TileEntityConfigurableMachine machine)) continue;
            Direction facing = c.front;
            TileComponentConfig config = machine.getConfig();
            set(config, TransmissionType.ITEM, facing, c.left, DataType.INPUT);
            set(config, TransmissionType.ITEM, facing, c.right, DataType.OUTPUT);
            switch (i) {
                case 0 -> {
                    set(config, TransmissionType.CHEMICAL, facing, Direction.UP, DataType.INPUT);
                    set(config, TransmissionType.CHEMICAL, facing, c.right, DataType.OUTPUT);
                }
                case 1 -> {
                    set(config, TransmissionType.FLUID, facing, Direction.UP, DataType.INPUT);
                    set(config, TransmissionType.CHEMICAL, facing, c.left, DataType.INPUT);
                    set(config, TransmissionType.CHEMICAL, facing, c.right, DataType.OUTPUT);
                }
                case 2 -> set(config, TransmissionType.CHEMICAL, facing, c.left, DataType.INPUT);
                case 3, 4 -> set(config, TransmissionType.CHEMICAL, facing, Direction.UP, DataType.INPUT);
                default -> { }
            }
            switchOn(level, machine, config);
        }
        for (String[] tank : TANKS) {
            if (!(level.getBlockEntity(c.pos(START + 1 + Integer.parseInt(tank[0]), 2, z)) instanceof TileEntityChemicalTank creative)) continue;
            Chemical chemical = MekanismAPI.CHEMICAL_REGISTRY.getValue(Identifier.parse(tank[1]));
            for (IChemicalTank inside : creative.getChemicalTanks(null)) inside.setStack(new ChemicalStack(chemical, inside.getCapacity()));
            ConfigInfo info = creative.getConfig().getConfig(TransmissionType.CHEMICAL);
            if (info != null) {
                info.setDataType(DataType.OUTPUT, RelativeSide.BOTTOM);
                info.setEjecting(true);
            }
            level.invalidateCapabilities(creative.getBlockPos());
            creative.setChanged();
        }
        if (level.getBlockEntity(c.pos(START + 1 + WATER, 2, z)) instanceof TileEntityFluidTank water) {
            water.fluidTank.setStack(new FluidStack(Fluids.WATER, water.fluidTank.getCapacity()));
            // A fluid tank only pours into what's below it while it's switched on.
            water.setActive(true);
            water.setChanged();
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
    private static void bus(Canvas c, int x, int z, Direction side, PartType type, String tags, String[] items) {
        if (!(c.level.getBlockEntity(c.pos(x, 1, z)) instanceof CableBusBlockEntity bus)) return;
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
        for (int z : METAL_ROWS) for (int i = 0; i < METAL_LINE.length; i++) machines.add(c.pos(START + 1 + i, 1, z));
        return machines;
    }
}
