package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.gate.SteppingOut;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/** The ending on the player's own screen, when the server says they've stepped out (gate/SteppingOut). */
@EventBusSubscriber(modid = EternalBlade2.MODID, value = Dist.CLIENT)
public final class EndingClient {
    private EndingClient() {}

    @SubscribeEvent
    public static void onRegisterPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(SteppingOut.PlayEnding.TYPE, (ending, context) -> EndingScreen.queue());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        EndingScreen.tick(Minecraft.getInstance());
    }
}
