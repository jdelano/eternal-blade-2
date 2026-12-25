package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModEffects;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * While a player has Glow sickness (fold/GlowSicknessEffect), the Glow's light seems to soak their sight: a pale green
 * wash over the screen, pulsing slowly, stronger at each level. Drawn under the hotbar and the rest of the HUD.
 */
@EventBusSubscriber(modid = EternalBlade2.MODID, value = Dist.CLIENT)
public final class GlowTint {
    private GlowTint() {}

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.HOTBAR, EternalBlade2.id("glow_tint"), GlowTint::render);
    }

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) return;
        MobEffectInstance sickness = player.getEffect(ModEffects.GLOW_SICKNESS);
        if (sickness == null) return;
        float time = player.tickCount + delta.getGameTimeDeltaPartialTick(false);
        float pulse = 0.5F + 0.5F * Mth.sin(time * 0.08F);
        float alpha = (0.07F + 0.04F * sickness.getAmplifier()) * (0.75F + 0.25F * pulse);
        // Fading out over the effect's last second.
        if (sickness.getDuration() < 20) alpha *= sickness.getDuration() / 20.0F;
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), ARGB.colorFromFloat(alpha, 0.55F, 1.0F, 0.68F));
    }
}
