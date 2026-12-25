package dev.eternalblade2.fold;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.relic.Relics;
import dev.eternalblade2.story.Ada;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Endless Gale, the Fold's sixth biome (DESIGN.md, "The Fold, unfolded"): a raised, rugged moor where a storm never
 * stops. Its dangers, which the Stormeye Anchor answers:
 *
 * <ul>
 *   <li><b>The wind</b>, a gale out of the south-west, gusting, that shoves anyone out under the sky about, hardest in
 *       the air (client/GaleWind). Storms' {@code wind_resistance} lessens it, and the Anchor gives all of it.</li>
 *   <li><b>Lightning</b>, called down round anyone out under the sky without the Anchor, now and then on them; marked
 *       as a storm's lightning, which the Anchor turns aside (relic/RelicEvents).</li>
 *   <li><b>The storms themselves</b>, with Storms: over each deep patch of the Gale near a player, a rain storm and a
 *       supercell are pinned, the supercell making tornadoes of EF1 or worse one after another, and they're released
 *       once no one has been near for a minute, so only the Gale's storms near players are kept. Storms' tornadoes,
 *       hail and debris can't touch the Anchor's wearer, and its rain doesn't blind them.</li>
 * </ul>
 *
 * <p>Ada warns a player off the first time they're out in it. The numbers are drafts.
 */
