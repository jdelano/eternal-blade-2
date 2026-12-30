package dev.eternalblade2.home;

import com.mojang.authlib.GameProfile;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import java.util.List;
import java.util.UUID;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.RelativeSide;
import mekanism.common.lib.multiblock.FormationProtocol;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.prefab.TileEntityMultiblock;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.TileEntityEnergyCube;
import mekanism.generators.common.tile.turbine.TileEntityTurbineRotor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import sonar.fluxnetworks.api.SecurityLevel;
import sonar.fluxnetworks.common.connection.FluxNetwork;
import sonar.fluxnetworks.common.connection.FluxNetworkData;
import sonar.fluxnetworks.common.device.TileFluxDevice;

/**
 * Eternal Hall's power hall, the west wing (DESIGN.md, "Home"), and the Flux network that carries its power through the
 * house. Front to back: Mekanism Generators' Industrial Turbine, formed and running on steam from a creative chemical
 * tank, its rotor showing through glass; a Fusion Reactor, formed (cold, for now); and behind them the real power, six
 * Creative Energy Cubes round a Flux Plug. The turbine's valve feeds a second plug. The network, "Eternal Hall", is
 * Ada's, and public; a Flux Point in each room that will want power ({@link #OUTLETS}) gives it out.
 */
public final class PowerHall {
    /** The turbine's corner (local), and its size: nine square, eleven high. */
    private static final int TX = -30, TY = 1, TZ = 15, TW = 9, TH = 11;
    /** The fusion reactor's corner (local): five on a side. */
    private static final int RX = -28, RY = 1, RZ = 27;
    /** The plug the creative cubes surround. */
    private static final int[] CORE = {-26, 2, 34};
    /** The steam tank and the turbine's plug, before its back wall. */
    private static final int[] TANK = {-27, 2, TZ + TW}, TURBINE_PLUG = {-25, 2, TZ + TW};
    /** The Flux Points: one in each room that will want power, on its floor against a wall. */
    static final List<int[]> OUTLETS = List.of(
            new int[] {4, -6, 55}, new int[] {-22, 1, 55}, new int[] {22, 1, 55}, new int[] {31, 1, 24}, new int[] {31, 8, 24},
            new int[] {0, 15, 1}, new int[] {-31, 15, 24}, new int[] {31, 15, 24}, new int[] {22, 8, 55}, new int[] {-4, 1, Hall.GLASS_Z0 + 1});
    /** Ada, who owns the network. */
    private static final UUID ADA = UUID.nameUUIDFromBytes("eternalblade2:ada".getBytes());

    private PowerHall() {}

    private static BlockState block(String id) {
        BlockState state = Canvas.modBlock(id);
        return state == null ? Blocks.AIR.defaultBlockState() : state;
    }

    /** The machines, placed: part of the house's one pass (home/Hall). */
    static void build(Canvas c) {
        BlockState floor = Blocks.POLISHED_DEEPSLATE.defaultBlockState(), aisle = Blocks.SMOOTH_STONE.defaultBlockState();
        for (int x = -Hall.HALF + 1; x < -Hall.WING; x++) {
            for (int z = Hall.RANGE + 1; z < Hall.STAIRS; z++) c.set(x, 0, z, Math.floorMod(x + z, 2) == 0 ? floor : aisle);
        }
        turbine(c);
        reactor(c);
        // The steam tank and the turbine's plug, each on a pedestal before the turbine's valves.
        for (int[] at : List.of(TANK, TURBINE_PLUG)) c.set(at[0], at[1] - 1, at[2], Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState());
        c.set(TANK[0], TANK[1], TANK[2], Canvas.facing(block("mekanism:creative_chemical_tank"), c.front));
        c.set(TURBINE_PLUG[0], TURBINE_PLUG[1], TURBINE_PLUG[2], block("fluxnetworks:flux_plug"));
        // The real power: a plug with a creative cube on every side of it, each facing in.
        c.set(CORE[0], CORE[1], CORE[2], block("fluxnetworks:flux_plug"));
        BlockState cube = block("mekanism:creative_energy_cube");
        for (Direction d : Direction.values()) {
            int[] o = offset(c, d);
            c.set(CORE[0] + o[0], CORE[1] + o[1], CORE[2] + o[2], Canvas.facing(cube, d.getOpposite()));
        }
        for (int[] at : OUTLETS) c.set(at[0], at[1], at[2], block("fluxnetworks:flux_point"));
    }

