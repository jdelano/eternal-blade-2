package dev.eternalblade2.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** An item with tooltip lines from the lang file: {@code <description id>.lore.1}, {@code .lore.2} and so on. */
public class LoreItem extends Item {
    public LoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        addLore(getDescriptionId(), tooltip);
    }

    public static void addLore(String descriptionId, Consumer<Component> tooltip) {
        String base = descriptionId + ".lore.";
        for (int i = 1; Language.getInstance().has(base + i); i++) {
            tooltip.accept(Component.translatable(base + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
