package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.compat.SfmDisk;
import dev.eternalblade2.fold.Canvas;
import dev.ironvault.bus.CableBusBlockEntity;
import dev.ironvault.bus.InterfacePart;
import dev.ironvault.bus.PartType;
import dev.ironvault.iface.InterfaceLogic;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * Eternal Hall's factory floor (DESIGN.md, "Home"): Super Factory Manager running it all, its managers and programs
 * moving goods between the network and the machines. Three lines of machines are built into the back wall, as in the
 * ore works (home/OreWorks), each machine standing on a slim Advanced Interface behind a steel facade. Each Interface
 * carries an FE Card, powering its machine, keeps what that machine takes from the network ready for it (leaving the
 * network a reserve), and takes back what it makes until the network has its limit of it. Between the Interfaces and
 * the machines, and from machine to machine, nothing moves but by SFM: three Factory Managers at a desk in the room,
 * each running one line's program from its disk, joined to every Interface and machine by SFM cable inside the wall
 * and, from the desk to the wall, under the floor behind facades of its own planks.
 * <ul>
 *   <li>The stoneworks: cobblestone crushed to gravel, the gravel to sand, the sand smelted to glass; cobblestone smelted
 *       to stone, the stone to smooth stone; clay fired to bricks; cobbled deepslate to deepslate.</li>
 *   <li>The woodworks: oak, spruce and dark oak logs sawn to planks (the sawdust kept), oak planks to sticks, oak logs
 *       charred to charcoal.</li>
 *   <li>The alloy works: Mekanism's parts. Diamonds enriched and obsidian milled; copper infused with redstone to
 *       infused alloy, that with enriched diamond to reinforced alloy; obsidian dust refined with enriched diamond, and
 *       reinforced alloy made atomic with it; osmium infused with redstone to basic control circuits.</li>
 * </ul>
 * The network's limits and reserves are drafts. Every machine carries eight speed and eight energy upgrades.
 */
public final class FactoryFloor {
    /** The machine wall, as in the ore works: its face (local z), the service run behind it, then solid. */
    private static final int FACE = Hall.DEPTH - 3, SERVICE = Hall.DEPTH - 2, SOLID = Hall.DEPTH - 1;
    /** The lines' columns (seven wide), the riser joining their Interfaces to the network, and the managers' desk. */
    private static final int X0 = 19, WIDTH = 7, RISER = X0 + WIDTH, DESK_X = 21, DESK_Z = 49;
    /** Where the room's wireless client stands: inside the wall, atop the riser (home/ServerRoom). */
    static final int[] CLIENT = {RISER, 6, SERVICE};
    private static final int BUILDING = 16384, PARTS = 8192;

    /**
     * A machine in the wall: its name in its line's program (its Interface is that and "_stock"), its column, its block;
     * what its Interface keeps ready from the network and the reserve left in the network of each; and the network's
     * limit of each thing it makes.
     */
    private record Machine(String name, int x, String block, Map<String, Integer> keeps, Map<String, Integer> limits) {}

    /** A line: the height of its machines (their Interfaces just under them), its program, its machines. */
    private record Line(int y, String program, List<Machine> machines) {}

    private static Machine machine(String name, int x, String block, Object... keepsThenLimits) {
        Map<String, Integer> keeps = new LinkedHashMap<>(), limits = new LinkedHashMap<>();
        Map<String, Integer> into = keeps;
        for (int i = 0; i < keepsThenLimits.length; i++) {
            if ("makes".equals(keepsThenLimits[i])) {
                into = limits;
                continue;
            }
            into.put((String) keepsThenLimits[i], (Integer) keepsThenLimits[++i]);
        }
        return new Machine(name, x, "mekanism:" + block, keeps, limits);
    }

    private static final String CRUSHING = "ultimate_crushing_factory", SMELTING = "ultimate_smelting_factory",
            SAWING = "ultimate_sawing_factory", ENRICHING = "ultimate_enriching_factory", INFUSING = "ultimate_infusing_factory";

