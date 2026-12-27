package dev.eternalblade2.trial;

import dev.eternalblade2.EternalBlade2;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A general's trial (DESIGN.md, "The generals"): the raid-like mechanic its fight is built round, and the pieces it's
 * made of. A trial runs over an arena (a box of the world) for a {@link Host}, a general or the sandbox
 * ({@link TrialSandbox}), and asks for any of:
 *
 * <ul>
 *   <li><b>Wards</b> ({@link WardBlock}) and their <b>clock</b>: a bar that runs down while fewer wards are held than
 *       the trial needs, and winds back up twice as fast while enough are. When it runs out, it's a <b>wipe</b>.</li>
 *   <li>A <b>bank</b> ({@link BankBlock}) and its bar, filled by the <b>charges</b> ({@link Charges}) players carry to
 *       it; full, it tells the host and starts again.</li>
 *   <li><b>Marks</b>: the places a trial's <b>wanderers</b> ({@link Stray}) have to be killed in.</li>
 * </ul>
 *
 * <p>Players count while they're in the arena, alive, and neither in creative nor watching as spectators (those see the
 * bars but take no part). Every number is for one player: each more player in the arena asks for one more ward held,
 * and {@code perPlayer} more charges a bank; the host scales the rest ({@link #bodyScale}). A wipe also comes when
 * every player in the arena is down. Dying in a trial keeps everything a player carried ({@link TrialKeep}).
 */
public final class Trial {
    /** What runs a trial, and hears what happens in it. */
    public interface Host {
        /** Whether it's still there: a trial whose host has gone ends. */
        boolean alive();

        /** The trial was lost: everyone in it has been unmade, and the host goes back to how it started. */
        void onWipe(ServerLevel level, Trial trial);

        /** The number of players in the arena changed, to {@code players} (at least one). */
        default void onPlayers(ServerLevel level, Trial trial, int players) {}

        /** The bank filled, {@code by} banking the last of it. */
        default void onBankFilled(ServerLevel level, Trial trial, ServerPlayer by) {}

        /** One of the trial's wanderers was killed, on one of its marks or not. */
        default void onWandererKilled(ServerLevel level, Trial trial, Entity wanderer, boolean onMark) {}
    }

    /** The damage a wipe does: past armor, the shield, the Locket and everything else. */
    public static final ResourceKey<DamageType> WIPE = ResourceKey.create(Registries.DAMAGE_TYPE, EternalBlade2.id("wipe"));

    private final ServerLevel level;
    private final AABB arena;
    private final Host host;
    private final List<ServerPlayer> inside = new ArrayList<>();
    private final Set<ServerPlayer> watching = new HashSet<>();
    private int players;
    private boolean ended, wiping;

    private ServerBossEvent clockBar;
    private Component clockName = Component.empty();
    private List<BlockPos> wards = List.of();
    private int wardsBase, clockMax, clock, held, needed = -1;
    private int shownSeconds = -1, shownHeld = -1;

    private ServerBossEvent bankBar;
    private Component bankName = Component.empty();
    private List<BlockPos> banks = List.of();
    private int bankBase, bankPerPlayer, banked, shownTarget = -1;

    private List<AABB> marks = List.of();
    /** Bars of the host's own, shown to everyone in the arena with the rest. */
    private final List<ServerBossEvent> bars = new ArrayList<>();

    private Trial(ServerLevel level, AABB arena, Host host) {
        this.level = level;
        this.arena = arena;
        this.host = host;
    }

    /** Starts a trial over {@code arena}; add its pieces with {@link #clock}, {@link #bank} and {@link #marks}. */
    public static Trial start(ServerLevel level, AABB arena, Host host) {
        Trial trial = new Trial(level, arena, host);
        Trials.add(trial);
        return trial;
    }

    /**
     * Wards and a clock: {@code wards} in the arena, {@code base} of them to hold with one player, one more for each
     * more player, and {@code seconds} of clock while too few are held.
     */
    public Trial clock(Component name, BossEvent.BossBarColor color, List<BlockPos> wards, int base, int seconds) {
        this.clockName = name;
        this.wards = List.copyOf(wards);
        this.wardsBase = base;
        this.clockMax = this.clock = seconds * 20;
        this.clockBar = new ServerBossEvent(UUID.randomUUID(), name, color, BossEvent.BossBarOverlay.PROGRESS);
        for (ServerPlayer player : watching) clockBar.addPlayer(player);
        return this;
    }

    /** A bank: {@code banks} in the arena, filled at {@code base} charges with one player, {@code perPlayer} more for each more. */
    public Trial bank(Component name, List<BlockPos> banks, int base, int perPlayer) {
        this.bankName = name;
        this.banks = List.copyOf(banks);
        this.bankBase = base;
        this.bankPerPlayer = perPlayer;
        this.bankBar = new ServerBossEvent(UUID.randomUUID(), name, BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
        bankBar.setProgress(0.0F);
        for (ServerPlayer player : watching) bankBar.addPlayer(player);
        for (BlockPos pos : this.banks) setLit(pos, BankBlock.LIT, true);
        return this;
    }

    /** A bar of the host's own (a timer, say), shown with the trial's; the host sets its progress, name and whether it shows. */
    public ServerBossEvent bar(Component name, BossEvent.BossBarColor color) {
        ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), name, color, BossEvent.BossBarOverlay.PROGRESS);
        bars.add(bar);
        for (ServerPlayer player : watching) bar.addPlayer(player);
        return bar;
    }

    /** Where the trial's wanderers have to be killed. */
    public Trial marks(List<AABB> marks) {
        this.marks = List.copyOf(marks);
        return this;
    }

    public ServerLevel level() {
        return level;
    }

    public AABB arena() {
        return arena;
    }

    public Host host() {
        return host;
    }

    public boolean ended() {
        return ended;
    }

    /** The players taking part, as of the last tick. */
    public List<ServerPlayer> inside() {
        return List.copyOf(inside);
    }

    /** How many players are taking part: at least one. */
    public int players() {
        return Math.max(1, inside.size());
    }

    /** How many more than one. */
    public int extra() {
        return players() - 1;
    }

    /** What a general's body is multiplied by for this many players: half again for each more, up to four times. */
    public static float bodyScale(int players) {
        return Math.min(4.0F, 1.0F + 0.5F * Math.max(0, players - 1));
    }

    public boolean contains(Vec3 pos) {
        return arena.contains(pos);
    }

    // --- Ticking

    void tick() {
        if (ended) return;
        if (!host.alive()) {
            end();
            return;
        }
        List<ServerPlayer> here = level.getEntitiesOfClass(ServerPlayer.class, arena, ServerPlayer::isAlive);
        inside.clear();
        for (ServerPlayer player : here) {
            if (!player.isSpectator() && !player.isCreative()) inside.add(player);
        }
        for (ServerPlayer player : List.copyOf(watching)) {
            if (player.isRemoved() || !here.contains(player)) unwatch(player);
        }
        for (ServerPlayer player : here) {
            if (watching.add(player)) {
                if (clockBar != null) clockBar.addPlayer(player);
                if (bankBar != null) bankBar.addPlayer(player);
                for (ServerBossEvent bar : bars) bar.addPlayer(player);
            }
        }
        if (inside.size() != players) {
            players = inside.size();
            if (players > 0) host.onPlayers(level, this, players);
        }
        if (clockBar != null) tickClock();
        if (bankBar != null) showBank();
    }

    private void unwatch(ServerPlayer player) {
        watching.remove(player);
        if (clockBar != null) clockBar.removePlayer(player);
        if (bankBar != null) bankBar.removePlayer(player);
        for (ServerBossEvent bar : bars) bar.removePlayer(player);
    }

    private void tickClock() {
        held = 0;
        for (BlockPos ward : wards) {
            boolean on = false;
            for (ServerPlayer player : inside) {
                if (standsOn(player, ward)) on = true;
            }
            if (on) held++;
            setLit(ward, WardBlock.LIT, on);
        }
        needed = Math.min(wards.size(), wardsBase + extra());
        if (inside.isEmpty()) {
            clock = clockMax;
        } else if (held >= needed) {
            clock = Math.min(clockMax, clock + 2);
        } else {
            clock--;
            if (clock > 0 && clock <= 200 && clock % 20 == 0) {
                for (ServerPlayer player : inside) {
                    level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 0.8F, 0.5F + clock / 400.0F);
                }
            }
        }
        clockBar.setProgress(Math.max(0.0F, clock / (float) clockMax));
        int seconds = (clock + 19) / 20;
        if (seconds != shownSeconds || held != shownHeld) {
            shownSeconds = seconds;
            shownHeld = held;
            clockBar.setName(Component.translatable("trial.eternalblade2.clock", clockName, held, needed, seconds));
        }
        if (clock <= 0) wipe();
    }

    private void showBank() {
        int target = bankTarget();
        if (target != shownTarget) {
            shownTarget = target;
            bankBar.setName(Component.translatable("trial.eternalblade2.bank", bankName, banked, target));
            bankBar.setProgress(Math.min(1.0F, banked / (float) target));
        }
    }

    /** Whether {@code player} stands on the ward at {@code ward}: a ward is a thin plate, so they're in its block. */
    public static boolean standsOn(ServerPlayer player, BlockPos ward) {
        return player.onGround() && player.blockPosition().equals(ward);
    }

    /** Whether {@code player} stands on any of this trial's wards. */
    public boolean onWard(ServerPlayer player) {
        for (BlockPos ward : wards) {
            if (standsOn(player, ward)) return true;
        }
        return false;
    }

    public int heldWards() {
        return held;
    }

    public int neededWards() {
        return Math.max(0, needed);
    }

    /** What's left of the clock, 0 to 1. */
    public float clockLeft() {
        return clockMax == 0 ? 1.0F : clock / (float) clockMax;
    }

    /** Fills the clock again. */
    public void resetClock() {
        clock = clockMax;
    }

    private void setLit(BlockPos pos, net.minecraft.world.level.block.state.properties.BooleanProperty lit, boolean on) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(lit) && state.getValue(lit) != on) level.setBlock(pos, state.setValue(lit, on), Block.UPDATE_CLIENTS);
    }

    // --- The bank

    public boolean hasBank(BlockPos pos) {
        return banks.contains(pos);
    }

    /** How many charges fill the bank now. */
    public int bankTarget() {
        return bankBase + bankPerPlayer * extra();
    }

    /**
     * {@code player} banks {@code charges}: a full hand of five counts as six. Returns what they counted for. A full bank
     * tells the host and starts again from what was over.
     */
    public int bank(ServerPlayer player, int charges) {
        int worth = charges + (charges >= Charges.MAX ? 1 : 0);
        banked += worth;
        int target = bankTarget();
        boolean full = banked >= target;
        if (full) banked = Math.max(0, banked - target);
        shownTarget = -1;
        showBank();
        if (full) host.onBankFilled(level, this, player);
        return worth;
    }

    /** What's in the bank, 0 to 1. */
    public float bankFill() {
        return bankTarget() == 0 ? 0.0F : banked / (float) bankTarget();
    }

    // --- Wanderers

    public boolean onMark(Vec3 pos) {
        // From a little above the feet, which stand right on a mark's floor.
        Vec3 at = pos.add(0.0, 0.2, 0.0);
        for (AABB mark : marks) {
            if (mark.contains(at)) return true;
        }
        return false;
    }

    /** One of the trial's wanderers was killed where it stood. */
    public void wandererKilled(Entity wanderer) {
        host.onWandererKilled(level, this, wanderer, onMark(wanderer.position()));
    }

    // --- Wipes

    /** A player taking part died (their things are kept by {@link TrialKeep}); with no one left standing, it's a wipe. */
    void died(ServerPlayer player) {
        if (wiping || ended) return;
        for (ServerPlayer other : level.getEntitiesOfClass(ServerPlayer.class, arena, ServerPlayer::isAlive)) {
            if (other != player && !other.isSpectator() && !other.isCreative()) return;
        }
        wipe();
    }

    /** The trial is lost: the unmaking takes everyone in it, and the host goes back to how it started. */
    public void wipe() {
        if (wiping || ended) return;
        wiping = true;
        DamageSource unmade = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(WIPE));
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, arena, ServerPlayer::isAlive)) {
            if (player.isSpectator() || player.isCreative()) continue;
            player.sendSystemMessage(Component.translatable("trial.eternalblade2.wiped"));
            player.hurtServer(level, unmade, Float.MAX_VALUE);
        }
        host.onWipe(level, this);
        end();
    }

    /** Ends the trial: its bars go, its wards and banks go dark. */
    public void end() {
        if (ended) return;
        ended = true;
        for (ServerPlayer player : List.copyOf(watching)) unwatch(player);
        if (level.getServer().isRunning()) {
            for (BlockPos ward : wards) {
                if (level.isLoaded(ward)) setLit(ward, WardBlock.LIT, false);
            }
            for (BlockPos bank : banks) {
                if (level.isLoaded(bank)) setLit(bank, BankBlock.LIT, false);
            }
        }
        Trials.remove(this);
    }
}
