package dev.eternalblade2.story;

import dev.eternalblade2.fold.FortressSites;
import dev.eternalblade2.registry.ModAttachments;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Ada Vane, on the outside: the pack's voice (DESIGN.md, "Ada, on the outside"). Until her relay in the Stokehold is
 * powered she reaches a player only in broken fragments, a few seconds after they first arrive and again to point them
 * at the Stokehold's stacks, then every few minutes until the relay is lit; once it is, every player hears her clearly.
 * Her lines are in the lang file, drafts for John to rewrite.
 */
public final class Ada {
    /** Ada's blue, for her name in chat. */
    public static final int COLOR = 0x5AAAFF;
    /** Ticks from a player's first arrival to her first fragment, then to her second, then between reminders. */
    private static final int FIRST = 200, SECOND = 600, REMIND = 6000;
    /** {@link ModAttachments#ADA_STAGE}: the first fragment heard, the second, and her clear voice. */
    private static final int HEARD_FIRST = 1, HEARD_SECOND = 2, HEARD_CLEARLY = 3;
    private static final String[] DIRECTIONS = {"north", "northeast", "east", "southeast", "south", "southwest", "west", "northwest"};

    private Ada() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(Ada::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameTime() % 20 != 0) return;
        int stage = player.getData(ModAttachments.ADA_STAGE);
        if (stage >= HEARD_CLEARLY || player.level().dimension() != Level.OVERWORLD) return;
        long now = player.level().getGameTime();
        FortressSites sites = FortressSites.get(player.level().getServer());
        if (sites.relayLit()) {
            for (int i = 1; i <= 3; i++) say(player, "ada.eternalblade2.relay." + i, false);
            if (sites.hoardCenter(player.level()).isPresent()) say(player, "ada.eternalblade2.relay.hoard", false, direction(player, sites.hoardCenter(player.level())));
            player.setData(ModAttachments.ADA_STAGE, HEARD_CLEARLY);
            return;
        }
        // Her first fragment waits until the opening telling is over (it's the world's time that passes, on a server).
        if (stage == 0 && Telling.watching(player)) {
            player.setData(ModAttachments.ADA_NEXT, 0L);
            return;
        }
        long next = player.getData(ModAttachments.ADA_NEXT);
        if (next == 0) {
            player.setData(ModAttachments.ADA_NEXT, now + FIRST);
            return;
        }
        if (now < next) return;
        switch (stage) {
            case 0 -> {
                say(player, "ada.eternalblade2.fragment.1", true);
                player.setData(ModAttachments.ADA_STAGE, HEARD_FIRST);
                player.setData(ModAttachments.ADA_NEXT, now + SECOND);
            }
            case HEARD_FIRST -> {
                say(player, "ada.eternalblade2.fragment.2", true, direction(player, sites.stokeholdCenter(player.level())));
                player.setData(ModAttachments.ADA_STAGE, HEARD_SECOND);
                player.setData(ModAttachments.ADA_NEXT, now + REMIND);
            }
            default -> {
                say(player, "ada.eternalblade2.fragment.3", true, direction(player, sites.stokeholdCenter(player.level())));
                player.setData(ModAttachments.ADA_NEXT, now + REMIND);
            }
        }
    }

    /** Ada's fragment when the Stoker falls, before her relay is lit; her next reminder waits its full time after it. */
    public static void stokerFallen(ServerPlayer player) {
        say(player, "ada.eternalblade2.fragment.stoker", true);
        player.setData(ModAttachments.ADA_NEXT, player.level().getGameTime() + REMIND);
    }

    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player their Blade is too empty to hurt a general. */
    public static final int HINT_EMPTY_BLADE = 2;
    /** {@link ModAttachments#ADA_HINTS}: Ada has warned this player off the Static Sea's water (fold/StaticSea). */
    public static final int HINT_STILLWATER = 4;
    /** {@link ModAttachments#ADA_HINTS}: Ada has warned this player off the Cinderfields' heat (fold/Cinderfields). */
    public static final int HINT_CINDERS = 8;
    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player to shut the Crucible Lord's feeds (fold/CrucibleLord). */
    public static final int HINT_FEEDS = 16;
    /** {@link ModAttachments#ADA_HINTS}: Ada has warned this player off the Glow's light (fold/Glow). */
    public static final int HINT_GLOW = 32;
    /** {@link ModAttachments#ADA_HINTS}: Ada has warned this player off the Endless Gale (fold/Gale). */
    public static final int HINT_GALE = 64;
    /** {@link ModAttachments#ADA_HINTS}: Ada has warned this player about the Lightless (fold/Lightless). */
    public static final int HINT_LIGHTLESS = 128;
    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player how to get past the Siegebreaker's shield (fold/Siegebreaker). */
    public static final int HINT_SHIELD = 256;
    /** {@link ModAttachments#ADA_HINTS}: Ada has warned this player about the Shattered Heights (fold/Heights). */
    public static final int HINT_HEIGHTS = 512;
    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player how to tell the Wayfinder from its echoes (fold/Wayfinder). */
    public static final int HINT_ECHOES = 1024;
    /** {@link ModAttachments#ADA_HINTS}: Ada has warned this player about the Seam's unmaking (fold/Seam). */
    public static final int HINT_SEAM = 2048;
    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player how to break the Herald's voice (fold/Herald). */
    public static final int HINT_VOICE = 4096;
    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player about the Stokehold's vents (fold/Stoker's trial). */
    public static final int HINT_VENTS = 8192;
    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player about the Quartermaster's books (fold/Quartermaster's trial). */
    public static final int HINT_BOOKS = 16384;
    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player about the Drowned Smith's rivets (fold/DrownedSmith's trial). */
    public static final int HINT_RIVETS = 32768;
    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player about the Gardener and the light (fold/Gardener's trial). */
    public static final int HINT_LIGHT = 65536;
    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player about the Beastmaster's brands (fold/Beastmaster's trial). */
    public static final int HINT_BRANDS = 131072;
    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player about the Siegebreaker's barrage (fold/Siegebreaker's trial). */
    public static final int HINT_BARRAGE = 262144;
    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player about the Wayfinder's stops (fold/Wayfinder's trial). */
    public static final int HINT_STOPS = 524288;
    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player about the Herald's broadcast (fold/Herald's trial). */
    public static final int HINT_BROADCAST = 1048576;
    /** {@link ModAttachments#ADA_HINTS}: Ada has told this player how to hurt the Remnant (gate/Remnant). */
    public static final int HINT_REMNANT = 2097152;

    /** Once per player: Ada's word the first time a blow glances off the Remnant. */
    public static void remnant(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & HINT_REMNANT) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | HINT_REMNANT);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        say(player, clear ? "ada.eternalblade2.remnant" : "ada.eternalblade2.fragment.remnant", !clear);
    }

    /** Once per player: Ada's word once the Herald's broadcast is a tenth done. */
    public static void broadcast(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & HINT_BROADCAST) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | HINT_BROADCAST);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        say(player, clear ? "ada.eternalblade2.broadcast" : "ada.eternalblade2.fragment.broadcast", !clear);
    }

    /** Once per player: Ada's word the first time the Wayfinder calls a stop. */
    public static void stops(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & HINT_STOPS) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | HINT_STOPS);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        say(player, clear ? "ada.eternalblade2.stops" : "ada.eternalblade2.fragment.stops", !clear);
    }

    /** Once per player: Ada's word the first time the Siegebreaker plants itself for a barrage. */
    public static void barrage(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & HINT_BARRAGE) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | HINT_BARRAGE);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        say(player, clear ? "ada.eternalblade2.barrage" : "ada.eternalblade2.fragment.barrage", !clear);
    }

    /** Once per player: Ada's word the first time a blow glances off the Beastmaster's hide. */
    public static void brands(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & HINT_BRANDS) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | HINT_BRANDS);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        say(player, clear ? "ada.eternalblade2.brands" : "ada.eternalblade2.fragment.brands", !clear);
    }

    /** Once per player: Ada's word the first time a blow glances off the Gardener in the dark. */
    public static void light(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & HINT_LIGHT) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | HINT_LIGHT);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        say(player, clear ? "ada.eternalblade2.light" : "ada.eternalblade2.fragment.light", !clear);
    }

    /** Once per player: Ada's word the first time a blow glances off the Drowned Smith's plating. */
    public static void rivets(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & HINT_RIVETS) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | HINT_RIVETS);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        say(player, clear ? "ada.eternalblade2.rivets" : "ada.eternalblade2.fragment.rivets", !clear);
    }

    /** Once per player: Ada's word the first time a blow glances off the Quartermaster while its books balance. */
    public static void books(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & HINT_BOOKS) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | HINT_BOOKS);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        say(player, clear ? "ada.eternalblade2.books" : "ada.eternalblade2.fragment.books", !clear);
    }

    /** Once per player: Ada's word, broken or clear, the first time they're in the Stoker's trial. */
    public static void vents(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & HINT_VENTS) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | HINT_VENTS);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        say(player, clear ? "ada.eternalblade2.vents" : "ada.eternalblade2.fragment.vents", !clear);
    }

    /** Once per player: Ada's word the first time a hit glances off the fed Crucible Lord. */
    public static void feedsOnLord(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & HINT_FEEDS) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | HINT_FEEDS);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        say(player, clear ? "ada.eternalblade2.feeds" : "ada.eternalblade2.fragment.feeds", !clear);
    }

    /**
     * Once per player: what Ada says the first time they hit a general built on the Eternal scale with an empty Blade
     * (fold/Quartermaster). Clear once her relay is lit, broken before.
     */
    public static void emptyBladeOnGeneral(ServerPlayer player) {
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & HINT_EMPTY_BLADE) != 0) return;
        player.setData(ModAttachments.ADA_HINTS, hints | HINT_EMPTY_BLADE);
        boolean clear = FortressSites.get(player.level().getServer()).relayLit();
        say(player, clear ? "ada.eternalblade2.empty_blade" : "ada.eternalblade2.fragment.empty_blade", !clear);
    }

    /** One of Ada's lines: her name in her blue, then the line, faint and broken if it's a fragment. */
    public static void say(ServerPlayer player, String key, boolean fragment, Object... args) {
        Component line = Component.translatable(key, args).withStyle(fragment
                ? new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC} : new ChatFormatting[]{ChatFormatting.WHITE});
        player.sendSystemMessage(Component.translatable("ada.eternalblade2.name").withColor(COLOR).append(" ").append(line));
    }

    /** Which way a place is from the player, as a word (north, southeast...). */
    public static Component direction(ServerPlayer player, Optional<BlockPos> center) {
        if (center.isEmpty()) return Component.translatable("direction.eternalblade2.unknown");
        double dx = center.get().getX() + 0.5 - player.getX(), dz = center.get().getZ() + 0.5 - player.getZ();
        // Compass bearing: 0 is north (-z), turning clockwise through east (+x).
        double bearing = Math.toDegrees(Math.atan2(dx, -dz));
        int index = Math.floorMod((int) Math.round(bearing / 45.0), 8);
        return Component.translatable("direction.eternalblade2." + DIRECTIONS[index]);
    }
}
