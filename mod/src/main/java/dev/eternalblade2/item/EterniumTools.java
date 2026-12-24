package dev.eternalblade2.item;

import dev.eternalblade2.EternalBlade2;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Eternium Pickaxe, Axe and Shovel (DESIGN.md, "The Eternium tools"): each forged in the Eternal Forge from the
 * tool before it (a dragonsteel pickaxe, a netherite axe or shovel) and Eternium Ingots, keeping that tool's
 * enchantments, and the three together with two sticks make the
 * Eternium Paxel ({@link EterniumPaxelItem}). They mine what netherite does, over twice as fast, and like the rest of
 * the Eternal gear they never wear out.
 */
public final class EterniumTools {
    /** What would repair them, if they ever wore: Eternium Ingots (the data pack's tag). */
    public static final TagKey<Item> REPAIRS = TagKey.create(Registries.ITEM, EternalBlade2.id("eternium_tool_materials"));
    /**
     * Netherite's blocks, at {@link #SPEED}; its damage four points over netherite's. Its durability is never used, as
     * the tools are unbreakable.
     */
    public static final float SPEED = 20.0F;
    public static final ToolMaterial MATERIAL = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 8000, SPEED, 8.0F, 15, REPAIRS);

    private EterniumTools() {}

    /** Every Eternium tool: epic, fireproof, and unbreakable. */
    public static Item.Properties common() {
        return new Item.Properties().rarity(Rarity.EPIC).fireResistant().component(DataComponents.UNBREAKABLE, Unit.INSTANCE);
    }

    /** As vanilla's pickaxes are made. */
    public static Item.Properties pickaxe() {
        return common().pickaxe(MATERIAL, 1.0F, -2.8F);
    }

    /** As vanilla's netherite axe is made, so it strips, scrapes and unwaxes. */
    public static AxeItem axe(Item.Properties properties) {
        return new AxeItem(MATERIAL, 5.0F, -3.0F, properties);
    }

    /** As vanilla's netherite shovel is made, so it makes paths and puts out campfires. */
    public static ShovelItem shovel(Item.Properties properties) {
        return new ShovelItem(MATERIAL, 1.5F, -3.0F, properties);
    }

    /** How fast one of the three digs {@code state}: {@link #SPEED} for what a pickaxe, axe or shovel is for. */
    public static float speed(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_AXE)
                || state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? SPEED : 1.0F;
    }
}
