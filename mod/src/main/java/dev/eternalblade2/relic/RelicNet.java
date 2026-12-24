package dev.eternalblade2.relic;

import dev.eternalblade2.EternalBlade2;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** What the server tells a player's game about their Relics: for now, that the Last Breath Locket just saved them. */
public final class RelicNet {
    private RelicNet() {}

    /**
     * The Last Breath Locket brought this player back: their game flashes it up on screen, as it does a Totem of
     * Undying. {@code crown}: the Crown's perk did it (no Locket worn), so the Crown is what flashes up.
     */
    public record LocketSaved(boolean crown) implements CustomPacketPayload {
        public static final Type<LocketSaved> TYPE = new Type<>(EternalBlade2.id("locket_saved"));
        public static final StreamCodec<ByteBuf, LocketSaved> STREAM_CODEC =
                ByteBufCodecs.BOOL.map(LocketSaved::new, LocketSaved::crown);

        @Override
        public Type<LocketSaved> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(RelicNet::onRegisterPayloads);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(LocketSaved.TYPE, LocketSaved.STREAM_CODEC);
    }
}
