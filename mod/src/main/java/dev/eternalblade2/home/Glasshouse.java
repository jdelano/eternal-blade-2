package dev.eternalblade2.home;

import com.misterd.agritechevolved.blockentity.custom.AdvancedPlanterBlockEntity;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.item.ItemResource;

/**
 * The glasshouse's planters (DESIGN.md, "Home"): every resource, growing. Down the middle of the glasshouse, four long
 * rows of AgriTech: Evolved's advanced planters, two of each crop the pack can grow (Mystical Agriculture's, and
 * Mystical Agradditions' nether star and dragon egg), each on the right soil with speed and yield modules (Mk3). Each
 * planter drops its harvest into the Iron Vault interface under it, so the essences go straight into the network, where
 * the server room's patterns turn them back into what they grew; the interfaces join the network through the
 * glasshouse's wireless client. A Mekanism cable between each pair of rows carries the power, fed from the Flux
 * network at both ends. At the back, the infusion altar on its pedestals, with a chest of crystals. The hand-tended beds
 * stay along the sides.
 */
public final class Glasshouse {
    /** The planter rows (local x), the cable between each pair, and how far they run (local z). */
    private static final int[] ROWS = {-8, -6, 6, 8}, CABLES = {-7, 7};
    private static final int Z0 = 66, Z1 = 97;
    /** The middle of the glasshouse kept clear of the beds: the planters, the aisles and the walk. */
    static final int CLEAR = 10;
    /** The Flux Points feeding each row's cable, at both ends (home/PowerHall joins them to the network). */
    static final List<int[]> FEEDS = List.of(new int[] {-7, 1, Z0 - 1}, new int[] {-7, 1, Z1 + 1}, new int[] {7, 1, Z0 - 1}, new int[] {7, 1, Z1 + 1});
    /** The glasshouse's wireless client (home/ServerRoom), which the interfaces join the network through. */
    private static final int[] CLIENT = {-5, 1, Hall.GLASS_Z0 + 1};
    /** The infusion altar, at the back of the walk. */
    private static final int[] ALTAR = {0, 1, 100};
    /** The chest of crystals by the altar (drafts). */
    private static final Map<String, Integer> CRYSTALS = Map.of("mysticalagriculture:master_infusion_crystal", 1,
            "mysticalagriculture:supremium_essence", 64, "mysticalagradditions:insanium_essence", 64, "mysticalagriculture:prosperity_shard", 64);

    private Glasshouse() {}

    private static BlockState block(String id) {
        BlockState state = Canvas.modBlock(id);
        return state == null ? Blocks.AIR.defaultBlockState() : state;
    }

    /** What grows here: every crop of the glasshouse's beds, and the top tier's. */
    static List<String> crops() {
        List<String> crops = new ArrayList<>(Hall.CROPS);
        crops.add("nether_star");
        crops.add("dragon_egg");
        return crops;
    }

    /** The planters, interfaces, cables and altar, placed (home/Hall's one pass). */
    static void build(Canvas c) {
        BlockState planter = block("agritechevolved:advanced_planter"), face = block("ironvault:interface");
        BlockState cable = block("mekanism:ultimate_universal_cable"), network = block("ironvault:cable");
        for (int x : ROWS) {
            for (int z = Z0; z <= Z1; z++) {
                c.set(x, 1, z, planter);
                c.set(x, 0, z, face);
            }
        }
        for (int x : CABLES) for (int z = Z0; z <= Z1; z++) c.set(x, 1, z, cable);
        for (int[] at : FEEDS) c.set(at[0], at[1], at[2], block("fluxnetworks:flux_point"));
        // The interfaces' rows joined under the floor, and to the client.
        c.fill(ROWS[0], -1, Z0, ROWS[ROWS.length - 1], -1, Z0, network);
        c.fill(CLIENT[0], -1, CLIENT[2], CLIENT[0], -1, Z0, network);
        c.set(CLIENT[0], 0, CLIENT[2], network);
        // The infusion altar on its ring of pedestals, a chest of crystals beside it.
        BlockState altar = block("mysticalagriculture:infusion_altar"), pedestal = block("mysticalagriculture:infusion_pedestal");
        c.set(ALTAR[0], 0, ALTAR[2], Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        c.set(ALTAR[0], ALTAR[1], ALTAR[2], altar);
        for (int[] p : new int[][] {{3, 0}, {0, 3}, {-3, 0}, {0, -3}, {2, 2}, {2, -2}, {-2, 2}, {-2, -2}}) {
            c.set(ALTAR[0] + p[0], 0, ALTAR[2] + p[1], Blocks.QUARTZ_BLOCK.defaultBlockState());
            c.set(ALTAR[0] + p[0], 1, ALTAR[2] + p[1], pedestal);
        }
        c.set(ALTAR[0] + 4, 1, ALTAR[2] + 2, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, c.left));
    }

    /** The planters planted, once placed: seed, soil and modules in each, two of each crop; the chest stocked. */
    static void plant(Canvas c) {
        List<String> crops = crops();
        ItemStack speed = stack("agritechevolved:sm_mk3"), yield = stack("agritechevolved:ym_mk3");
        List<ItemStack> soils = List.of(stack("mysticalagradditions:insanium_farmland"), stack("mysticalagradditions:nether_star_crux"),
                stack("mysticalagradditions:dragon_egg_crux"), stack("agritechevolved:infused_farmland"));
        int index = 0, planted = 0;
        for (int x : ROWS) {
            for (int z = Z0; z <= Z1; z++, index++) {
                if (!(c.level.getBlockEntity(c.pos(x, 1, z)) instanceof AdvancedPlanterBlockEntity planter)) continue;
                ItemStack seed = stack("mysticalagriculture:" + crops.get(index / 2 % crops.size()) + "_seeds");
                ItemStack soil = soils.stream().filter(s -> !s.isEmpty() && planter.isValidPlantSoilCombination(seed, s)).findFirst().orElse(ItemStack.EMPTY);
                if (seed.isEmpty() || soil.isEmpty()) continue;
                put(planter, 0, seed);
                put(planter, 1, soil);
                put(planter, 2, speed);
                put(planter, 3, yield);
                planter.setChanged();
                planted++;
            }
        }
        if (planted < index) EternalBlade2.LOGGER.warn("Only {} of the glasshouse's {} planters could be planted", planted, index);
        if (c.level.getBlockEntity(c.pos(ALTAR[0] + 4, 1, ALTAR[2] + 2)) instanceof ChestBlockEntity chest) {
            int slot = 0;
            for (Map.Entry<String, Integer> entry : CRYSTALS.entrySet()) {
                ItemStack stack = stack(entry.getKey());
                if (stack.isEmpty()) continue;
                stack.setCount(Math.min(entry.getValue(), stack.getMaxStackSize()));
                chest.setItem(slot++, stack);
            }
        }
    }

    private static void put(AdvancedPlanterBlockEntity planter, int slot, ItemStack stack) {
        if (!stack.isEmpty()) planter.inventory.set(slot, ItemResource.of(stack), 1);
    }

    private static ItemStack stack(String id) {
        Identifier key = Identifier.parse(id);
        Item item = BuiltInRegistries.ITEM.containsKey(key) ? BuiltInRegistries.ITEM.getValue(key) : Items.AIR;
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** Where the planters are, for checking on them. */
    static List<BlockPos> planters(Canvas c) {
        List<BlockPos> planters = new ArrayList<>();
        for (int x : ROWS) for (int z = Z0; z <= Z1; z++) planters.add(c.pos(x, 1, z));
        return planters;
    }
}
