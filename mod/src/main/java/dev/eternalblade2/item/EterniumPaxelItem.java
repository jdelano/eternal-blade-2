package dev.eternalblade2.item;

import dev.eternalblade2.armor.EternalShield;
import dev.eternalblade2.power.GearPower;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import mekanism.api.text.EnumColor;
import mekanism.client.key.MekKeyHandler;
import mekanism.client.key.MekanismKeyHandler;
import mekanism.common.MekanismLang;
import mekanism.common.content.gear.IModuleContainerItem;
import mekanism.common.item.gear.ItemAtomicDisassembler;
import mekanism.common.item.gear.ItemMekaTool;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * The Eternium Paxel: pickaxe, axe and shovel in one, crafted from the Eternium Pickaxe, Axe and Shovel and two sticks
 * (DESIGN.md, "The Eternium tools"), keeping their enchantments. It's a Meka-Tool underneath ({@link EternalMekaTool}):
 * it takes every module the Meka-Tool takes but the Energy Unit, and on its charge it digs as one, anything, as fast as
 * its Excavation Escalation Unit lets it, with its Vein Mining, Silk Touch and other modules. Its power is its own, a
 * billion FE ({@link GearPower}) that anything that charges items tops up, which nothing but its own digging draws
 * on. Charged, it hits as a charged Meka-Tool does ({@link SwordStats}).
 *
 * <p>It never does less than the three tools it's made from, charged or not: it digs what they dig as fast as they do
 * ({@link EterniumTools#speed}), and it strips logs, scrapes copper and makes paths as the axe and shovel do (after its
 * modules have had the chance: a Farming Unit's own use comes first).
 */
public class EterniumPaxelItem extends ItemMekaTool {
    public EterniumPaxelItem(Properties properties) {
        super(properties);
    }

    public static Item.Properties properties() {
        return new Item.Properties().fireResistant();
    }

    /** The Meka-Tool's speed on its charge, but never slower than the Eternium tools it's made from. */
    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return Math.max(super.getDestroySpeed(stack, state), EterniumTools.speed(state));
    }

    /** What its modules let it do, and always what the pickaxe, axe and shovel do. */
    @Override
    public boolean canPerformAction(ItemInstance instance, ItemAbility ability) {
        if (ItemAbilities.DEFAULT_AXE_ACTIONS.contains(ability) || ItemAbilities.DEFAULT_SHOVEL_ACTIONS.contains(ability)
                || ItemAtomicDisassembler.ALWAYS_SUPPORTED_ACTIONS.contains(ability)) return true;
        return super.canPerformAction(instance, ability);
    }

    /** Its modules' use first (a Farming Unit's), then the axe's (strip, scrape, unwax), then the shovel's (a path). */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        InteractionResult result = super.useOn(context);
        if (result != InteractionResult.PASS) return result;
        result = Items.NETHERITE_AXE.useOn(context);
        if (result != InteractionResult.PASS) return result;
        return Items.NETHERITE_SHOVEL.useOn(context);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return GearPower.barWidth(GearPower.charge(stack), GearPower.CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return EternalShield.COLOR;
    }

    /** The lore, the charge, then its modules while the details key is held. */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        LoreItem.addLore(getDescriptionId(), tooltip);
        GearPower.tooltip(tooltip, GearPower.charge(stack), GearPower.CAPACITY);
        moduleLines(this, stack, tooltip);
    }

    /** A Meka-Tool's module lines: its modules while the details key is held, else how to see them. */
    static void moduleLines(IModuleContainerItem item, ItemStack stack, Consumer<Component> tooltip) {
        List<Component> lines = new ArrayList<>();
        if (MekKeyHandler.isKeyPressed(MekanismKeyHandler.detailsKey)) {
            item.addModuleDetails(stack, lines);
        } else {
            lines.add(MekanismLang.HOLD_FOR_MODULES.translateColored(EnumColor.GRAY, EnumColor.INDIGO,
                    MekanismKeyHandler.detailsKey.getTranslatedKeyMessage()));
        }
        lines.forEach(tooltip);
    }
}