    /** A world direction as a step in local x, y, z. */
    private static int[] offset(Canvas c, Direction d) {
        if (d == Direction.UP) return new int[] {0, 1, 0};
        if (d == Direction.DOWN) return new int[] {0, -1, 0};
        return new int[] {d == c.right ? 1 : d == c.left ? -1 : 0, 0, d == c.back ? 1 : d == c.front ? -1 : 0};
    }

    /**
     * The Industrial Turbine: casing on the edges, glass in the lower walls to see the rotor by, vents round the upper
     * walls; inside, a column of six rotors, the rotational complex on a full layer of pressure dispersers, and a cross
     * of electromagnetic coils over it. Two valves in the back wall: steam in, power out.
     */
    private static void turbine(Canvas c) {
        BlockState casing = block("mekanismgenerators:turbine_casing"), glass = block("mekanism:structural_glass");
        BlockState vent = block("mekanismgenerators:turbine_vent"), valve = block("mekanismgenerators:turbine_valve");
        BlockState rotor = block("mekanismgenerators:turbine_rotor"), complex = block("mekanismgenerators:rotational_complex");
        BlockState disperser = block("mekanism:pressure_disperser"), coil = block("mekanismgenerators:electromagnetic_coil");
        int mid = TW / 2;
        for (int i = 0; i < TW; i++) {
            for (int j = 0; j < TH; j++) {
                for (int k = 0; k < TW; k++) {
                    int walls = (i == 0 || i == TW - 1 ? 1 : 0) + (j == 0 || j == TH - 1 ? 1 : 0) + (k == 0 || k == TW - 1 ? 1 : 0);
                    boolean side = j > 0 && j < TH - 1;
                    int along = i == 0 || i == TW - 1 ? k : i;
                    BlockState state;
                    if (walls >= 2) state = casing;
                    else if (walls == 1) state = !side ? casing : j >= 8 ? vent : j >= 2 && j <= 5 && along >= 2 && along <= TW - 3 ? glass : casing;
                    else if (i == mid && k == mid) state = j < 7 ? rotor : j == 7 ? complex : j == 8 ? coil : Blocks.AIR.defaultBlockState();
                    else if (j == 7) state = disperser;
                    else if (j == 8 && Math.abs(i - mid) + Math.abs(k - mid) == 1) state = coil;
                    else state = Blocks.AIR.defaultBlockState();
                    c.set(TX + i, TY + j, TZ + k, state);
                }
            }
        }
        c.set(TANK[0], TANK[1], TANK[2] - 1, valve);
        c.set(TURBINE_PLUG[0], TURBINE_PLUG[1], TURBINE_PLUG[2] - 1, valve);
    }

    /** The shape of each face of the reactor: 0 not part of it, 1 frame, 2 frame or a port or the like. */
    private static final int[][] REACTOR_FACE = {{0, 0, 1, 0, 0}, {0, 1, 2, 1, 0}, {1, 2, 2, 2, 1}, {0, 1, 2, 1, 0}, {0, 0, 1, 0, 0}};

    /**
     * The Fusion Reactor: frame in a diamond on each face of a five-block cube, hollow; the controller in the middle of
     * the top, ports in the middle of each side, the laser focus matrix facing the turbine and a logic adapter behind.
     */
    private static void reactor(Canvas c) {
        BlockState frame = block("mekanismgenerators:fusion_reactor_frame");
        for (int a = 0; a < 5; a++) {
            for (int b = 0; b < 5; b++) {
                for (int d = 0; d < 5; d++) {
                    boolean wall = a == 0 || a == 4 || b == 0 || b == 4 || d == 0 || d == 4;
                    int shape = !wall ? 0 : a == 0 || a == 4 ? REACTOR_FACE[d][b] : b == 0 || b == 4 ? REACTOR_FACE[a][d] : REACTOR_FACE[a][b];
                    c.set(RX + a, RY + b, RZ + d, wall && shape > 0 ? frame : Blocks.AIR.defaultBlockState());
                }
            }
        }
        c.set(RX + 2, RY + 4, RZ + 2, block("mekanismgenerators:fusion_reactor_controller"));
        c.set(RX, RY + 2, RZ + 2, block("mekanismgenerators:fusion_reactor_port"));
        c.set(RX + 4, RY + 2, RZ + 2, block("mekanismgenerators:fusion_reactor_port"));
        c.set(RX + 2, RY + 2, RZ, block("mekanismgenerators:laser_focus_matrix"));
        c.set(RX + 2, RY + 2, RZ + 4, block("mekanismgenerators:fusion_reactor_logic_adapter"));
    }

