package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.ironvault.block.entity.DiskDriveBlockEntity;
import dev.ironvault.crafting.AutocrafterBlockEntity;
import dev.ironvault.crafting.PatternData;
import dev.ironvault.item.StorageDiskItem;
import dev.ironvault.network.NetworkManager;
import dev.ironvault.network.StorageNetwork;
import dev.ironvault.setup.ModComponents;
import dev.ironvault.storage.DiskInventory;
import dev.ironvault.storage.DiskSavedData;
import dev.ironvault.wireless.WirelessClientBlockEntity;
import dev.ironvault.wireless.WirelessHubBlockEntity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.item.ItemResource;

/**
 * Eternal Hall's server room (DESIGN.md, "Home"): a data center under the courtyard, on a full Iron Vault network.
 * The cellar under the back range is its operations floor, a console of terminals facing a glass wall; an iron
 * security door in the glass opens on the data hall, white and brightly lit, where rows of racks stand either side of
 * a central aisle: advanced disk drives on one side, every bay holding a cosmic disk (Iron Vault's largest), and
 * advanced autocrafters on the other, carrying patterns for what the house uses ({@link #PATTERNS}), built from the
 * game's own recipes so each one crafts, with room for the player's own. At the end of the aisle stands a wall of
 * advanced wireless hubs: each room that will want the network has an advanced wireless client beside its Flux Point,
 * linked to a hub of its own ({@link #CLIENTS}), which its machines join the network through. A Creative Power Cell
 * runs it all. The network
 * starts stocked: every pattern's ingredients, and the stores a player home from the Fold would have laid by
 * ({@link #STORES}); the amounts are drafts.
 */
public final class ServerRoom {
    /** The data hall, inside its walls (local): under the courtyard, the glass wall along its back. */
    private static final int HALL_X = Hall.WING - 1, HALL_Z0 = Hall.RANGE + 1, GLASS = Hall.DEPTH - Hall.RANGE;
    private static final int FLOOR = Hall.CELLAR, Y = Hall.CELLAR + 1, CEILING = -1, RACK = 3;
    /** The rows of racks: each a pair of columns back to back, from {@link #ROW_Z0} to {@link #ROW_Z1}. */
    private static final int[][] DRIVE_ROWS = {{4, 5}, {9, 10}, {14, 15}}, CRAFTER_ROWS = {{-5, -4}, {-10, -9}, {-15, -14}};
    private static final int ROW_Z0 = 17, ROW_Z1 = 36, TRUNK_Z = 26;
    /** The operations floor's console, facing the glass, and the power cell against its back wall. */
    private static final int CONSOLE = GLASS + 3, BACK = Hall.DEPTH - 1;
    /** The console, left to right as a player at it faces the glass. */
    private static final String[] CONSOLE_DEVICES = {"advanced_wireless_hub", "pattern_access_terminal", "crafting_status_terminal",
            "universal_terminal", "pattern_terminal", "crafting_terminal", "terminal"};
    private static final String DISK = "ironvault:cosmic_storage_disk";
    /** The hub wall: advanced wireless hubs across the far end of the main aisle, three high, these columns wide. */
    private static final int HUB_HALF = 3;
    /**
     * Each room that will want the network, and where its advanced wireless client stands, beside its Flux Point
     * (home/PowerHall): the room's machines join the network through it, each client linked to a hub of its own.
     */
    private static final Map<String, int[]> CLIENTS = clients("ore_works", OreWorks.CLIENT[0], OreWorks.CLIENT[1], OreWorks.CLIENT[2], "factory_floor", FactoryFloor.CLIENT[0], FactoryFloor.CLIENT[1], FactoryFloor.CLIENT[2], "armory", 31, 8, 25, "glasshouse", -5, 1, Hall.GLASS_Z0 + 1, "spare_room (back)", 21, 8, 55, "spare_room (front)", 1, 15, 1,
            "spare_room (west)", -31, 15, 25, "spare_room (east)", 31, 15, 25);