    private static final Line STONEWORKS = new Line(2, """
            NAME "The stoneworks"

            -- Each machine's Interface, under it, keeps what it takes from the
            -- network ready, and takes back what it makes until the network has
            -- enough of it. {BACK} is each machine's back, TOP its Interface's face.
            EVERY 20 TICKS DO
                -- Cobblestone crushed to gravel, the gravel to sand, the sand
                -- smelted to glass.
                INPUT FROM crusher_stock TOP SIDE
                OUTPUT TO crusher {BACK} SIDE
            FORGET
                INPUT gravel FROM crusher {BACK} SIDE
                OUTPUT TO grinder {BACK} SIDE
            FORGET
                INPUT sand FROM grinder {BACK} SIDE
                OUTPUT TO glassworks {BACK} SIDE
            FORGET
                INPUT glass FROM glassworks {BACK} SIDE
                OUTPUT TO glassworks_stock TOP SIDE
            FORGET
                -- Cobblestone smelted to stone, the stone to smooth stone.
                INPUT FROM kiln_stock TOP SIDE
                OUTPUT TO kiln {BACK} SIDE
            FORGET
                INPUT stone FROM kiln {BACK} SIDE
                OUTPUT TO polisher {BACK} SIDE
            FORGET
                INPUT smooth_stone FROM polisher {BACK} SIDE
                OUTPUT TO polisher_stock TOP SIDE
            FORGET
                -- Clay fired to bricks; cobbled deepslate to deepslate.
                INPUT FROM brickworks_stock TOP SIDE
                OUTPUT TO brickworks {BACK} SIDE
            FORGET
                INPUT brick FROM brickworks {BACK} SIDE
                OUTPUT TO brickworks_stock TOP SIDE
            FORGET
                INPUT FROM deepslate_kiln_stock TOP SIDE
                OUTPUT TO deepslate_kiln {BACK} SIDE
            FORGET
                INPUT deepslate FROM deepslate_kiln {BACK} SIDE
                OUTPUT TO deepslate_kiln_stock TOP SIDE
            END
            """, List.of(
            machine("crusher", X0, CRUSHING, "minecraft:cobblestone", 1024),
            machine("grinder", X0 + 1, CRUSHING),
            machine("glassworks", X0 + 2, SMELTING, "makes", "minecraft:glass", BUILDING),
            machine("kiln", X0 + 3, SMELTING, "minecraft:cobblestone", 1024),
            machine("polisher", X0 + 4, SMELTING, "makes", "minecraft:smooth_stone", BUILDING),
            machine("brickworks", X0 + 5, SMELTING, "minecraft:clay_ball", 256, "makes", "minecraft:brick", BUILDING),
            machine("deepslate_kiln", X0 + 6, SMELTING, "minecraft:cobbled_deepslate", 1024, "makes", "minecraft:deepslate", BUILDING)));

