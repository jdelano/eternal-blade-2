package dev.eternalblade2.story;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.FortressSites;
import dev.eternalblade2.vault.General;
import dev.eternalblade2.vault.Vaults;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The story's milestones that the quest book (tools/gen/quests.py) can't see for itself: hidden advancements
 * (data/eternalblade2/advancement/story), each with one criterion, "done", that only this grants. Ada's relay lit (for
 * everyone: it's the world's), each player's opening of each vault, the last stand begun, and the gate opened wide. Whoever logs in late is
 * caught up on what's already true for them.
 */
public final class Milestones {
    private Milestones() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) catchUp(player);
        });
    }

    /** Grants {@code player} the milestone {@code name} (story/&lt;name&gt;), if they haven't it yet. */
    public static void award(ServerPlayer player, String name) {
        AdvancementHolder holder = player.level().getServer().getAdvancements().get(EternalBlade2.id("story/" + name));
        if (holder != null) player.getAdvancements().award(holder, "done");
    }

    /** Grants everyone on the server the milestone {@code name}: one of the world's. */
    public static void awardAll(MinecraftServer server, String name) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) award(player, name);
    }

    /** What's already true for {@code player}: the relay lit, the vaults they've opened. */
    private static void catchUp(ServerPlayer player) {
        if (FortressSites.get(player.level().getServer()).relayLit()) award(player, "relay_lit");
        for (General general : General.values()) {
            if (Vaults.opened(player, general)) award(player, "vault_" + general.id());
        }
    }
}
