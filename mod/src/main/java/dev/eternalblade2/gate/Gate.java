package dev.eternalblade2.gate;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.eternalblade2.fold.FortressSites;
import dev.eternalblade2.registry.ModBlocks;
import dev.eternalblade2.registry.ModItems;
import dev.eternalblade2.story.Ada;
import dev.eternalblade2.vault.General;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The gate (DESIGN.md, "The way out"), in the Signal Spire's broadcast hall, laid out once the transmitter has sent the
 * plans: nine pylon sockets on the ring of rift ({@link PylonSocketBlock}), one for each general in fortress order
 * clockwise from the gate's left, and the arch over the transmitter, its battery ({@link GateBatteryBlock}) in the
 * foot of its left leg. All nine pylons lit and the battery full, the plans used on the battery make it ready to open.
 */
public final class Gate {
    /** The ring of rift's radius, and the arch: its legs' x, its lintel's height, the plane it stands in. */
    private static final int RING = 10, ARCH_X = 3, ARCH_TOP = 7, ARCH_Z = 14;

    private Gate() {}

    /** How far the gate has opened: the stages filled (kept through a wipe), and whether it has opened wide. */
    public static final class State extends net.minecraft.world.level.saveddata.SavedData {
        private static final com.mojang.serialization.Codec<State> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(instance -> instance.group(
                com.mojang.serialization.Codec.INT.optionalFieldOf("stage", 0).forGetter(State::stage),
                com.mojang.serialization.Codec.BOOL.optionalFieldOf("ended", false).forGetter(State::ended)).apply(instance, State::new));
        private static final net.minecraft.world.level.saveddata.SavedDataType<State> TYPE =
                new net.minecraft.world.level.saveddata.SavedDataType<>(EternalBlade2.id("gate"), State::new, CODEC);
        private int stage;
        private boolean ended;

        private State() {}

        private State(int stage, boolean ended) {
            this.stage = stage;
            this.ended = ended;
        }

        public static State get(net.minecraft.server.MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(TYPE);
        }

        public int stage() {
            return stage;
        }

        public boolean ended() {
            return ended;
        }

        void setStage(int value) {
            stage = Math.min(3, value);
            setDirty();
        }

        void setEnded() {
            ended = true;
            setDirty();
        }
    }

    /** Each general's socket, in world terms, in fortress order: round the ring from the gate's left, clear of the way in. */
    public static List<BlockPos> sockets(Canvas c, int centerZ) {
        List<BlockPos> list = new ArrayList<>();
        for (int i = 0; i < General.values().length; i++) {
            double a = Math.toRadians(20 + 40 * i);
            list.add(c.pos((int) Math.round(-Math.sin(a) * RING), 1, centerZ - (int) Math.round(Math.cos(a) * RING)));
        }
        return list;
    }

    public static BlockPos battery(Canvas c) {
        return c.pos(-ARCH_X, 1, ARCH_Z);
    }

    /** Lays the gate out (again, keeping any pylon already set). */
    public static void build(Canvas c, int centerZ) {
        BlockState bricks = ModBlocks.FOLD_BRICKS.get().defaultBlockState();
        BlockState rift = ModBlocks.RIFT.get().defaultBlockState();
        for (int y = 1; y <= ARCH_TOP; y++) {
            for (int x = -ARCH_X; x <= ARCH_X; x++) {
                boolean leg = Math.abs(x) == ARCH_X, lintel = y == ARCH_TOP, shoulder = y == ARCH_TOP - 1 && Math.abs(x) == ARCH_X - 1;
                if (!leg && !lintel && !shoulder) continue;
                c.set(x, y, ARCH_Z, (lintel && x == 0) || (leg && y % 3 == 0) ? rift : bricks);
            }
        }
        c.set(-ARCH_X, 1, ARCH_Z, ModBlocks.GATE_BATTERY.get().defaultBlockState());
        List<BlockPos> sockets = sockets(c, centerZ);
        for (int i = 0; i < sockets.size(); i++) {
            BlockPos pos = sockets.get(i);
            if (c.level.getBlockState(pos).getBlock() instanceof PylonSocketBlock) continue;
            c.level.setBlock(pos, ModBlocks.PYLON_SOCKET.get().defaultBlockState().setValue(PylonSocketBlock.GENERAL, General.values()[i]), Block.UPDATE_ALL);
        }
        EternalBlade2.LOGGER.info("Laid out the gate at {}", c.pos(0, 1, ARCH_Z));
    }

    /** How many of the gate's pylons burn with their Cores. */
    public static int litPylons(ServerLevel level) {
        Canvas c = FortressSites.get(level.getServer()).spireCanvas(level);
        if (c == null) return 0;
        int lit = 0;
        for (BlockPos pos : sockets(c, dev.eternalblade2.fold.SignalSpire.CENTER_Z)) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof PylonSocketBlock && state.getValue(PylonSocketBlock.STAGE) == PylonSocketBlock.Stage.LIT) lit++;
        }
        return lit;
    }

    /** A player at the arch's battery, {@code stack} in hand. */
    static void use(ServerLevel level, ServerPlayer player, GateBatteryBlockEntity battery, ItemStack stack) {
        NumberFormat format = NumberFormat.getIntegerInstance(Locale.ROOT);
        int lit = litPylons(level);
        Component status = Component.translatable("gate.eternalblade2.status", lit, General.values().length,
                format.format(battery.stored()), format.format(GateBatteryBlockEntity.CAPACITY));
        State state = State.get(level.getServer());
        if (state.ended()) {
            player.sendOverlayMessage(Component.translatable("gate.eternalblade2.stands_open"));
            return;
        }
        Canvas c = FortressSites.get(level.getServer()).spireCanvas(level);
        if (c != null && !level.getEntitiesOfClass(Remnant.class, dev.eternalblade2.fold.SignalSpire.arena(c).inflate(16), Remnant::isAlive).isEmpty()) {
            player.sendOverlayMessage(Component.translatable("gate.eternalblade2.opening", state.stage()));
            return;
        }
        if (!stack.is(ModItems.THE_WAY_OUT.get())) {
            player.sendOverlayMessage(status);
            return;
        }
        if (lit < General.values().length || !battery.full()) {
            player.sendSystemMessage(Component.translatable("gate.eternalblade2.not_ready").append(" ").append(status).withStyle(ChatFormatting.GRAY));
            return;
        }
        BlockPos pos = battery.getBlockPos();
        level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 2.0F, 0.6F);
        level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 2.0F, 0.5F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 60, 0.6, 1.0, 0.6, 0.1);
        // The gate starts to open: the Cores burn, and what's left of Entropy comes.
        if (c != null) LastStand.begin(level, c);
    }
}
