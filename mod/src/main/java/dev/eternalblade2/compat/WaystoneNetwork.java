package dev.eternalblade2.compat;

import dev.eternalblade2.EternalBlade2;
import java.util.Optional;
import net.blay09.mods.waystones.api.MutableWaystone;
import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystoneType;
import net.blay09.mods.waystones.api.WaystoneTypes;
import net.blay09.mods.waystones.api.WaystoneVisibility;
import net.blay09.mods.waystones.api.WaystonesAPI;
import net.blay09.mods.waystones.core.WaystoneIndexManager;
import net.blay09.mods.waystones.core.WaystoneSyncManager;
import net.blay09.mods.waystones.store.SavedDataWaystonesStore;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;

/**
 * The Waystation's network (DESIGN.md, "The nine fortresses"): a Waystones waystone at each fortress, named for it and
 * open to everyone (global visibility, so nobody has to find and attune each one first), placed when the Wayfinder
 * falls (fold/FortressSites). Built against Waystones' API, and only touched when Waystones is loaded.
 */
public final class WaystoneNetwork {
    private WaystoneNetwork() {}

    public static boolean available() {
        return ModList.get().isLoaded("waystones");
    }

    /** The waystone styles, by name, as fold/FortressSites picks one for each fortress. */
    public enum Style { BLACKSTONE, MOSSY_ANDESITE, PRISMARINE, RED_NETHER_BRICKS, ANDESITE, MUD_BRICKS, DEEPSLATE, END_STONE }

    /**
     * A global waystone at {@code pos} (its lower half), named {@code name}; whether one now stands there. It faces
     * north, the side a traveller arrives on (re-setting its state to turn it would take it out of Waystones' records),
     * so the spot needs room to its north.
     */
    public static boolean place(ServerLevel level, BlockPos pos, Style style, Component name) {
        if (!available()) return false;
        try {
            return Impl.place(level, pos, style, name);
        } catch (RuntimeException | LinkageError e) {
            EternalBlade2.LOGGER.warn("Couldn't place the waystone {} at {}", name.getString(), pos, e);
            return false;
        }
    }

    /** Kept apart so nothing of Waystones' loads unless it's there. */
    private static final class Impl {
        static boolean place(ServerLevel level, BlockPos pos, Style style, Component name) {
            if (WaystonesAPI.getWaystoneAt(level, pos).isPresent()) return true;
            WaystoneType type = switch (style) {
                case BLACKSTONE -> WaystoneTypes.BLACKSTONE;
                case MOSSY_ANDESITE -> WaystoneTypes.MOSSY_ANDESITE;
                case PRISMARINE -> WaystoneTypes.PRISMARINE;
                case RED_NETHER_BRICKS -> WaystoneTypes.RED_NETHER_BRICKS;
                case ANDESITE -> WaystoneTypes.ANDESITE;
                case MUD_BRICKS -> WaystoneTypes.MUD_BRICKS;
                case DEEPSLATE -> WaystoneTypes.DEEPSLATE;
                case END_STONE -> WaystoneTypes.END_STONE;
            };
            Optional<Waystone> placed = WaystonesAPI.placeWaystone(level, pos, type);
            if (placed.isEmpty()) return false;
            Waystone waystone = placed.get();
            if (waystone instanceof MutableWaystone mutable) {
                WaystoneVisibility before = waystone.getVisibility();
                mutable.setName(name);
                mutable.setVisibility(WaystoneVisibility.GLOBAL);
                SavedDataWaystonesStore.get(level.getServer()).updateWaystone(waystone);
                WaystoneIndexManager.visibilityChanged(level.getServer(), waystone, before);
                WaystoneSyncManager.sendWaystoneUpdateToAll(level.getServer(), waystone);
            }
            return true;
        }
    }
}
