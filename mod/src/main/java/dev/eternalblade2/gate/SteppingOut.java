package dev.eternalblade2.gate;

import com.mojang.serialization.Codec;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.eternalblade2.fold.FortressSites;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModBlocks;
import dev.eternalblade2.story.Ada;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Stepping out (DESIGN.md, "The way out"): walking into the gate's light once it has opened wide takes a player home,
 * a dimension of its own, an ordinary overworld (data/eternalblade2/dimension/home.json). The first time, the ending
 * plays (client/EndingScreen); their spawn is at home from then on. Home's arrival plaza has a gate of its own, whose
 * light leads back to the Signal Spire: the gate stands open both ways **(to confirm)**. Eternal Hall, the estate, is
 * still to come; for now home is the plaza at the middle of the world.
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

    /** Where home's arrival plaza is, once built. */
    public static final class HomeSite extends SavedData {
        private static final Codec<HomeSite> CODEC = BlockPos.CODEC.optionalFieldOf("arrival").codec().xmap(HomeSite::new, site -> site.arrival);
        private static final SavedDataType<HomeSite> TYPE = new SavedDataType<>(EternalBlade2.id("home"), HomeSite::new, CODEC);
        private Optional<BlockPos> arrival = Optional.empty();

        private HomeSite() {}

        private HomeSite(Optional<BlockPos> arrival) {
            this.arrival = arrival;
        }

        static HomeSite get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(TYPE);
        }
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
        BlockPos at = arrival(home);
        float facing = Direction.SOUTH.toYRot();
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

    /** Home's arrival plaza: built the first time anyone comes home, at the middle of the world. */
    static BlockPos arrival(ServerLevel home) {
        HomeSite site = HomeSite.get(home.getServer());
        if (site.arrival.isPresent()) return site.arrival.get();
        home.getChunk(0, 0);
        int y = home.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
        Canvas c = new Canvas(home, new BlockPos(0, Math.max(home.getSeaLevel(), y), 0), Direction.NORTH);
        BlockState floor = Blocks.STONE_BRICKS.defaultBlockState(), edge = Blocks.POLISHED_ANDESITE.defaultBlockState();
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                for (int d = -1; d >= -10 && !c.get(x, d, z).isSolidRender(); d--) c.set(x, d, z, Blocks.STONE_BRICKS.defaultBlockState());
                c.set(x, 0, z, Math.abs(x) == 6 || Math.abs(z) == 6 ? edge : floor);
                for (int h = 1; h <= 9; h++) c.air(x, h, z);
            }
        }
        // The way back: an arch like the Spire's, its light leading into the Fold.
        BlockState bricks = Blocks.DEEPSLATE_BRICKS.defaultBlockState(), amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
        for (int h = 1; h <= 7; h++) {
            for (int x = -3; x <= 3; x++) {
                boolean leg = Math.abs(x) == 3, lintel = h == 7, shoulder = h == 6 && Math.abs(x) == 2;
                if (leg || lintel || shoulder) c.set(x, h, 4, (lintel && x == 0) || (leg && h % 3 == 0) ? amethyst : bricks);
                else c.set(x, h, 4, ModBlocks.GATE_LIGHT.get().defaultBlockState());
            }
        }
        for (int[] corner : new int[][] {{-5, -5}, {5, -5}, {-5, 5}, {5, 5}}) {
            c.set(corner[0], 1, corner[1], Blocks.STONE_BRICK_WALL.defaultBlockState());
            c.set(corner[0], 2, corner[1], Blocks.LANTERN.defaultBlockState());
        }
        BlockPos arrival = c.pos(0, 1, 1);
        site.arrival = Optional.of(arrival);
        site.setDirty();
        EternalBlade2.LOGGER.info("Built home's arrival plaza at {}", arrival);
        return arrival;
    }
}
