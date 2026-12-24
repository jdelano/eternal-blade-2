package dev.eternalblade2.fold;

import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * The Fold: the world The Eternal Blade 2 is played in (DESIGN.md, "The Fold, unfolded"). It takes the overworld's
 * place: data/minecraft/dimension/overworld.json gives the overworld the Fold's generator
 * (worldgen/noise_settings/fold), so every new world is the Fold and players start in it. There's no way out until the
 * finale, so no Nether portal lights.
 */
public final class Fold {
    private Fold() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(Fold::onPortalSpawn);
        gameBus.addListener(Fold::onBreak);
    }

    /**
     * A locked container (the Hoard's strongbox) can't be broken open, except in creative: vanilla lets a locked chest
     * be mined, spilling what the lock kept.
     */
    private static void onBreak(BreakBlockEvent event) {
        if (event.getPlayer().isCreative()) return;
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof BaseContainerBlockEntity container && container.isLocked()) {
            event.setCanceled(true);
            event.getPlayer().sendOverlayMessage(Component.translatable("message.eternalblade2.locked_fast"));
        }
    }

    private static void onPortalSpawn(BlockEvent.PortalSpawnEvent event) {
        event.setCanceled(true);
    }
}