    private static final Line WOODWORKS = new Line(4, """
            NAME "The woodworks"

            -- Each machine's Interface, under it, keeps what it takes from the
            -- network ready, and takes back what it makes until the network has
            -- enough of it. {BACK} is each machine's back, TOP its Interface's face.
            EVERY 20 TICKS DO
                -- Each kind of log sawn to planks, the sawdust kept.
                INPUT FROM oak_sawmill_stock TOP SIDE
                OUTPUT TO oak_sawmill {BACK} SIDE
            FORGET
                INPUT FROM spruce_sawmill_stock TOP SIDE
                OUTPUT TO spruce_sawmill {BACK} SIDE
            FORGET
                INPUT FROM dark_oak_sawmill_stock TOP SIDE
                OUTPUT TO dark_oak_sawmill {BACK} SIDE
            FORGET
                -- Some of the oak planks on to the joinery, for sticks.
                INPUT oak_planks FROM oak_sawmill {BACK} SIDE
                OUTPUT RETAIN 64 TO joinery {BACK} SIDE
            FORGET
                INPUT oak_planks, sawdust FROM oak_sawmill {BACK} SIDE
                OUTPUT TO oak_sawmill_stock TOP SIDE
            FORGET
                INPUT spruce_planks, sawdust FROM spruce_sawmill {BACK} SIDE
                OUTPUT TO spruce_sawmill_stock TOP SIDE
            FORGET
                INPUT dark_oak_planks, sawdust FROM dark_oak_sawmill {BACK} SIDE
                OUTPUT TO dark_oak_sawmill_stock TOP SIDE
            FORGET
                INPUT stick, sawdust FROM joinery {BACK} SIDE
                OUTPUT TO joinery_stock TOP SIDE
            FORGET
                -- Oak logs charred to charcoal.
                INPUT FROM charcoal_kiln_stock TOP SIDE
                OUTPUT TO charcoal_kiln {BACK} SIDE
            FORGET
                INPUT charcoal FROM charcoal_kiln {BACK} SIDE
                OUTPUT TO charcoal_kiln_stock TOP SIDE
            END
            """, List.of(
            machine("oak_sawmill", X0 + 1, SAWING, "minecraft:oak_log", 256, "makes", "minecraft:oak_planks", BUILDING),
            machine("spruce_sawmill", X0 + 2, SAWING, "minecraft:spruce_log", 256, "makes", "minecraft:spruce_planks", BUILDING),
            machine("dark_oak_sawmill", X0 + 3, SAWING, "minecraft:dark_oak_log", 256, "makes", "minecraft:dark_oak_planks", BUILDING),
            machine("joinery", X0 + 4, SAWING, "makes", "minecraft:stick", PARTS),
            machine("charcoal_kiln", X0 + 5, SMELTING, "minecraft:oak_log", 256, "makes", "minecraft:charcoal", PARTS)));

    private static final Line ALLOY_WORKS = new Line(6, """
            NAME "The alloy works"

            -- Each machine's Interface, under it, keeps what it takes from the
            -- network ready, and takes back what it makes until the network has
            -- enough of it. {BACK} is each machine's back, where its work goes in
            -- and out; {EXTRA} its side, where an infuser takes what it infuses
            -- with; TOP its Interface's face.
            EVERY 20 TICKS DO
                -- Diamonds enriched, for the diamond infusions, and obsidian
                -- milled, a few at a time: only while little is waiting.
                IF enricher {BACK} SIDE HAS LT 32 enriched_diamond THEN
                    INPUT FROM enricher_stock TOP SIDE
                    OUTPUT RETAIN 8 TO enricher {BACK} SIDE
                END
            FORGET
                IF obsidian_mill {BACK} SIDE HAS LT 64 dust_obsidian THEN
                    INPUT FROM obsidian_mill_stock TOP SIDE
                    OUTPUT RETAIN 8 TO obsidian_mill {BACK} SIDE
                END
            FORGET
                INPUT enriched_diamond FROM enricher {BACK} SIDE
                OUTPUT RETAIN 2 TO EACH reinforcer, refiner {EXTRA} SIDE
            FORGET
                -- Copper infused with redstone: infused alloy, some of it on
                -- to be reinforced with diamond.
                INPUT copper_ingot FROM alloy_infuser_stock TOP SIDE
                OUTPUT TO alloy_infuser {BACK} SIDE
            FORGET
                INPUT redstone FROM alloy_infuser_stock TOP SIDE
                OUTPUT RETAIN 16 TO alloy_infuser {EXTRA} SIDE
            FORGET
                INPUT alloy_infused FROM alloy_infuser {BACK} SIDE
                OUTPUT RETAIN 64 TO reinforcer {BACK} SIDE
            FORGET
                INPUT alloy_infused FROM alloy_infuser {BACK} SIDE
                OUTPUT TO alloy_infuser_stock TOP SIDE
            FORGET
                -- Obsidian dust refined with diamond; reinforced alloy made
                -- atomic with it.
                IF refiner {BACK} SIDE HAS LT 32 dust_refined_obsidian THEN
                    INPUT dust_obsidian FROM obsidian_mill {BACK} SIDE
                    OUTPUT RETAIN 8 TO refiner {BACK} SIDE
                END
            FORGET
                INPUT dust_refined_obsidian FROM refiner {BACK} SIDE
                OUTPUT RETAIN 4 TO atomiser {EXTRA} SIDE
            FORGET
                INPUT alloy_reinforced FROM reinforcer {BACK} SIDE
                OUTPUT RETAIN 64 TO atomiser {BACK} SIDE
            FORGET
                INPUT alloy_reinforced FROM reinforcer {BACK} SIDE
                OUTPUT TO reinforcer_stock TOP SIDE
            FORGET
                INPUT alloy_atomic FROM atomiser {BACK} SIDE
                OUTPUT TO atomiser_stock TOP SIDE
            FORGET
                -- Osmium infused with redstone: basic control circuits.
                INPUT ingot_osmium FROM circuit_infuser_stock TOP SIDE
                OUTPUT TO circuit_infuser {BACK} SIDE
            FORGET
                INPUT redstone FROM circuit_infuser_stock TOP SIDE
                OUTPUT RETAIN 16 TO circuit_infuser {EXTRA} SIDE
            FORGET
                INPUT basic_control_circuit FROM circuit_infuser {BACK} SIDE
                OUTPUT TO circuit_infuser_stock TOP SIDE
            END
            """, List.of(
            machine("enricher", X0, ENRICHING, "minecraft:diamond", 1000),
            machine("obsidian_mill", X0 + 1, CRUSHING, "minecraft:obsidian", 256),
            machine("alloy_infuser", X0 + 2, INFUSING, "minecraft:copper_ingot", 1000, "minecraft:redstone", 1000,
                    "makes", "mekanism:alloy_infused", PARTS),
            machine("reinforcer", X0 + 3, INFUSING, "makes", "mekanism:alloy_reinforced", PARTS),
            machine("refiner", X0 + 4, INFUSING),
            machine("atomiser", X0 + 5, INFUSING, "makes", "mekanism:alloy_atomic", PARTS),
            machine("circuit_infuser", X0 + 6, INFUSING, "mekanism:ingot_osmium", 1000, "minecraft:redstone", 1000,
                    "makes", "mekanism:basic_control_circuit", PARTS)));

