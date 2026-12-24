package dev.eternalblade2.item;

import java.util.List;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

/**
 * How long each tier of the armor and sword chains lasts (DESIGN.md, "Durability"). Every tool of a tier's metal (its
 * sword, pickaxe, axe, shovel, hoe and spear, and the mods' battleaxes, sickles, scythes, shears, bows, crossbows and
 * fishing rods) gets the tier's {@link Tier#tools}. Each armor piece gets the share of it that iron's has of iron's 250:
 * the tier's armor multiplier is its tools' durability times {@link #ARMOR_PER_TOOL} (15 for iron), times vanilla's
 * 11, 16, 15 and 13 for helmet, chestplate, leggings and boots, so a chestplate lasts about as long as its tier's
 * sword. Supremium's gear, which Mystical Agriculture makes unbreakable, wears out like the rest.
 *
 * <p>Other metals (wood, stone, gold, awakened supremium, Ice and Fire's own copper armor) keep their mods' numbers.
 * What runs on power (the Atomic Disassembler, the Meka-Tool, the MekaSuit and the Eternal gear) doesn't wear. Like
 * {@link SwordStats}, it changes the items' default components, so gear already made changes too, keeping its wear.
 */
public final class Durability {
    /** A tier: the start of its items' IDs (the tool or piece's name follows) and its tools' durability. */
    private record Tier(List<String> prefixes, int tools) {}

    private static final List<Tier> TIERS = List.of(
            new Tier(List.of("minecraft:copper_", "mysticalagriculture:copper_"), 200),
            new Tier(List.of("minecraft:iron_", "mysticalagriculture:iron_"), 250),
            new Tier(List.of("undergarden:cloggrum_"), 500),
            new Tier(List.of("undergarden:forgotten_"), 1000),
            new Tier(List.of("undergarden:utherium_"), 1250),
            new Tier(List.of("minecraft:diamond_", "mysticalagriculture:diamond_"), 1750),
            new Tier(List.of("minecraft:netherite_", "mysticalagriculture:netherite_"), 2250),
            new Tier(List.of("mysticalagriculture:inferium_"), 3000),
            new Tier(List.of("mysticalagriculture:prudentium_"), 4000),
            new Tier(List.of("mysticalagriculture:tertium_"), 5000),
            new Tier(List.of("mysticalagriculture:imperium_"), 6000),
            new Tier(List.of("mysticalagriculture:supremium_"), 7000),
            new Tier(List.of("iceandfire:dragonsteel_fire_", "iceandfire:dragonsteel_ice_", "iceandfire:dragonsteel_lightning_"), 8000));
    /** The tools a tier may have; one its mods don't make is skipped. */
    private static final List<String> TOOLS = List.of("sword", "pickaxe", "axe", "shovel", "hoe", "spear", "battleaxe", "sickle",
            "scythe", "shears", "bow", "crossbow", "fishing_rod");
    /** Iron's armor multiplier (15) over iron's tools (250). */
    public static final double ARMOR_PER_TOOL = 15.0 / 250.0;

    private Durability() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(Durability::onModifyComponents);
    }

    /** A piece's durability in a tier whose tools last {@code tools}. */
    public static int armor(int tools, ArmorType type) {
        return (int) Math.round(tools * ARMOR_PER_TOOL) * type.getDurability(1);
    }

    private static void onModifyComponents(ModifyDefaultComponentsEvent event) {
        for (Tier tier : TIERS) {
            for (String prefix : tier.prefixes()) {
                for (String tool : TOOLS) set(event, prefix + tool, tier.tools());
                for (ArmorType type : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS)) {
                    set(event, prefix + type.getName(), armor(tier.tools(), type));
                }
            }
        }
    }

    private static void set(ModifyDefaultComponentsEvent event, String itemId, int durability) {
        Identifier id = Identifier.parse(itemId);
        // An item whose mod isn't installed, or that its mod doesn't make, is skipped.
        if (!BuiltInRegistries.ITEM.containsKey(id)) return;
        event.modify(BuiltInRegistries.ITEM.getValue(id), (components, context, item) -> wears(components, durability));
    }

    /** Lasts {@code durability} uses: unbreakable no longer, and new ones unworn. */
    private static void wears(DataComponentMap.Builder components, int durability) {
        components.set(DataComponents.MAX_DAMAGE, durability);
        components.set(DataComponents.UNBREAKABLE, null);
        if (components.get(DataComponents.DAMAGE) == null) components.set(DataComponents.DAMAGE, 0);
    }
}
