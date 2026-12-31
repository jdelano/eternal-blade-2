package dev.eternalblade2.fold;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.construct.Construct;
import dev.eternalblade2.construct.Constructs;
import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.registry.ModItems;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.story.Ada;
import dev.eternalblade2.vault.General;
import dev.eternalblade2.vault.Vaults;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The failsafe's waves (DESIGN.md, "Waves"): it keeps sending Entropy's constructs at fortresses the player has
 * retaken, like raids.
 *
 * <ul>
 *   <li><b>When:</b> on a night with a player (not in creative or spectating) within {@link #REACH} blocks of a retaken
 *       fortress whose vault is built, one chance in {@link #CHANCE} that night that the failsafe strikes it. Nothing
 *       happens to fortresses no one is at.</li>
 *   <li><b>The wave:</b> {@link #size} constructs at the world's stage (more for each more player there), of the kinds
 *       that stage lets out, coming through rifts in two groups outside the walls. They make for the vault; one a
 *       player hits turns on them for a while, and Resonators hunt players (construct/Construct).</li>
 *   <li><b>Its work stops:</b> while the wave lasts the failsafe has cut the fortress's power: nothing that works by
 *       itself inside it (generators, machines, crafters, the relay) runs ({@link #isCut}, through
 *       mixin.LevelChunkWaveMixin). Turned sentries are Entropy's own make and keep shooting.</li>
 *   <li><b>Its Relic sleeps:</b> each construct within {@link #VAULT_REACH} blocks of the vault's lock wears its seal
 *       down, {@link #WEAR} points of a hundred a second; once it breaks, the fortress's Relic sleeps for everyone
 *       ({@link #silenced}) until the wave ends.</li>
 *   <li><b>The end:</b> the wave is broken when its last construct is; the power and the Relic come back and every
 *       player there is given sentries salvaged from the wreck ({@link #sentriesFor}), turned to their side, for
 *       their own defences. If no one's been there for {@link #WITHDRAW} ticks, the wave crumbles away and nothing is
 *       given.</li>
 * </ul>
 * A boss bar at the fortress counts what's left and how the vault holds. {@code /eternalblade2 wave <general> start|end}
 * calls one up or ends one, for operators. The numbers are drafts.
 */
public final class Waves {
    /** How near a player must be for a fortress to be struck, and to see its wave's bar. */
    public static final double REACH = 96.0;
    /** One night in this many with a player there, the fortress is struck. */
    public static final int CHANCE = 3;
    /** Blocks from the vault's lock within which a construct wears it down, and how fast each does, of a hundred a second. */
    public static final double VAULT_REACH = 4.0;
    public static final float WEAR = 0.5F;
    /** Ticks with no one there before a wave crumbles away. */
    public static final int WITHDRAW = 2400;
    private static final int NIGHT_START = 13000, NIGHT_END = 23000;

    private Waves() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(Waves::onLevelTick);
        gameBus.addListener(Waves::onCommands);
        gameBus.addListener((ServerStoppedEvent event) -> {
            cut = List.of();
            BARS.clear();
        });
    }

    // --- What's saved

    /** A wave under way: which it is, how big it came, how its vault holds, and when a player was last there. */
    private static final class Wave {
        static final Codec<Wave> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("id").forGetter(wave -> wave.id),
                Codec.INT.fieldOf("size").forGetter(wave -> wave.size),
                Codec.FLOAT.fieldOf("vault").forGetter(wave -> wave.vault),
                Codec.LONG.fieldOf("seen").forGetter(wave -> wave.seen)
        ).apply(instance, Wave::new));

        final long id;
        final int size;
        float vault;
        long seen;

        Wave(long id, int size, float vault, long seen) {
            this.id = id;
            this.size = size;
            this.vault = vault;
            this.seen = seen;
        }

        boolean broken() {
            return vault <= 0.0F;
        }
    }

    /** The waves under way, by general, and the night each fortress was last rolled for. */
    private static final class State extends SavedData {
        static final Codec<State> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.unboundedMap(Codec.STRING, Wave.CODEC).fieldOf("waves").forGetter(state -> state.waves),
                Codec.unboundedMap(Codec.STRING, Codec.LONG).fieldOf("rolled").forGetter(state -> state.rolled)
        ).apply(instance, State::new));
        static final SavedDataType<State> TYPE = new SavedDataType<>(EternalBlade2.id("waves"), State::new, CODEC);

        final Map<String, Wave> waves = new HashMap<>();
        final Map<String, Long> rolled = new HashMap<>();

        State() {}

        State(Map<String, Wave> waves, Map<String, Long> rolled) {
            this.waves.putAll(waves);
            this.rolled.putAll(rolled);
        }

        static State get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(TYPE);
        }
    }

    /** The fortresses whose power is cut just now, for the chunk ticking check; replaced whole, read without a lock. */
    private static volatile List<AABB> cut = List.of();
    private static final Map<String, ServerBossEvent> BARS = new HashMap<>();

    // --- What other things ask

    /** Whether the block at {@code pos} is in a fortress whose power the failsafe has cut. Called for every ticking block entity. */
    public static boolean isCut(Level level, BlockPos pos) {
        List<AABB> boxes = cut;
        if (boxes.isEmpty() || level.isClientSide() || level.dimension() != Level.OVERWORLD) return false;
        for (AABB box : boxes) {
            if (box.contains(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)) return true;
        }
        return false;
    }

    /** Whether {@code relic} sleeps just now: a wave has broken its fortress's vault. Server side; never on a client. */
    public static boolean silenced(@Nullable LivingEntity entity, Relic relic) {
        if (entity == null || !(entity.level() instanceof ServerLevel level)) return false;
        State state = State.get(level.getServer());
        if (state.waves.isEmpty()) return false;
        for (General general : General.values()) {
            Wave wave = state.waves.get(general.id());
            if (wave != null && wave.broken() && general.relic() == relic) return true;
        }
        return false;
    }

    /** Whether wave {@code id} at {@code general}'s fortress is still under way. */
    public static boolean holds(ServerLevel level, String general, long id) {
        Wave wave = State.get(level.getServer()).waves.get(general);
        return wave != null && wave.id == id;
    }

    // --- Each second

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % 20 != 0) return;
        State state = State.get(level.getServer());
        FortressSites sites = FortressSites.get(level.getServer());
        List<AABB> boxes = new ArrayList<>();
        for (General general : General.values()) {
            Fortress fortress = Fortress.of(level, sites, general);
            if (fortress == null) continue;
            Wave wave = state.waves.get(general.id());
            if (wave != null) {
                boxes.add(fortress.box);
                run(level, state, general, fortress, wave);
            } else {
                roll(level, state, sites, general, fortress);
            }
        }
        cut = state.waves.isEmpty() ? List.of() : List.copyOf(boxes);
        BARS.keySet().removeIf(id -> {
            if (state.waves.containsKey(id)) return false;
            BARS.get(id).removeAllPlayers();
            return true;
        });
    }

    /** A retaken fortress, laid out: its box, its middle and its vault's lock. */
    private record Fortress(Canvas canvas, AABB box, Vec3 middle, BlockPos vault, int halfWidth, int depth) {
        static @Nullable Fortress of(ServerLevel level, FortressSites sites, General general) {
            if (!sites.defeated(general)) return null;
            Canvas c = sites.fortressCanvas(level, general);
            BlockPos vault = Vaults.Sites.get(level.getServer()).lock(general).orElse(null);
            if (c == null || vault == null) return null;
            int[] size = FortressSites.fortressSize(general);
            BlockPos a = c.pos(-size[0] - 1, -16, -1), b = c.pos(size[0] + 1, 32, size[1] + 1);
            AABB box = new AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                    Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
            return new Fortress(c, box, Vec3.atBottomCenterOf(c.pos(0, 1, size[1] / 2)), vault, size[0], size[1]);
        }

        List<ServerPlayer> players(ServerLevel level, boolean fighting) {
            return level.getPlayers(player -> player.isAlive() && !player.isSpectator() && (!fighting || !player.isCreative())
                    && player.position().distanceToSqr(middle) < REACH * REACH);
        }
    }

    /** Night, a fighter there, not rolled yet tonight: one chance in {@link #CHANCE} it's struck. */
    private static void roll(ServerLevel level, State state, FortressSites sites, General general, Fortress fortress) {
        long clock = level.getOverworldClockTime();
        long time = clock % 24000L;
        if (time < NIGHT_START || time > NIGHT_END) return;
        long night = clock / 24000L;
        if (state.rolled.getOrDefault(general.id(), -1L) == night) return;
        List<ServerPlayer> players = fortress.players(level, true);
        if (players.isEmpty() || !quiet(level, fortress)) return;
        state.rolled.put(general.id(), night);
        state.setDirty();
        if (level.getRandom().nextInt(CHANCE) == 0) start(level, state, general, fortress, players.size());
    }

    /** No general (or echo of one) awake in it: a wave doesn't come into a fight. */
    private static boolean quiet(ServerLevel level, Fortress fortress) {
        return level.getEntitiesOfClass(LivingEntity.class, fortress.box,
                entity -> entity.isAlive() && (entity instanceof EternalGeneral || entity instanceof Stoker)).isEmpty();
    }

    /** How many come: three and one for each general fallen, two more for each more player, at most sixteen (drafts). */
    public static int size(int stage, int players) {
        return Mth.clamp(3 + stage + 2 * Math.max(0, players - 1), 3, 16);
    }

    /** Sentries salvaged from a broken wave, for each player there: one, and one more for every three generals fallen. */
    public static int sentriesFor(int stage) {
        return 1 + stage / 3;
    }

    /** The failsafe strikes {@code general}'s fortress. */
    static boolean start(ServerLevel level, State state, General general, Fortress fortress, int players) {
        int stage = Constructs.stage(level.getServer());
        int size = size(stage, players);
        long id = level.getGameTime();
        RandomSource random = level.getRandom();
        List<EntityType<? extends Construct>> kinds = new ArrayList<>();
        for (EntityType<? extends Construct> type : List.<EntityType<? extends Construct>>of(ModEntities.ENTROPY_ZOMBIE.get(),
                ModEntities.ENTROPY_SKELETON.get(), ModEntities.ENTROPY_BLAZE.get(), ModEntities.RESONATOR.get())) {
            if (Constructs.firstStage(type) > stage) continue;
            // Zombies the most, Resonators the fewest.
            int weight = type == ModEntities.ENTROPY_ZOMBIE.get() ? 4 : type == ModEntities.ENTROPY_SKELETON.get() ? 3
                    : type == ModEntities.ENTROPY_BLAZE.get() ? 2 : 1;
            for (int i = 0; i < weight; i++) kinds.add(type);
        }
        double angle = random.nextDouble() * Math.PI * 2;
        int made = 0;
        for (int group = 0; group < 2; group++) {
            BlockPos rift = rift(level, fortress, angle + group * (Math.PI * (0.6 + random.nextDouble() * 0.8)), random);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, rift.getX() + 0.5, rift.getY() + 1.0, rift.getZ() + 0.5, 60, 0.6, 1.0, 0.6, 0.1);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, rift.getX() + 0.5, rift.getY() + 1.0, rift.getZ() + 0.5, 20, 0.5, 1.0, 0.5, 0.2);
            level.playSound(null, rift, SoundEvents.PORTAL_TRIGGER, SoundSource.HOSTILE, 2.0F, 0.6F);
            int count = group == 0 ? (size + 1) / 2 : size / 2;
            for (int i = 0; i < count; i++) {
                Construct construct = kinds.get(random.nextInt(kinds.size())).create(level, EntitySpawnReason.EVENT);
                if (construct == null) continue;
                construct.snapTo(rift.getX() + 0.5 + random.nextDouble() * 2 - 1, rift.getY(), rift.getZ() + 0.5 + random.nextDouble() * 2 - 1,
                        random.nextFloat() * 360.0F, 0.0F);
                construct.finalizeSpawn(level, level.getCurrentDifficultyAt(rift), EntitySpawnReason.EVENT, null);
                construct.joinWave(general.id(), id, fortress.vault);
                if (level.addFreshEntity(construct)) made++;
            }
        }
        if (made == 0) return false;
        state.waves.put(general.id(), new Wave(id, made, 100.0F, level.getGameTime()));
        state.setDirty();
        EternalBlade2.LOGGER.info("The failsafe strikes {}: {} constructs at stage {}", general.id(), made, stage);
        for (ServerPlayer player : fortress.players(level, false)) Ada.say(player, "ada.eternalblade2.wave.start", false, general.fortress());
        return true;
    }

    /**
     * Where a group comes through: out beyond the walls, on open ground, on its side of the fortress; failing that (the
     * Waystation hangs over the void), before its gate.
     */
    private static BlockPos rift(ServerLevel level, Fortress fortress, double angle, RandomSource random) {
        double reach = Math.max(fortress.halfWidth, fortress.depth / 2.0) + 10.0;
        for (int tries = 0; tries < 16; tries++) {
            double a = angle + (tries == 0 ? 0.0 : (random.nextDouble() - 0.5) * 1.6);
            double r = reach + random.nextDouble() * 8.0;
            int x = Mth.floor(fortress.middle.x + Math.cos(a) * r), z = Mth.floor(fortress.middle.z + Math.sin(a) * r);
            if (!level.hasChunkAt(new BlockPos(x, 0, z))) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos at = new BlockPos(x, y, z);
            if (y <= level.getMinY() + 1 || fortress.box.contains(Vec3.atCenterOf(at))) continue;
            if (!level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) continue;
            return at;
        }
        return fortress.canvas.pos(0, 1, -3);
    }

    /** A wave under way: its vault worn by those at it, its bar, and its end. */
    private static void run(ServerLevel level, State state, General general, Fortress fortress, Wave wave) {
        List<ServerPlayer> near = fortress.players(level, false);
        if (!near.isEmpty()) wave.seen = level.getGameTime();
        AABB around = fortress.box.inflate(64.0);
        boolean loaded = FortressSites.entitiesLoaded(level, around);
        if (!loaded) {
            if (level.getGameTime() - wave.seen > WITHDRAW) end(level, state, general, fortress, wave, false, List.of());
            return;
        }
        List<Construct> left = level.getEntitiesOfClass(Construct.class, around,
                construct -> construct.isAlive() && general.id().equals(construct.waveOf()) && construct.waveId() == wave.id);
        if (left.isEmpty()) {
            end(level, state, general, fortress, wave, true, near);
            return;
        }
        if (level.getGameTime() - wave.seen > WITHDRAW) {
            end(level, state, general, fortress, wave, false, near);
            return;
        }
        Vec3 lock = Vec3.atCenterOf(fortress.vault);
        int at = 0;
        for (Construct construct : left) {
            if (construct.position().distanceToSqr(lock) < VAULT_REACH * VAULT_REACH) at++;
        }
        if (at > 0 && !wave.broken()) {
            wave.vault = Math.max(0.0F, wave.vault - at * WEAR);
            state.setDirty();
            level.sendParticles(ParticleTypes.CRIT, lock.x, lock.y, lock.z, 6 * at, 0.6, 0.6, 0.6, 0.1);
            level.playSound(null, fortress.vault, SoundEvents.STONE_HIT, SoundSource.HOSTILE, 1.0F, 0.6F);
            if (wave.broken()) {
                level.playSound(null, fortress.vault, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, lock.x, lock.y, lock.z, 80, 0.8, 0.8, 0.8, 0.2);
                Component relic = general.relic().item().getDefaultInstance().getHoverName();
                for (ServerPlayer player : near) Ada.say(player, "ada.eternalblade2.wave.vault", false, general.fortress(), relic);
            }
        }
        bar(general, wave, left.size(), near);
    }

    /** The wave's bar for those there: what's left of it, and how the vault holds. */
    private static void bar(General general, Wave wave, int left, List<ServerPlayer> near) {
        ServerBossEvent bar = BARS.computeIfAbsent(general.id(),
                id -> new ServerBossEvent(java.util.UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10));
        bar.setName(wave.broken() ? Component.translatable("wave.eternalblade2.bar.broken", general.fortress(), left)
                : Component.translatable("wave.eternalblade2.bar", general.fortress(), left, Mth.ceil(wave.vault)));
        bar.setColor(wave.broken() ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);
        bar.setProgress(Mth.clamp(left / (float) Math.max(1, wave.size), 0.0F, 1.0F));
        for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
            if (!near.contains(player)) bar.removePlayer(player);
        }
        for (ServerPlayer player : near) bar.addPlayer(player);
    }

    /** The wave is over: broken (its constructs all broken), or crumbled away with no one there. */
    private static void end(ServerLevel level, State state, General general, Fortress fortress, Wave wave, boolean beaten, List<ServerPlayer> near) {
        state.waves.remove(general.id());
        state.setDirty();
        ServerBossEvent bar = BARS.remove(general.id());
        if (bar != null) bar.removeAllPlayers();
        for (Construct construct : level.getEntitiesOfClass(Construct.class, fortress.box.inflate(64.0),
                construct -> general.id().equals(construct.waveOf()) && construct.waveId() == wave.id)) {
            construct.crumble(level);
        }
        EternalBlade2.LOGGER.info("The failsafe's wave at {} {}", general.id(), beaten ? "is broken" : "crumbles away");
        if (!beaten) return;
        int sentries = sentriesFor(Constructs.stage(level.getServer()));
        for (ServerPlayer player : near) {
            Ada.say(player, "ada.eternalblade2.wave.beaten", false, general.fortress());
            ItemStack stack = new ItemStack(ModItems.SENTRY.get(), sentries);
            if (!player.getInventory().add(stack)) player.drop(stack, false);
            player.sendSystemMessage(Component.translatable("message.eternalblade2.wave.sentries", sentries));
        }
    }

    // --- For operators

    private static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(EternalBlade2.MODID)
                .then(Commands.literal("wave").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("general", StringArgumentType.word())
                                .then(Commands.literal("start").executes(context -> command(context.getSource(),
                                        StringArgumentType.getString(context, "general"), true)))
                                .then(Commands.literal("end").executes(context -> command(context.getSource(),
                                        StringArgumentType.getString(context, "general"), false))))));
    }

    private static int command(CommandSourceStack source, String id, boolean start) {
        ServerLevel level = source.getServer().overworld();
        General general = null;
        for (General g : General.values()) {
            if (g.id().equals(id)) general = g;
        }
        if (general == null) {
            source.sendFailure(Component.literal("No general " + id));
            return 0;
        }
        Fortress fortress = Fortress.of(level, FortressSites.get(source.getServer()), general);
        if (fortress == null) {
            source.sendFailure(Component.literal("That fortress isn't retaken, or has no vault yet"));
            return 0;
        }
        State state = State.get(source.getServer());
        Wave wave = state.waves.get(general.id());
        if (start) {
            if (wave != null) {
                source.sendFailure(Component.literal("A wave is already at it"));
                return 0;
            }
            boolean started = start(level, state, general, fortress, Math.max(1, fortress.players(level, false).size()));
            source.sendSuccess(() -> Component.literal(started ? "The failsafe strikes" : "No constructs could come"), true);
            return started ? 1 : 0;
        }
        if (wave == null) {
            source.sendFailure(Component.literal("No wave at it"));
            return 0;
        }
        end(level, state, general, fortress, wave, false, List.of());
        source.sendSuccess(() -> Component.literal("The wave crumbles away"), true);
        return 1;
    }
}
