package dev.eternalblade2.fold;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.relic.CrownCore;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.story.Ada;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Where the fortresses are, and building them. So far there's one, the Stokehold (DESIGN.md, "The nine fortresses").
 *
 * <p>A world's Stokehold is chosen when the world first starts: {@link #STOKEHOLD_DISTANCE} blocks from the world
 * spawn, in a direction the seed picks, its gate facing the spawn, and all of it and the ground round it in the Ashen
 * Reach (where it isn't, the next direction round is tried, and failing all of them, further out), since the Blight's
 * spores would choke a player who can't yet have the Purity Censer. It's built once every chunk under it is loaded,
 * which with any ordinary view distance is soon after the first player arrives, so its smokestacks stand on the
 * horizon from the start: nothing is generated early, and nothing is built in a chunk that isn't there yet (as The
 * Eternal Blade's vaults are).
 */
public final class FortressSites extends SavedData {
    /** {@link ModAttachments#SPOILS}: the Stoker's Relic, the Purity Censer. */
    private static final int STOKER_SPOILS = 1;
    /** {@link ModAttachments#SPOILS}: the Tidewalker's Astrolabe has woken in this player's Crown for the Quartermaster. */
    private static final int QUARTERMASTER_SPOILS = 2;
    /** How far from the world spawn to look for the Blight to set the Hoard in. */
    private static final int HOARD_SEARCH = 4096;
    /** How far the Stokehold's gate is from the world spawn: close enough for its stacks to be seen from it. */
    public static final int STOKEHOLD_DISTANCE = 112;

    private static final Codec<FortressSites> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.optionalFieldOf("stokehold").forGetter(sites -> sites.stokehold),
            Direction.CODEC.optionalFieldOf("stokehold_back", Direction.NORTH).forGetter(sites -> sites.back),
            Codec.BOOL.optionalFieldOf("stokehold_built", false).forGetter(sites -> sites.built),
            Codec.BOOL.optionalFieldOf("relay_lit", false).forGetter(sites -> sites.relayLit),
            Codec.BOOL.optionalFieldOf("stoker_defeated", false).forGetter(sites -> sites.stokerDefeated),
            BlockPos.CODEC.optionalFieldOf("hoard").forGetter(sites -> sites.hoard),
            Direction.CODEC.optionalFieldOf("hoard_back", Direction.NORTH).forGetter(sites -> sites.hoardBack),
            Codec.BOOL.optionalFieldOf("hoard_built", false).forGetter(sites -> sites.hoardBuilt),
            Codec.BOOL.optionalFieldOf("quartermaster_defeated", false).forGetter(sites -> sites.quartermasterDefeated)
    ).apply(instance, FortressSites::new));
    private static final SavedDataType<FortressSites> TYPE =
            new SavedDataType<>(EternalBlade2.id("fortress_sites"), FortressSites::new, CODEC);

    /** The Stokehold's gate, on its floor once built (before that, at y 0). */
    private Optional<BlockPos> stokehold;
    /** The way into the Stokehold from its gate. */
    private Direction back;
    private boolean built;
    private boolean relayLit;
    private boolean stokerDefeated;
    /** The Hoard's gate, on its plinth once built (before that, at y 64); empty if the world has no Blight near enough. */
    private Optional<BlockPos> hoard;
    private Direction hoardBack;
    private boolean hoardBuilt;
    private boolean quartermasterDefeated;

    private FortressSites() {
        this(Optional.empty(), Direction.NORTH, false, false, false, Optional.empty(), Direction.NORTH, false, false);
    }

    private FortressSites(Optional<BlockPos> stokehold, Direction back, boolean built, boolean relayLit, boolean stokerDefeated,
                          Optional<BlockPos> hoard, Direction hoardBack, boolean hoardBuilt, boolean quartermasterDefeated) {
        this.stokehold = stokehold;
        this.back = back;
        this.built = built;
        this.relayLit = relayLit;
        this.stokerDefeated = stokerDefeated;
        this.hoard = hoard;
        this.hoardBack = hoardBack;
        this.hoardBuilt = hoardBuilt;
        this.quartermasterDefeated = quartermasterDefeated;
    }

    /** The middle of the Hoard; empty if the world has none. */
    public Optional<BlockPos> hoardCenter(ServerLevel level) {
        return hoard.map(gate -> new Canvas(level, gate, hoardBack).pos(0, 0, Hoard.DEPTH / 2));
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(FortressSites::onServerStarted);
        gameBus.addListener(FortressSites::onLevelTick);
        gameBus.addListener(FortressSites::onPlayerTick);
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

    /** Whether the Stoker has fallen: until it has, Ada's relay won't light. */
    public boolean stokerDefeated() {
        return stokerDefeated;
    }

    public void markStokerDefeated() {
        if (stokerDefeated) return;
        stokerDefeated = true;
        setDirty();
    }

    public void markQuartermasterDefeated() {
        if (quartermasterDefeated) return;
        quartermasterDefeated = true;
        setDirty();
    }

    private static void onServerStarted(ServerStartedEvent event) {
        ServerLevel level = event.getServer().overworld();
        FortressSites sites = get(event.getServer());
        if (sites.hoard.isEmpty()) planHoard(level, sites);
        if (sites.stokehold.isPresent()) return;
        BlockPos spawn = level.getRespawnData().pos();
        RandomSource random = RandomSource.create(level.getSeed() ^ 0x5701CE401DL);
        double start = random.nextDouble() * Math.PI * 2;
        int dx = 0, dz = 0;
        Direction back = Direction.NORTH;
        search:
        for (int distance = STOKEHOLD_DISTANCE; distance <= STOKEHOLD_DISTANCE * 4; distance += STOKEHOLD_DISTANCE / 2) {
            for (int step = 0; step < 24; step++) {
                double angle = start + step * Math.PI * 2 / 24;
                dx = (int) Math.round(Math.cos(angle) * distance);
                dz = (int) Math.round(Math.sin(angle) * distance);
                back = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                if (allAshenReach(level, new Canvas(level, new BlockPos(spawn.getX() + dx, 72, spawn.getZ() + dz), back))) break search;
            }
        }
        sites.back = back;
        sites.stokehold = Optional.of(new BlockPos(spawn.getX() + dx, 0, spawn.getZ() + dz));
        sites.setDirty();
        EternalBlade2.LOGGER.info("The Stokehold will stand at {}, {}, running {} from its gate", spawn.getX() + dx, spawn.getZ() + dz, back.getName());
    }

    /** Whether the Stokehold's footprint, and 24 blocks round it, is all Ashen Reach, clear of any sea's shore. */
    private static boolean allAshenReach(ServerLevel level, Canvas plan) {
        return allRegion(level, plan, Stokehold.HALF_WIDTH, Stokehold.DEPTH, 24,
                (region, sea) -> region >= FoldBiomeSource.BLIGHT_BELOW && sea < FoldBiomeSource.SHORE_BELOW);
    }

    /**
     * Whether the Hoard's footprint, and 8 blocks round it, is all deep in the Blight, where its ground is all marsh,
     * and clear of any sea's shore.
     */
    private static boolean allMarsh(ServerLevel level, Canvas plan) {
        return allRegion(level, plan, Hoard.HALF_WIDTH, Hoard.DEPTH, 8,
                (region, sea) -> region < FoldBiomeSource.MARSH_BELOW && sea < FoldBiomeSource.SHORE_BELOW);
    }

    /**
     * Whether the region and sea noises ({@link FoldBiomeSource#region}, {@link FoldBiomeSource#sea}) pass {@code test}
     * all over a fortress's footprint and {@code margin} blocks round it, sampled every 8 blocks.
     */
    private static boolean allRegion(ServerLevel level, Canvas plan, int halfWidth, int depth, int margin, BiPredicate<Float, Float> test) {
        var sampler = level.getChunkSource().randomState().sampler();
        for (int x = -halfWidth - margin; x <= halfWidth + margin; x += 8) {
            for (int z = -margin; z <= depth + margin; z += 8) {
                BlockPos at = plan.pos(x, 0, z);
                int qx = at.getX() >> 2, qy = at.getY() >> 2, qz = at.getZ() >> 2;
                if (!test.test(FoldBiomeSource.region(sampler, qx, qy, qz), FoldBiomeSource.sea(sampler, qx, qy, qz))) return false;
            }
        }
        return true;
    }

    /**
     * The Hoard's site: the nearest place to the world spawn, searched ring by ring out to {@link #HOARD_SEARCH}
     * blocks, where all of it and 8 blocks round it lie in the Blight's marsh, its gate facing the spawn.
     */
    private static void planHoard(ServerLevel level, FortressSites sites) {
        BlockPos spawn = level.getRespawnData().pos();
        for (int distance = 128; distance <= HOARD_SEARCH; distance += 64) {
            int steps = Math.max(8, (int) (2 * Math.PI * distance / 64));
            for (int step = 0; step < steps; step++) {
                double angle = step * Math.PI * 2 / steps;
                int dx = (int) Math.round(Math.cos(angle) * distance), dz = (int) Math.round(Math.sin(angle) * distance);
                Direction back = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                BlockPos gate = new BlockPos(spawn.getX() + dx, 64, spawn.getZ() + dz);
                if (!allMarsh(level, new Canvas(level, gate, back))) continue;
                sites.hoard = Optional.of(gate);
                sites.hoardBack = back;
                sites.setDirty();
                EternalBlade2.LOGGER.info("The Hoard will stand at {}, {}, running {} from its gate", gate.getX(), gate.getZ(), back.getName());
                return;
            }
        }
        EternalBlade2.LOGGER.warn("No Blight within {} blocks of the spawn: this world has no Hoard", HOARD_SEARCH);
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level != level.getServer().overworld()) return;
        if (level.getGameTime() % 20 != 0) return;
        FortressSites sites = get(level.getServer());
        sites.buildHoard(level);
        sites.wakeQuartermaster(level);
        if (sites.built) {
            sites.wakeStoker(level);
            return;
        }
        if (sites.stokehold.isEmpty()) return;
        Canvas plan = new Canvas(level, sites.stokehold.get(), sites.back);
        BlockPos a = plan.pos(-Stokehold.HALF_WIDTH - 1, 0, -1), b = plan.pos(Stokehold.HALF_WIDTH + 1, 0, Stokehold.DEPTH + 1);
        if (!level.hasChunksAt(Math.min(a.getX(), b.getX()), Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), Math.max(a.getZ(), b.getZ()))) {
            return;
        }
        BlockPos middle = plan.pos(0, 0, Stokehold.DEPTH / 2);
        int floor = groundAt(level, middle) - 1;
        BlockPos gate = sites.stokehold.get().atY(floor);
        Stokehold.build(new Canvas(level, gate, sites.back));
        sites.stokehold = Optional.of(gate);
        sites.built = true;
        sites.setDirty();
        EternalBlade2.LOGGER.info("Built the Stokehold at {}", gate);
    }

    /**
     * The first air above the terrain itself at {@code at}: the shape of the ground before anything grew or was built on
     * it, so a huge mushroom or a ruin there doesn't lift a fortress into the air.
     */
    private static int groundAt(ServerLevel level, BlockPos at) {
        return level.getChunkSource().getGenerator().getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level,
                level.getChunkSource().randomState());
    }

    /** Builds the Hoard once every chunk under it is loaded, its floor just above the highest of the marsh under it. */
    private void buildHoard(ServerLevel level) {
        if (hoardBuilt || hoard.isEmpty()) return;
        Canvas plan = new Canvas(level, hoard.get(), hoardBack);
        BlockPos a = plan.pos(-Hoard.HALF_WIDTH - 1, 0, -Hoard.MAX_STEPS - 2), b = plan.pos(Hoard.HALF_WIDTH + 1, 0, Hoard.DEPTH + 1);
        if (!level.hasChunksAt(Math.min(a.getX(), b.getX()), Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), Math.max(a.getZ(), b.getZ()))) {
            return;
        }
        int floor = Integer.MIN_VALUE;
        for (int x = -Hoard.HALF_WIDTH; x <= Hoard.HALF_WIDTH; x += Hoard.HALF_WIDTH) {
            for (int z = 0; z <= Hoard.DEPTH; z += Hoard.DEPTH / 2) floor = Math.max(floor, groundAt(level, plan.pos(x, 0, z)));
        }
        BlockPos gate = hoard.get().atY(floor);
        Hoard.build(new Canvas(level, gate, hoardBack));
        hoard = Optional.of(gate);
        hoardBuilt = true;
        setDirty();
    }

    /**
     * Once the Stoker has fallen, wakes the Purity Censer in each player's Crown, wherever they are and whenever they
     * next play, once a player (an operator can put it back to sleep).
     */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameTime() % 20 != 0) return;
        FortressSites sites = get(player.level().getServer());
        int spoils = player.getData(ModAttachments.SPOILS);
        if (sites.stokerDefeated && (spoils & STOKER_SPOILS) == 0 && CrownCore.wake(player, List.of(Relic.PURITY_CENSER))) {
            spoils |= STOKER_SPOILS;
            player.setData(ModAttachments.SPOILS, spoils);
            player.sendSystemMessage(Component.translatable("message.eternalblade2.stoker.falls"));
            if (!sites.relayLit) Ada.stokerFallen(player);
        }
        if (sites.quartermasterDefeated && (spoils & QUARTERMASTER_SPOILS) == 0 && CrownCore.wake(player, List.of(Relic.TIDEWALKERS_ASTROLABE))) {
            player.setData(ModAttachments.SPOILS, spoils | QUARTERMASTER_SPOILS);
            player.sendSystemMessage(Component.translatable("message.eternalblade2.quartermaster.falls"));
        }
    }

    /** Wakes the Quartermaster in its counting room the first time a player walks into the Hoard, and not again once it's fallen. */
    private void wakeQuartermaster(ServerLevel level) {
        if (quartermasterDefeated || !hoardBuilt || hoard.isEmpty()) return;
        Canvas c = new Canvas(level, hoard.get(), hoardBack);
        AABB fortress = new AABB(Vec3.atLowerCornerOf(c.pos(-Hoard.HALF_WIDTH - 1, -2, -1)),
                Vec3.atLowerCornerOf(c.pos(Hoard.HALF_WIDTH + 1, 18, Hoard.DEPTH + 1)));
        List<ServerPlayer> inside = level.getEntitiesOfClass(ServerPlayer.class, fortress, player -> !player.isSpectator());
        // It may have followed someone out, up to its leash: look that far round the Hoard for it.
        if (inside.isEmpty() || !level.getEntitiesOfClass(Quartermaster.class, fortress.inflate(Quartermaster.LEASH + 8)).isEmpty()) return;
        Quartermaster quartermaster = ModEntities.QUARTERMASTER.get().create(level, EntitySpawnReason.EVENT);
        if (quartermaster == null) return;
        BlockPos at = c.pos(0, 1, Hoard.QUARTERMASTER_SPAWN);
        quartermaster.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, c.front.toYRot(), 0.0F);
        quartermaster.setHome(at);
        level.addFreshEntity(quartermaster);
        level.playSound(null, at, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.HOSTILE, 4.0F, 0.4F);
        for (ServerPlayer player : inside) player.sendSystemMessage(Component.translatable("message.eternalblade2.quartermaster.wakes"));
    }

    /**
     * Brings the Stoker out of its furnace core when a player first walks into the Stokehold, and again if it's been
     * lost somehow before it was beaten: whenever there's a player inside and no Stoker.
     */
    private void wakeStoker(ServerLevel level) {
        if (stokerDefeated || stokehold.isEmpty()) return;
        Canvas c = new Canvas(level, stokehold.get(), back);
        AABB fortress = new AABB(Vec3.atLowerCornerOf(c.pos(-Stokehold.HALF_WIDTH - 1, -2, -1)),
                Vec3.atLowerCornerOf(c.pos(Stokehold.HALF_WIDTH + 1, 24, Stokehold.DEPTH + 1)));
        List<ServerPlayer> inside = level.getEntitiesOfClass(ServerPlayer.class, fortress, player -> !player.isSpectator());
        if (inside.isEmpty() || !level.getEntitiesOfClass(Stoker.class, fortress).isEmpty()) return;
        Stoker stoker = ModEntities.STOKER.get().create(level, EntitySpawnReason.EVENT);
        if (stoker == null) return;
        BlockPos at = c.pos(0, 1, Stokehold.STOKER_SPAWN);
        stoker.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, c.front.toYRot(), 0.0F);
        level.addFreshEntity(stoker);
        level.playSound(null, at, SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 4.0F, 0.4F);
        for (ServerPlayer player : inside) player.sendSystemMessage(Component.translatable("message.eternalblade2.stoker.wakes"));
    }
}