    /**
     * What the autocrafters craft: "recipe:" an exact recipe (Mystical Agriculture's essences, the glasshouse's harvest
     * turned back into what it grew), otherwise an item, crafted by whichever of its crafting recipes is named for it,
     * or failing that the first. Ones the pack can't make are left out, and the log says so.
     */
    static final List<String> PATTERNS = List.of(
            // The glasshouse's harvest.
            "recipe:mysticalagriculture:essence/minecraft/iron_ingot", "recipe:mysticalagriculture:essence/minecraft/gold_ingot",
            "recipe:mysticalagriculture:essence/minecraft/copper_ingot", "recipe:mysticalagriculture:essence/minecraft/diamond",
            "recipe:mysticalagriculture:essence/minecraft/emerald", "recipe:mysticalagriculture:essence/minecraft/redstone",
            "recipe:mysticalagriculture:essence/minecraft/lapis_lazuli", "recipe:mysticalagriculture:essence/minecraft/coal",
            "recipe:mysticalagriculture:essence/minecraft/quartz", "recipe:mysticalagriculture:essence/minecraft/glowstone_dust",
            "recipe:mysticalagriculture:essence/minecraft/obsidian", "recipe:mysticalagriculture:essence/minecraft/netherite_ingot",
            "recipe:mysticalagriculture:essence/mekanism/osmium_ingot", "recipe:mysticalagriculture:essence/common/tin_ingot",
            "recipe:mysticalagriculture:essence/common/lead_ingot", "recipe:mysticalagriculture:essence/common/uranium_ingot",
            "recipe:mysticalagriculture:essence/common/steel_ingot", "recipe:mysticalagriculture:essence/mekanism/fluorite",
            "recipe:mysticalagriculture:essence/mekanism/refined_glowstone_ingot", "recipe:mysticalagriculture:essence/mekanism/refined_obsidian_ingot",
            "recipe:mysticalagriculture:essence/minecraft/stone", "recipe:mysticalagriculture:essence/minecraft/cobbled_deepslate",
            "recipe:mysticalagriculture:essence/minecraft/sand", "recipe:mysticalagriculture:essence/minecraft/dark_oak_log",
            "recipe:mysticalagriculture:essence/minecraft/spruce_log", "recipe:mysticalagriculture:essence/minecraft/string",
            "recipe:mysticalagriculture:essence/minecraft/ender_pearl",
            // The house's own stone, wood and fittings, for mending and building on.
            "minecraft:quartz_bricks", "minecraft:polished_deepslate", "minecraft:deepslate_bricks", "minecraft:deepslate_tiles",
            "minecraft:stone_bricks", "minecraft:glass_pane", "minecraft:dark_oak_planks", "minecraft:spruce_planks",
            "minecraft:dark_oak_stairs", "minecraft:deepslate_tile_stairs", "minecraft:stone_brick_wall", "minecraft:dark_oak_fence",
            "minecraft:lantern", "minecraft:iron_chain", "minecraft:torch", "minecraft:ladder", "minecraft:chest", "minecraft:bookshelf",
            // Its machines' parts.
            "mekanism:steel_casing", "mekanism:advanced_control_circuit", "mekanism:elite_control_circuit", "mekanism:ultimate_control_circuit",
            "mekanism:basic_universal_cable", "mekanism:ultimate_universal_cable", "mekanism:energy_tablet",
            "ironvault:cable", "ironvault:blank_pattern", "ironvault:cosmic_storage_disk", "fluxnetworks:flux_point", "fluxnetworks:flux_plug",
            // What the lab's Data Centers run on (home/Lab), down to the clay, from the glasshouse's water and dirt.
            "hostilenetworks:prediction_matrix", "minecraft:glass_pane", "recipe:mysticalagriculture:essence/minecraft/clay_ball");

