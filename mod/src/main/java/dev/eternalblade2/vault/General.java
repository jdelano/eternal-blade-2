package dev.eternalblade2.vault;

import dev.eternalblade2.fold.Crucible;
import dev.eternalblade2.fold.FortressSites;
import dev.eternalblade2.registry.ModItems;
import dev.eternalblade2.relic.Relic;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Entropy's nine generals, as the Cores they carry and the vaults those open (DESIGN.md, "The Cores and the vaults"):
 * each general's Core, its fortress's Relic, and the spoils its vault gives each player who brings the Core (drafts).
 */
public enum General implements StringRepresentable {
    STOKER("stoker", Relic.PURITY_CENSER, List.of(
            Map.entry("mekanism:upgrade_energy", 2), Map.entry("mekanism:upgrade_speed", 2),
            Map.entry("mekanism:advanced_energy_cube", 1), Map.entry("mekanism:advanced_control_circuit", 4))),
    QUARTERMASTER("quartermaster", Relic.TIDEWALKERS_ASTROLABE, List.of(
            Map.entry("ironvault:crafting_terminal", 1), Map.entry("ironvault:iron_storage_disk", 2),
            Map.entry("fluxnetworks:flux_plug", 1), Map.entry("fluxnetworks:flux_point", 2), Map.entry("fluxnetworks:flux_dust", 32))),
    SMITH("smith", Relic.EMBER_CORE, List.of(
            Map.entry("mekanism:upgrade_speed", 4), Map.entry("mekanism:upgrade_energy", 2), Map.entry("mekanism:alloy_infused", 8))),
    CRUCIBLE_LORD("crucible_lord", Relic.LEADHEART_FILTER, List.of(
            Map.entry("ironvault:autocrafter_upgrade_kit", 1), Map.entry("ironvault:speed_upgrade", 2), Map.entry("sfm:labelgun", 1))),
    GARDENER("gardener", Relic.STORMEYE_ANCHOR, List.of(
            Map.entry("mysticalagriculture:prudentium_essence", 32), Map.entry("mysticalagriculture:inferium_growth_accelerator", 4),
            Map.entry("mysticalagriculture:watering_can", 1))),
    BEASTMASTER("beastmaster", Relic.LUMEN_LENS, List.of(
            Map.entry("hostilenetworks:deep_learner", 1), Map.entry("hostilenetworks:blank_data_model", 4))),
    SIEGEBREAKER("siegebreaker", Relic.SKYWARD_GYROSCOPE, List.of(
            Map.entry("mffs:id_card", 1), Map.entry("mffs:scale_module", 4), Map.entry("mffs:speed_module", 2), Map.entry("mffs:capacity_module", 2))),
    WAYFINDER("wayfinder", Relic.DYNAMO_HEART, List.of(
            Map.entry("waystones:warp_stone", 1), Map.entry("waystones:warp_scroll", 4), Map.entry("waystones:return_scroll", 2))),
    HERALD("herald", Relic.LAST_BREATH_LOCKET, List.of(
            Map.entry("mekanism:ultimate_control_circuit", 2), Map.entry("fluxnetworks:flux_point", 2)));

    private final String id;
    private final Relic relic;
    private final List<Map.Entry<String, Integer>> spoils;

    General(String id, Relic relic, List<Map.Entry<String, Integer>> spoils) {
        this.id = id;
        this.relic = relic;
        this.spoils = spoils;
    }

    public String id() {
        return id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    /** The Relic its vault wakes. */
    public Relic relic() {
        return relic;
    }

    /** {@link dev.eternalblade2.registry.ModAttachments#VAULTS}: this vault has opened for the player. */
    public int bit() {
        return 1 << ordinal();
    }

    public Item core() {
        return ModItems.CORES.get(this).get();
    }

    /** "the Stoker" and so on. */
    public Component displayName() {
        return Component.translatable("general.eternalblade2." + id);
    }

    /** "the Stokehold" and so on. */
    public Component fortress() {
        return Component.translatable("fortress.eternalblade2." + id);
    }

    /** A set of its vault's spoils, for one player: those of its mods that are in the pack. */
    public List<ItemStack> spoils(ServerLevel level) {
        List<ItemStack> stacks = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : spoils) {
            BuiltInRegistries.ITEM.getOptional(Identifier.parse(entry.getKey())).ifPresent(item -> stacks.add(new ItemStack(item, entry.getValue())));
        }
        // The smelting line's program, which the Crucible Lord carried.
        if (this == CRUCIBLE_LORD) {
            FortressSites.get(level.getServer()).crucibleCanvas(level).map(Crucible::programDisk).filter(disk -> !disk.isEmpty()).ifPresent(stacks::add);
        }
        return stacks;
    }
}
