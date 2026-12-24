package dev.eternalblade2.fold;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eternalblade2.EternalBlade2;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Where the fortresses are, and building them. So far there's one, the Stokehold (DESIGN.md, "The nine fortresses").
 *
 * <p>A world's Stokehold is chosen when the world first starts: {@link #STOKEHOLD_DISTANCE} blocks from the world
 * spawn, in a direction the seed picks, its gate facing the spawn. It's built once every chunk under it is loaded,
 * which with any ordinary view distance is soon after the first player arrives, so its smokestacks stand on the
 * horizon from the start: nothing is generated early, and nothing is built in a chunk that isn't there yet (as The
 * Eternal Blade's vaults are).
 */
public final class FortressSites extends SavedData {
    /** How far the Stokehold's gate is from the world spawn: close enough for its stacks to be seen from it. */
    public static final int STOKEHOLD_DISTANCE = 112;

    private static final Codec<FortressSites> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.optionalFieldOf("stokehold").forGetter(sites -> sites.stokehold),
            Direction.CODEC.optionalFieldOf("stokehold_back", Direction.NORTH).forGetter(sites -> sites.back),
            Codec.BOOL.optionalFieldOf("stokehold_built", false).forGetter(sites -> sites.built),
            Codec.BOOL.optionalFieldOf("relay_lit", false).forGetter(sites -> sites.relayLit)
    ).apply(instance, FortressSites::new));
    private static final SavedDataType<FortressSites> TYPE =
            new SavedDataType<>(EternalBlade2.id("fortress_sites"), FortressSites::new, CODEC);

    /** The Stokehold's gate, on its floor once built (before that, at y 0). */
    private Optional<BlockPos> stokehold;
    /** The way into the Stokehold from its gate. */
    private Direction back;
    private boolean built;
    private boolean relayLit;

    private FortressSites() {
        this(Optional.empty(), Direction.NORTH, false, false);
    }

    private FortressSites(Optional<BlockPos> stokehold, Direction back, boolean built, boolean relayLit) {
        this.stokehold = stokehold;
        this.back = back;
        this.built = built;
        this.relayLit = relayLit;
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(FortressSites::onServerStarted);
        gameBus.addListener(FortressSites::onLevelTick);
    }

    public static FortressSites get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** The middle of the Stokehold, at its floor once built; empty before the world has chosen it. */
    public Optional<BlockPos> stokeholdCenter(ServerLevel level) {
        return stokehold.map(gate -> new Canvas(level, gate, back).pos(0, 0, Stokehold.DEPTH / 2));
    }

    public boolean relayLit() {
        return relayLit;
    }

    public void markRelayLit() {
        if (relayLit) return;
        relayLit = true;
        setDirty();
    }

    private static void onServerStarted(ServerStartedEvent event) {
        ServerLevel level = event.getServer().overworld();
        FortressSites sites = get(event.getServer());
        if (sites.stokehold.isPresent()) return;
        BlockPos spawn = level.getRespawnData().pos();
        RandomSource random = RandomSource.create(level.getSeed() ^ 0x5701CE401DL);
        double angle = random.nextDouble() * Math.PI * 2;
        int dx = (int) Math.round(Math.cos(angle) * STOKEHOLD_DISTANCE), dz = (int) Math.round(Math.sin(angle) * STOKEHOLD_DISTANCE);
        sites.back = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
        sites.stokehold = Optional.of(new BlockPos(spawn.getX() + dx, 0, spawn.getZ() + dz));
        sites.setDirty();
        EternalBlade2.LOGGER.info("The Stokehold will stand at {}, {}", spawn.getX() + dx, spawn.getZ() + dz);
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level != level.getServer().overworld()) return;
        if (level.getGameTime() % 20 != 0) return;
        FortressSites sites = get(level.getServer());
        if (sites.built || sites.stokehold.isEmpty()) return;
        Canvas plan = new Canvas(level, sites.stokehold.get(), sites.back);
        BlockPos a = plan.pos(-Stokehold.HALF_WIDTH - 1, 0, -1), b = plan.pos(Stokehold.HALF_WIDTH + 1, 0, Stokehold.DEPTH + 1);
        if (!level.hasChunksAt(Math.min(a.getX(), b.getX()), Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), Math.max(a.getZ(), b.getZ()))) {
            return;
        }
        BlockPos middle = plan.pos(0, 0, Stokehold.DEPTH / 2);
        int floor = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, middle.getX(), middle.getZ()) - 1;
        BlockPos gate = sites.stokehold.get().atY(floor);
        Stokehold.build(new Canvas(level, gate, sites.back));
        sites.stokehold = Optional.of(gate);
        sites.built = true;
        sites.setDirty();
        EternalBlade2.LOGGER.info("Built the Stokehold at {}", gate);
    }
}