    /** The stores laid by, item to count, over and above the patterns' ingredients (drafts). */
    static final Map<String, Integer> STORES = stores(
            "minecraft:iron_ingot", 20000, "minecraft:copper_ingot", 20000, "minecraft:gold_ingot", 8000, "mekanism:ingot_osmium", 12000,
            "mekanism:ingot_tin", 8000, "mekanism:ingot_lead", 8000, "mekanism:ingot_steel", 6000, "mekanism:ingot_bronze", 2000,
            "mekanism:ingot_refined_obsidian", 1000, "mekanism:ingot_refined_glowstone", 1000, "mekanism:ingot_uranium", 1000,
            "minecraft:diamond", 3000, "minecraft:emerald", 1000, "minecraft:netherite_ingot", 128, "minecraft:redstone", 20000,
            "minecraft:lapis_lazuli", 4000, "minecraft:quartz", 8000, "minecraft:coal", 12000, "minecraft:glowstone_dust", 4000,
            "minecraft:obsidian", 2000, "mekanism:fluorite_gem", 1000, "mekanism:basic_control_circuit", 1000, "mekanism:alloy_infused", 1000,
            "mekanism:alloy_reinforced", 500, "mekanism:alloy_atomic", 250, "minecraft:stone", 20000, "minecraft:cobblestone", 10000,
            "minecraft:cobbled_deepslate", 10000, "minecraft:sand", 6000, "minecraft:glass", 8000, "minecraft:gravel", 2000,
            "minecraft:oak_log", 4000, "minecraft:dark_oak_log", 4000, "minecraft:spruce_log", 4000, "minecraft:clay_ball", 2000,
            "minecraft:string", 1000, "minecraft:leather", 500, "minecraft:white_wool", 500, "minecraft:ender_pearl", 256,
            "minecraft:bread", 1000, "minecraft:cooked_beef", 1000, "minecraft:baked_potato", 1000, "minecraft:golden_carrot", 256,
            "mysticalagriculture:inferium_essence", 20000, "hostilenetworks:prediction_matrix", 16384);

    private ServerRoom() {}

    private static BlockState block(String id) {
        BlockState state = Canvas.modBlock(id);
        return state == null ? Blocks.AIR.defaultBlockState() : state;
    }

    private static final BlockState WHITE = Blocks.WHITE_CONCRETE.defaultBlockState(), GREY = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private static final BlockState LIGHT = Blocks.SEA_LANTERN.defaultBlockState(), CAP = Blocks.IRON_BLOCK.defaultBlockState();

