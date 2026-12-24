package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModItems;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.relic.RelicNet;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/** Relics on the player's own screen, from what the server sends (RelicNet). */
@EventBusSubscriber(modid = EternalBlade2.MODID, value = Dist.CLIENT)
public final class RelicClient {
    private RelicClient() {}

    @SubscribeEvent
    public static void onRegisterPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        // The Locket (or the Crown, whose perk it was) flashes up on screen, as a Totem of Undying does.
        event.register(RelicNet.LocketSaved.TYPE, (saved, context) -> Minecraft.getInstance().gameRenderer.displayItemActivation(
                new ItemStack(saved.crown() ? ModItems.ETERNAL_ARMOR.get(EquipmentSlot.HEAD).get() : Relic.LAST_BREATH_LOCKET.item())));
    }
}
