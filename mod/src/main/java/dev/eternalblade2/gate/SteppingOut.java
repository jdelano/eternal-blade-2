package dev.eternalblade2.gate;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.eternalblade2.fold.FortressSites;
import dev.eternalblade2.home.Hall;
import dev.eternalblade2.home.Home;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.story.Ada;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Stepping out (DESIGN.md, "The way out"): walking into the gate's light once it has opened wide takes a player home,
 * a dimension of its own, an ordinary overworld (data/eternalblade2/dimension/home.json). The first time, the ending
 * plays (client/EndingScreen); their spawn is at home from then on, in Eternal Hall's gate room (home/Hall), whose gate
 * leads back to the Signal Spire: the gate stands open both ways **(to confirm)**.
 */
public final class SteppingOut {
    public static final ResourceKey<Level> HOME = ResourceKey.create(Registries.DIMENSION, EternalBlade2.id("home"));
    /** How long after stepping through before the light takes a player again. */
    private static final int COOLDOWN = 100;
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private SteppingOut() {}

    /** The server tells a player's game to play the ending. */
    public record PlayEnding() implements CustomPacketPayload {
        public static final Type<PlayEnding> TYPE = new Type<>(EternalBlade2.id("play_ending"));
        public static final StreamCodec<ByteBuf, PlayEnding> STREAM_CODEC = StreamCodec.unit(new PlayEnding());

        @Override
        public Type<PlayEnding> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(SteppingOut::onRegisterPayloads);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(PlayEnding.TYPE, PlayEnding.STREAM_CODEC);
    }

    /** A player in the gate's light, in the Fold or at home: through it, once the light has let them go. */
    public static void enter(ServerLevel level, ServerPlayer player) {
        long now = level.getServer().overworld().getGameTime();
        Long last = LAST.get(player.getUUID());
        if (last != null && now - last < COOLDOWN) return;
        LAST.put(player.getUUID(), now);
        // Not while the level is mid-tick over its blocks: on the next tick.
        level.getServer().execute(() -> step(level, player));
    }

    private static void step(ServerLevel level, ServerPlayer player) {
        MinecraftServer server = level.getServer();
        if (level.dimension() == HOME) {
            // Back into the Fold, before the gate in the Signal Spire's hall.
            ServerLevel fold = server.overworld();
            Canvas c = FortressSites.get(server).spireCanvas(fold);
            if (c == null) return;
            BlockPos at = c.pos(0, 1, 10);
            player.teleportTo(fold, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), c.front.toYRot(), 0.0F, true);
            return;
        }
        if (!Gate.State.get(server).ended()) return;
        ServerLevel home = server.getLevel(HOME);
        if (home == null) return;
        Canvas hall = Home.hall(home);
        BlockPos at = Hall.arrival(hall);
        float facing = Hall.arrivalYaw(hall);
        player.teleportTo(home, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), facing, 0.0F, true);
        player.setRespawnPosition(new ServerPlayer.RespawnConfig(new LevelData.RespawnData(GlobalPos.of(HOME, at), facing, 0.0F), true), false);
        home.playSound(null, at, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
        if (!player.getData(ModAttachments.ENDING_SEEN)) {
            player.setData(ModAttachments.ENDING_SEEN, true);
            PacketDistributor.sendToPlayer(player, new PlayEnding());
        } else {
            Ada.say(player, "ada.eternalblade2.home_again", false);
        }
    }
}
