package dev.eternalblade2.fold;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * What the Remaker ({@link RemakerBlockEntity}) makes of each ash it takes (drafts): the unmaking run backwards gives
 * back a little of whatever the ash was. Mostly nuggets and common stuff, now and then nothing, very rarely a gem.
 * Entries from mods that aren't loaded are left out.
 */
public final class RemakeTable {
    private record Entry(int weight, String item, int least, int most) {}

    private static final List<Entry> ENTRIES = List.of(
            new Entry(60, "", 0, 0),
            new Entry(30, "minecraft:iron_nugget", 2, 4),
            new Entry(22, "minecraft:copper_nugget", 2, 4),
            new Entry(12, "minecraft:gold_nugget", 1, 3),
            new Entry(18, "minecraft:coal", 1, 1),
            new Entry(12, "minecraft:redstone", 1, 2),
            new Entry(8, "minecraft:flint", 1, 1),
            new Entry(6, "minecraft:clay_ball", 1, 2),
            new Entry(6, "minecraft:bone_meal", 1, 2),
            new Entry(6, "minecraft:quartz", 1, 1),
            new Entry(5, "minecraft:lapis_lazuli", 1, 1),
            new Entry(10, "mekanism:nugget_osmium", 1, 3),
            new Entry(5, "mekanism:nugget_tin", 1, 2),
            new Entry(4, "mekanism:nugget_lead", 1, 2),
            new Entry(1, "minecraft:emerald", 1, 1),
            new Entry(1, "minecraft:diamond", 1, 1));

    private RemakeTable() {}

    /** Every item a Remaker can make, for taking them back out of one (home/OreWorks). */
    public static List<net.minecraft.world.item.Item> makes() {
        List<net.minecraft.world.item.Item> items = new java.util.ArrayList<>();
        for (Entry entry : ENTRIES) {
            if (entry.item().isEmpty()) continue;
            Identifier key = Identifier.parse(entry.item());
            if (BuiltInRegistries.ITEM.containsKey(key)) items.add(BuiltInRegistries.ITEM.getValue(key));
        }
        return items;
    }

    /** What one ash remakes into; empty for nothing. */
    public static ItemStack roll(RandomSource random) {
        int total = 0;
        for (Entry entry : ENTRIES) total += entry.weight();
        int pick = random.nextInt(total);
        for (Entry entry : ENTRIES) {
            pick -= entry.weight();
            if (pick >= 0) continue;
            if (entry.item().isEmpty()) return ItemStack.EMPTY;
            Identifier key = Identifier.parse(entry.item());
            if (!BuiltInRegistries.ITEM.containsKey(key)) return ItemStack.EMPTY;
            return new ItemStack(BuiltInRegistries.ITEM.getValue(key), entry.least() + random.nextInt(entry.most() - entry.least() + 1));
        }
        return ItemStack.EMPTY;
    }
}
