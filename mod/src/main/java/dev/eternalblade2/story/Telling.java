package dev.eternalblade2.story;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModAttachments;
import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.Commands;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The opening telling (DESIGN.md, "Where it picks up"): the first time a player joins, the title cards of
 * client.TellingScreen, once ({@link ModAttachments#TELLING_SEEN}, kept through death); again for anyone with
 * {@code /eternalblade2 telling}. Brought over from The Eternal Blade's story.Intro, without its book.
 * <p>
 * In single player the telling pauses the game. On a server the world goes on, so until the player's game says the
 * telling is over ({@link Done}), or four minutes have passed (it runs as long as the theme, a little over three),
 * nothing hurts them, and Ada holds her first fragment ({@link #watching}). Damage that ignores invulnerability (/kill,
 * the void) still applies.
 */
public final class Telling {
    private Telling() {}

    /** Longest a player is kept from harm while the telling plays, in ticks. */
    private static final long GUARD = 20 * 240;
    /** Players watching the telling, and the game time their guard runs out. */
    private static final Map<UUID, Long> WATCHING = new ConcurrentHashMap<>();

    /** To the player's game: show the telling, once the world has loaded in. */
    public record Play() implements CustomPacketPayload {
        public static final Play INSTANCE = new Play();
        public static final Type<Play> TYPE = new Type<>(EternalBlade2.id("telling_play"));
        public static final StreamCodec<ByteBuf, Play> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<Play> type() {
            return TYPE;
        }
    }

    /** To the player's game: show the telling again ({@code /eternalblade2 telling}). */
    public record Replay() implements CustomPacketPayload {
        public static final Replay INSTANCE = new Replay();
        public static final Type<Replay> TYPE = new Type<>(EternalBlade2.id("telling_replay"));
        public static final StreamCodec<ByteBuf, Replay> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<Replay> type() {
            return TYPE;
        }
    }

    /** From the player's game: the telling is over (watched or skipped). */
    public record Done() implements CustomPacketPayload {
        public static final Done INSTANCE = new Done();
        public static final Type<Done> TYPE = new Type<>(EternalBlade2.id("telling_done"));
        public static final StreamCodec<ByteBuf, Done> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<Done> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener(Telling::onRegisterPayloads);
        gameBus.addListener(Telling::onLoggedIn);
        gameBus.addListener(Telling::onLoggedOut);
        gameBus.addListener(Telling::onIncomingDamage);
        gameBus.addListener(Telling::onRegisterCommands);
    }

    /** Whether {@code player} is watching the telling sent on their first join (not a replay). */
    public static boolean watching(ServerPlayer player) {
        Long until = WATCHING.get(player.getUUID());
        return until != null && player.level().getGameTime() < until;
    }

    /** {@code /eternalblade2 telling}: the telling again, for anyone (the mod's other subcommands are for game masters). */
    private static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(EternalBlade2.MODID)
                .then(Commands.literal("telling").executes(context -> {
                    PacketDistributor.sendToPlayer(context.getSource().getPlayerOrException(), Replay.INSTANCE);
                    return 1;
                })));
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(Play.TYPE, Play.STREAM_CODEC);
        registrar.playToClient(Replay.TYPE, Replay.STREAM_CODEC);
        registrar.playToServer(Done.TYPE, Done.STREAM_CODEC, (done, context) -> WATCHING.remove(context.player().getUUID()));
    }

    private static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getData(ModAttachments.TELLING_SEEN)) return;
        player.setData(ModAttachments.TELLING_SEEN, true);
        WATCHING.put(player.getUUID(), player.level().getGameTime() + GUARD);
        PacketDistributor.sendToPlayer(player, Play.INSTANCE);
    }

    private static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        WATCHING.remove(event.getEntity().getUUID());
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Long until = WATCHING.get(player.getUUID());
        if (until == null || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (player.level().getGameTime() >= until) {
            WATCHING.remove(player.getUUID());
            return;
        }
        event.setCanceled(true);
    }
}
