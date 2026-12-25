package dev.eternalblade2.client;

import dev.eternalblade2.fold.RemakerBlockEntity;
import dev.eternalblade2.fold.RemakerMenu;
import java.text.NumberFormat;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * The Remaker's screen, drawn rather than textured, in the Fold's dark and violet: the ash slot, an arrow that fills
 * as each ash is remade, the six outputs, the charge as a bar up the right, and a line on what it's doing.
 */
public class RemakerScreen extends AbstractContainerScreen<RemakerMenu> {
    private static final int PANEL = 0xFF1C1B26, EDGE_LIGHT = 0xFF4A4C5E, EDGE_DARK = 0xFF0A090E, SLOT = 0xFF0E0D14,
            SLOT_EDGE = 0xFF33344A, BRONZE = 0xFFB0843E, VIOLET = 0xFFA664EC, VIOLET_DEEP = 0xFF30125A,
            TEXT = 0xFFE6DEFF, MUTED = 0xFFA9A3C2;
    private static final int BAR_X = 160, BAR_Y = 18, BAR_W = 8, BAR_H = 50;

    public RemakerScreen(RemakerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = leftPos, y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, EDGE_DARK);
        graphics.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, EDGE_LIGHT);
        graphics.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, PANEL);
        graphics.fill(x + 4, y + 15, x + imageWidth - 4, y + 16, BRONZE);
        for (Slot slot : menu.slots) {
            int sx = x + slot.x - 1, sy = y + slot.y - 1;
            graphics.fill(sx, sy, sx + 18, sy + 18, SLOT_EDGE);
            graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, SLOT);
        }
        // The arrow from the ash to the outputs, filling as the ash is remade.
        int ax = x + 50, ay = y + RemakerMenu.INPUT_Y, aw = 40;
        graphics.fill(ax, ay + 5, ax + aw - 6, ay + 11, VIOLET_DEEP);
        for (int i = 0; i < 8; i++) graphics.fill(ax + aw - 8 + i, ay + i, ax + aw - 7 + i, ay + 16 - i, VIOLET_DEEP);
        int filled = (aw - 6) * menu.progress() / RemakerBlockEntity.WORK_TICKS;
        graphics.fill(ax, ay + 5, ax + filled, ay + 11, VIOLET);
        // The charge, up the right.
        graphics.fill(x + BAR_X - 1, y + BAR_Y - 1, x + BAR_X + BAR_W + 1, y + BAR_Y + BAR_H + 1, SLOT_EDGE);
        graphics.fill(x + BAR_X, y + BAR_Y, x + BAR_X + BAR_W, y + BAR_Y + BAR_H, VIOLET_DEEP);
        int charge = (int) ((long) BAR_H * menu.energy() / RemakerBlockEntity.CAPACITY);
        graphics.fill(x + BAR_X, y + BAR_Y + BAR_H - charge, x + BAR_X + BAR_W, y + BAR_Y + BAR_H, VIOLET);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, titleLabelX, titleLabelY, TEXT, false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, MUTED, false);
        graphics.text(font, status(), 8, 62, MUTED, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        if (isHovering(BAR_X, BAR_Y, BAR_W, BAR_H, mouseX, mouseY)) {
            NumberFormat format = NumberFormat.getIntegerInstance(Locale.ROOT);
            graphics.setTooltipForNextFrame(font, Component.translatable("gui.eternalblade2.remaker.charge",
                    format.format(menu.energy()), format.format(RemakerBlockEntity.CAPACITY)), mouseX, mouseY);
        }
    }

    private Component status() {
        if (!menu.awake()) return Component.translatable("gui.eternalblade2.remaker.asleep");
        if (menu.energy() < RemakerBlockEntity.COST_PER_TICK) return Component.translatable("gui.eternalblade2.remaker.no_power");
        if (!menu.getSlot(0).hasItem()) return Component.translatable("gui.eternalblade2.remaker.no_ash");
        return Component.translatable("gui.eternalblade2.remaker.working");
    }
}