    /** The data center, built (home/Hall's one pass, after the cellar): the hall dug, the glass and door, the racks, the console. */
    static void build(Canvas c) {
        BlockState cable = block("ironvault:cable");
        // The data hall, dug under the courtyard: white walls, a pale tiled floor, a ceiling of light.
        for (int x = -HALL_X - 1; x <= HALL_X + 1; x++) {
            for (int z = HALL_Z0 - 1; z <= GLASS; z++) {
                boolean wall = Math.abs(x) == HALL_X + 1 || z == HALL_Z0 - 1;
                for (int y = FLOOR; y <= CEILING; y++) {
                    if (y == FLOOR) c.set(x, y, z, floor(x, z));
                    else if (y == CEILING) c.set(x, y, z, wall ? WHITE : ceiling(x, z));
                    else c.set(x, y, z, wall ? WHITE : Blocks.AIR.defaultBlockState());
                }
            }
        }
        // The operations floor (the cellar under the back range) made to match.
        for (int x = -Hall.HALF + 1; x < Hall.HALF; x++) {
            for (int z = GLASS + 1; z < Hall.DEPTH; z++) {
                c.set(x, FLOOR, z, floor(x, z));
                c.set(x, CEILING, z, ceiling(x, z));
            }
        }
        // The glass wall, posts every four, and the security door in the middle: iron, with a button either side.
        for (int x = -HALL_X; x <= HALL_X; x++) {
            boolean post = Math.abs(x) == 1 || Math.abs(x) % 4 == 1;
            for (int y = Y; y < CEILING; y++) c.set(x, y, GLASS, post ? GREY : Blocks.GLASS.defaultBlockState());
        }
        BlockState door = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, c.front);
        c.set(0, Y, GLASS, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        c.set(0, Y + 1, GLASS, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState button = Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.WALL);
        c.set(1, Y + 1, GLASS - 1, button.setValue(ButtonBlock.FACING, c.front));
        c.set(1, Y + 1, GLASS + 1, button.setValue(ButtonBlock.FACING, c.back));
        c.set(0, Y + 2, GLASS, LIGHT);
        // The racks: drives on the right of the aisle, autocrafters on the left, each row capped in iron at both ends
        // with a light on top, and sunk on a cable.
        BlockState drive = block("ironvault:advanced_disk_drive"), crafter = block("ironvault:advanced_autocrafter");
        for (int[] row : DRIVE_ROWS) rack(c, row, drive, cable);
        for (int[] row : CRAFTER_ROWS) rack(c, row, crafter, cable);
        // The hub wall at the end of the aisle, framed like the racks, and each room's client.
        BlockState hub = Canvas.facing(block("ironvault:advanced_wireless_hub"), c.back);
        for (int x = -HUB_HALF - 1; x <= HUB_HALF + 1; x++) {
            boolean frame = Math.abs(x) > HUB_HALF;
            for (int y = Y; y < Y + RACK; y++) c.set(x, y, HALL_Z0, frame ? CAP : hub);
            c.set(x, Y + RACK, HALL_Z0, frame ? LIGHT : GREY);
            if (!frame) c.set(x, FLOOR, HALL_Z0, cable);
        }
        BlockState client = block("ironvault:advanced_wireless_client");
        for (int[] at : CLIENTS.values()) c.set(at[0], at[1], at[2], client);
        // The console, facing the glass, and the power cell against the back wall.
        for (int i = 0; i < CONSOLE_DEVICES.length; i++) {
            int x = i - CONSOLE_DEVICES.length / 2;
            c.set(x, Y, CONSOLE, Canvas.facing(block("ironvault:" + CONSOLE_DEVICES[i]), c.back));
            c.set(x, FLOOR, CONSOLE, cable);
        }
        c.set(0, Y, BACK, block("ironvault:creative_power_cell"));
        c.set(0, FLOOR, BACK, cable);
        for (int x = -1; x <= 1; x += 2) for (int y = Y; y < CEILING; y++) c.set(x, y, BACK, LIGHT);
        // The trunk under the floor: across the rows, up the aisle, under the console, to the power cell.
        int run = FLOOR - 1;
        c.fill(-HALL_X, run, TRUNK_Z, HALL_X, run, TRUNK_Z, cable);
        c.fill(0, run, HALL_Z0, 0, run, BACK, cable);
        c.fill(-HUB_HALF, run, HALL_Z0, HUB_HALF, run, HALL_Z0, cable);
        c.fill(-CONSOLE_DEVICES.length / 2, run, CONSOLE, CONSOLE_DEVICES.length / 2, run, CONSOLE, cable);
    }

    /** A pair of rack rows back to back, each machine facing its aisle, a cable under each column, iron end caps. */
    private static void rack(Canvas c, int[] row, BlockState machine, BlockState cable) {
        for (int i = 0; i < 2; i++) {
            int x = row[i];
            BlockState facing = Canvas.facing(machine, i == 0 ? c.left : c.right);
            for (int z = ROW_Z0; z <= ROW_Z1; z++) {
                for (int y = Y; y < Y + RACK; y++) c.set(x, y, z, facing);
                c.set(x, Y + RACK, z, GREY);
                c.set(x, FLOOR, z, cable);
            }
            for (int z : new int[] {ROW_Z0 - 1, ROW_Z1 + 1}) {
                for (int y = Y; y < Y + RACK; y++) c.set(x, y, z, CAP);
                c.set(x, Y + RACK, z, LIGHT);
            }
        }
    }

    /** The floor: pale grey tiles, white down the aisles. */
    private static BlockState floor(int x, int z) {
        boolean aisle = Math.abs(x) <= 1 || z == GLASS - 3 || z == ROW_Z0 - 3 || z > GLASS && z == CONSOLE + 1;
        return aisle ? WHITE : GREY;
    }

