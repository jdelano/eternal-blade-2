package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModEffects;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.relic.Relics;
import dev.eternalblade2.story.Ada;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Blight, the Fold's second biome (DESIGN.md, "The Fold, unfolded"): a rotting fungal marsh whose spores choke
 * whoever breathes them. While a player is in it without the Purity Censer, {@link BlightEffect} is kept on them, so
 * it wears off a few seconds after they leave; the first time, Ada's broken voice warns them off.
 * The Censer wakes when the Stoker falls, so the Blight is closed until the Stokehold is taken.
 */
public final class Blight {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, EternalBlade2.id("blight"));
    /** {@link ModAttachments#ADA_HINTS}: Ada has warned this player off the Blight. */
    private static final int HINT_BLIGHT = 1;
    private static final int EFFECT_TICKS = 80;

    private Blight() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(Blight::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameTime() % 20 != 0) return;
        if (player.isCreative() || player.isSpectator() || Relics.isWearing(player, Relic.PURITY_CENSER)) return;
        if (!player.level().getBiome(player.blockPosition()).is(BIOME)) return;
        MobEffectInstance current = player.getEffect(ModEffects.BLIGHT);
        // Topped up only once it's nearly out, by a multiple of the effect's 20-tick beat: refreshed every second, the
        // beat would restart each time and strike twice a second.
        if (current != null && current.getDuration() > 20) return;
        player.addEffect(new MobEffectInstance(ModEffects.BLIGHT, EFFECT_TICKS, 0, false, true, true));
        if (current != null) return;
        player.sendOverlayMessage(Component.translatable("message.eternalblade2.blight.spores"));
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & HINT_BLIGHT) == 0) {
            player.setData(ModAttachments.ADA_HINTS, hints | HINT_BLIGHT);
            Ada.say(player, "ada.eternalblade2.fragment.blight", true);
        }
    }
}
