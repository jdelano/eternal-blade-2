package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.trial.Charges;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The charges a player carries in a trial ({@link Charges}), on the screen: a spark for each of the five they can hold,
 * lit for those they have, over the hotbar, and under them a bar running down to when the oldest burns out.
 */
@EventBusSubscriber(modid = EternalBlade2.MODID, value = Dist.CLIENT)
public final class ChargesHud {
    private static final Identifier SPARK = EternalBlade2.id("hud/charge");
    private static final int SIZE = 9, GAP = 2;

    private ChargesHud() {}

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, EternalBlade2.id("charges"), ChargesHud::render);
    }

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) return;
        List<Long> held = Charges.held(player);
        if (held.isEmpty()) return;
        int width = Charges.MAX * (SIZE + GAP) - GAP;
        int x = (graphics.guiWidth() - width) / 2;
        int y = graphics.guiHeight() - 22 - 30 - SIZE;
        for (int i = 0; i < Charges.MAX; i++) {
            int color = i < held.size() ? 0xFFFFFFFF : 0x50FFFFFF;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SPARK, x + i * (SIZE + GAP), y, SIZE, SIZE, color);
        }
        long left = held.get(0) + Charges.LIFE - player.level().getGameTime();
        int filled = Mth.clamp(Math.round(width * left / (float) Charges.LIFE), 0, width);
        graphics.fill(x, y + SIZE + 2, x + width, y + SIZE + 4, 0x80000000);
        graphics.fill(x, y + SIZE + 2, x + filled, y + SIZE + 4, left < 200 ? 0xFFE05050 : 0xFFC890FF);
        if (held.size() == Charges.MAX) {
            Component full = Component.translatable("hud.eternalblade2.charges_full");
            graphics.text(mc.font, full, (graphics.guiWidth() - mc.font.width(full)) / 2, y - 10, 0xFFE8D080);
        }
    }
}
