package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.relic.Relics;
import dev.eternalblade2.story.Ada;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Seam, the Fold's ninth biome and its last (DESIGN.md, "The Fold, unfolded"): where the Fold's wall is tearing.
 * Its ground is the wall itself, black seamstone, heaved up in long ridges of shards and split by cracks with home
 * glimpsed at their bottoms, and tears in the wall hang in the air ({@link SeamFeature}). It lies at the far end of
 * the noise the Blight lies at the near end of, so the two never meet.
 *
 * <p>Its danger is the unmaking leaking through the tears: it eats at anyone whose Crown isn't whole, harder for each
 * of the eight Relics the first eight generals wake that's still asleep. The ninth, the Last Breath Locket, wakes in the
 * Seam itself, at the Signal Spire. The first time it bites, Ada warns them.
 */
public final class Seam {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, EternalBlade2.id("seam"));
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, EternalBlade2.id("unmaking"));
    /** The Relics a player must have awake to stand in the Seam: all but the Locket, which waits inside it. */
    public static final List<Relic> NEEDED = List.of(Relic.PURITY_CENSER, Relic.TIDEWALKERS_ASTROLABE, Relic.EMBER_CORE,
            Relic.LEADHEART_FILTER, Relic.STORMEYE_ANCHOR, Relic.LUMEN_LENS, Relic.SKYWARD_GYROSCOPE, Relic.DYNAMO_HEART);
    /** How often it bites, and how hard for each Relic asleep (drafts). */
    private static final int EVERY = 40;
    private static final float PER_RELIC = 1.5F;

    private Seam() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(Seam::onPlayerTick);
    }

    /** How many of the {@link #NEEDED} Relics this player isn't wearing awake. */
    public static int missing(ServerPlayer player) {
        int missing = 0;
        for (Relic relic : NEEDED) {
            if (!Relics.isWearing(player, relic)) missing++;
        }
        return missing;
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameTime() % EVERY != 0) return;
        if (player.isCreative() || player.isSpectator() || !player.isAlive()) return;
        if (!player.level().getBiome(player.blockPosition()).is(BIOME)) return;
        int missing = missing(player);
        if (missing == 0) return;
        player.hurtServer(player.level(), player.damageSources().source(DAMAGE), PER_RELIC * missing);
        player.sendOverlayMessage(Component.translatable("message.eternalblade2.seam", missing));
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & Ada.HINT_SEAM) == 0) {
            player.setData(ModAttachments.ADA_HINTS, hints | Ada.HINT_SEAM);
            boolean clear = FortressSites.get(player.level().getServer()).relayLit();
            Ada.say(player, clear ? "ada.eternalblade2.seam" : "ada.eternalblade2.fragment.seam", !clear);
        }
    }
}
