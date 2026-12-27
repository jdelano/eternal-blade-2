package dev.eternalblade2.trial;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eternalblade2.registry.ModAttachments;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Dying in a trial ({@link Trial}) keeps everything (DESIGN.md, "The generals", **to confirm**): a wipe is a loss, not
 * a punishment, so nothing is left on the arena floor to fetch back past a general that has reset. A player who dies
 * in a trial's arena has their inventory (slot for slot), anything else they'd drop and their experience put by, and
 * given back when they respawn.
 */
public final class TrialKeep {
    /** What a player had when they died in a trial. */
    public record Kept(List<ItemStack> slots, List<ItemStack> extra, int level, float progress, int total) {
        public static final Kept NONE = new Kept(List.of(), List.of(), 0, 0.0F, 0);
        public static final Codec<Kept> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ItemStack.OPTIONAL_CODEC.listOf().fieldOf("slots").forGetter(Kept::slots),
                ItemStack.CODEC.listOf().fieldOf("extra").forGetter(Kept::extra),
                Codec.INT.fieldOf("level").forGetter(Kept::level),
                Codec.FLOAT.fieldOf("progress").forGetter(Kept::progress),
                Codec.INT.fieldOf("total").forGetter(Kept::total)).apply(instance, Kept::new));

        public boolean isEmpty() {
            return slots.isEmpty() && extra.isEmpty() && total == 0 && level == 0;
        }
    }

    /** Players who died in a trial this tick, whose drops and experience are being put by. */
    private static final Set<UUID> KEEPING = new HashSet<>();

    private TrialKeep() {}

    static void register(IEventBus gameBus) {
        gameBus.addListener(EventPriority.LOW, TrialKeep::onDeath);
        gameBus.addListener(EventPriority.LOWEST, TrialKeep::onDrops);
        gameBus.addListener(EventPriority.LOWEST, TrialKeep::onExperience);
        gameBus.addListener(TrialKeep::onRespawn);
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        Trial trial = Trials.at(player.level(), player.position());
        if (trial == null) return;
        Inventory inventory = player.getInventory();
        List<ItemStack> slots = new ArrayList<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) slots.add(inventory.getItem(i).copy());
        inventory.clearContent();
        player.setData(ModAttachments.TRIAL_KEPT, new Kept(slots, List.of(), player.experienceLevel, player.experienceProgress,
                player.totalExperience));
        KEEPING.add(player.getUUID());
        trial.died(player);
    }

    /** Anything else they'd drop (what's in their Curios slots) is put by too. */
    private static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !KEEPING.contains(player.getUUID())) return;
        Kept kept = player.getData(ModAttachments.TRIAL_KEPT);
        List<ItemStack> extra = new ArrayList<>(kept.extra());
        for (ItemEntity drop : event.getDrops()) {
            if (!drop.getItem().isEmpty()) extra.add(drop.getItem().copy());
        }
        event.getDrops().clear();
        player.setData(ModAttachments.TRIAL_KEPT, new Kept(kept.slots(), List.copyOf(extra), kept.level(), kept.progress(), kept.total()));
    }

    private static void onExperience(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && KEEPING.remove(player.getUUID())) event.setCanceled(true);
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        KEEPING.remove(player.getUUID());
        Kept kept = player.getData(ModAttachments.TRIAL_KEPT);
        if (kept.isEmpty()) return;
        player.setData(ModAttachments.TRIAL_KEPT, Kept.NONE);
        Inventory inventory = player.getInventory();
        List<ItemStack> spill = new ArrayList<>(kept.extra());
        for (int i = 0; i < kept.slots().size(); i++) {
            ItemStack stack = kept.slots().get(i);
            if (stack.isEmpty()) continue;
            if (i < inventory.getContainerSize() && inventory.getItem(i).isEmpty()) {
                inventory.setItem(i, stack);
            } else {
                spill.add(stack);
            }
        }
        for (ItemStack stack : spill) {
            if (!inventory.add(stack)) player.drop(stack, false);
        }
        player.experienceLevel = kept.level();
        player.experienceProgress = kept.progress();
        player.totalExperience = kept.total();
    }
}