    /** The ceiling: white, a light every third block. */
    private static BlockState ceiling(int x, int z) {
        return Math.floorMod(x, 3) == 0 && Math.floorMod(z, 3) == 0 ? LIGHT : WHITE;
    }

    /** The network switched on and stocked, once placed: disks in every bay, patterns in the autocrafters. */
    static void stock(Canvas c) {
        ServerLevel level = c.level;
        MinecraftServer server = level.getServer();
        Item diskItem = BuiltInRegistries.ITEM.getValue(Identifier.parse(DISK));
        if (!(diskItem instanceof StorageDiskItem disk)) {
            EternalBlade2.LOGGER.warn("Iron Vault's cosmic disk is missing: the server room wasn't stocked");
            return;
        }
        List<PatternData> patterns = patterns(level);
        // The stores: the stores laid by, and plenty of each pattern's ingredients.
        Map<Item, Long> stores = new LinkedHashMap<>();
        STORES.forEach((id, count) -> item(id).ifPresent(item -> stores.merge(item, (long) count, Long::sum)));
        // The armory's modules, each to the most the gear can take (home/Armory).
        Armory.modules().forEach((item, most) -> stores.merge(item, (long) most, Long::sum));
        for (PatternData pattern : patterns) {
            for (ItemStack input : pattern.inputs()) if (!input.isEmpty()) stores.merge(input.getItem(), 4096L, Math::max);
        }
        List<Map.Entry<Item, Long>> left = new ArrayList<>(stores.entrySet());
        DiskSavedData files = DiskSavedData.get(server);
        // The first drive's first bays hold the ore works' power, chemicals and water (home/OreWorks).
        List<ItemStack> works = new ArrayList<>(OreWorks.disks(server));
        for (BlockPos at : machines(c, DRIVE_ROWS)) {
            if (!(level.getBlockEntity(at) instanceof DiskDriveBlockEntity drive)) continue;
            Container bays = drive.getDisks();
            for (int slot = 0; slot < bays.getContainerSize(); slot++) {
                if (!works.isEmpty()) {
                    bays.setItem(slot, works.remove(0));
                    continue;
                }
                ItemStack stack = new ItemStack(diskItem);
                if (!left.isEmpty()) {
                    // The stores go on the first disks; the rest are left empty, for whatever comes home next.
                    UUID id = UUID.randomUUID();
                    stack.set(ModComponents.DISK_ID.get(), id);
                    DiskInventory inventory = files.getOrCreate(id);
                    while (!left.isEmpty()) {
                        Map.Entry<Item, Long> next = left.get(0);
                        long took = inventory.insert(ItemResource.of(next.getKey()), next.getValue(), disk.capacity(), disk.maxTypes(), false);
                        if (took < next.getValue()) {
                            next.setValue(next.getValue() - took);
                            break;
                        }
                        left.remove(0);
                    }
                }
                bays.setItem(slot, stack);
            }
            drive.setChanged();
        }
        files.setDirty();
        int next = 0;
        for (BlockPos at : machines(c, CRAFTER_ROWS)) {
            if (!(level.getBlockEntity(at) instanceof AutocrafterBlockEntity crafter)) continue;
            Container slots = crafter.getPatterns();
            int open = Math.min(crafter.unlockedPatterns(), slots.getContainerSize());
            for (int slot = 0; slot < open && next < patterns.size(); slot++) slots.setItem(slot, encoded(patterns.get(next++)));
            crafter.setChanged();
        }
        if (next < patterns.size()) EternalBlade2.LOGGER.warn("The server room's autocrafters only had room for {} of {} patterns", next, patterns.size());
        // Each room's client linked to a hub of its own, from the middle of the wall outward; the rest wait for the player's.
        List<BlockPos> hubs = hubs(c);
        int i = 0;
        for (int[] at : CLIENTS.values()) {
            if (i >= hubs.size()) break;
            if (level.getBlockEntity(c.pos(at[0], at[1], at[2])) instanceof WirelessClientBlockEntity linked
                    && level.getBlockEntity(hubs.get(i++)) instanceof WirelessHubBlockEntity hub) {
                linked.setHub(hub.globalPos());
            }
        }
        NetworkManager.invalidate(level);
    }

