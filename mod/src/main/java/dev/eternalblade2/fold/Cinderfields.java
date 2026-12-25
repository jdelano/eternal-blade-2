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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Cinderfields (DESIGN.md, "The Fold, unfolded"): a raised plain of cinders, basalt and blackstone, cut by canyons
 * with rivers of lava in their floors, smoking vents and basalt spires across it ({@link CinderFeature}). Its danger is
 * the heat: anyone in it without the Ember Core is set alight, and kept burning while they stay, a point of damage a
 * second through armor, as fire does; the first time, Ada warns them off. Water evaporates there, as in the Nether (the
 * biome's attributes), so a bucket is no way across. Fire Resistance would hold the heat off too, if a player found
 * any.
 */
public final class Cinderfields {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, EternalBlade2.id("cinderfields"));
    private static final int BURN_SECONDS = 4;

    private Cinderfields() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(Cinderfields::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameTime() % 20 != 0) return;
        if (player.isCreative() || player.isSpectator() || player.hasEffect(MobEffects.FIRE_RESISTANCE)) return;
        if (player.isInWaterOrRain() || Relics.isWearing(player, Relic.EMBER_CORE)) return;
        if (!player.level().getBiome(player.blockPosition()).is(BIOME)) return;
        boolean burning = player.isOnFire();
        if (player.getRemainingFireTicks() < 40) player.igniteForSeconds(BURN_SECONDS);
        if (burning) return;
        player.sendOverlayMessage(Component.translatable("message.eternalblade2.cinders"));
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & Ada.HINT_CINDERS) == 0) {
            player.setData(ModAttachments.ADA_HINTS, hints | Ada.HINT_CINDERS);
            boolean clear = FortressSites.get(player.level().getServer()).relayLit();
            Ada.say(player, clear ? "ada.eternalblade2.cinders" : "ada.eternalblade2.fragment.cinders", !clear);
        }
    }
}
