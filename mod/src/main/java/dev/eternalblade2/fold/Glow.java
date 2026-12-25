package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModEffects;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.relic.Relics;
import dev.eternalblade2.story.Ada;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Glow, the Fold's fifth biome (DESIGN.md, "The Fold, unfolded"): flats of fused ash grown over with crystal, whose
 * light burns through whoever stands in it. While a player is in it without the Leadheart Filter, {@link
 * GlowSicknessEffect} is kept on them, and it gets worse the longer they stay: a level for each {@link #SECONDS_A_LEVEL}
 * seconds there, up to {@link #MAX_LEVEL}. Out of it, the sickness wears off a few seconds after they leave, and what
 * they'd built up ebbs at twice the rate it came, so a dash back in soon after starts where it left off. The first
 * time, Ada warns them off. The numbers are drafts.
 */
public final class Glow {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, EternalBlade2.id("glow"));
    public static final int SECONDS_A_LEVEL = 15;
    public static final int MAX_LEVEL = 3;
    private static final int EFFECT_TICKS = 80;
    /** Seconds of the Glow each player has built up (not saved: a restart clears it). */
    private static final Map<ServerPlayer, Integer> EXPOSURE = new WeakHashMap<>();

    private Glow() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(Glow::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameTime() % 20 != 0) return;
        int exposure = EXPOSURE.getOrDefault(player, 0);
        boolean exposed = !player.isCreative() && !player.isSpectator() && !Relics.isWearing(player, Relic.LEADHEART_FILTER)
                && player.level().getBiome(player.blockPosition()).is(BIOME);
        if (!exposed) {
            if (exposure > 0) EXPOSURE.put(player, Math.max(0, exposure - 2));
            return;
        }
        exposure = Math.min(exposure + 1, (MAX_LEVEL + 1) * SECONDS_A_LEVEL);
        EXPOSURE.put(player, exposure);
        int level = Math.min(MAX_LEVEL, exposure / SECONDS_A_LEVEL);
        MobEffectInstance current = player.getEffect(ModEffects.GLOW_SICKNESS);
        boolean worse = current != null && level > current.getAmplifier();
        // Topped up only once it's nearly out, unless it's getting worse: refreshed every second, the beat would restart.
        if (current != null && current.getDuration() > 20 && !worse) return;
        player.addEffect(new MobEffectInstance(ModEffects.GLOW_SICKNESS, EFFECT_TICKS, level, false, true, true));
        if (worse) {
            player.sendOverlayMessage(Component.translatable("message.eternalblade2.glow.worse"));
            return;
        }
        if (current != null) return;
        player.sendOverlayMessage(Component.translatable("message.eternalblade2.glow"));
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & Ada.HINT_GLOW) == 0) {
            player.setData(ModAttachments.ADA_HINTS, hints | Ada.HINT_GLOW);
            boolean clear = FortressSites.get(player.level().getServer()).relayLit();
            Ada.say(player, clear ? "ada.eternalblade2.glow" : "ada.eternalblade2.fragment.glow", !clear);
        }
    }
}
