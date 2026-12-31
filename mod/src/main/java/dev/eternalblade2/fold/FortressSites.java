package dev.eternalblade2.fold;

import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Block;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.compat.WaystoneNetwork;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.registry.ModItems;
import dev.eternalblade2.relic.CrownCore;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.story.Ada;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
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
 * Where the fortresses are, and building them: so far the Stokehold, the Hoard, the Drowned Foundry, the Crucible, the
 * Sealed Garden, the Menagerie, the Bastion, the Waystation and the Signal Spire
 * (DESIGN.md, "The nine fortresses").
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
    /** {@link ModAttachments#SPOILS}: the Ember Core has woken in this player's Crown for the Drowned Smith. */
    private static final int SMITH_SPOILS = 4;
    /** {@link ModAttachments#SPOILS}: the Leadheart Filter has woken in this player's Crown for the Crucible Lord. */
    private static final int LORD_SPOILS = 8;
    /** {@link ModAttachments#SPOILS}: the Stormeye Anchor has woken in this player's Crown for the Gardener. */
    private static final int GARDENER_SPOILS = 16;
    /** {@link ModAttachments#SPOILS}: the Lumen Lens has woken in this player's Crown for the Beastmaster. */
    private static final int BEASTMASTER_SPOILS = 32;
    /** {@link ModAttachments#SPOILS}: the Skyward Gyroscope has woken in this player's Crown for the Siegebreaker. */
    private static final int SIEGEBREAKER_SPOILS = 64;
    /** {@link ModAttachments#SPOILS}: the Dynamo Heart has woken in this player's Crown for the Wayfinder. */
    private static final int WAYFINDER_SPOILS = 128;
    /** {@link ModAttachments#SPOILS}: the Last Breath Locket has woken in this player's Crown for the Herald. */
    private static final int HERALD_SPOILS = 256;
    /** {@link ModAttachments#SPOILS}: this player has been given the plans for the way out, the transmitter lit. */
    private static final int PLANS_SPOILS = 512;
    /** The Garden's state: planned; built, its glass sealed; the Gardener fallen and its glass clearing; all clear. */
    private static final int GARDEN_PLANNED = 0, GARDEN_SEALED = 1, GARDEN_CLEARING = 2, GARDEN_CLEAR = 3;
    private static final int FOUNDRY_PLANNED = 0, FOUNDRY_FLOODED = 1, FOUNDRY_DRAINED = 2;
    /** How far from the world spawn to look for the Blight to set the Hoard in. */
    private static final int HOARD_SEARCH = 4096;
    /** How far from the world spawn to look for a sea deep enough for the Drowned Foundry. */
    private static final int FOUNDRY_SEARCH = 4096;
    /** The sea noise all of the Foundry and round it must be above: deep in a Static Sea, where its floor is level. */
    private static final float FOUNDRY_SEA = 0.42F;
    /** How far from the world spawn to look for the Cinderfields to set the Crucible in. */
    private static final int CRUCIBLE_SEARCH = 4096;
    /** The cinder noise all of the Crucible and round it must be above: well inside the Cinderfields. */
    private static final float CRUCIBLE_CINDER = 0.36F;
    /** The most the ground under the Crucible may rise and fall, and the least it may be: off the lava gorges. */
    private static final int CRUCIBLE_ROUGHNESS = 7, CRUCIBLE_LOWEST = 70;
    /** How far from the world spawn to look for the Glow to set the Sealed Garden in. */
    private static final int GARDEN_SEARCH = 4096;
    /** The glow noise all of the Garden and round it must be above: well inside the Glow. */
    private static final float GARDEN_GLOW = 0.36F;
    /** How far from the world spawn to look for the Endless Gale to set the Menagerie in. */
    private static final int MENAGERIE_SEARCH = 4096;
    /**
     * The gale noise all of the Menagerie and round it must be above: inside the Gale (a little looser than the other
     * fortresses' tests, as the Gale, last in the biomes' order, is crowded into smaller patches).
     */
    private static final float MENAGERIE_GALE = 0.33F;
    /** The Gale's moor is rugged: how much the ground under the Menagerie may rise and fall, and the least it may be. */
    private static final int MENAGERIE_ROUGHNESS = 16, MENAGERIE_LOWEST = 60;
    /** How far from the world spawn to look for the Lightless to set the Bastion in. */
    private static final int BASTION_SEARCH = 4096;
    /**
     * The lightless noise all of the Bastion and round it must be above: inside the Lightless (looser, like the
     * Menagerie's, as the Lightless, last in the biomes' order, is crowded into small patches).
     */
    private static final float BASTION_LIGHTLESS = 0.33F;
    /** The Lightless's basin is flat: how much the ground under the Bastion may rise and fall, and the least it may be. */
    private static final int BASTION_ROUGHNESS = 8, BASTION_LOWEST = 30;
    /** How far from the world spawn to look for the Shattered Heights to hang the Waystation in. */
    private static final int WAYSTATION_SEARCH = 4096;
    /** The lightless noise all of the Waystation and round it must be below: out over the Heights' void. */
    private static final float WAYSTATION_LIGHTLESS = -0.3F;
    /** How far from the world spawn to look for the Seam to raise the Signal Spire in. */
    private static final int SPIRE_SEARCH = 6144;
    /** The region noise all of the Signal Spire and round it must be above: well inside the Seam. */
    private static final float SPIRE_REGION = FoldBiomeSource.SEAM_ABOVE + 0.03F;
    /** How far the Stokehold's gate is from the world spawn: close enough for its stacks to be seen from it. */
    public static final int STOKEHOLD_DISTANCE = 112;

    /** The record's first sixteen fields (a record codec takes no more); later fortresses' sit beside them in {@link #CODEC}. */
    private static final MapCodec<FortressSites> FIRST = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BlockPos.CODEC.optionalFieldOf("stokehold").forGetter(sites -> sites.stokehold),
            Direction.CODEC.optionalFieldOf("stokehold_back", Direction.NORTH).forGetter(sites -> sites.back),
            Codec.BOOL.optionalFieldOf("stokehold_built", false).forGetter(sites -> sites.built),
            Codec.BOOL.optionalFieldOf("relay_lit", false).forGetter(sites -> sites.relayLit),
            Codec.BOOL.optionalFieldOf("stoker_defeated", false).forGetter(sites -> sites.stokerDefeated),
            BlockPos.CODEC.optionalFieldOf("hoard").forGetter(sites -> sites.hoard),
            Direction.CODEC.optionalFieldOf("hoard_back", Direction.NORTH).forGetter(sites -> sites.hoardBack),
            Codec.BOOL.optionalFieldOf("hoard_built", false).forGetter(sites -> sites.hoardBuilt),
            Codec.BOOL.optionalFieldOf("quartermaster_defeated", false).forGetter(sites -> sites.quartermasterDefeated),
            BlockPos.CODEC.optionalFieldOf("foundry").forGetter(sites -> sites.foundry),
            Direction.CODEC.optionalFieldOf("foundry_back", Direction.NORTH).forGetter(sites -> sites.foundryBack),
            Codec.INT.optionalFieldOf("foundry_state", 0).forGetter(sites -> sites.foundryState),
            Codec.BOOL.optionalFieldOf("smith_defeated", false).forGetter(sites -> sites.smithDefeated),
            CrucibleSite.CODEC.optionalFieldOf("crucible").forGetter(sites -> Optional.of(sites.crucible)),
            GardenSite.CODEC.optionalFieldOf("garden").forGetter(sites -> Optional.of(sites.garden)),
            MenagerieSite.CODEC.optionalFieldOf("menagerie").forGetter(sites -> Optional.of(sites.menagerie))
    ).apply(instance, FortressSites::new));
    private static final MapCodec<FortressSites> WITH_BASTION = Codec.mapPair(FIRST, BastionSite.CODEC.optionalFieldOf("bastion"))
            .xmap(pair -> {
                FortressSites sites = pair.getFirst();
                sites.bastion = pair.getSecond().orElseGet(BastionSite::new);
                return sites;
            }, sites -> Pair.of(sites, Optional.of(sites.bastion)));
    private static final MapCodec<FortressSites> WITH_WAYSTATION = Codec.mapPair(WITH_BASTION, WaystationSite.CODEC.optionalFieldOf("waystation"))
            .xmap(pair -> {
                FortressSites sites = pair.getFirst();
                sites.waystation = pair.getSecond().orElseGet(WaystationSite::new);
                return sites;
            }, sites -> Pair.of(sites, Optional.of(sites.waystation)));
    private static final Codec<FortressSites> CODEC = Codec.mapPair(WITH_WAYSTATION, SpireSite.CODEC.optionalFieldOf("spire"))
            .xmap(pair -> {
                FortressSites sites = pair.getFirst();
                sites.spire = pair.getSecond().orElseGet(SpireSite::new);
                return sites;
            }, sites -> Pair.of(sites, Optional.of(sites.spire))).codec();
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
    /** The Drowned Foundry's gate, on the sea floor once built (before that, at y 24); empty if the world has no sea near enough. */
    private Optional<BlockPos> foundry;
    private Direction foundryBack;
    /** {@link #FOUNDRY_PLANNED}, {@link #FOUNDRY_FLOODED} or {@link #FOUNDRY_DRAINED}. */
    private int foundryState;
    private boolean smithDefeated;
    private CrucibleSite crucible;
    private GardenSite garden;
    private MenagerieSite menagerie;
    private BastionSite bastion = new BastionSite();
    private WaystationSite waystation = new WaystationSite();
    private SpireSite spire = new SpireSite();

    /**
     * The Signal Spire's record, beside the others: its gate, on its plinth once built (before that, at y 64), empty if
     * the world has no Seam near enough; the way in; built; the Herald fallen; the transmitter lit.
     */
    private static final class SpireSite {
        static final Codec<SpireSite> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.optionalFieldOf("gate").forGetter(site -> site.gate),
                Direction.CODEC.optionalFieldOf("back", Direction.NORTH).forGetter(site -> site.back),
                Codec.BOOL.optionalFieldOf("built", false).forGetter(site -> site.built),
                Codec.BOOL.optionalFieldOf("herald_defeated", false).forGetter(site -> site.heraldDefeated),
                Codec.BOOL.optionalFieldOf("transmitter_lit", false).forGetter(site -> site.transmitterLit)
        ).apply(instance, SpireSite::new));

        Optional<BlockPos> gate;
        Direction back;
        boolean built;
        boolean heraldDefeated;
        boolean transmitterLit;

        SpireSite() {
            this(Optional.empty(), Direction.NORTH, false, false, false);
        }

        SpireSite(Optional<BlockPos> gate, Direction back, boolean built, boolean heraldDefeated, boolean transmitterLit) {
            this.gate = gate;
            this.back = back;
            this.built = built;
            this.heraldDefeated = heraldDefeated;
            this.transmitterLit = transmitterLit;
        }
    }

    /**
     * The Waystation's record, beside the others: its gate, at the end of its pier at {@link Waystation#DECK_Y}, empty
     * if the world has no Heights near enough; the way in; built; the Wayfinder fallen; its network placed.
     */
    private static final class WaystationSite {
        static final Codec<WaystationSite> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.optionalFieldOf("gate").forGetter(site -> site.gate),
                Direction.CODEC.optionalFieldOf("back", Direction.NORTH).forGetter(site -> site.back),
                Codec.BOOL.optionalFieldOf("built", false).forGetter(site -> site.built),
                Codec.BOOL.optionalFieldOf("wayfinder_defeated", false).forGetter(site -> site.wayfinderDefeated),
                Codec.BOOL.optionalFieldOf("network", false).forGetter(site -> site.network),
                Codec.INT.optionalFieldOf("stones", 0).forGetter(site -> site.stones)
        ).apply(instance, WaystationSite::new));

        Optional<BlockPos> gate;
        Direction back;
        boolean built;
        boolean wayfinderDefeated;
        boolean network;
        /** Which fortresses have their waystone, a bit each in {@link #stops}' order. */
        int stones;

        WaystationSite() {
            this(Optional.empty(), Direction.NORTH, false, false, false, 0);
        }

        WaystationSite(Optional<BlockPos> gate, Direction back, boolean built, boolean wayfinderDefeated, boolean network, int stones) {
            this.gate = gate;
            this.back = back;
            this.built = built;
            this.wayfinderDefeated = wayfinderDefeated;
            this.network = network;
            this.stones = stones;
        }
    }

    /**
     * The Bastion's record, beside the first sixteen fields: its gate, on its plinth once built (before that, at y 64),
     * empty if the world has no Lightless near enough; the way in; built; the Siegebreaker fallen.
     */
    private static final class BastionSite {
        static final Codec<BastionSite> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.optionalFieldOf("gate").forGetter(site -> site.gate),
                Direction.CODEC.optionalFieldOf("back", Direction.NORTH).forGetter(site -> site.back),
                Codec.BOOL.optionalFieldOf("built", false).forGetter(site -> site.built),
                Codec.BOOL.optionalFieldOf("siegebreaker_defeated", false).forGetter(site -> site.siegebreakerDefeated)
        ).apply(instance, BastionSite::new));

        Optional<BlockPos> gate;
        Direction back;
        boolean built;
        boolean siegebreakerDefeated;

        BastionSite() {
            this(Optional.empty(), Direction.NORTH, false, false);
        }

        BastionSite(Optional<BlockPos> gate, Direction back, boolean built, boolean siegebreakerDefeated) {
            this.gate = gate;
            this.back = back;
            this.built = built;
            this.siegebreakerDefeated = siegebreakerDefeated;
        }
    }

    /**
     * The Menagerie's record, kept apart as the Crucible's is (and the record's sixteen fields are now all used: a
     * later fortress joins one of these): its gate, on its plinth once built (before that, at y 64), empty if the world
     * has no Gale near enough; the way in; built; the Beastmaster fallen.
     */
    private static final class MenagerieSite {
        static final Codec<MenagerieSite> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.optionalFieldOf("gate").forGetter(site -> site.gate),
                Direction.CODEC.optionalFieldOf("back", Direction.NORTH).forGetter(site -> site.back),
                Codec.BOOL.optionalFieldOf("built", false).forGetter(site -> site.built),
                Codec.BOOL.optionalFieldOf("beastmaster_defeated", false).forGetter(site -> site.beastmasterDefeated),
                Codec.BOOL.optionalFieldOf("pens_stocked", false).forGetter(site -> site.pensStocked)
        ).apply(instance, MenagerieSite::new));

        Optional<BlockPos> gate;
        Direction back;
        boolean built;
        boolean beastmasterDefeated;
        /** The eternal animals put in its pens (Menagerie.stock), once it fell. */
        boolean pensStocked;

        MenagerieSite() {
            this(Optional.empty(), Direction.NORTH, false, false, false);
        }

        MenagerieSite(Optional<BlockPos> gate, Direction back, boolean built, boolean beastmasterDefeated, boolean pensStocked) {
            this.gate = gate;
            this.back = back;
            this.built = built;
            this.beastmasterDefeated = beastmasterDefeated;
            this.pensStocked = pensStocked;
        }
    }

    /**
     * The Sealed Garden's record, kept apart as the Crucible's is: its gate, on its plinth once built (before that, at
     * y 64), empty if the world has no Glow near enough; the way in; its state ({@link #GARDEN_PLANNED} and on); the
     * Gardener fallen.
     */
    private static final class GardenSite {
        static final Codec<GardenSite> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.optionalFieldOf("gate").forGetter(site -> site.gate),
                Direction.CODEC.optionalFieldOf("back", Direction.NORTH).forGetter(site -> site.back),
                Codec.INT.optionalFieldOf("state", 0).forGetter(site -> site.state),
                Codec.BOOL.optionalFieldOf("gardener_defeated", false).forGetter(site -> site.gardenerDefeated)
        ).apply(instance, GardenSite::new));

        Optional<BlockPos> gate;
        Direction back;
        int state;
        boolean gardenerDefeated;

        GardenSite() {
            this(Optional.empty(), Direction.NORTH, GARDEN_PLANNED, false);
        }

        GardenSite(Optional<BlockPos> gate, Direction back, int state, boolean gardenerDefeated) {
            this.gate = gate;
            this.back = back;
            this.state = state;
            this.gardenerDefeated = gardenerDefeated;
        }
    }

    /**
     * The Crucible's record, kept apart (a record codec takes at most sixteen fields): its gate, on its plinth once
     * built (before that, at y 64), empty if the world has no Cinderfields near enough; the way in; built; the Lord
     * fallen.
     */
    private static final class CrucibleSite {
        static final Codec<CrucibleSite> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.optionalFieldOf("gate").forGetter(site -> site.gate),
                Direction.CODEC.optionalFieldOf("back", Direction.NORTH).forGetter(site -> site.back),
                Codec.BOOL.optionalFieldOf("built", false).forGetter(site -> site.built),
                Codec.BOOL.optionalFieldOf("lord_defeated", false).forGetter(site -> site.lordDefeated)
        ).apply(instance, CrucibleSite::new));

        Optional<BlockPos> gate;
        Direction back;
        boolean built;
        boolean lordDefeated;

        CrucibleSite() {
            this(Optional.empty(), Direction.NORTH, false, false);
        }

        CrucibleSite(Optional<BlockPos> gate, Direction back, boolean built, boolean lordDefeated) {
            this.gate = gate;
            this.back = back;
            this.built = built;
            this.lordDefeated = lordDefeated;
        }
    }

    private FortressSites() {
        this(Optional.empty(), Direction.NORTH, false, false, false, Optional.empty(), Direction.NORTH, false, false,
                Optional.empty(), Direction.NORTH, 0, false, Optional.empty(), Optional.empty(), Optional.empty());
    }

    private FortressSites(Optional<BlockPos> stokehold, Direction back, boolean built, boolean relayLit, boolean stokerDefeated,
                          Optional<BlockPos> hoard, Direction hoardBack, boolean hoardBuilt, boolean quartermasterDefeated,
                          Optional<BlockPos> foundry, Direction foundryBack, int foundryState, boolean smithDefeated,
                          Optional<CrucibleSite> crucible, Optional<GardenSite> garden, Optional<MenagerieSite> menagerie) {
        this.stokehold = stokehold;
        this.back = back;
        this.built = built;
        this.relayLit = relayLit;
        this.stokerDefeated = stokerDefeated;
        this.hoard = hoard;
        this.hoardBack = hoardBack;
        this.hoardBuilt = hoardBuilt;
        this.quartermasterDefeated = quartermasterDefeated;
        this.foundry = foundry;
        this.foundryBack = foundryBack;
        this.foundryState = foundryState;
        this.smithDefeated = smithDefeated;
        this.crucible = crucible.orElseGet(CrucibleSite::new);
        this.garden = garden.orElseGet(GardenSite::new);
        this.menagerie = menagerie.orElseGet(MenagerieSite::new);
    }

    /** Whether {@code general} has fallen. */
    public boolean defeated(dev.eternalblade2.vault.General general) {
        return switch (general) {
            case STOKER -> stokerDefeated;
            case QUARTERMASTER -> quartermasterDefeated;
            case SMITH -> smithDefeated;
            case CRUCIBLE_LORD -> crucible.lordDefeated;
            case GARDENER -> garden.gardenerDefeated;
            case BEASTMASTER -> menagerie.beastmasterDefeated;
            case SIEGEBREAKER -> bastion.siegebreakerDefeated;
            case WAYFINDER -> waystation.wayfinderDefeated;
            case HERALD -> spire.heraldDefeated;
        };
    }

    /** {@code general}'s fortress, laid out from its gate, once built; its half width and depth. */
    private @org.jspecify.annotations.Nullable Canvas vaultCanvas(ServerLevel level, dev.eternalblade2.vault.General general) {
        Optional<BlockPos> gate;
        Direction facing;
        boolean ready;
        switch (general) {
            case STOKER -> { gate = stokehold; facing = back; ready = built; }
            case QUARTERMASTER -> { gate = hoard; facing = hoardBack; ready = hoardBuilt; }
            case SMITH -> { gate = foundry; facing = foundryBack; ready = foundryState != FOUNDRY_PLANNED; }
            case CRUCIBLE_LORD -> { gate = crucible.gate; facing = crucible.back; ready = crucible.built; }
            case GARDENER -> { gate = garden.gate; facing = garden.back; ready = garden.state != GARDEN_PLANNED; }
            case BEASTMASTER -> { gate = menagerie.gate; facing = menagerie.back; ready = menagerie.built; }
            case SIEGEBREAKER -> { gate = bastion.gate; facing = bastion.back; ready = bastion.built; }
            case WAYFINDER -> { gate = waystation.gate; facing = waystation.back; ready = waystation.built; }
            default -> { gate = spire.gate; facing = spire.back; ready = spire.built; }
        }
        return ready && gate.isPresent() ? new Canvas(level, gate.get(), facing) : null;
    }

    /** {@code general}'s fortress, laid out from its gate, once built; null before. */
    public @org.jspecify.annotations.Nullable Canvas fortressCanvas(ServerLevel level, dev.eternalblade2.vault.General general) {
        return vaultCanvas(level, general);
    }

    /** {@code general}'s fortress's half width and depth. */
    public static int[] fortressSize(dev.eternalblade2.vault.General general) {
        return vaultSize(general);
    }

    private static int[] vaultSize(dev.eternalblade2.vault.General general) {
        return switch (general) {
            case STOKER -> new int[] {Stokehold.HALF_WIDTH, Stokehold.DEPTH};
            case QUARTERMASTER -> new int[] {Hoard.HALF_WIDTH, Hoard.DEPTH};
            case SMITH -> new int[] {Foundry.HALF_WIDTH, Foundry.DEPTH};
            case CRUCIBLE_LORD -> new int[] {Crucible.HALF_WIDTH, Crucible.DEPTH};
            case GARDENER -> new int[] {Garden.HALF_WIDTH, Garden.DEPTH};
            case BEASTMASTER -> new int[] {Menagerie.HALF_WIDTH, Menagerie.DEPTH};
            case SIEGEBREAKER -> new int[] {Bastion.HALF_WIDTH, Bastion.DEPTH};
            case WAYFINDER -> new int[] {Waystation.HALF_WIDTH, Waystation.DEPTH};
            case HERALD -> new int[] {SignalSpire.HALF_WIDTH, SignalSpire.DEPTH};
        };
    }

    /**
     * Calls up an echo of fallen {@code general} in its fortress (vault/Vaults): the whole fight again, its Core only for
     * those who lack one. False if its fortress isn't built, or it or an echo of it is already there.
     */
    public boolean wakeEcho(ServerLevel level, dev.eternalblade2.vault.General general) {
        Canvas c = vaultCanvas(level, general);
        if (c == null) return false;
        int[] size = vaultSize(general);
        AABB box = new AABB(Vec3.atLowerCornerOf(c.pos(-size[0] - 1, -2, -1)), Vec3.atLowerCornerOf(c.pos(size[0] + 1, 24, size[1] + 1)));
        Class<? extends net.minecraft.world.entity.LivingEntity> kind = switch (general) {
            case STOKER -> Stoker.class;
            case QUARTERMASTER -> Quartermaster.class;
            case SMITH -> DrownedSmith.class;
            case CRUCIBLE_LORD -> CrucibleLord.class;
            case GARDENER -> Gardener.class;
            case BEASTMASTER -> Beastmaster.class;
            case SIEGEBREAKER -> Siegebreaker.class;
            case WAYFINDER -> Wayfinder.class;
            case HERALD -> Herald.class;
        };
        if (!level.getEntitiesOfClass(kind, box.inflate(EternalGeneral.LEASH + 8), net.minecraft.world.entity.LivingEntity::isAlive).isEmpty()) return false;
        var echo = switch (general) {
            case STOKER -> spawnStoker(level, c, List.of());
            case QUARTERMASTER -> spawnQuartermaster(level, c, List.of());
            case SMITH -> spawnSmith(level, c, List.of());
            case CRUCIBLE_LORD -> spawnLord(level, c, List.of());
            case GARDENER -> spawnGardener(level, c, List.of());
            case BEASTMASTER -> spawnBeastmaster(level, c, List.of());
            case SIEGEBREAKER -> spawnSiegebreaker(level, c, List.of());
            case WAYFINDER -> spawnWayfinder(level, c, List.of());
            case HERALD -> spawnHerald(level, c, List.of());
        };
        if (echo instanceof EternalGeneral eternal) eternal.setEcho(true);
        else if (echo instanceof Stoker stoker) stoker.setEcho(true);
        else return false;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box, player -> !player.isSpectator())) {
            player.sendSystemMessage(Component.translatable("vault.eternalblade2.echo_wakes", general.displayName()));
        }
        return true;
    }

    /** The Signal Spire, laid out from its gate, once built; null before. */
    public @org.jspecify.annotations.Nullable Canvas spireCanvas(ServerLevel level) {
        return spire.built && spire.gate.isPresent() ? new Canvas(level, spire.gate.get(), spire.back) : null;
    }

    /** Once the transmitter has sent the plans, lays the gate out in the Spire's hall when a player is there (gate/Gate). */
    private void buildGate(ServerLevel level) {
        if (!spire.transmitterLit) return;
        Canvas c = spireCanvas(level);
        if (c == null || level.getBlockState(dev.eternalblade2.gate.Gate.battery(c)).is(dev.eternalblade2.registry.ModBlocks.GATE_BATTERY.get())) return;
        AABB box = SignalSpire.arena(c);
        if (level.getEntitiesOfClass(ServerPlayer.class, box, player -> !player.isSpectator()).isEmpty() || !entitiesLoaded(level, box)) return;
        dev.eternalblade2.gate.Gate.build(c, SignalSpire.CENTER_Z);
    }

    /** Builds each fortress's vault the first time a player is in it with its chunks loaded (vault/Vaults). */
    private void buildVaults(ServerLevel level) {
        dev.eternalblade2.vault.Vaults.Sites built = dev.eternalblade2.vault.Vaults.Sites.get(level.getServer());
        for (dev.eternalblade2.vault.General general : dev.eternalblade2.vault.General.values()) {
            if (built.has(general)) continue;
            Canvas c = vaultCanvas(level, general);
            if (c == null) continue;
            int[] size = vaultSize(general);
            AABB box = new AABB(Vec3.atLowerCornerOf(c.pos(-size[0] - 1, -2, -1)), Vec3.atLowerCornerOf(c.pos(size[0] + 1, 24, size[1] + 1)));
            if (level.getEntitiesOfClass(ServerPlayer.class, box, player -> !player.isSpectator()).isEmpty() || !entitiesLoaded(level, box)) continue;
            BlockPos strongbox = general == dev.eternalblade2.vault.General.QUARTERMASTER ? Hoard.strongbox(c) : null;
            dev.eternalblade2.vault.Vaults.ensure(level, general, c, size[0], size[1], strongbox);
        }
    }

    /** The middle of the Menagerie; empty if the world has none. */
    public Optional<BlockPos> menagerieCenter(ServerLevel level) {
        return menagerie.gate.map(gate -> new Canvas(level, gate, menagerie.back).pos(0, 0, Menagerie.DEPTH / 2));
    }

    /** The middle of the Signal Spire's hall; empty if the world has none. */
    public Optional<BlockPos> spireCenter(ServerLevel level) {
        return spire.gate.map(gate -> new Canvas(level, gate, spire.back).pos(0, 0, SignalSpire.CENTER_Z));
    }

    /** Whether the Herald has fallen: until it has, the transmitter won't light. */
    public boolean heraldDefeated() {
        return spire.heraldDefeated;
    }

    public void markHeraldDefeated() {
        if (spire.heraldDefeated) return;
        spire.heraldDefeated = true;
        setDirty();
    }

    /** The transmitter is lit: the plans for the way out are sent, and go to every player (onPlayerTick). */
    public void markTransmitterLit() {
        if (spire.transmitterLit) return;
        spire.transmitterLit = true;
        setDirty();
    }

    /** The middle of the Waystation's deck; empty if the world has none. */
    public Optional<BlockPos> waystationCenter(ServerLevel level) {
        return waystation.gate.map(gate -> new Canvas(level, gate, waystation.back).pos(0, 0, Waystation.CENTER_Z));
    }

    /** The Wayfinder has fallen: the Waystation's network rises. */
    public void markWayfinderDefeated(ServerLevel level) {
        if (waystation.wayfinderDefeated) return;
        waystation.wayfinderDefeated = true;
        setDirty();
        buildNetwork(level);
    }

    /** The middle of the Bastion; empty if the world has none. */
    public Optional<BlockPos> bastionCenter(ServerLevel level) {
        return bastion.gate.map(gate -> new Canvas(level, gate, bastion.back).pos(0, 0, Bastion.DEPTH / 2));
    }

    public void markSiegebreakerDefeated() {
        if (bastion.siegebreakerDefeated) return;
        bastion.siegebreakerDefeated = true;
        setDirty();
    }

    public void markBeastmasterDefeated() {
        if (menagerie.beastmasterDefeated) return;
        menagerie.beastmasterDefeated = true;
        setDirty();
    }

    /** The middle of the Sealed Garden; empty if the world has none. */
    public Optional<BlockPos> gardenCenter(ServerLevel level) {
        return garden.gate.map(gate -> new Canvas(level, gate, garden.back).pos(0, 0, Garden.DEPTH / 2));
    }

    public void markGardenerDefeated() {
        if (garden.gardenerDefeated) return;
        garden.gardenerDefeated = true;
        if (garden.state == GARDEN_SEALED) garden.state = GARDEN_CLEARING;
        setDirty();
    }

    /** The Crucible, laid out from its gate, once built; empty before, or if the world has none. */
    public Optional<Canvas> crucibleCanvas(ServerLevel level) {
        return crucible.built ? crucible.gate.map(gate -> new Canvas(level, gate, crucible.back)) : Optional.empty();
    }

    /** The middle of the Crucible; empty if the world has none. */
    public Optional<BlockPos> crucibleCenter(ServerLevel level) {
        return crucible.gate.map(gate -> new Canvas(level, gate, crucible.back).pos(0, 0, Crucible.DEPTH / 2));
    }

    public boolean lordDefeated() {
        return crucible.lordDefeated;
    }

    public void markLordDefeated() {
        if (crucible.lordDefeated) return;
        crucible.lordDefeated = true;
        setDirty();
    }

    public boolean smithDefeated() {
        return smithDefeated;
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

    /** The middle of the Drowned Foundry; empty if the world has none. */
    public Optional<BlockPos> foundryCenter(ServerLevel level) {
        return foundry.map(gate -> new Canvas(level, gate, foundryBack).pos(0, 0, Foundry.DEPTH / 2));
    }

    public void markSmithDefeated() {
        if (smithDefeated) return;
        smithDefeated = true;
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
        if (sites.foundry.isEmpty()) planFoundry(level, sites);
        if (sites.crucible.gate.isEmpty()) planCrucible(level, sites);
        if (sites.garden.gate.isEmpty()) planGarden(level, sites);
        if (sites.menagerie.gate.isEmpty()) planMenagerie(level, sites);
        if (sites.bastion.gate.isEmpty()) planBastion(level, sites);
        if (sites.waystation.gate.isEmpty()) planWaystation(level, sites);
        if (sites.spire.gate.isEmpty()) planSpire(level, sites);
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

    /**
     * Whether the Stokehold's footprint, and 12 blocks round it, is all Ashen Reach: a little way off the Blight's edge,
     * and clear of any sea's shore, the Cinderfields, the Glow, the Endless Gale, the Lightless and the Shattered Heights.
     */
    private static boolean allAshenReach(ServerLevel level, Canvas plan) {
        return allRegion(level, plan, Stokehold.HALF_WIDTH, Stokehold.DEPTH, 12, (region, sea, cinder, glow, gale, lightless) ->
                region >= FoldBiomeSource.BLIGHT_BELOW + 0.03F && sea < FoldBiomeSource.SHORE_BELOW && cinder < FoldBiomeSource.CINDER_EDGE
                        && glow < FoldBiomeSource.GLOW_EDGE && gale < FoldBiomeSource.GALE_EDGE && lightless < FoldBiomeSource.LIGHTLESS_EDGE
                        && lightless > FoldBiomeSource.HEIGHTS_EDGE);
    }

    /**
     * Whether the Hoard's footprint, and 8 blocks round it, is all deep in the Blight, where its ground is all marsh
     * (the Blight wins over any sea or Cinderfields there).
     */
    private static boolean allMarsh(ServerLevel level, Canvas plan) {
        return allRegion(level, plan, Hoard.HALF_WIDTH, Hoard.DEPTH, 8, (region, sea, cinder, glow, gale, lightless) -> region < FoldBiomeSource.MARSH_BELOW);
    }

    /**
     * Whether the biome noises ({@link FoldBiomeSource#region}, {@link FoldBiomeSource#sea}, {@link FoldBiomeSource#cinder},
     * {@link FoldBiomeSource#glow}, {@link FoldBiomeSource#gale}, {@link FoldBiomeSource#lightless}) pass {@code test}
     * all over a fortress's footprint and {@code margin} blocks round it, sampled every 8 blocks.
     */
    /** A test on the Fold's biome noises at a point: region (the Blight), sea, cinder, glow, gale and lightless. */
    private interface RegionTest {
        boolean test(float region, float sea, float cinder, float glow, float gale, float lightless);
    }

    private static boolean allRegion(ServerLevel level, Canvas plan, int halfWidth, int depth, int margin, RegionTest test) {
        return allRegion(level, plan, halfWidth, depth, margin, false, test);
    }

    /** As {@link #allRegion}, but every fortress keeps clear of the Seam, unless {@code inSeam} (the Seam's own). */
    private static boolean allRegion(ServerLevel level, Canvas plan, int halfWidth, int depth, int margin, boolean inSeam, RegionTest test) {
        var sampler = level.getChunkSource().randomState().sampler();
        for (int x = -halfWidth - margin; x <= halfWidth + margin; x += 8) {
            for (int z = -margin; z <= depth + margin; z += 8) {
                BlockPos at = plan.pos(x, 0, z);
                int qx = at.getX() >> 2, qy = at.getY() >> 2, qz = at.getZ() >> 2;
                if (!inSeam && FoldBiomeSource.region(sampler, qx, qy, qz) > FoldBiomeSource.SEAM_EDGE) return false;
                if (!test.test(FoldBiomeSource.region(sampler, qx, qy, qz), FoldBiomeSource.sea(sampler, qx, qy, qz),
                        FoldBiomeSource.cinder(sampler, qx, qy, qz), FoldBiomeSource.glow(sampler, qx, qy, qz),
                        FoldBiomeSource.gale(sampler, qx, qy, qz), FoldBiomeSource.lightless(sampler, qx, qy, qz))) return false;
            }
        }
        return true;
    }

    /**
     * The Hoard's site: the nearest place to the world spawn, searched ring by ring out to {@link #HOARD_SEARCH}
     * blocks, where all of it and 8 blocks round it lie in the Blight's marsh, its gate facing the spawn.
     */
    /**
     * The Drowned Foundry's site: the nearest place to the world spawn, searched ring by ring out to
     * {@link #FOUNDRY_SEARCH} blocks, where all of it and 10 blocks round it lie deep in a Static Sea, its gate facing
     * the spawn.
     */
    private static void planFoundry(ServerLevel level, FortressSites sites) {
        BlockPos spawn = level.getRespawnData().pos();
        for (int distance = 160; distance <= FOUNDRY_SEARCH; distance += 64) {
            int steps = Math.max(8, (int) (2 * Math.PI * distance / 64));
            for (int step = 0; step < steps; step++) {
                double angle = step * Math.PI * 2 / steps;
                int dx = (int) Math.round(Math.cos(angle) * distance), dz = (int) Math.round(Math.sin(angle) * distance);
                Direction back = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                BlockPos gate = new BlockPos(spawn.getX() + dx, 24, spawn.getZ() + dz);
                if (!allRegion(level, new Canvas(level, gate, back), Foundry.HALF_WIDTH, Foundry.DEPTH, 10, (region, sea, cinder, glow, gale, lightless) -> sea > FOUNDRY_SEA && region > FoldBiomeSource.BLIGHT_BELOW + 0.05F)) continue;
                sites.foundry = Optional.of(gate);
                sites.foundryBack = back;
                sites.setDirty();
                EternalBlade2.LOGGER.info("The Drowned Foundry will stand at {}, {}, running {} from its gate", gate.getX(), gate.getZ(), back.getName());
                return;
            }
        }
        EternalBlade2.LOGGER.warn("No deep sea within {} blocks of the spawn: this world has no Drowned Foundry", FOUNDRY_SEARCH);
    }

    /**
     * The Crucible's site: the nearest place to the world spawn, searched ring by ring out to {@link #CRUCIBLE_SEARCH}
     * blocks, where all of it and 10 blocks round it lie well inside the Cinderfields, its gate facing the spawn, on
     * ground that's fairly level and clear of the lava gorges (the terrain's own height, read from the noise, so
     * nothing is generated to look).
     */
    private static void planCrucible(ServerLevel level, FortressSites sites) {
        BlockPos spawn = level.getRespawnData().pos();
        for (int distance = 160; distance <= CRUCIBLE_SEARCH; distance += 64) {
            int steps = Math.max(8, (int) (2 * Math.PI * distance / 64));
            for (int step = 0; step < steps; step++) {
                double angle = step * Math.PI * 2 / steps;
                int dx = (int) Math.round(Math.cos(angle) * distance), dz = (int) Math.round(Math.sin(angle) * distance);
                Direction back = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                BlockPos gate = new BlockPos(spawn.getX() + dx, 64, spawn.getZ() + dz);
                Canvas plan = new Canvas(level, gate, back);
                if (!allRegion(level, plan, Crucible.HALF_WIDTH, Crucible.DEPTH, 10, (region, sea, cinder, glow, gale, lightless) -> cinder > CRUCIBLE_CINDER
                        && sea < FoldBiomeSource.SHORE_BELOW && region > FoldBiomeSource.BLIGHT_BELOW + 0.05F)) continue;
                if (!levelGround(level, plan, Crucible.HALF_WIDTH, Crucible.DEPTH)) continue;
                sites.crucible.gate = Optional.of(gate);
                sites.crucible.back = back;
                sites.setDirty();
                EternalBlade2.LOGGER.info("The Crucible will stand at {}, {}, running {} from its gate", gate.getX(), gate.getZ(), back.getName());
                return;
            }
        }
        EternalBlade2.LOGGER.warn("No Cinderfields within {} blocks of the spawn: this world has no Crucible", CRUCIBLE_SEARCH);
    }

    /**
     * The Sealed Garden's site: the nearest place to the world spawn, out to {@link #GARDEN_SEARCH} blocks, where all
     * of it and 10 blocks round it lie well inside the Glow, on level ground, its gate facing the spawn.
     */
    private static void planGarden(ServerLevel level, FortressSites sites) {
        BlockPos spawn = level.getRespawnData().pos();
        for (int distance = 160; distance <= GARDEN_SEARCH; distance += 64) {
            int steps = Math.max(8, (int) (2 * Math.PI * distance / 64));
            for (int step = 0; step < steps; step++) {
                double angle = step * Math.PI * 2 / steps;
                int dx = (int) Math.round(Math.cos(angle) * distance), dz = (int) Math.round(Math.sin(angle) * distance);
                Direction back = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                BlockPos gate = new BlockPos(spawn.getX() + dx, 64, spawn.getZ() + dz);
                Canvas plan = new Canvas(level, gate, back);
                if (!allRegion(level, plan, Garden.HALF_WIDTH, Garden.DEPTH, 10, (region, sea, cinder, glow, gale, lightless) -> glow > GARDEN_GLOW
                        && sea < FoldBiomeSource.SHORE_BELOW && cinder < FoldBiomeSource.CINDER_EDGE
                        && region > FoldBiomeSource.BLIGHT_BELOW + 0.05F)) continue;
                if (!levelGround(level, plan, Garden.HALF_WIDTH, Garden.DEPTH)) continue;
                sites.garden.gate = Optional.of(gate);
                sites.garden.back = back;
                sites.setDirty();
                EternalBlade2.LOGGER.info("The Sealed Garden will stand at {}, {}, running {} from its gate", gate.getX(), gate.getZ(), back.getName());
                return;
            }
        }
        EternalBlade2.LOGGER.warn("No Glow within {} blocks of the spawn: this world has no Sealed Garden", GARDEN_SEARCH);
    }

    /**
     * The Menagerie's site: the nearest place to the world spawn, out to {@link #MENAGERIE_SEARCH} blocks, where all of
     * it and 8 blocks round it lie inside the Endless Gale, on ground not too rough, its gate facing the spawn.
     */
    private static void planMenagerie(ServerLevel level, FortressSites sites) {
        BlockPos spawn = level.getRespawnData().pos();
        for (int distance = 160; distance <= MENAGERIE_SEARCH; distance += 64) {
            int steps = Math.max(8, (int) (2 * Math.PI * distance / 64));
            for (int step = 0; step < steps; step++) {
                double angle = step * Math.PI * 2 / steps;
                int dx = (int) Math.round(Math.cos(angle) * distance), dz = (int) Math.round(Math.sin(angle) * distance);
                Direction back = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                BlockPos gate = new BlockPos(spawn.getX() + dx, 64, spawn.getZ() + dz);
                Canvas plan = new Canvas(level, gate, back);
                if (!allRegion(level, plan, Menagerie.HALF_WIDTH, Menagerie.DEPTH, 8, (region, sea, cinder, glow, gale, lightless) -> gale > MENAGERIE_GALE
                        && sea < FoldBiomeSource.SHORE_BELOW && cinder < FoldBiomeSource.CINDER_EDGE && glow < FoldBiomeSource.GLOW_EDGE
                        && region > FoldBiomeSource.BLIGHT_BELOW + 0.05F)) continue;
                if (!levelGround(level, plan, Menagerie.HALF_WIDTH, Menagerie.DEPTH, MENAGERIE_ROUGHNESS, MENAGERIE_LOWEST)) continue;
                sites.menagerie.gate = Optional.of(gate);
                sites.menagerie.back = back;
                sites.setDirty();
                EternalBlade2.LOGGER.info("The Menagerie will stand at {}, {}, running {} from its gate", gate.getX(), gate.getZ(), back.getName());
                return;
            }
        }
        EternalBlade2.LOGGER.warn("No Endless Gale within {} blocks of the spawn: this world has no Menagerie", MENAGERIE_SEARCH);
    }

    /**
     * The Bastion's site: the nearest place to the world spawn, out to {@link #BASTION_SEARCH} blocks, where all of it
     * and 8 blocks round it lie inside the Lightless, on level ground, its gate facing the spawn.
     */
    private static void planBastion(ServerLevel level, FortressSites sites) {
        BlockPos spawn = level.getRespawnData().pos();
        for (int distance = 160; distance <= BASTION_SEARCH; distance += 64) {
            int steps = Math.max(8, (int) (2 * Math.PI * distance / 64));
            for (int step = 0; step < steps; step++) {
                double angle = step * Math.PI * 2 / steps;
                int dx = (int) Math.round(Math.cos(angle) * distance), dz = (int) Math.round(Math.sin(angle) * distance);
                Direction back = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                BlockPos gate = new BlockPos(spawn.getX() + dx, 64, spawn.getZ() + dz);
                Canvas plan = new Canvas(level, gate, back);
                if (!allRegion(level, plan, Bastion.HALF_WIDTH, Bastion.DEPTH, 8, (region, sea, cinder, glow, gale, lightless) -> lightless > BASTION_LIGHTLESS
                        && sea < FoldBiomeSource.SHORE_BELOW && cinder < FoldBiomeSource.CINDER_EDGE && glow < FoldBiomeSource.GLOW_EDGE
                        && gale < FoldBiomeSource.GALE_EDGE && region > FoldBiomeSource.BLIGHT_BELOW + 0.05F)) continue;
                if (!levelGround(level, plan, Bastion.HALF_WIDTH, Bastion.DEPTH, BASTION_ROUGHNESS, BASTION_LOWEST)) continue;
                sites.bastion.gate = Optional.of(gate);
                sites.bastion.back = back;
                sites.setDirty();
                EternalBlade2.LOGGER.info("The Bastion will stand at {}, {}, running {} from its gate", gate.getX(), gate.getZ(), back.getName());
                return;
            }
        }
        EternalBlade2.LOGGER.warn("No Lightless within {} blocks of the spawn: this world has no Bastion", BASTION_SEARCH);
    }

    /**
     * The Waystation's site: the nearest place to the world spawn, out to {@link #WAYSTATION_SEARCH} blocks, where all
     * of it and 8 blocks round it lie out over the Shattered Heights' void, its pier facing the spawn. It hangs at
     * {@link Waystation#DECK_Y} whatever is below.
     */
    private static void planWaystation(ServerLevel level, FortressSites sites) {
        BlockPos spawn = level.getRespawnData().pos();
        for (int distance = 160; distance <= WAYSTATION_SEARCH; distance += 64) {
            int steps = Math.max(8, (int) (2 * Math.PI * distance / 64));
            for (int step = 0; step < steps; step++) {
                double angle = step * Math.PI * 2 / steps;
                int dx = (int) Math.round(Math.cos(angle) * distance), dz = (int) Math.round(Math.sin(angle) * distance);
                Direction back = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                BlockPos gate = new BlockPos(spawn.getX() + dx, Waystation.DECK_Y, spawn.getZ() + dz);
                Canvas plan = new Canvas(level, gate, back);
                if (!allRegion(level, plan, Waystation.HALF_WIDTH, Waystation.DEPTH, 8, (region, sea, cinder, glow, gale, lightless) -> lightless < WAYSTATION_LIGHTLESS
                        && sea < FoldBiomeSource.SHORE_BELOW && cinder < FoldBiomeSource.CINDER_EDGE && glow < FoldBiomeSource.GLOW_EDGE
                        && gale < FoldBiomeSource.GALE_EDGE && region > FoldBiomeSource.BLIGHT_BELOW + 0.05F)) continue;
                sites.waystation.gate = Optional.of(gate);
                sites.waystation.back = back;
                sites.setDirty();
                EternalBlade2.LOGGER.info("The Waystation will stand at {}, {}, running {} from its gate", gate.getX(), gate.getZ(), back.getName());
                return;
            }
        }
        EternalBlade2.LOGGER.warn("No Shattered Heights within {} blocks of the spawn: this world has no Waystation", WAYSTATION_SEARCH);
    }

    /**
     * The Signal Spire's site: the nearest place to the world spawn, out to {@link #SPIRE_SEARCH} blocks, where all of it
     * and 6 blocks round it lie well inside the Seam, its gate facing the spawn. The Seam's ground is all shards and
     * cracks, so it isn't asked to be level: the Spire clears its own court and stands on its own plinth.
     */
    private static void planSpire(ServerLevel level, FortressSites sites) {
        BlockPos spawn = level.getRespawnData().pos();
        for (int distance = 192; distance <= SPIRE_SEARCH; distance += 64) {
            int steps = Math.max(8, (int) (2 * Math.PI * distance / 64));
            for (int step = 0; step < steps; step++) {
                double angle = step * Math.PI * 2 / steps;
                int dx = (int) Math.round(Math.cos(angle) * distance), dz = (int) Math.round(Math.sin(angle) * distance);
                Direction back = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                BlockPos gate = new BlockPos(spawn.getX() + dx, 64, spawn.getZ() + dz);
                Canvas plan = new Canvas(level, gate, back);
                if (!allRegion(level, plan, SignalSpire.HALF_WIDTH, SignalSpire.DEPTH, 6, true,
                        (region, sea, cinder, glow, gale, lightless) -> region > SPIRE_REGION)) continue;
                sites.spire.gate = Optional.of(gate);
                sites.spire.back = back;
                sites.setDirty();
                EternalBlade2.LOGGER.info("The Signal Spire will stand at {}, {}, running {} from its gate", gate.getX(), gate.getZ(), back.getName());
                return;
            }
        }
        EternalBlade2.LOGGER.warn("No Seam within {} blocks of the spawn: this world has no Signal Spire", SPIRE_SEARCH);
    }

    /** Whether the ground under a fortress, and just in front of its gate, is all high and fairly level, sampled every 8 blocks. */
    private static boolean levelGround(ServerLevel level, Canvas plan, int halfWidth, int depth) {
        return levelGround(level, plan, halfWidth, depth, CRUCIBLE_ROUGHNESS, CRUCIBLE_LOWEST);
    }

    /** {@link #levelGround(ServerLevel, Canvas, int, int)} with its own limits: the most the ground may rise and fall, and the least it may be. */
    private static boolean levelGround(ServerLevel level, Canvas plan, int halfWidth, int depth, int roughness, int lowest) {
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int x = -halfWidth; x <= halfWidth; x += 8) {
            for (int z = -8; z <= depth; z += 8) {
                int ground = groundAt(level, plan.pos(x, 0, z));
                low = Math.min(low, ground);
                high = Math.max(high, ground);
                if (low < lowest || high - low > roughness) return false;
            }
        }
        return true;
    }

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
        sites.buildFoundry(level);
        sites.wakeSmith(level);
        sites.drainFoundry(level);
        sites.buildCrucible(level);
        sites.wakeLord(level);
        sites.buildGarden(level);
        sites.wakeGardener(level);
        sites.clearGarden(level);
        sites.buildMenagerie(level);
        sites.wakeBeastmaster(level);
        sites.stockMenagerie(level);
        sites.buildBastion(level);
        sites.wakeSiegebreaker(level);
        sites.buildWaystation(level);
        sites.wakeWayfinder(level);
        sites.buildSpire(level);
        sites.wakeHerald(level);
        if (level.getGameTime() % 40 == 0) {
            sites.buildVaults(level);
            sites.buildGate(level);
        }
        if (level.getGameTime() % 200 == 0) sites.extendNetwork(level, false);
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
     * Once a general has fallen, tells each player, wherever they are and whenever they next play, once a player, and
     * has Ada point the way on. Its Relic wakes at its fortress's vault, for its Core (vault/Vaults).
     */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameTime() % 20 != 0) return;
        FortressSites sites = get(player.level().getServer());
        int spoils = player.getData(ModAttachments.SPOILS);
        if (sites.stokerDefeated && (spoils & STOKER_SPOILS) == 0) {
            spoils |= STOKER_SPOILS;
            player.setData(ModAttachments.SPOILS, spoils);
            player.sendSystemMessage(Component.translatable("message.eternalblade2.stoker.falls"));
            if (!sites.relayLit) Ada.stokerFallen(player);
        }
        if (sites.quartermasterDefeated && (spoils & QUARTERMASTER_SPOILS) == 0) {
            spoils |= QUARTERMASTER_SPOILS;
            player.setData(ModAttachments.SPOILS, spoils);
            player.sendSystemMessage(Component.translatable("message.eternalblade2.quartermaster.falls"));
            Optional<BlockPos> foundry = sites.foundryCenter(player.level());
            if (foundry.isPresent()) {
                Ada.say(player, sites.relayLit ? "ada.eternalblade2.foundry" : "ada.eternalblade2.fragment.foundry", !sites.relayLit,
                        Ada.direction(player, foundry));
            }
        }
        if (sites.smithDefeated && (spoils & SMITH_SPOILS) == 0) {
            spoils |= SMITH_SPOILS;
            player.setData(ModAttachments.SPOILS, spoils);
            player.sendSystemMessage(Component.translatable("message.eternalblade2.smith.falls"));
            Optional<BlockPos> crucible = sites.crucibleCenter(player.level());
            if (crucible.isPresent()) {
                Ada.say(player, sites.relayLit ? "ada.eternalblade2.crucible" : "ada.eternalblade2.fragment.crucible", !sites.relayLit,
                        Ada.direction(player, crucible));
            }
        }
        if (sites.crucible.lordDefeated && (spoils & LORD_SPOILS) == 0) {
            spoils |= LORD_SPOILS;
            player.setData(ModAttachments.SPOILS, spoils);
            player.sendSystemMessage(Component.translatable("message.eternalblade2.crucible_lord.falls"));
            Optional<BlockPos> garden = sites.gardenCenter(player.level());
            if (garden.isPresent()) {
                Ada.say(player, sites.relayLit ? "ada.eternalblade2.garden" : "ada.eternalblade2.fragment.garden", !sites.relayLit,
                        Ada.direction(player, garden));
            }
        }
        if (sites.garden.gardenerDefeated && (spoils & GARDENER_SPOILS) == 0) {
            spoils |= GARDENER_SPOILS;
            player.setData(ModAttachments.SPOILS, spoils);
            player.sendSystemMessage(Component.translatable("message.eternalblade2.gardener.falls"));
            Optional<BlockPos> menagerie = sites.menagerieCenter(player.level());
            if (menagerie.isPresent()) {
                Ada.say(player, sites.relayLit ? "ada.eternalblade2.menagerie" : "ada.eternalblade2.fragment.menagerie", !sites.relayLit,
                        Ada.direction(player, menagerie));
            }
        }
        if (sites.menagerie.beastmasterDefeated && (spoils & BEASTMASTER_SPOILS) == 0) {
            spoils |= BEASTMASTER_SPOILS;
            player.setData(ModAttachments.SPOILS, spoils);
            player.sendSystemMessage(Component.translatable("message.eternalblade2.beastmaster.falls"));
            Optional<BlockPos> bastion = sites.bastionCenter(player.level());
            if (bastion.isPresent()) {
                Ada.say(player, sites.relayLit ? "ada.eternalblade2.bastion" : "ada.eternalblade2.fragment.bastion", !sites.relayLit,
                        Ada.direction(player, bastion));
            }
        }
        if (sites.bastion.siegebreakerDefeated && (spoils & SIEGEBREAKER_SPOILS) == 0) {
            spoils |= SIEGEBREAKER_SPOILS;
            player.setData(ModAttachments.SPOILS, spoils);
            player.sendSystemMessage(Component.translatable("message.eternalblade2.siegebreaker.falls"));
            Optional<BlockPos> station = sites.waystationCenter(player.level());
            if (station.isPresent()) {
                Ada.say(player, sites.relayLit ? "ada.eternalblade2.waystation" : "ada.eternalblade2.fragment.waystation", !sites.relayLit,
                        Ada.direction(player, station));
            }
        }
        if (sites.waystation.wayfinderDefeated && (spoils & WAYFINDER_SPOILS) == 0) {
            spoils |= WAYFINDER_SPOILS;
            player.setData(ModAttachments.SPOILS, spoils);
            player.sendSystemMessage(Component.translatable("message.eternalblade2.wayfinder.falls"));
            Ada.say(player, sites.relayLit ? "ada.eternalblade2.dynamo_heart" : "ada.eternalblade2.fragment.dynamo_heart", !sites.relayLit);
            Optional<BlockPos> tower = sites.spireCenter(player.level());
            if (tower.isPresent()) {
                Ada.say(player, sites.relayLit ? "ada.eternalblade2.spire" : "ada.eternalblade2.fragment.spire", !sites.relayLit,
                        Ada.direction(player, tower));
            }
        }
        if (sites.spire.heraldDefeated && (spoils & HERALD_SPOILS) == 0) {
            spoils |= HERALD_SPOILS;
            player.setData(ModAttachments.SPOILS, spoils);
            player.sendSystemMessage(Component.translatable("message.eternalblade2.herald.falls"));
            Ada.say(player, sites.relayLit ? "ada.eternalblade2.transmitter" : "ada.eternalblade2.fragment.transmitter", !sites.relayLit);
        }
        if (sites.spire.transmitterLit && (spoils & PLANS_SPOILS) == 0) {
            player.setData(ModAttachments.SPOILS, spoils | PLANS_SPOILS);
            ItemStack plans = new ItemStack(ModItems.THE_WAY_OUT.get());
            if (!player.getInventory().add(plans)) player.drop(plans, false);
            player.sendSystemMessage(Component.translatable("message.eternalblade2.transmitter.plans"));
            Ada.say(player, "ada.eternalblade2.way_out", false);
        }
    }

    /** The Foundry's walls, from 2 below its floor to 3 over its roof: who is inside, and where the Smith may be. */
    private AABB foundryBox(ServerLevel level) {
        Canvas c = new Canvas(level, foundry.orElseThrow(), foundryBack);
        return new AABB(Vec3.atLowerCornerOf(c.pos(-Foundry.HALF_WIDTH - 1, -2, -1)),
                Vec3.atLowerCornerOf(c.pos(Foundry.HALF_WIDTH + 1, Foundry.HEIGHT + 3, Foundry.DEPTH + 1)));
    }

    /**
     * Builds the Drowned Foundry, flooded, once every chunk under it is loaded: its floor just above the highest of the
     * sea floor under it, and its roof kept below the surface.
     */
    private void buildFoundry(ServerLevel level) {
        if (foundryState != FOUNDRY_PLANNED || foundry.isEmpty()) return;
        Canvas plan = new Canvas(level, foundry.get(), foundryBack);
        if (!loaded(level, plan, Foundry.HALF_WIDTH + 1, -8, Foundry.DEPTH + 1)) return;
        int floor = Integer.MIN_VALUE;
        for (int x = -Foundry.HALF_WIDTH; x <= Foundry.HALF_WIDTH; x += Foundry.HALF_WIDTH) {
            for (int z = 0; z <= Foundry.DEPTH; z += Foundry.DEPTH / 2) floor = Math.max(floor, groundAt(level, plan.pos(x, 0, z)));
        }
        floor = Math.min(floor, level.getSeaLevel() - Foundry.HEIGHT - 4);
        BlockPos gate = foundry.get().atY(floor);
        Foundry.build(new Canvas(level, gate, foundryBack), level.getSeaLevel());
        foundry = Optional.of(gate);
        foundryState = FOUNDRY_FLOODED;
        setDirty();
    }

    private static boolean loaded(ServerLevel level, Canvas plan, int halfWidth, int front, int back) {
        BlockPos a = plan.pos(-halfWidth, 0, front), b = plan.pos(halfWidth, 0, back);
        return level.hasChunksAt(Math.min(a.getX(), b.getX()), Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), Math.max(a.getZ(), b.getZ()));
    }

    /** Wakes the Drowned Smith in its forge hall the first time a player walks into the Foundry, and not again once it's fallen. */
    /**
     * Whether every chunk {@code box} touches has its entities loaded: until then a search there can't see a general
     * already woken, and a wake would wake another.
     */
    static boolean entitiesLoaded(ServerLevel level, AABB box) {
        for (int cx = Mth.floor(box.minX) >> 4; cx <= Mth.floor(box.maxX) >> 4; cx++) {
            for (int cz = Mth.floor(box.minZ) >> 4; cz <= Mth.floor(box.maxZ) >> 4; cz++) {
                if (!level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.pack(cx, cz))) return false;
            }
        }
        return true;
    }

    private void wakeSmith(ServerLevel level) {
        if (smithDefeated || foundryState == FOUNDRY_PLANNED || foundry.isEmpty()) return;
        AABB box = foundryBox(level);
        List<ServerPlayer> inside = level.getEntitiesOfClass(ServerPlayer.class, box, player -> !player.isSpectator() && player.isAlive());
        Canvas c = new Canvas(level, foundry.get(), foundryBack);
        // One woken before it had its trial is given it.
        if (!entitiesLoaded(level, box.inflate(EternalGeneral.LEASH + 8))) return;
        List<DrownedSmith> awake = level.getEntitiesOfClass(DrownedSmith.class, box.inflate(EternalGeneral.LEASH + 8));
        for (DrownedSmith old : awake) {
            if (!old.hasTrial()) old.setTrialArena(Foundry.arena(c));
        }
        if (inside.isEmpty() || !awake.isEmpty()) return;
        spawnSmith(level, c, inside);
    }

    /** Wakes the Drowned Smith in its fortress, set up for its fight (and its trial); {@code inside} hear it wake. An echo's too. */
    private net.minecraft.world.entity.@org.jspecify.annotations.Nullable LivingEntity spawnSmith(ServerLevel level, Canvas c, List<ServerPlayer> inside) {
        DrownedSmith smith = ModEntities.DROWNED_SMITH.get().create(level, EntitySpawnReason.EVENT);
        if (smith == null) return null;
        BlockPos at = c.pos(0, 1, Foundry.SMITH_SPAWN);
        smith.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, c.front.toYRot(), 0.0F);
        smith.setHome(at);
        smith.setTrialArena(Foundry.arena(c));
        level.addFreshEntity(smith);
        level.playSound(null, at, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 4.0F, 0.4F);
        for (ServerPlayer player : inside) player.sendSystemMessage(Component.translatable("message.eternalblade2.smith.wakes"));
        return smith;
    }

    /** The next layer of the Foundry's water to drain, from the roof down; not saved, so a restart begins again at the top. */
    private int drainLayer = Foundry.INNER_TOP;

    /**
     * Once the Smith has fallen, drains the Foundry a layer a second, from the roof down: the sea taken out, waterlogged
     * things dried. The tide veil keeps it dry after.
     */
    private void drainFoundry(ServerLevel level) {
        if (!smithDefeated || foundryState != FOUNDRY_FLOODED || foundry.isEmpty()) return;
        Canvas c = new Canvas(level, foundry.get(), foundryBack);
        if (!loaded(level, c, Foundry.HALF_WIDTH, 0, Foundry.DEPTH)) return;
        for (int x = -Foundry.INNER_HALF; x <= Foundry.INNER_HALF; x++) {
            for (int z = 1; z <= Foundry.INNER_DEPTH; z++) {
                BlockPos at = c.pos(x, drainLayer, z);
                BlockState dry = Foundry.drained(level.getBlockState(at));
                if (dry != null) level.setBlock(at, dry, Block.UPDATE_CLIENTS);
            }
        }
        BlockPos middle = c.pos(0, drainLayer, Foundry.DEPTH / 2);
        level.playSound(null, middle, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 3.0F, 0.6F);
        if (drainLayer == Foundry.INNER_TOP) {
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, foundryBox(level))) {
                player.sendSystemMessage(Component.translatable("message.eternalblade2.foundry.draining"));
            }
        }
        if (--drainLayer >= 0) return;
        foundryState = FOUNDRY_DRAINED;
        setDirty();
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, foundryBox(level))) {
            player.sendSystemMessage(Component.translatable("message.eternalblade2.foundry.drained"));
        }
    }

    /** Builds the Crucible once every chunk under it is loaded, its floor just above the highest of the ground under it. */
    private void buildCrucible(ServerLevel level) {
        if (crucible.built || crucible.gate.isEmpty()) return;
        Canvas plan = new Canvas(level, crucible.gate.get(), crucible.back);
        if (!loaded(level, plan, Crucible.HALF_WIDTH + 1, -Crucible.MAX_STEPS - 2, Crucible.DEPTH + 1)) return;
        int floor = Integer.MIN_VALUE;
        for (int x = -Crucible.HALF_WIDTH; x <= Crucible.HALF_WIDTH; x += Crucible.HALF_WIDTH / 2) {
            for (int z = 0; z <= Crucible.DEPTH; z += Crucible.DEPTH / 4) floor = Math.max(floor, groundAt(level, plan.pos(x, 0, z)));
        }
        BlockPos gate = crucible.gate.get().atY(floor);
        Crucible.build(new Canvas(level, gate, crucible.back));
        crucible.gate = Optional.of(gate);
        crucible.built = true;
        setDirty();
    }

    /** The Crucible's walls, from 2 below its floor to 3 over its roof. */
    private AABB crucibleBox(Canvas c) {
        return new AABB(Vec3.atLowerCornerOf(c.pos(-Crucible.HALF_WIDTH - 1, -2, -1)),
                Vec3.atLowerCornerOf(c.pos(Crucible.HALF_WIDTH + 1, Crucible.HEIGHT + 3, Crucible.DEPTH + 1)));
    }

    /**
     * Brings the Crucible Lord up out of its crucible the first time a player walks into the Crucible, and again if it's
     * been lost before it was beaten. Its feed valves are opened as it wakes.
     */
    private void wakeLord(ServerLevel level) {
        if (crucible.lordDefeated || !crucible.built || crucible.gate.isEmpty()) return;
        Canvas c = new Canvas(level, crucible.gate.get(), crucible.back);
        AABB box = crucibleBox(c);
        List<ServerPlayer> inside = level.getEntitiesOfClass(ServerPlayer.class, box, player -> !player.isSpectator() && player.isAlive());
        // One woken before it had its trial is given it.
        if (!entitiesLoaded(level, box.inflate(EternalGeneral.LEASH + 8))) return;
        List<CrucibleLord> awake = level.getEntitiesOfClass(CrucibleLord.class, box.inflate(EternalGeneral.LEASH + 8));
        for (CrucibleLord old : awake) {
            if (!old.hasTrial()) old.setTrialArena(Crucible.arena(c));
        }
        if (inside.isEmpty() || !awake.isEmpty()) return;
        spawnLord(level, c, inside);
    }

    /** Wakes the Crucible Lord in its fortress, set up for its fight (and its trial); {@code inside} hear it wake. An echo's too. */
    private net.minecraft.world.entity.@org.jspecify.annotations.Nullable LivingEntity spawnLord(ServerLevel level, Canvas c, List<ServerPlayer> inside) {
        CrucibleLord lord = ModEntities.CRUCIBLE_LORD.get().create(level, EntitySpawnReason.EVENT);
        if (lord == null) return null;
        BlockPos at = c.pos(0, 1, Crucible.LORD_SPAWN);
        lord.snapTo(at.getX() + 0.5, at.getY() - 1, at.getZ() + 0.5, c.front.toYRot(), 0.0F);
        lord.setHome(at);
        List<BlockPos> valves = new java.util.ArrayList<>();
        for (int[] valve : Crucible.VALVES) {
            BlockPos pos = c.pos(valve[0], valve[1], valve[2]);
            valves.add(pos);
            BlockState state = level.getBlockState(pos);
            if (state.is(dev.eternalblade2.registry.ModBlocks.FEED_VALVE.get())) {
                level.setBlock(pos, state.setValue(FeedValveBlock.OPEN, true), Block.UPDATE_ALL);
            }
        }
        lord.setValves(valves);
        lord.setTrialArena(Crucible.arena(c));
        level.addFreshEntity(lord);
        level.playSound(null, at, SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 4.0F, 0.3F);
        level.playSound(null, at, SoundEvents.LAVA_POP, SoundSource.HOSTILE, 4.0F, 0.5F);
        for (ServerPlayer player : inside) player.sendSystemMessage(Component.translatable("message.eternalblade2.crucible_lord.wakes"));
        return lord;
    }

    /** Builds the Sealed Garden once every chunk under it is loaded, its floor just above the highest of the ground under it. */
    private void buildGarden(ServerLevel level) {
        if (garden.state != GARDEN_PLANNED || garden.gate.isEmpty()) return;
        Canvas plan = new Canvas(level, garden.gate.get(), garden.back);
        if (!loaded(level, plan, Garden.HALF_WIDTH + 1, -Garden.MAX_STEPS - 2, Garden.DEPTH + 1)) return;
        int floor = Integer.MIN_VALUE;
        for (int x = -Garden.HALF_WIDTH; x <= Garden.HALF_WIDTH; x += Garden.HALF_WIDTH / 2) {
            for (int z = 0; z <= Garden.DEPTH; z += Garden.DEPTH / 4) floor = Math.max(floor, groundAt(level, plan.pos(x, 0, z)));
        }
        BlockPos gate = garden.gate.get().atY(floor);
        Garden.build(new Canvas(level, gate, garden.back));
        garden.gate = Optional.of(gate);
        garden.state = garden.gardenerDefeated ? GARDEN_CLEARING : GARDEN_SEALED;
        setDirty();
    }

    /** The Garden's walls, from 2 below its floor to 3 over its roof. */
    private static AABB gardenBox(Canvas c) {
        return new AABB(Vec3.atLowerCornerOf(c.pos(-Garden.HALF_WIDTH - 1, -2, -1)),
                Vec3.atLowerCornerOf(c.pos(Garden.HALF_WIDTH + 1, Garden.HEIGHT + 3, Garden.DEPTH + 1)));
    }

    /** Brings the Gardener out of its arbour the first time a player walks into the Garden, and again if it's been lost before it was beaten. */
    private void wakeGardener(ServerLevel level) {
        if (garden.gardenerDefeated || garden.state == GARDEN_PLANNED || garden.gate.isEmpty()) return;
        Canvas c = new Canvas(level, garden.gate.get(), garden.back);
        AABB box = gardenBox(c);
        List<ServerPlayer> inside = level.getEntitiesOfClass(ServerPlayer.class, box, player -> !player.isSpectator() && player.isAlive());
        // One woken before it had its trial is given it.
        if (!entitiesLoaded(level, box.inflate(EternalGeneral.LEASH + 8))) return;
        List<Gardener> awake = level.getEntitiesOfClass(Gardener.class, box.inflate(EternalGeneral.LEASH + 8));
        for (Gardener old : awake) {
            if (!old.hasTrial()) {
                Garden.placeLamp(c);
                old.setTrialArena(Garden.arena(c));
            }
        }
        if (inside.isEmpty() || !awake.isEmpty()) return;
        spawnGardener(level, c, inside);
    }

    /** Wakes the Gardener in its fortress, set up for its fight (and its trial); {@code inside} hear it wake. An echo's too. */
    private net.minecraft.world.entity.@org.jspecify.annotations.Nullable LivingEntity spawnGardener(ServerLevel level, Canvas c, List<ServerPlayer> inside) {
        Gardener gardener = ModEntities.GARDENER.get().create(level, EntitySpawnReason.EVENT);
        if (gardener == null) return null;
        BlockPos at = c.pos(0, 1, Garden.GARDENER_SPAWN - 4);
        gardener.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, c.front.toYRot(), 0.0F);
        gardener.setHome(at);
        Garden.placeLamp(c);
        gardener.setTrialArena(Garden.arena(c));
        level.addFreshEntity(gardener);
        level.playSound(null, at, SoundEvents.CREAKING_ACTIVATE, SoundSource.HOSTILE, 4.0F, 0.5F);
        for (ServerPlayer player : inside) player.sendSystemMessage(Component.translatable("message.eternalblade2.gardener.wakes"));
        return gardener;
    }

    /** The next row of the glasshouse to clear; not saved, so a restart begins again at the first. */
    private int clearRow = Garden.FIRST_ROW;

    /**
     * Once the Gardener has fallen, clears the glasshouse's sealed glass a row a second, from the front, letting the
     * light in, and sprouts each row's beds a second after its glass clears.
     */
    private void clearGarden(ServerLevel level) {
        if (garden.state != GARDEN_CLEARING || garden.gate.isEmpty()) return;
        Canvas c = new Canvas(level, garden.gate.get(), garden.back);
        if (!loaded(level, c, Garden.HALF_WIDTH, 0, Garden.DEPTH)) return;
        if (clearRow == Garden.FIRST_ROW) {
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, gardenBox(c))) {
                player.sendSystemMessage(Component.translatable("message.eternalblade2.garden.clearing"));
            }
        }
        // The row cleared a second ago sprouts, now the light has reached it; then the next row's glass clears.
        if (clearRow > Garden.FIRST_ROW) Garden.plantRow(c, clearRow - 1, level.getRandom());
        if (clearRow <= Garden.LAST_ROW) {
            Garden.clearRow(c, clearRow);
            level.playSound(null, c.pos(0, Garden.HEIGHT, clearRow), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 3.0F, 0.8F);
            clearRow++;
            return;
        }
        garden.state = GARDEN_CLEAR;
        setDirty();
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, gardenBox(c))) {
            player.sendSystemMessage(Component.translatable("message.eternalblade2.garden.clear"));
        }
    }

    /** Builds the Menagerie once every chunk under it is loaded, its floor just above the highest of the ground under it. */
    private void buildMenagerie(ServerLevel level) {
        if (menagerie.built || menagerie.gate.isEmpty()) return;
        Canvas plan = new Canvas(level, menagerie.gate.get(), menagerie.back);
        if (!loaded(level, plan, Menagerie.HALF_WIDTH + 2, -Menagerie.MAX_STEPS - 2, Menagerie.DEPTH + 1)) return;
        int floor = Integer.MIN_VALUE;
        for (int x = -Menagerie.HALF_WIDTH; x <= Menagerie.HALF_WIDTH; x += Menagerie.HALF_WIDTH / 2) {
            for (int z = 0; z <= Menagerie.DEPTH; z += Menagerie.DEPTH / 4) floor = Math.max(floor, groundAt(level, plan.pos(x, 0, z)));
        }
        BlockPos gate = menagerie.gate.get().atY(floor);
        Menagerie.build(new Canvas(level, gate, menagerie.back));
        menagerie.gate = Optional.of(gate);
        menagerie.built = true;
        setDirty();
    }

    /** When the Menagerie's pens are stocked (game time, not saved), and how long after it falls (or loads) that is. */
    private long menagerieStockAt = -1;
    private static final int MENAGERIE_STOCK_DELAY = 100;

    /**
     * Once the Beastmaster has fallen, the Fold's eternal animals it kept are let into its pens (Menagerie.stock), as soon
     * as the Menagerie's chunks are loaded, five seconds on (straight after the fight, or the next visit in a world where
     * it fell before there were any); Ada tells anyone there.
     */
    private void stockMenagerie(ServerLevel level) {
        if (!menagerie.beastmasterDefeated || menagerie.pensStocked || !menagerie.built || menagerie.gate.isEmpty()) return;
        Canvas c = new Canvas(level, menagerie.gate.get(), menagerie.back);
        if (!loaded(level, c, Menagerie.HALF_WIDTH + 2, -2, Menagerie.DEPTH + 1)) return;
        // A few seconds after it falls (or after the Menagerie loads), once the dust has settled.
        if (menagerieStockAt < 0) menagerieStockAt = level.getGameTime() + MENAGERIE_STOCK_DELAY;
        if (level.getGameTime() < menagerieStockAt) return;
        int put = Menagerie.stock(c);
        menagerie.pensStocked = true;
        setDirty();
        EternalBlade2.LOGGER.info("The Menagerie's pens stocked: {} animals", put);
        AABB box = new AABB(Vec3.atLowerCornerOf(c.pos(-Menagerie.HALF_WIDTH - 1, -2, -1)),
                Vec3.atLowerCornerOf(c.pos(Menagerie.HALF_WIDTH + 1, Menagerie.HEIGHT + 3, Menagerie.DEPTH + 1)));
        boolean clear = relayLit();
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box, ServerPlayer::isAlive)) {
            dev.eternalblade2.story.Ada.say(player, clear ? "ada.eternalblade2.menagerie.pens" : "ada.eternalblade2.fragment.menagerie.pens", !clear);
        }
    }

    /**
     * Brings the Beastmaster down off its dais the first time a player walks into the Menagerie, and again if it's been
     * lost before it was beaten; the pens are shut as it wakes.
     */
    private void wakeBeastmaster(ServerLevel level) {
        if (menagerie.beastmasterDefeated || !menagerie.built || menagerie.gate.isEmpty()) return;
        Canvas c = new Canvas(level, menagerie.gate.get(), menagerie.back);
        AABB box = new AABB(Vec3.atLowerCornerOf(c.pos(-Menagerie.HALF_WIDTH - 1, -2, -1)),
                Vec3.atLowerCornerOf(c.pos(Menagerie.HALF_WIDTH + 1, Menagerie.HEIGHT + 3, Menagerie.DEPTH + 1)));
        List<ServerPlayer> inside = level.getEntitiesOfClass(ServerPlayer.class, box, player -> !player.isSpectator() && player.isAlive());
        // One woken before it had its trial is given it.
        if (!entitiesLoaded(level, box.inflate(EternalGeneral.LEASH + 8))) return;
        List<Beastmaster> awake = level.getEntitiesOfClass(Beastmaster.class, box.inflate(EternalGeneral.LEASH + 8));
        for (Beastmaster old : awake) {
            if (!old.hasTrial()) old.setTrialArena(Menagerie.arena(c));
        }
        if (inside.isEmpty() || !awake.isEmpty()) return;
        spawnBeastmaster(level, c, inside);
    }

    /** Wakes the Beastmaster in its fortress, set up for its fight (and its trial); {@code inside} hear it wake. An echo's too. */
    private net.minecraft.world.entity.@org.jspecify.annotations.Nullable LivingEntity spawnBeastmaster(ServerLevel level, Canvas c, List<ServerPlayer> inside) {
        Beastmaster beastmaster = ModEntities.BEASTMASTER.get().create(level, EntitySpawnReason.EVENT);
        if (beastmaster == null) return null;
        BlockPos at = c.pos(0, 2, Menagerie.BEASTMASTER_SPAWN);
        beastmaster.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, c.front.toYRot(), 0.0F);
        beastmaster.setHome(at);
        List<Menagerie.Pen> pens = Menagerie.pens(c, menagerie.pensStocked);
        for (Menagerie.Pen pen : pens) {
            BlockState gate = level.getBlockState(pen.gate());
            if (gate.getBlock() instanceof net.minecraft.world.level.block.FenceGateBlock) {
                level.setBlock(pen.gate(), gate.setValue(net.minecraft.world.level.block.FenceGateBlock.OPEN, false), Block.UPDATE_ALL);
            }
        }
        beastmaster.setPens(pens);
        beastmaster.setTrialArena(Menagerie.arena(c));
        level.addFreshEntity(beastmaster);
        level.playSound(null, at, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 4.0F, 0.5F);
        for (ServerPlayer player : inside) player.sendSystemMessage(Component.translatable("message.eternalblade2.beastmaster.wakes"));
        return beastmaster;
    }

    /** Builds the Bastion once every chunk under it is loaded, its floor just above the highest of the ground under it. */
    private void buildBastion(ServerLevel level) {
        if (bastion.built || bastion.gate.isEmpty()) return;
        Canvas plan = new Canvas(level, bastion.gate.get(), bastion.back);
        if (!loaded(level, plan, Bastion.HALF_WIDTH + 2, -Bastion.MAX_STEPS - 2, Bastion.DEPTH + 1)) return;
        int floor = Integer.MIN_VALUE;
        for (int x = -Bastion.HALF_WIDTH; x <= Bastion.HALF_WIDTH; x += Bastion.HALF_WIDTH / 2) {
            for (int z = 0; z <= Bastion.DEPTH; z += Bastion.DEPTH / 4) floor = Math.max(floor, groundAt(level, plan.pos(x, 0, z)));
        }
        BlockPos gate = bastion.gate.get().atY(floor);
        Bastion.build(new Canvas(level, gate, bastion.back));
        bastion.gate = Optional.of(gate);
        bastion.built = true;
        setDirty();
    }

    /**
     * Wakes the Siegebreaker in the Bastion's courtyard the first time a player walks in, and again if it's been lost
     * before it was beaten; every sentry goes back to Entropy as it wakes.
     */
    private void wakeSiegebreaker(ServerLevel level) {
        if (bastion.siegebreakerDefeated || !bastion.built || bastion.gate.isEmpty()) return;
        Canvas c = new Canvas(level, bastion.gate.get(), bastion.back);
        AABB box = new AABB(Vec3.atLowerCornerOf(c.pos(-Bastion.HALF_WIDTH - 1, -2, -1)),
                Vec3.atLowerCornerOf(c.pos(Bastion.HALF_WIDTH + 1, Bastion.HEIGHT + 3, Bastion.DEPTH + 1)));
        List<ServerPlayer> inside = level.getEntitiesOfClass(ServerPlayer.class, box, player -> !player.isSpectator() && player.isAlive());
        // One woken before it had its trial is given it.
        if (!entitiesLoaded(level, box.inflate(EternalGeneral.LEASH + 8))) return;
        List<Siegebreaker> awake = level.getEntitiesOfClass(Siegebreaker.class, box.inflate(EternalGeneral.LEASH + 8));
        for (Siegebreaker old : awake) {
            if (!old.hasTrial()) old.setTrialArena(Bastion.arena(c));
        }
        if (inside.isEmpty() || !awake.isEmpty()) return;
        spawnSiegebreaker(level, c, inside);
    }

    /** Wakes the Siegebreaker in its fortress, set up for its fight (and its trial); {@code inside} hear it wake. An echo's too. */
    private net.minecraft.world.entity.@org.jspecify.annotations.Nullable LivingEntity spawnSiegebreaker(ServerLevel level, Canvas c, List<ServerPlayer> inside) {
        Siegebreaker breaker = ModEntities.SIEGEBREAKER.get().create(level, EntitySpawnReason.EVENT);
        if (breaker == null) return null;
        BlockPos at = c.pos(0, 1, Bastion.SIEGEBREAKER_SPAWN);
        breaker.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, c.front.toYRot(), 0.0F);
        breaker.setHome(at);
        List<BlockPos> sentries = Bastion.sentries(c);
        for (BlockPos pos : sentries) SentryBlock.setTurned(level, pos, false);
        breaker.setSentries(sentries);
        breaker.setTrialArena(Bastion.arena(c));
        level.addFreshEntity(breaker);
        level.playSound(null, at, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.HOSTILE, 4.0F, 0.3F);
        level.playSound(null, at, SoundEvents.PISTON_EXTEND, SoundSource.HOSTILE, 4.0F, 0.4F);
        for (ServerPlayer player : inside) player.sendSystemMessage(Component.translatable("message.eternalblade2.siegebreaker.wakes"));
        return breaker;
    }

    /** Builds the Waystation once every chunk under it is loaded, at its fixed height. */
    private void buildWaystation(ServerLevel level) {
        if (waystation.built || waystation.gate.isEmpty()) return;
        Canvas plan = new Canvas(level, waystation.gate.get(), waystation.back);
        if (!loaded(level, plan, Waystation.HALF_WIDTH + 3, -3, Waystation.DEPTH + 3)) return;
        Waystation.build(plan);
        waystation.built = true;
        setDirty();
    }

    /** Brings the Wayfinder out of nowhere the first time a player lands on the Waystation, and again if it's been lost before it was beaten. */
    private void wakeWayfinder(ServerLevel level) {
        if (waystation.wayfinderDefeated || !waystation.built || waystation.gate.isEmpty()) return;
        Canvas c = new Canvas(level, waystation.gate.get(), waystation.back);
        AABB box = new AABB(Vec3.atLowerCornerOf(c.pos(-Waystation.HALF_WIDTH - 1, -3, -1)),
                Vec3.atLowerCornerOf(c.pos(Waystation.HALF_WIDTH + 1, Waystation.HEIGHT + 3, Waystation.DEPTH + 1)));
        List<ServerPlayer> inside = level.getEntitiesOfClass(ServerPlayer.class, box, player -> !player.isSpectator() && player.isAlive());
        // One woken before it had its trial is given it, and the deck its wards.
        if (!entitiesLoaded(level, box.inflate(EternalGeneral.LEASH + 8))) return;
        List<Wayfinder> awake = level.getEntitiesOfClass(Wayfinder.class, box.inflate(EternalGeneral.LEASH + 8));
        for (Wayfinder old : awake) {
            if (!old.hasTrial()) {
                Waystation.placeWards(c);
                old.setWards(Waystation.wards(c));
                old.setTrialArena(Waystation.arena(c));
            }
        }
        if (inside.isEmpty() || !awake.isEmpty()) return;
        spawnWayfinder(level, c, inside);
    }

    /** Wakes the Wayfinder in its fortress, set up for its fight (and its trial); {@code inside} hear it wake. An echo's too. */
    private net.minecraft.world.entity.@org.jspecify.annotations.Nullable LivingEntity spawnWayfinder(ServerLevel level, Canvas c, List<ServerPlayer> inside) {
        Wayfinder wayfinder = ModEntities.WAYFINDER.get().create(level, EntitySpawnReason.EVENT);
        if (wayfinder == null) return null;
        BlockPos at = c.pos(0, 1, Waystation.CENTER_Z);
        wayfinder.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, c.front.toYRot(), 0.0F);
        wayfinder.setHome(at);
        wayfinder.setStation(true);
        Waystation.placeWards(c);
        wayfinder.setWards(Waystation.wards(c));
        wayfinder.setTrialArena(Waystation.arena(c));
        level.addFreshEntity(wayfinder);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, at.getX() + 0.5, at.getY() + 1.5, at.getZ() + 0.5, 60, 0.5, 1.0, 0.5, 0.2);
        level.playSound(null, at, SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.HOSTILE, 4.0F, 0.5F);
        for (ServerPlayer player : inside) player.sendSystemMessage(Component.translatable("message.eternalblade2.wayfinder.wakes"));
        return wayfinder;
    }

    /** A fortress on the Waystation's network: where it is, whether the player holds it (its general beaten), its stone. */
    private record Stop(Optional<BlockPos> gate, Direction back, boolean held, String key, WaystoneNetwork.Style style) {}

    /** The fortresses in the network's order, the Waystation itself last. */
    private List<Stop> stops() {
        return List.of(
                new Stop(stokehold, back, built && stokerDefeated, "stokehold", WaystoneNetwork.Style.BLACKSTONE),
                new Stop(hoard, hoardBack, hoardBuilt && quartermasterDefeated, "hoard", WaystoneNetwork.Style.MOSSY_ANDESITE),
                new Stop(foundry, foundryBack, foundryState == FOUNDRY_DRAINED, "foundry", WaystoneNetwork.Style.PRISMARINE),
                new Stop(crucible.gate, crucible.back, crucible.built && crucible.lordDefeated, "crucible", WaystoneNetwork.Style.RED_NETHER_BRICKS),
                new Stop(garden.gate, garden.back, garden.state != GARDEN_PLANNED && garden.gardenerDefeated, "garden", WaystoneNetwork.Style.ANDESITE),
                new Stop(menagerie.gate, menagerie.back, menagerie.built && menagerie.beastmasterDefeated, "menagerie", WaystoneNetwork.Style.MUD_BRICKS),
                new Stop(bastion.gate, bastion.back, bastion.built && bastion.siegebreakerDefeated, "bastion", WaystoneNetwork.Style.DEEPSLATE),
                new Stop(waystation.gate, waystation.back, waystation.built && waystation.wayfinderDefeated, "waystation", WaystoneNetwork.Style.END_STONE),
                new Stop(spire.gate, spire.back, spire.built && spire.heraldDefeated, "spire", WaystoneNetwork.Style.BLACKSTONE));
    }

    /**
     * The Waystation's network, once the Wayfinder has fallen: a waystone, open to everyone, at every fortress the
     * player holds (at the Waystation, on its hub's dais; elsewhere at the first open spot just inside the gate), named
     * for it; and Ada's relay kept loaded, so the Dynamo Heart can draw on it from anywhere (fold/RelayBlockEntity).
     */
    private void buildNetwork(ServerLevel level) {
        if (waystation.network) return;
        waystation.network = true;
        setDirty();
        if (stokehold.isPresent() && built) {
            BlockPos relay = Stokehold.relay(new Canvas(level, stokehold.get(), back));
            level.setChunkForced(relay.getX() >> 4, relay.getZ() >> 4, true);
        }
        if (!WaystoneNetwork.available()) {
            EternalBlade2.LOGGER.warn("Waystones is missing: the Waystation's network can't rise");
            return;
        }
        int placed = extendNetwork(level, true);
        EternalBlade2.LOGGER.info("The Waystation's network rose: {} waystones", placed);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            player.sendSystemMessage(Component.translatable("message.eternalblade2.waystation.network"));
        }
    }

    /**
     * A waystone for every held fortress on the network without one yet: all of them as it rises, and afterwards any
     * fortress won later, once someone is near enough for its chunks to be loaded ({@code anywhere} false). How many
     * it placed.
     */
    private int extendNetwork(ServerLevel level, boolean anywhere) {
        if (!waystation.network || !WaystoneNetwork.available()) return 0;
        List<Stop> list = stops();
        int placed = 0;
        for (int i = 0; i < list.size(); i++) {
            Stop stop = list.get(i);
            if ((waystation.stones & (1 << i)) != 0 || !stop.held() || stop.gate().isEmpty()) continue;
            if (!anywhere && !level.hasChunkAt(stop.gate().get())) continue;
            Canvas c = new Canvas(level, stop.gate().get(), stop.back());
            boolean hub = "waystation".equals(stop.key());
            BlockPos spot = hub ? Waystation.hub(c) : waystoneSpot(c);
            if (spot == null) {
                if (anywhere) EternalBlade2.LOGGER.warn("No room for a waystone at the {}", stop.key());
                continue;
            }
            if (WaystoneNetwork.place(level, spot, stop.style(), Component.translatable("waystone.eternalblade2." + stop.key()))) {
                waystation.stones |= 1 << i;
                setDirty();
                placed++;
            }
        }
        return placed;
    }

    /**
     * The first open spot just inside a fortress's gate for a waystone: solid ground, two blocks of air, and two more
     * of air to its north, where a traveller arrives (compat/WaystoneNetwork). Null if there's none.
     */
    private static BlockPos waystoneSpot(Canvas c) {
        for (int z = 2; z <= 12; z++) {
            for (int x : new int[] {3, -3, 4, -4, 2, -2, 5, -5, 6, -6, 1, -1}) {
                for (int y = 0; y <= 4; y++) {
                    BlockPos at = c.pos(x, y, z), north = at.north();
                    if (c.level.getBlockState(at.below()).isFaceSturdy(c.level, at.below(), Direction.UP)
                            && c.level.getBlockState(at).isAir() && c.level.getBlockState(at.above()).isAir()
                            && c.level.getBlockState(north).isAir() && c.level.getBlockState(north.above()).isAir()
                            && c.level.getBlockState(north.below()).isFaceSturdy(c.level, north.below(), Direction.UP)) {
                        return at;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Builds the Signal Spire once every chunk under it is loaded, its floor at the middle height of the shards and
     * cracks under it.
     */
    private void buildSpire(ServerLevel level) {
        if (spire.built || spire.gate.isEmpty()) return;
        Canvas plan = new Canvas(level, spire.gate.get(), spire.back);
        if (!loaded(level, plan, SignalSpire.HALF_WIDTH + 2, -SignalSpire.MAX_STEPS - 2, SignalSpire.DEPTH + 1)) return;
        List<Integer> grounds = new java.util.ArrayList<>();
        for (int x = -SignalSpire.HALF_WIDTH; x <= SignalSpire.HALF_WIDTH; x += SignalSpire.HALF_WIDTH / 2) {
            for (int z = 0; z <= SignalSpire.DEPTH; z += SignalSpire.DEPTH / 4) grounds.add(groundAt(level, plan.pos(x, 0, z)));
        }
        grounds.sort(null);
        BlockPos gate = spire.gate.get().atY(grounds.get(grounds.size() / 2));
        SignalSpire.build(new Canvas(level, gate, spire.back));
        spire.gate = Optional.of(gate);
        spire.built = true;
        setDirty();
    }

    /** Wakes the Herald over the broadcast hall the first time a player walks in, and again if it's been lost before it was beaten. */
    private void wakeHerald(ServerLevel level) {
        if (spire.heraldDefeated || !spire.built || spire.gate.isEmpty()) return;
        Canvas c = new Canvas(level, spire.gate.get(), spire.back);
        AABB box = new AABB(Vec3.atLowerCornerOf(c.pos(-SignalSpire.HALF_WIDTH - 1, -2, -1)),
                Vec3.atLowerCornerOf(c.pos(SignalSpire.HALF_WIDTH + 1, SignalSpire.HEIGHT + 3, SignalSpire.DEPTH + 1)));
        List<ServerPlayer> inside = level.getEntitiesOfClass(ServerPlayer.class, box, player -> !player.isSpectator() && player.isAlive());
        if (!entitiesLoaded(level, box.inflate(EternalGeneral.LEASH + 8))) return;
        // One woken before it had its trial is given it.
        List<Herald> awake = level.getEntitiesOfClass(Herald.class, box.inflate(EternalGeneral.LEASH + 8));
        for (Herald old : awake) {
            if (!old.hasTrial()) old.setTrialArena(SignalSpire.arena(c));
        }
        if (inside.isEmpty() || !awake.isEmpty()) return;
        spawnHerald(level, c, inside);
    }

    /** Wakes the Herald in its fortress, set up for its fight (and its trial); {@code inside} hear it wake. An echo's too. */
    private net.minecraft.world.entity.@org.jspecify.annotations.Nullable LivingEntity spawnHerald(ServerLevel level, Canvas c, List<ServerPlayer> inside) {
        Herald herald = ModEntities.HERALD.get().create(level, EntitySpawnReason.EVENT);
        if (herald == null) return null;
        BlockPos home = c.pos(0, 1, SignalSpire.CENTER_Z);
        BlockPos at = c.pos(0, 6, SignalSpire.CENTER_Z - 7);
        herald.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, c.front.toYRot(), 0.0F);
        herald.setHome(home);
        herald.setSpire(true);
        herald.setTrialArena(SignalSpire.arena(c));
        level.addFreshEntity(herald);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, at.getX() + 0.5, at.getY() + 1.5, at.getZ() + 0.5, 80, 0.5, 1.0, 0.5, 0.2);
        level.playSound(null, at, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 4.0F, 0.4F);
        level.playSound(null, at, SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 4.0F, 0.4F);
        for (ServerPlayer player : inside) player.sendSystemMessage(Component.translatable("message.eternalblade2.herald.wakes"));
        herald.speak(level, "message.eternalblade2.herald.first_words");
        return herald;
    }

    /** Wakes the Quartermaster in its counting room the first time a player walks into the Hoard, and not again once it's fallen. */
    private void wakeQuartermaster(ServerLevel level) {
        if (quartermasterDefeated || !hoardBuilt || hoard.isEmpty()) return;
        Canvas c = new Canvas(level, hoard.get(), hoardBack);
        AABB fortress = new AABB(Vec3.atLowerCornerOf(c.pos(-Hoard.HALF_WIDTH - 1, -2, -1)),
                Vec3.atLowerCornerOf(c.pos(Hoard.HALF_WIDTH + 1, 18, Hoard.DEPTH + 1)));
        List<ServerPlayer> inside = level.getEntitiesOfClass(ServerPlayer.class, fortress, player -> !player.isSpectator() && player.isAlive());
        // It may have followed someone out, up to its leash: look that far round the Hoard for it. One woken before it
        // had its trial is given it.
        if (!entitiesLoaded(level, fortress.inflate(Quartermaster.LEASH + 8))) return;
        List<Quartermaster> awake = level.getEntitiesOfClass(Quartermaster.class, fortress.inflate(Quartermaster.LEASH + 8));
        for (Quartermaster old : awake) {
            if (!old.hasTrial()) {
                Hoard.placeLedgers(c);
                old.setTrialSite(Hoard.arena(c), Hoard.ledgers(c), Hoard.clerkSpots(c));
            }
        }
        if (inside.isEmpty() || !awake.isEmpty()) return;
        spawnQuartermaster(level, c, inside);
    }

    /** Wakes the Quartermaster in its fortress, set up for its fight (and its trial); {@code inside} hear it wake. An echo's too. */
    private net.minecraft.world.entity.@org.jspecify.annotations.Nullable LivingEntity spawnQuartermaster(ServerLevel level, Canvas c, List<ServerPlayer> inside) {
        Quartermaster quartermaster = ModEntities.QUARTERMASTER.get().create(level, EntitySpawnReason.EVENT);
        if (quartermaster == null) return null;
        BlockPos at = c.pos(0, 1, Hoard.QUARTERMASTER_SPAWN);
        quartermaster.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, c.front.toYRot(), 0.0F);
        quartermaster.setHome(at);
        Hoard.placeLedgers(c);
        quartermaster.setTrialSite(Hoard.arena(c), Hoard.ledgers(c), Hoard.clerkSpots(c));
        level.addFreshEntity(quartermaster);
        level.playSound(null, at, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.HOSTILE, 4.0F, 0.4F);
        for (ServerPlayer player : inside) player.sendSystemMessage(Component.translatable("message.eternalblade2.quartermaster.wakes"));
        return quartermaster;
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
        // Living players only: one lying dead in the core after a wipe doesn't bring it straight back out.
        List<ServerPlayer> inside = level.getEntitiesOfClass(ServerPlayer.class, fortress, player -> !player.isSpectator() && player.isAlive());
        if (!entitiesLoaded(level, fortress)) return;
        if (inside.isEmpty() || !level.getEntitiesOfClass(Stoker.class, fortress).isEmpty()) return;
        spawnStoker(level, c, inside);
    }

    /** Wakes the Stoker in its fortress, set up for its fight (and its trial); {@code inside} hear it wake. An echo's too. */
    private net.minecraft.world.entity.@org.jspecify.annotations.Nullable LivingEntity spawnStoker(ServerLevel level, Canvas c, List<ServerPlayer> inside) {
        Stoker stoker = ModEntities.STOKER.get().create(level, EntitySpawnReason.EVENT);
        if (stoker == null) return null;
        BlockPos at = c.pos(0, 1, Stokehold.STOKER_SPAWN);
        stoker.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, c.front.toYRot(), 0.0F);
        Stokehold.placeVents(c);
        stoker.setTrial(Stokehold.core(c), Stokehold.vents(c));
        level.addFreshEntity(stoker);
        level.playSound(null, at, SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 4.0F, 0.4F);
        for (ServerPlayer player : inside) player.sendSystemMessage(Component.translatable("message.eternalblade2.stoker.wakes"));
        return stoker;
    }
}
