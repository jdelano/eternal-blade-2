package dev.eternalblade2.compat.ironvault;

import dev.eternalblade2.EternalBlade2;
import dev.ironvault.item.StorageDiskItem;
import dev.ironvault.setup.ModComponents;
import dev.ironvault.storage.DiskInventory;
import dev.ironvault.storage.DiskSavedData;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;

/**
 * The Hoard's stores (fold/Hoard): Iron Vault disks already full of salvage. Iron Vault keeps a disk's contents in
 * the world's saved data under the disk's ID rather than on the item, so each disk is given a new ID and its file is
 * filled before the disk goes into a drive. The amounts are drafts: a head start on what the Fold doesn't have, not
 * the whole economy (DESIGN.md, "Salvage instead of mining").
 */
public final class HoardStores {
    private static final String DISK = "ironvault:gold_storage_disk";

    /** Each disk's contents, item ID to count; items from mods that aren't loaded are left out. */
    public static final List<Map<String, Integer>> DISKS = List.of(
            stock("minecraft:iron_ingot", 512, "minecraft:copper_ingot", 512, "minecraft:gold_ingot", 128,
                    "mekanism:ingot_osmium", 384, "mekanism:ingot_tin", 256, "mekanism:ingot_lead", 128),
            stock("minecraft:redstone", 768, "minecraft:coal", 1024, "minecraft:lapis_lazuli", 128, "minecraft:quartz", 128,
                    "minecraft:diamond", 16, "minecraft:obsidian", 32, "minecraft:glowstone_dust", 64),
            stock("minecraft:glass", 256, "minecraft:sand", 256, "minecraft:gravel", 128, "minecraft:string", 64,
                    "minecraft:leather", 32, "minecraft:slime_ball", 16, "minecraft:ender_pearl", 8, "minecraft:bone", 64),
            stock("minecraft:bread", 128, "minecraft:cooked_beef", 64, "minecraft:baked_potato", 96, "minecraft:dried_kelp", 128));

    private HoardStores() {}

    /** A disk holding {@code contents}, its file in the world's saved data written. */
    public static ItemStack disk(MinecraftServer server, Map<String, Integer> contents) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(DISK));
        if (!(item instanceof StorageDiskItem disk)) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item);
        UUID id = UUID.randomUUID();
        stack.set(ModComponents.DISK_ID.get(), id);
        DiskSavedData files = DiskSavedData.get(server);
        DiskInventory inventory = files.getOrCreate(id);
        for (Map.Entry<String, Integer> entry : contents.entrySet()) {
            Identifier key = Identifier.parse(entry.getKey());
            if (!BuiltInRegistries.ITEM.containsKey(key)) continue;
            long stored = inventory.insert(ItemResource.of(BuiltInRegistries.ITEM.getValue(key)), entry.getValue(), disk.capacity(), disk.maxTypes(), false);
            if (stored < entry.getValue()) EternalBlade2.LOGGER.warn("The Hoard's disk only took {} of {} {}", stored, entry.getValue(), key);
        }
        files.setDirty();
        return stack;
    }

    private static Map<String, Integer> stock(Object... pairs) {
        Map<String, Integer> contents = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) contents.put((String) pairs[i], (Integer) pairs[i + 1]);
        return contents;
    }
}
