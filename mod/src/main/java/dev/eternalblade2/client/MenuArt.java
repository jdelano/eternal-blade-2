package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * The pack's key art in place of Minecraft's spinning panorama, behind every screen shown with no world loaded: the
 * options and all their pages, the accessibility screen on the very first launch (the one that offers the Narrator),
 * the mod list and the rest. The pack's FancyMenu layouts already put the same art behind the title screen, the world
 * and server lists and the loading screens; this covers what they don't. Minecraft blurs it after, as it does the
 * panorama, so the menu's own text and buttons stay readable over it. With a world loaded nothing changes: menus keep
 * the blurred world behind them. Hooked in by {@code mixin.client.ScreenPanoramaMixin}. Carried over from The Eternal
 * Blade (client/MenuArt), which drew it unblurred.
 */
public final class MenuArt {
    /**
     * The art: the pack's loading screen (config/fml/eternal-blade-2-loading.png) scaled to 1280 x 720 by
     * tools/gen/textures.py, and drawn smooth.
     */
    public static final Identifier ART = EternalBlade2.id("textures/gui/menu_art.png");

    private MenuArt() {}

    /**
     * Draws the art fitted to cover a {@code width} x {@code height} screen, cropped evenly on the long side, then starts
     * the next stratum: Minecraft's menu blur, which follows, blurs only what's in the strata before the current one.
     */
    public static void draw(GuiGraphicsExtractor graphics, int width, int height) {
        int w = width, h = Math.round(width * 9 / 16.0F);
        if (h < height) {
            h = height;
            w = Math.round(height * 16 / 9.0F);
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, ART, (width - w) / 2, (height - h) / 2, 0.0F, 0.0F, w, h, 256, 256, 256, 256,
                0xFFFFFFFF);
        graphics.nextStratum();
    }
}
