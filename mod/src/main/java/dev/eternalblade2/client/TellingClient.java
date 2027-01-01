package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.story.Telling;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/** The opening telling, when the server asks for it (story/Telling): see {@link TellingScreen}. */
@EventBusSubscriber(modid = EternalBlade2.MODID, value = Dist.CLIENT)
public final class TellingClient {
    private TellingClient() {}

    @SubscribeEvent
    public static void onRegisterPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(Telling.Play.TYPE, (play, context) -> TellingScreen.queue());
        event.register(Telling.Replay.TYPE, (replay, context) -> TellingScreen.replay());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        TellingScreen.tick(Minecraft.getInstance());
    }
}
