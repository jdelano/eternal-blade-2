package dev.eternalblade2.compat;

import dev.eternalblade2.EternalBlade2;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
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
    public enum Style { BLACKSTONE, MOSSY_ANDESITE, PRISMARINE, RED_NETHER_BRICKS, ANDESITE, MUD_BRICKS, DEEPSLATE, END_STONE, SANDSTONE }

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

    /** The waystone named by a translation key (a fortress's, "waystone.eternalblade2." and its key), if there is one. */
    public static Optional<UUID> named(ServerLevel level, String key) {
        if (!available()) return Optional.empty();
        try {
            return Impl.named(level, key);
        } catch (RuntimeException | LinkageError e) {
            return Optional.empty();
        }
    }

    /** Waystones' records of any waystone or warp plate in a box, forgotten (before what stood there is rebuilt). */
    public static void forget(ServerLevel level, AABB box) {
        if (!available()) return;
        try {
            Impl.forget(level, box);
        } catch (RuntimeException | LinkageError e) {
            EternalBlade2.LOGGER.warn("Couldn't clear the waystones in {}", box, e);
        }
    }

    /**
     * A warp plate at {@code pos}, named {@code name}, holding a shard attuned to the waystone {@code target} (null: none
     * yet), so whoever stands on it is sent there; whether it was made and bound.
     */
    public static boolean warpPlate(ServerLevel level, BlockPos pos, Component name, UUID target) {
        if (!available()) return false;
        try {
            return Impl.warpPlate(level, pos, name, target);
        } catch (RuntimeException | LinkageError e) {
            EternalBlade2.LOGGER.warn("Couldn't make the warp plate {} at {}", name.getString(), pos, e);
            return false;
        }
    }

    /** Kept apart so nothing of Waystones' loads unless it's there. */
    private static final class Impl {
        static Optional<UUID> named(ServerLevel level, String key) {
            for (Waystone waystone : WaystonesAPI.getAllWaystones(level.getServer())) {
                if (waystone.getName().getContents() instanceof TranslatableContents translatable && translatable.getKey().equals(key)) {
                    return Optional.of(waystone.getWaystoneUid());
                }
            }
            return Optional.empty();
        }

        static void forget(ServerLevel level, AABB box) {
            for (Waystone waystone : java.util.List.copyOf(WaystonesAPI.getAllWaystones(level.getServer()))) {
                if (waystone.getDimension().equals(level.dimension()) && box.contains(waystone.getPos().getCenter())) {
                    WaystonesAPI.removeWaystoneFromDatabase(level.getServer(), waystone);
                }
            }
        }

        static boolean warpPlate(ServerLevel level, BlockPos pos, Component name, UUID target) {
            Optional<Waystone> to = target == null ? Optional.empty() : WaystonesAPI.getWaystone(level.getServer(), target);
            Optional<Waystone> placed = WaystonesAPI.placeWarpPlate(level, pos);
            if (placed.isEmpty()) return false;
            if (placed.get() instanceof MutableWaystone mutable) {
                mutable.setName(name);
                SavedDataWaystonesStore.get(level.getServer()).updateWaystone(placed.get());
                WaystoneSyncManager.sendWaystoneUpdateToAll(level.getServer(), placed.get());
            }
            BlockEntity plate = level.getBlockEntity(pos);
            if (!(plate instanceof net.blay09.mods.waystones.block.entity.WarpPlateBlockEntity warp)) return false;
            // A new plate's one slot holds a dormant shard it attunes to itself and pops out, for pairing plates by hand;
            // here it holds the target's shard instead, or nothing until there's a target.
            warp.getContainer().setItem(0, to.isPresent() ? WaystonesAPI.createAttunedShard(to.get()) : net.minecraft.world.item.ItemStack.EMPTY);
            warp.setChanged();
            return to.isPresent();
        }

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
                case SANDSTONE -> WaystoneTypes.SANDSTONE;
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