    /**
     * Each multiblock formed, a moment after it's built (Mekanism links a multiblock's blocks a tick or two after they're
     * placed, and would otherwise wait for one to change); if one won't form, the log says why. One that has formed is
     * left alone.
     */
    static void form(Canvas c) {
        for (BlockPos at : List.of(c.pos(TX, TY, TZ), c.pos(RX + 2, RY + 4, RZ + 2))) {
            if (!(c.level.getBlockEntity(at) instanceof TileEntityMultiblock<?> tile) || tile.getMultiblock().isFormed() || tile.getStructure() == null) continue;
            // Link the multiblock's blocks into one structure, then try to form it.
            tile.getStructure().doImmediateUpdate(tile, true);
            if (tile.getMultiblock().isFormed()) continue;
            FormationProtocol.FormationResult result = tile.getStructure().runUpdate(tile);
            if (!result.isFormed()) {
                EternalBlade2.LOGGER.warn("Eternal Hall's {} didn't form: {}", c.level.getBlockState(at).getBlock().getName().getString(),
                        result.getResultText() == null ? "(no reason given)" : result.getResultText().getString());
            }
        }
    }

    /**
     * A machine's side config as a player's placing would leave it: out of the front, pushing, in at every other side.
     * Placed in code, Mekanism's machines start with every side switched off.
     */
    private static void frontOut(ConfigInfo info) {
        if (info == null) return;
        for (RelativeSide side : RelativeSide.values()) info.setDataType(side == RelativeSide.FRONT ? DataType.OUTPUT : DataType.INPUT, side);
        info.setEjecting(true);
    }

    /**
     * The machines switched on, once placed: the cubes filled (a creative cube never empties), the tank full of steam and
     * pushing it into the turbine, the rotors given their blades, and every plug and point joined to the network,
     * made the first time. Returns the network's id, or -1 if Flux Networks couldn't make one.
     */
    static int power(Canvas c, int networkId) {
        ServerLevel level = c.level;
        if (level.getBlockEntity(c.pos(CORE[0] + 1, CORE[1], CORE[2])) == null) return networkId;
        for (Direction d : Direction.values()) {
            int[] o = offset(c, d);
            if (level.getBlockEntity(c.pos(CORE[0] + o[0], CORE[1] + o[1], CORE[2] + o[2])) instanceof TileEntityEnergyCube cube) {
                cube.getEnergyContainer().setEnergy(cube.getEnergyContainer().getMaxEnergy());
                frontOut(cube.getConfig().getConfig(TransmissionType.ENERGY));
                level.invalidateCapabilities(cube.getBlockPos());
            }
        }
        if (level.getBlockEntity(c.pos(TANK[0], TANK[1], TANK[2])) instanceof TileEntityChemicalTank tank) {
            Chemical steam = MekanismAPI.CHEMICAL_REGISTRY.getValue(Identifier.parse("mekanism:steam"));
            for (IChemicalTank inside : tank.getChemicalTanks(null)) inside.setStack(new ChemicalStack(steam, inside.getCapacity()));
            frontOut(tank.getConfig().getConfig(TransmissionType.CHEMICAL));
            level.invalidateCapabilities(tank.getBlockPos());
            tank.setChanged();
        }
        int mid = TW / 2;
        for (int j = 1; j < 7; j++) {
            if (level.getBlockEntity(c.pos(TX + mid, TY + j, TZ + mid)) instanceof TileEntityTurbineRotor rotor) {
                while (rotor.getHousedBlades() < 2 && rotor.addBlade(false)) {
                    // two blades on each rotor
                }
            }
        }
        FluxNetwork network = networkId < 0 ? null : FluxNetworkData.getNetwork(networkId);
        if (network == null || !network.isValid()) {
            network = FluxNetworkData.getInstance().createNetwork(FakePlayerFactory.get(level, new GameProfile(ADA, "Ada Vane")),
                    "Eternal Hall", 0x9B6BE0, SecurityLevel.PUBLIC, "");
            if (network == null) {
                EternalBlade2.LOGGER.warn("Flux Networks wouldn't make Eternal Hall's network");
                return -1;
            }
        }
        List<int[]> devices = new java.util.ArrayList<>(OUTLETS);
        devices.add(CORE);
        devices.add(TURBINE_PLUG);
        devices.addAll(Glasshouse.FEEDS);
        devices.addAll(OreWorks.FEEDS);
        for (int[] at : devices) {
            if (level.getBlockEntity(c.pos(at[0], at[1], at[2])) instanceof TileFluxDevice device) {
                device.setOwnerUUID(ADA);
                device.connect(network);
            }
        }
        return network.getNetworkID();
    }
}
