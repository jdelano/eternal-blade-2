package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.relic.Relics;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The Ember Core's sight: with your eyes under lava, it's as clear as water. Lava still looks like lava from above;
 * only the fog thins, keeping lava's colour, and the burning overlay goes away. Fire Resistance alone leaves lava as
 * murky as vanilla makes it.
 */
@EventBusSubscriber(modid = EternalBlade2.MODID, value = Dist.CLIENT)
public final class LavaVision {
    /** Vanilla's underwater fog, before biome and Water Breathing adjustments. */
    private static final float NEAR = -8.0F, FAR = 96.0F;

    private LavaVision() {}

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (event.getType() == FogType.LAVA && wearingEmberCore()) {
            event.setNearPlaneDistance(NEAR);
            event.setFarPlaneDistance(FAR);
        }
    }

    @SubscribeEvent
    public static void onScreenEffect(RenderBlockScreenEffectEvent event) {
        if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.FIRE && wearingEmberCore()) {
            event.setCanceled(true);
        }
    }

    private static boolean wearingEmberCore() {
        return Relics.isWearing(Minecraft.getInstance().player, Relic.EMBER_CORE);
    }
}
