package dev.eternalblade2.story;

import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.power.GearPower;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The Eternal gear stays with the player through death: the Armor, the Blade and the Paxel are all they have and all
 * the Fold can't unmake, and losing them for good would end the run (DESIGN.md, "The empty start"). Dropped with
 * the rest of the inventory, they're taken back out of the drops and given back on respawn, the armor worn again.
 */
public final class KeptGear {
    private KeptGear() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(KeptGear::onDrops);
        gameBus.addListener(KeptGear::onRespawn);
    }

    private static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        List<ItemStack> kept = new ArrayList<>(player.getData(ModAttachments.KEPT_GEAR));
        event.getDrops().removeIf(drop -> {
            ItemStack stack = drop.getItem();
            if (!GearPower.isEternalGear(stack)) return false;
            kept.add(stack.copy());
            return true;
        });
        player.setData(ModAttachments.KEPT_GEAR, List.copyOf(kept));
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        List<ItemStack> kept = player.getData(ModAttachments.KEPT_GEAR);
        if (kept.isEmpty()) return;
        player.setData(ModAttachments.KEPT_GEAR, List.of());
        for (ItemStack stack : kept) {
            Equippable equippable = stack.get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
            EquipmentSlot slot = equippable == null ? null : equippable.slot();
            if (slot != null && slot.isArmor() && player.getItemBySlot(slot).isEmpty()) {
                player.setItemSlot(slot, stack);
            } else if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
    }
}