    private static final List<Line> LINES = List.of(STONEWORKS, WOODWORKS, ALLOY_WORKS);

    private FactoryFloor() {}

    /** The wall, the desk and the room, placed (home/Hall's one pass). */
    static void build(Canvas c) {
        BlockState cable = OreWorks.block("ironvault:cable"), sfm = OreWorks.block("sfm:cable");
        BlockState panel = OreWorks.block("mekanism:steel_casing"), wall = Blocks.QUARTZ_BRICKS.defaultBlockState();
        // The wall: steel panels in its face, solid behind; the machines, their Interfaces and the cables go in after.
        for (int x = Hall.INNER + 1; x < Hall.HALF; x++) {
            for (int y = 1; y < Hall.STOREY; y++) {
                c.set(x, y, FACE, panel);
                c.set(x, y, SERVICE, wall);
                c.set(x, y, SOLID, wall);
            }
        }
        for (Line line : LINES) {
            // A row of cables under the machines, out to the riser: each machine's Interface goes on the one under it.
            for (int x = X0; x <= RISER; x++) c.set(x, line.y() - 1, FACE, cable);
            for (Machine m : line.machines()) c.set(m.x(), line.y(), FACE, Canvas.facing(OreWorks.block(m.block()), c.front));
        }
        // Inside the wall: SFM cable behind every machine and Interface; the riser joining the rows to the network.
        c.fill(X0, 1, SERVICE, RISER - 1, Hall.STOREY - 1, SERVICE, sfm);
        c.fill(RISER, 1, SERVICE, RISER, CLIENT[1] - 1, SERVICE, cable);
        c.set(CLIENT[0], CLIENT[1], CLIENT[2], OreWorks.block("ironvault:advanced_wireless_client"));
        desk(c);
        room(c);
    }

