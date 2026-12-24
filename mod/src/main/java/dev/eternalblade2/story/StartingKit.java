package dev.eternalblade2.story;

import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModItems;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * What a player has when they arrive: the Eternal Armor, the Eternal Blade and the Eternium Paxel, the only things
 * Entropy's failsafe couldn't unmake, all drained to nothing, with the Crown's Relic Core cracked and every Relic asleep
 * (DESIGN.md, "The empty start"). New gear holds no charge and wakes no Relics, so the kit is simply new items.
 *
 * <p>Given once a player, on their first login: the armor goes on, into any armor slot that's empty (else into the
 * inventory), and the Blade and Paxel into the inventory.
 */
public final class StartingKit {
    private StartingKit() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(StartingKit::onLoggedIn);
    }

    private static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getData(ModAttachments.KIT_GIVEN)) return;
        player.setData(ModAttachments.KIT_GIVEN, true);
        give(player);
    }

    public static void give(ServerPlayer player) {
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            ItemStack piece = new ItemStack(ModItems.ETERNAL_ARMOR.get(slot).get());
            if (player.getItemBySlot(slot).isEmpty()) player.setItemSlot(slot, piece);
            else add(player, piece);
        }
        add(player, new ItemStack(ModItems.ETERNAL_BLADE.get()));
        add(player, new ItemStack(ModItems.ETERNIUM_PAXEL.get()));
    }

    private static void add(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }
}