    /** The hub wall's hubs, the middle row first, from the aisle outward. */
    private static List<BlockPos> hubs(Canvas c) {
        List<BlockPos> hubs = new ArrayList<>();
        for (int y : new int[] {Y + 1, Y, Y + 2}) {
            for (int d = 0; d <= HUB_HALF; d++) {
                hubs.add(c.pos(d, y, HALL_Z0));
                if (d > 0) hubs.add(c.pos(-d, y, HALL_Z0));
            }
        }
        return hubs;
    }

    private static Map<String, int[]> clients(Object... entries) {
        Map<String, int[]> clients = new LinkedHashMap<>();
        for (int i = 0; i < entries.length; i += 4) {
            clients.put((String) entries[i], new int[] {(Integer) entries[i + 1], (Integer) entries[i + 2], (Integer) entries[i + 3]});
        }
        return clients;
    }

    /**
     * The network as the console sees it (/eternalblade2 home network): its size, its power, its storages, autocrafters
     * and patterns, and whether the far end of every row of racks is on it.
     */
    static String report(Canvas c) {
        StorageNetwork network = NetworkManager.get(c.level, c.pos(0, Y, CONSOLE));
        if (network == null) return "The console isn't on a network";
        List<String> off = new ArrayList<>();
        int rows = 0;
        for (int[][] rowSet : new int[][][] {DRIVE_ROWS, CRAFTER_ROWS}) {
            for (int[] row : rowSet) {
                for (int x : row) {
                    rows++;
                    BlockPos far = c.pos(x, Y + RACK - 1, ROW_Z0);
                    if (!network.contains(c.level, far)) off.add(far.toShortString());
                }
            }
        }
        List<String> unlinked = new ArrayList<>();
        CLIENTS.forEach((room, at) -> {
            if (!network.contains(c.level, c.pos(at[0], at[1], at[2]))) unlinked.add(room);
        });
        String rooms = unlinked.isEmpty() ? "all " + CLIENTS.size() + " rooms' clients on it" : "not yet on it: " + String.join(", ", unlinked);
        return network.size() + " blocks on the console's network, " + (network.hasCreativePower() ? "on creative power" : network.isPowered() ? "powered" : "unpowered")
                + "; " + network.storages().size() + " storages, " + network.autocrafters().size() + " autocrafters, " + network.patterns().size()
                + " patterned items; " + (off.isEmpty() ? "all " + rows + " rows of racks on it" : "rows off it at " + String.join(", ", off)) + "; " + rooms;
    }

    /** How many of an item the network holds, as the console sees it (/eternalblade2 home count). */
    static long count(Canvas c, net.minecraft.world.item.Item item) {
        StorageNetwork network = NetworkManager.get(c.level, c.pos(0, Y, CONSOLE));
        return network == null ? -1 : network.count(ItemResource.of(item));
    }

    /** Every machine in some rows, nearest the glass first and from the bottom up. */
    private static List<BlockPos> machines(Canvas c, int[][] rows) {
        List<BlockPos> machines = new ArrayList<>();
        for (int z = ROW_Z1; z >= ROW_Z0; z--) {
            for (int[] row : rows) for (int x : row) for (int y = Y; y < Y + RACK; y++) machines.add(c.pos(x, y, z));
        }
        return machines;
    }

    private static Optional<Item> item(String id) {
        Identifier key = Identifier.parse(id);
        return BuiltInRegistries.ITEM.containsKey(key) ? Optional.of(BuiltInRegistries.ITEM.getValue(key)) : Optional.empty();
    }

