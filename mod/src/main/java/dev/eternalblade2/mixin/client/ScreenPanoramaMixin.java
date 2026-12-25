package dev.eternalblade2.mixin.client;

import dev.eternalblade2.client.MenuArt;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every screen draws Minecraft's panorama behind itself when no world is loaded ({@code Screen.extractPanorama}, which
 * {@code extractBackground} calls only then); this draws the pack's art there instead ({@link MenuArt}). Carried over
 * from The Eternal Blade (mixin/client/ScreenPanoramaMixin).
 */
@Mixin(Screen.class)
public abstract class ScreenPanoramaMixin {
    @Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
    private void eternalblade2$drawPackArt(GuiGraphicsExtractor graphics, float a, CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        MenuArt.draw(graphics, screen.width, screen.height);
        ci.cancel();
    }
}
