package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.ironvault.block.entity.DiskDriveBlockEntity;
import dev.ironvault.crafting.AutocrafterBlockEntity;
import dev.ironvault.crafting.PatternData;
import dev.ironvault.item.StorageDiskItem;
import dev.ironvault.network.NetworkManager;
import dev.ironvault.setup.ModComponents;
import dev.ironvault.storage.DiskInventory;
import dev.ironvault.storage.DiskSavedData;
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
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.item.ItemResource;

/**
 * Eternal Hall's server room, the cellar under the back range (DESIGN.md, "Home"): a full Iron Vault network. At the
 * back, thirty-six advanced disk drives racked either side of the Creative Power Cell, every bay holding a cosmic disk
 * (Iron Vault's largest: room without end, near enough); in the middle, a console of terminals and the wireless hub;
 * along the front, a wall of twenty-four advanced autocrafters carrying patterns for what the house uses ({@link #PATTERNS}),
 * with room for the player's own,
 * built from the game's own recipes so each one crafts. The network starts stocked: every pattern's ingredients, and
 * the stores a player home from the Fold would have laid by ({@link #STORES}); the amounts are drafts.
 */
public final class ServerRoom {
    /** The racks: drives three high in these columns of the back wall, either side of the power cell. */
    private static final int[] DRIVE_X = {-14, -13, -12, -11, -10, -9, 9, 10, 11, 12, 13, 14};
    private static final int RACK = 3;
    /** The autocrafters: two high in these columns of the front wall. */
    private static final int[] CRAFTER_X = {-14, -13, -12, -11, -10, -9, 9, 10, 11, 12, 13, 14};
    private static final int FLOOR = Hall.CELLAR, Y = Hall.CELLAR + 1, BACK = Hall.DEPTH - 1, FRONT = Hall.DEPTH - Hall.RANGE + 1, CONSOLE = 50;
    /** The console, left to right as a player faces it. */
    private static final String[] CONSOLE_DEVICES = {"terminal", "crafting_terminal", "pattern_terminal", "universal_terminal",
            "crafting_status_terminal", "pattern_access_terminal", "advanced_wireless_hub"};
    private static final String DISK = "ironvault:cosmic_storage_disk";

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
            "ironvault:cable", "ironvault:blank_pattern", "ironvault:cosmic_storage_disk", "fluxnetworks:flux_point", "fluxnetworks:flux_plug");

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
            "mysticalagriculture:inferium_essence", 20000);

    private ServerRoom() {}

    private static BlockState block(String id) {
        BlockState state = Canvas.modBlock(id);
        return state == null ? Blocks.AIR.defaultBlockState() : state;
    }

    /** The machines, placed (home/Hall's one pass): each on a cable sunk in the floor, the cables joined below it. */
    static void build(Canvas c) {
        BlockState cable = block("ironvault:cable");
        BlockState drive = Canvas.facing(block("ironvault:advanced_disk_drive"), c.front);
        BlockState crafter = Canvas.facing(block("ironvault:advanced_autocrafter"), c.back);
        for (int x : DRIVE_X) {
            for (int y = Y; y < Y + RACK; y++) c.set(x, y, BACK, drive);
            c.set(x, FLOOR, BACK, cable);
        }
        c.set(0, Y, BACK, block("ironvault:creative_power_cell"));
        c.set(0, FLOOR, BACK, cable);
        for (int x : CRAFTER_X) {
            for (int y = Y; y < Y + 2; y++) c.set(x, y, FRONT, crafter);
            c.set(x, FLOOR, FRONT, cable);
        }
        for (int i = 0; i < CONSOLE_DEVICES.length; i++) {
            int x = i - CONSOLE_DEVICES.length / 2;
            c.set(x, Y, CONSOLE, Canvas.facing(block("ironvault:" + CONSOLE_DEVICES[i]), c.front));
            c.set(x, FLOOR, CONSOLE, cable);
        }
        // The runs under the floor: along the racks, the console and the autocrafters, and one down the middle joining them.
        int run = FLOOR - 1;
        c.fill(-14, run, BACK, 14, run, BACK, cable);
        c.fill(-14, run, FRONT, 14, run, FRONT, cable);
        c.fill(-CONSOLE_DEVICES.length / 2, run, CONSOLE, CONSOLE_DEVICES.length / 2, run, CONSOLE, cable);
        c.fill(0, run, FRONT, 0, run, BACK, cable);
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
        for (PatternData pattern : patterns) {
            for (ItemStack input : pattern.inputs()) if (!input.isEmpty()) stores.merge(input.getItem(), 4096L, Math::max);
        }
        List<Map.Entry<Item, Long>> left = new ArrayList<>(stores.entrySet());
        DiskSavedData files = DiskSavedData.get(server);
        for (int x : DRIVE_X) {
            for (int y = Y; y < Y + RACK; y++) {
                if (!(level.getBlockEntity(c.pos(x, y, BACK)) instanceof DiskDriveBlockEntity drive)) continue;
                Container bays = drive.getDisks();
                for (int slot = 0; slot < bays.getContainerSize(); slot++) {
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
        }
        files.setDirty();
        int next = 0;
        for (int x : CRAFTER_X) {
            for (int y = Y; y < Y + 2; y++) {
                if (!(level.getBlockEntity(c.pos(x, y, FRONT)) instanceof AutocrafterBlockEntity crafter)) continue;
                Container slots = crafter.getPatterns();
                int open = Math.min(crafter.unlockedPatterns(), slots.getContainerSize());
                for (int slot = 0; slot < open && next < patterns.size(); slot++) slots.setItem(slot, encoded(patterns.get(next++)));
                crafter.setChanged();
            }
        }
        if (next < patterns.size()) EternalBlade2.LOGGER.warn("The server room's autocrafters only had room for {} of {} patterns", next, patterns.size());
        NetworkManager.invalidate(level);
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