    /**
     * The managers' desk: the three Factory Managers side by side, one for each line, with stools before them facing the
     * wall; SFM cable under them and on under the floor to the wall's, faced as the floor's own planks.
     */
    private static void desk(Canvas c) {
        BlockState manager = OreWorks.block("sfm:manager"), stool = Blocks.DARK_OAK_STAIRS.defaultBlockState();
        BlockState floor = c.get(DESK_X, 0, DESK_Z);
        for (int i = 0; i < LINES.size(); i++) {
            c.set(DESK_X + i, 1, DESK_Z, manager);
            c.set(DESK_X + i, 1, DESK_Z - 1, stool.setValue(StairBlock.FACING, c.front));
            hiddenCable(c, DESK_X + i, 0, DESK_Z, floor);
        }
        for (int z = DESK_Z + 1; z <= SERVICE; z++) hiddenCable(c, DESK_X + 1, 0, z, floor);
        // The desk's ends, of the same steel as the wall.
        c.set(DESK_X - 1, 1, DESK_Z, OreWorks.block("mekanism:steel_casing"));
        c.set(DESK_X + LINES.size(), 1, DESK_Z, OreWorks.block("mekanism:steel_casing"));
        c.set(DESK_X - 1, 2, DESK_Z, Blocks.LANTERN.defaultBlockState());
        c.set(DESK_X + LINES.size(), 2, DESK_Z, Blocks.LANTERN.defaultBlockState());
    }

