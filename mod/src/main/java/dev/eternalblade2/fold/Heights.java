package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.relic.Relics;
import dev.eternalblade2.story.Ada;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Shattered Heights, the Fold's eighth biome (DESIGN.md, "The Fold, unfolded"): where the land breaks off at a
 * ragged edge and gives way to islands of stone, soil and grass floating over nothing, pieces of the world the
 * unmaking flung loose rather than finished. Nothing is under them down to the bottom of the world
 * ({@link HeightsFeature}): a fall there is a fall into the void. The Skyward Gyroscope's flight is the answer. The
 * first time a player comes into the Heights without it, Ada warns them.
 */
public final class Heights {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, EternalBlade2.id("shattered_heights"));

    private Heights() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(Heights::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameTime() % 20 != 0) return;
        if (player.isCreative() || player.isSpectator() || Relics.isWearing(player, Relic.SKYWARD_GYROSCOPE)) return;
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & Ada.HINT_HEIGHTS) != 0 || !player.level().getBiome(player.blockPosition()).is(BIOME)) return;
        player.setData(ModAttachments.ADA_HINTS, hints | Ada.HINT_HEIGHTS);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        Ada.say(player, clear ? "ada.eternalblade2.heights" : "ada.eternalblade2.fragment.heights", !clear);
    }
}