    private static ItemStack encoded(PatternData pattern) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("ironvault:encoded_pattern")));
        stack.set(ModComponents.PATTERN.get(), pattern);
        return stack;
    }

    /** {@link #PATTERNS}, each worked out from its recipe: the grid it takes, checked against the recipe, and what it makes. */
    private static List<PatternData> patterns(ServerLevel level) {
        List<RecipeHolder<?>> crafting = new ArrayList<>();
        for (RecipeHolder<?> holder : level.getServer().getRecipeManager().getRecipes()) {
            if (holder.value().getType() == RecipeType.CRAFTING) crafting.add(holder);
        }
        List<PatternData> patterns = new ArrayList<>();
        for (String entry : PATTERNS) {
            PatternData pattern = null;
            if (entry.startsWith("recipe:")) {
                Identifier id = Identifier.parse(entry.substring("recipe:".length()));
                Optional<RecipeHolder<?>> holder = level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, id));
                if (holder.isPresent()) pattern = pattern(level, holder.get().value(), null);
            } else {
                Optional<Item> wanted = item(entry);
                if (wanted.isPresent()) {
                    // The recipe named for the item first, then any that makes it.
                    for (int pass = 0; pass < 2 && pattern == null; pass++) {
                        for (RecipeHolder<?> holder : crafting) {
                            boolean named = holder.id().identifier().toString().equals(entry);
                            if ((pass == 0) != named) continue;
                            pattern = pattern(level, holder.value(), wanted.get());
                            if (pattern != null) break;
                        }
                    }
                }
            }
            if (pattern == null) EternalBlade2.LOGGER.warn("No pattern for the server room's {}", entry);
            else patterns.add(pattern);
        }
        return patterns;
    }

    /** A recipe's pattern: a grid of one item per ingredient, if the recipe takes it and makes {@code wanted} (or anything). */
    private static PatternData pattern(ServerLevel level, Recipe<?> recipe, Item wanted) {
        if (!(recipe instanceof CraftingRecipe crafting)) return null;
        List<ItemStack> grid = new ArrayList<>(java.util.Collections.nCopies(9, ItemStack.EMPTY));
        if (crafting instanceof ShapedRecipe shaped) {
            List<Optional<Ingredient>> ingredients = shaped.getIngredients();
            for (int row = 0; row < shaped.getHeight(); row++) {
                for (int column = 0; column < shaped.getWidth(); column++) {
                    Optional<Ingredient> ingredient = ingredients.get(row * shaped.getWidth() + column);
                    grid.set(row * 3 + column, ingredient.map(ServerRoom::first).orElse(ItemStack.EMPTY));
                }
            }
        } else {
            // Any other shape (a shapeless recipe, or another mod's shaped one): its slots laid out three, two or one
            // wide, whichever the recipe takes.
            PlacementInfo placement = crafting.placementInfo();
            IntList slots = placement.slotsToIngredientIndex();
            List<Ingredient> ingredients = placement.ingredients();
            int n = slots.size();
            if (n == 0 || n > 9) return null;
            boolean found = false;
            for (int width = 3; width >= 1 && !found; width--) {
                if (n % width != 0 || n / width > 3) continue;
                for (int i = 0; i < 9; i++) grid.set(i, ItemStack.EMPTY);
                for (int i = 0; i < n; i++) {
                    int index = slots.getInt(i);
                    grid.set(i / width * 3 + i % width, index < 0 ? ItemStack.EMPTY : first(ingredients.get(index)));
                }
                found = crafting.matches(CraftingInput.of(3, 3, grid), level);
            }
            if (!found) return null;
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        if (!crafting.matches(input, level)) return null;
        ItemStack output = crafting.assemble(input);
        if (output.isEmpty() || (wanted != null && !output.is(wanted))) return null;
        return new PatternData(grid, output, true);
    }

    private static ItemStack first(Ingredient ingredient) {
        return ingredient.items().findFirst().map(Holder::value).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    private static Map<String, Integer> stores(Object... pairs) {
        Map<String, Integer> stores = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) stores.put((String) pairs[i], (Integer) pairs[i + 1]);
        return stores;
    }
}