    /** An SFM cable behind a facade of some block, so it passes for that block. */
    private static void hiddenCable(Canvas c, int x, int y, int z, BlockState look) {
        c.set(x, y, z, OreWorks.block("sfm:cable_facade"));
        BlockEntity cable = c.level.getBlockEntity(c.pos(x, y, z));
        if (cable == null) return;
        CompoundTag facade = new CompoundTag();
        facade.put("block_state", BlockState.CODEC.encodeStart(NbtOps.INSTANCE, look).getOrThrow());
        facade.putString("direction", Direction.UP.getSerializedName());
        facade.putString("texture_mode", "FILL");
        CompoundTag tag = new CompoundTag();
        tag.put("sfm:facade", facade);
        try {
            cable.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, c.level.registryAccess(), tag));
            cable.setChanged();
        } catch (RuntimeException e) {
            EternalBlade2.LOGGER.warn("The factory floor's cable at {} wouldn't take its facade: {}", cable.getBlockPos(), e.toString());
        }
    }

    /** The rest of the room: a runner before the wall, barrels along the front, shelves by the dining hall's door, a lectern. */
    private static void room(Canvas c) {
        for (int x = Hall.INNER + 2; x < Hall.HALF - 1; x++) c.set(x, 1, FACE - 1, Blocks.GRAY_CARPET.defaultBlockState());
        BlockState barrel = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
        int front = Hall.DEPTH - Hall.RANGE + 1;
        for (int x : new int[] {14, 15, 16, 17, 18, 19, 24, 25, 26, 27, 28}) {
            c.set(x, 1, front, barrel);
            if (x % 2 == 1) c.set(x, 2, front, barrel);
        }
        for (int z = front + 1; z <= front + 3; z++) {
            for (int y = 1; y <= 2; y++) c.set(Hall.INNER + 1, y, z, Blocks.BOOKSHELF.defaultBlockState());
            c.set(Hall.INNER + 1, 3, z, Blocks.FLOWER_POT.defaultBlockState());
        }
        c.set(Hall.HALF - 1, 1, DESK_Z, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, c.left));
    }

    /** The lines switched on, once placed: each Interface carded and listed, each machine set, each manager given its disk. */
    static void run(Canvas c) {
        ServerLevel level = c.level;
        Direction back = c.back, extra = c.left;
        for (Line line : LINES) {
            for (int x = X0; x <= RISER; x++) face(c, x, line.y() - 1);
            for (Machine m : line.machines()) {
                port(c, m, line.y() - 1);
                if (!(level.getBlockEntity(c.pos(m.x(), line.y(), FACE)) instanceof TileEntityConfigurableMachine machine)) {
                    EternalBlade2.LOGGER.warn("The factory floor's {} is missing", m.name());
                    continue;
                }
                TileComponentConfig config = machine.getConfig();
                // Work in and out through its back, where SFM reaches it; an infuser's infusing through its side.
                if (!OreWorks.set(config, TransmissionType.ITEM, c.front, back, DataType.INPUT_OUTPUT)) {
                    EternalBlade2.LOGGER.warn("The factory floor's {} won't both take and give through its back", m.name());
                }
                if (m.block().endsWith(INFUSING) && !OreWorks.set(config, TransmissionType.ITEM, c.front, extra, DataType.EXTRA)) {
                    EternalBlade2.LOGGER.warn("The factory floor's {} won't take what it infuses with through its side", m.name());
                }
                OreWorks.switchOn(level, machine, config, false);
            }
        }
        String backName = back.getSerializedName().toUpperCase(), extraName = extra.getSerializedName().toUpperCase();
        for (int i = 0; i < LINES.size(); i++) {
            Line line = LINES.get(i);
            BlockPos at = c.pos(DESK_X + i, 1, DESK_Z);
            if (!(level.getBlockEntity(at) instanceof Container manager)) {
                EternalBlade2.LOGGER.warn("The factory floor's manager at {} is missing", at);
                continue;
            }
            Map<String, List<BlockPos>> labels = new LinkedHashMap<>();
            for (Machine m : line.machines()) {
                labels.put(m.name(), List.of(c.pos(m.x(), line.y(), FACE)));
                labels.put(m.name() + "_stock", List.of(c.pos(m.x(), line.y() - 1, FACE)));
            }
            String program = line.program().replace("{BACK}", backName).replace("{EXTRA}", extraName);
            ItemStack disk = SfmDisk.of(level.registryAccess(), program, labels);
            if (disk.isEmpty()) continue;
            manager.setItem(0, disk);
        }
    }

    /** A steel facade over a cable's room side, so it passes for the wall's panels. */
    private static void face(Canvas c, int x, int y) {
        if (c.level.getBlockEntity(c.pos(x, y, FACE)) instanceof CableBusBlockEntity bus) {
            bus.setFacade(c.front, OreWorks.block("mekanism:steel_casing"));
            bus.setChanged();
        }
    }

    /**
     * A machine's Interface: a slim Advanced Interface on the cable under it, facing up into it; an FE Card to power it;
     * an entry for each thing it keeps ready (a stack of it, leaving the network its reserve) and for each thing the
     * machine makes (taken back until the network has its limit).
     */
    private static void port(Canvas c, Machine m, int y) {
        if (!(c.level.getBlockEntity(c.pos(m.x(), y, FACE)) instanceof CableBusBlockEntity bus)) {
            EternalBlade2.LOGGER.warn("The factory floor's cable under its {} is missing", m.name());
            return;
        }
        if (bus.getPart(Direction.UP) == null && bus.canAddPart(Direction.UP)) bus.addPart(Direction.UP, PartType.ADVANCED_INTERFACE);
        if (!(bus.getPart(Direction.UP) instanceof InterfacePart port)) {
            EternalBlade2.LOGGER.warn("The factory floor's Interface under its {} wouldn't go on", m.name());
            return;
        }
        InterfaceLogic logic = port.logic();
        logic.energy().card().setItem(0, OreWorks.item("ironvault:energy_card"));
        List<String> missing = new ArrayList<>();
        int entry = 0;
        for (Map.Entry<String, Integer> keep : m.keeps().entrySet()) {
            ItemStack target = OreWorks.item(keep.getKey());
            if (target.isEmpty()) {
                missing.add(keep.getKey());
                continue;
            }
            logic.setTarget(entry, target);
            logic.edit(entry++, target.getMaxStackSize(), keep.getValue(), 0);
        }
        for (Map.Entry<String, Integer> limit : m.limits().entrySet()) {
            ItemStack target = OreWorks.item(limit.getKey());
            if (target.isEmpty()) {
                missing.add(limit.getKey());
                continue;
            }
            logic.setTarget(entry, target);
            logic.edit(entry++, 0, 0, limit.getValue());
        }
        if (!missing.isEmpty()) EternalBlade2.LOGGER.warn("The factory floor's {} has no {}", m.name(), missing);
        bus.setChanged();
        c.level.sendBlockUpdated(bus.getBlockPos(), bus.getBlockState(), bus.getBlockState(), 3);
    }
}