public final class Gale {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, EternalBlade2.id("endless_gale"));
    /** Which way the wind blows from: the south-west, so it blows toward the north-east (+x, -z). */
    public static final Vec3 WIND_TO = new Vec3(1.0, 0.0, -1.0).normalize();
    /** Storms marks its own bolts with this, and the Anchor turns them aside. */
    private static final String STORM_LIGHTNING = "storms.storm_lightning";
    /** The chance each second of a bolt near an unprotected player out in the Gale, and of it striking them. */
    private static final float BOLT_CHANCE = 0.12F, BOLT_ON_THEM = 0.3F;
    /** The storms' grid: a cell deep enough in the Gale somewhere gets storms there when a player comes within REACH of it. */
    private static final int CELL = 512, REACH = 600, KEEP = 1000, LINGER = 1200, PIN_RADIUS = 180;
    private static final float DEEP = 0.4F;
    /** How finely a cell is searched for its deepest point, and the height its storms are put at (Storms places their cloud itself). */
    private static final int SAMPLE = 48, STORM_Y = 100;

    private Gale() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(Gale::onPlayerTick);
        gameBus.addListener(Gale::onLevelTick);
    }

    /** Whether a player is out in the Gale, under the open sky. */
    public static boolean outIn(ServerPlayer player) {
        return player.level().getBiome(player.blockPosition()).is(BIOME) && player.level().canSeeSky(player.blockPosition().above());
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameTime() % 20 != 0) return;
        if (player.isCreative() || player.isSpectator() || Relics.isWearing(player, Relic.STORMEYE_ANCHOR) || !outIn(player)) return;
        ServerLevel level = player.level();
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & Ada.HINT_GALE) == 0) {
            player.setData(ModAttachments.ADA_HINTS, hints | Ada.HINT_GALE);
            player.sendOverlayMessage(Component.translatable("message.eternalblade2.gale"));
            boolean clear = FortressSites.get(level.getServer()).relayLit();
            Ada.say(player, clear ? "ada.eternalblade2.gale" : "ada.eternalblade2.fragment.gale", !clear);
        }
        RandomSource random = player.getRandom();
        if (random.nextFloat() >= BOLT_CHANCE) return;
        BlockPos at = random.nextFloat() < BOLT_ON_THEM ? player.blockPosition()
                : player.blockPosition().offset(random.nextInt(21) - 10, 0, random.nextInt(21) - 10);
        at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, at);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
        if (bolt == null) return;
        bolt.snapTo(Vec3.atBottomCenterOf(at));
        bolt.addTag(STORM_LIGHTNING);
        level.addFreshEntity(bolt);
    }

    // --- The storms (with Storms)

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level != level.getServer().overworld() || level.getGameTime() % 200 != 0) return;
        MinecraftServer server = level.getServer();
        if (server.getCommands().getDispatcher().getRoot().getChild("storms") == null) return;
        Storms storms = Storms.get(server);
        var sampler = level.getChunkSource().randomState().sampler();
        long now = level.getGameTime();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            int px = Math.floorDiv(player.getBlockX(), CELL), pz = Math.floorDiv(player.getBlockZ(), CELL);
            for (int cx = px - 1; cx <= px + 1; cx++) {
                for (int cz = pz - 1; cz <= pz + 1; cz++) {
                    long key = BlockPos.asLong(cx, 0, cz);
                    Cell cell = storms.cells.get(key);
                    if (cell != null) {
                        if (Math.hypot(player.getX() - cell.x, player.getZ() - cell.z) < KEEP) cell.seen = now;
                        continue;
                    }
                    // The deepest point of the Gale in this cell, if it's deep enough: the storms are pinned over it.
                    int x = 0, z = 0;
                    float deepest = DEEP;
                    for (int i = 0; i < CELL / SAMPLE; i++) {
                        for (int j = 0; j < CELL / SAMPLE; j++) {
                            int sx = cx * CELL + SAMPLE / 2 + i * SAMPLE, sz = cz * CELL + SAMPLE / 2 + j * SAMPLE;
                            float gale = FoldBiomeSource.gale(sampler, sx >> 2, 16, sz >> 2);
                            if (gale > deepest) {
                                deepest = gale;
                                x = sx;
                                z = sz;
                            }
                        }
                    }
                    if (deepest <= DEEP || Math.hypot(player.getX() - x, player.getZ() - z) > REACH) continue;
                    int rain = run(server, "storms rainstorm " + x + " " + STORM_Y + " " + z + " pinned " + PIN_RADIUS);
                    int supercell = run(server, "storms supercell " + x + " " + STORM_Y + " " + z + " pinned " + PIN_RADIUS + " EF1");
                    storms.cells.put(key, new Cell(key, x, z, rain, supercell, now));
                    storms.setDirty();
                    EternalBlade2.LOGGER.info("The Gale's storms pinned at {}, {} (storms {} and {})", x, z, rain, supercell);
                }
            }
        }
        // Storms no one has been near for a while are let go, to carry on and die away as any storm does.
        List<Cell> stale = new ArrayList<>();
        for (Cell cell : storms.cells.values()) {
            if (now - cell.seen > LINGER) stale.add(cell);
        }
        for (Cell cell : stale) {
            if (cell.rain >= 0) run(server, "storms unpin " + cell.rain);
            if (cell.supercell >= 0) run(server, "storms unpin " + cell.supercell);
            storms.cells.remove(cell.key);
            storms.setDirty();
        }
    }

    /** Runs a command as the server, quietly, and gives back what it returned (a storm's ID), or -1. */
    private static int run(MinecraftServer server, String command) {
        Identifier store = EternalBlade2.id("gale");
        server.getCommandStorage().set(store, new CompoundTag());
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
                "execute store result storage " + store + " id int 1 run " + command);
        return server.getCommandStorage().get(store).getIntOr("id", -1);
    }

    /** A cell of the storms' grid with storms pinned over it: where, their IDs, and when a player was last near. */
    private static final class Cell {
        static final Codec<Cell> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("key").forGetter(cell -> cell.key),
                Codec.INT.fieldOf("x").forGetter(cell -> cell.x),
                Codec.INT.fieldOf("z").forGetter(cell -> cell.z),
                Codec.INT.fieldOf("rain").forGetter(cell -> cell.rain),
                Codec.INT.fieldOf("supercell").forGetter(cell -> cell.supercell),
                Codec.LONG.fieldOf("seen").forGetter(cell -> cell.seen)
        ).apply(instance, Cell::new));

        final long key;
        final int x, z, rain, supercell;
        long seen;

        Cell(long key, int x, int z, int rain, int supercell, long seen) {
            this.key = key;
            this.x = x;
            this.z = z;
            this.rain = rain;
            this.supercell = supercell;
            this.seen = seen;
        }
    }

    /** The cells with storms pinned over them, saved with the world. */
    private static final class Storms extends SavedData {
        static final Codec<Storms> CODEC = Cell.CODEC.listOf().xmap(Storms::new, storms -> List.copyOf(storms.cells.values()));
        static final SavedDataType<Storms> TYPE = new SavedDataType<>(EternalBlade2.id("gale_storms"), Storms::new, CODEC);

        final Map<Long, Cell> cells = new HashMap<>();

        Storms() {}

        Storms(List<Cell> list) {
            for (Cell cell : list) cells.put(cell.key, cell);
        }

        static Storms get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(TYPE);
        }
    }
}
