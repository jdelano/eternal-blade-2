package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Gale;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.relic.Relics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The Endless Gale's wind (fold/Gale): out under the sky there, a gale from the south-west shoves the player toward the
 * north-east, gusting and veering a little. It's applied here, to the player's own game, which moves them, so there's
 * no stream of motion packets from the server. It's weaker on the ground (where they can lean into it) and when
 * crouching or in water, and Storms' {@code wind_resistance} takes that share of it off: the Stormeye Anchor gives
 * all of it, and without Storms the Anchor stops it here directly. The numbers are drafts.
 */
@EventBusSubscriber(modid = EternalBlade2.MODID, value = Dist.CLIENT)
public final class GaleWind {
    /** The push each tick at a lull and at the height of a gust, in blocks a tick each tick. */
    private static final double LULL = 0.02, GUST = 0.05;
    private static final Identifier WIND_RESISTANCE = Identifier.parse("storms:wind_resistance");

    private GaleWind() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused() || player.isSpectator() || player.getAbilities().flying) return;
        if (!player.level().getBiome(player.blockPosition()).is(Gale.BIOME) || !player.level().canSeeSky(player.blockPosition().above())) return;
        double resistance = BuiltInRegistries.ATTRIBUTE.get(WIND_RESISTANCE).filter(player.getAttributes()::hasAttribute)
                .map(player::getAttributeValue).orElse(Relics.isWearing(player, Relic.STORMEYE_ANCHOR) ? 1.0 : 0.0);
        if (resistance >= 1.0) return;
        float time = player.level().getGameTime();
        // Gusts: a few slow waves together, from a lull to the height of a gust; and the wind veering a little.
        double gust = Mth.clamp(0.5 + 0.3 * Mth.sin(time * 0.031F) + 0.25 * Mth.sin(time * 0.083F + 1.7F) + 0.15 * Mth.sin(time * 0.21F), 0.0, 1.0);
        double veer = 0.35 * Mth.sin(time * 0.007F);
        double push = (LULL + (GUST - LULL) * gust) * (1.0 - resistance);
        if (!player.onGround()) push *= 0.35;
        if (player.isShiftKeyDown()) push *= 0.5;
        if (player.isInWater()) push *= 0.3;
        double cos = Math.cos(veer), sin = Math.sin(veer);
        double dx = Gale.WIND_TO.x * cos - Gale.WIND_TO.z * sin, dz = Gale.WIND_TO.x * sin + Gale.WIND_TO.z * cos;
        player.push(dx * push, 0.0, dz * push);
    }
}
