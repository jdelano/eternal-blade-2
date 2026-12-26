package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.relic.Relics;
import dev.eternalblade2.story.Ada;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Lightless, the Fold's seventh biome (DESIGN.md, "The Fold, unfolded"): a sunken basin of deepslate and sculk
 * where no light comes from the sky (its biome gives no sky light, and its fog is black and close), so only what a lamp
 * or a torch lights can be seen, and its pits drop away unseen. Its danger is the dark itself: while a player is in it
 * without the Lumen Lens, Blindness is kept on them, so they see a few blocks at most and can't sprint. The Lens blocks
 * Blindness and gives night vision, which is what lets anyone see there. The first time, Ada warns them off.
 */
public final class Lightless {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, EternalBlade2.id("lightless"));
    private static final int EFFECT_TICKS = 60;

    private Lightless() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(Lightless::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameTime() % 20 != 0) return;
        if (player.isCreative() || player.isSpectator() || Relics.isWearing(player, Relic.LUMEN_LENS)) return;
        if (!player.level().getBiome(player.blockPosition()).is(BIOME)) return;
        MobEffectInstance current = player.getEffect(MobEffects.BLINDNESS);
        if (current != null && current.getDuration() > 30) return;
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, EFFECT_TICKS, 0, true, false, true));
        if (current != null) return;
        player.sendOverlayMessage(Component.translatable("message.eternalblade2.lightless"));
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & Ada.HINT_LIGHTLESS) == 0) {
            player.setData(ModAttachments.ADA_HINTS, hints | Ada.HINT_LIGHTLESS);
            boolean clear = FortressSites.get(player.level().getServer()).relayLit();
            Ada.say(player, clear ? "ada.eternalblade2.lightless" : "ada.eternalblade2.fragment.lightless", !clear);
        }
    }
}
