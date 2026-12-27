package dev.eternalblade2.trial;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.EternalGeneral;
import dev.eternalblade2.registry.ModBlocks;
import dev.eternalblade2.registry.ModEntities;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * The trial sandbox, for operators: {@code /eternalblade2 trial sandbox} builds a walled yard round the player with
 * every piece of the trials in it, running, to try them before a general uses them:
 *
 * <ul>
 *   <li>two wards before a bank at the north end, with a 30-second clock (one ward to hold alone);</li>
 *   <li>pillars for cover, and two bearers hiding behind them, each dropping two charges, brought back as they fall;
 *       the bank takes six;</li>
 *   <li>a stray, and a pen floored with rift in the southeast corner, its mark;</li>
 *   <li>the sun lamp on its pedestal in the northwest corner;</li>
 *   <li>a frozen Quartermaster in the middle as a dummy that mends (after five seconds unhurt, 2% a second), but not
 *       in the lamp's light, its body scaled to the players in the yard.</li>
 * </ul>
 *
 * <p>A wipe starts it over a few seconds later. {@code /eternalblade2 trial end} takes the sandbox's creatures away
 * and stops it (the yard stays); {@code /eternalblade2 trial charges <n>} gives the player charges.
 */
public final class TrialSandbox implements Trial.Host {
    private static final int HALF = 16, WALL = 4;
    private static final String TAG = "eternalblade2.sandbox";
    private static final List<TrialSandbox> RUNNING = new java.util.ArrayList<>();

    private final ServerLevel level;
    private final BlockPos origin;
    private @Nullable Trial trial;
    private boolean stopped;
    private int restartIn, respawnIn;

    private TrialSandbox(ServerLevel level, BlockPos origin) {
        this.level = level;
        this.origin = origin;
    }

    static void register(IEventBus gameBus) {
        gameBus.addListener(TrialSandbox::onRegisterCommands);
        gameBus.addListener((ServerTickEvent.Post event) -> {
            for (TrialSandbox sandbox : List.copyOf(RUNNING)) sandbox.tick();
        });
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(EternalBlade2.MODID)
                .then(Commands.literal("trial").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("sandbox").executes(context -> build(context.getSource())))
                        .then(Commands.literal("end").executes(context -> stopAll(context.getSource())))
                        .then(Commands.literal("charges").then(Commands.argument("count", IntegerArgumentType.integer(1, Charges.MAX))
                                .executes(context -> give(context.getSource(), IntegerArgumentType.getInteger(context, "count")))))));
    }

    private static int give(CommandSourceStack source, int count) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        int given = 0;
        for (int i = 0; i < count; i++) {
            if (Charges.add(player)) given++;
        }
        int result = given;
        source.sendSuccess(() -> Component.literal("Gave " + result + " charges"), false);
        return given;
    }

    private static int stopAll(CommandSourceStack source) {
        int count = RUNNING.size();
        for (TrialSandbox sandbox : List.copyOf(RUNNING)) sandbox.stop();
        source.sendSuccess(() -> Component.literal("Stopped " + count + " sandbox(es)"), false);
        return count;
    }

    private static int build(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.level();
        BlockPos origin = player.blockPosition();
        for (TrialSandbox old : List.copyOf(RUNNING)) {
            if (old.origin.closerThan(origin, 2 * HALF + 8)) old.stop();
        }
        TrialSandbox sandbox = new TrialSandbox(level, origin);
        sandbox.yard();
        RUNNING.add(sandbox);
        sandbox.begin();
        player.teleportTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 6.5);
        source.sendSuccess(() -> Component.literal("Built a trial sandbox at " + origin.toShortString()), true);
        return 1;
    }

    // --- The yard

    private BlockPos at(int x, int y, int z) {
        return origin.offset(x, y, z);
    }

    private void set(int x, int y, int z, BlockState state) {
        level.setBlock(at(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    private void yard() {
        BlockState tiles = ModBlocks.FOLD_TILES.get().defaultBlockState();
        BlockState bricks = ModBlocks.FOLD_BRICKS.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = -HALF; z <= HALF; z++) {
                set(x, -1, z, tiles);
                boolean edge = Math.abs(x) == HALF || Math.abs(z) == HALF;
                for (int y = 0; y <= WALL + 2; y++) set(x, y, z, edge && y < WALL ? bricks : air);
            }
        }
        // Pillars for cover.
        for (int[] p : new int[][]{{-8, -4}, {8, -4}, {-8, 4}, {8, 4}, {0, 9}, {-4, -9}, {4, -9}}) {
            for (int y = 0; y < 3; y++) {
                set(p[0], y, p[1], bricks);
                set(p[0] + 1, y, p[1], bricks);
            }
        }
        // Wards and the bank, at the north end.
        set(-3, 0, -12, ModBlocks.WARD.get().defaultBlockState());
        set(3, 0, -12, ModBlocks.WARD.get().defaultBlockState());
        set(0, 0, -14, ModBlocks.BANK.get().defaultBlockState());
        // The pen, its floor of rift, in the southeast corner, fenced but for its gate.
        for (int x = 9; x <= 14; x++) {
            for (int z = 9; z <= 14; z++) set(x, -1, z, ModBlocks.RIFT.get().defaultBlockState());
        }
        for (int i = 9; i <= 14; i++) {
            if (i < 11 || i > 12) set(i, 0, 8, Blocks.OAK_FENCE.defaultBlockState());
            set(8, 0, i, Blocks.OAK_FENCE.defaultBlockState());
        }
        // The lamp's pedestal, in the northwest corner.
        set(-12, 0, -12, ModBlocks.PEDESTAL.get().defaultBlockState());
    }

    private List<BlockPos> wards() {
        return List.of(at(-3, 0, -12), at(3, 0, -12));
    }

    private AABB arena() {
        return new AABB(at(-HALF, -1, -HALF).getCenter(), at(HALF, WALL + 2, HALF).getCenter()).inflate(0.5);
    }

    private AABB pen() {
        return new AABB(at(9, 0, 9).getCenter(), at(14, 2, 14).getCenter()).inflate(0.5);
    }

    // --- Running it

    private void begin() {
        trial = Trial.start(level, arena(), this)
                .clock(Component.literal("Sandbox clock"), BossEvent.BossBarColor.YELLOW, wards(), 1, 30)
                .bank(Component.literal("Sandbox bank"), List.of(at(0, 0, -14)), 6, 3)
                .marks(List.of(pen()));
        respawn();
    }

    /**
     * Whether the whole yard is loaded with its creatures (which come in a moment after its blocks), and someone is near
     * enough to see it: only then can it tell what's missing.
     */
    private boolean watched() {
        AABB yard = arena();
        for (int cx = ((int) Math.floor(yard.minX)) >> 4; cx <= ((int) Math.floor(yard.maxX)) >> 4; cx++) {
            for (int cz = ((int) Math.floor(yard.minZ)) >> 4; cz <= ((int) Math.floor(yard.maxZ)) >> 4; cz++) {
                if (!level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.pack(cx, cz))) return false;
            }
        }
        return level.getNearestPlayer(origin.getX(), origin.getY(), origin.getZ(), 64.0, false) != null;
    }

    private <T extends Entity> List<T> ours(Class<T> type) {
        return level.getEntitiesOfClass(type, arena().inflate(4.0), e -> e.isAlive() && e.entityTags().contains(TAG));
    }

    /** Puts back the dummy, the bearers and the stray, as far as any are missing, while the yard is watched. */
    private void respawn() {
        if (!watched()) return;
        if (ours(EternalGeneral.class).isEmpty()) {
            EternalGeneral general = spawn(ModEntities.QUARTERMASTER.get(), 0, 0);
            if (general != null) {
                general.setYRot(180.0F);
                general.setNoAi(true);
                general.setMending(100, 0.02F, true);
            }
        }
        int[][] spots = {{-12, 0}, {12, 0}};
        for (int i = ours(Bearer.class).size(); i < 2; i++) {
            Bearer bearer = spawn(ModEntities.BEARER.get(), spots[i][0], spots[i][1]);
            if (bearer != null) bearer.setCharges(2);
        }
        if (ours(Stray.class).isEmpty()) spawn(ModEntities.STRAY.get(), -10, 10);
    }

    private <T extends Entity> @Nullable T spawn(EntityType<T> type, int x, int z) {
        T entity = type.create(level, EntitySpawnReason.COMMAND);
        if (entity == null) return null;
        entity.snapTo(origin.getX() + x + 0.5, origin.getY(), origin.getZ() + z + 0.5, 0.0F, 0.0F);
        entity.addTag(TAG);
        level.addFreshEntity(entity);
        return entity;
    }

    private void tick() {
        if (stopped) return;
        if (trial == null || trial.ended()) {
            if (--restartIn <= 0 && level.isLoaded(origin)) begin();
            return;
        }
        if (--respawnIn <= 0) {
            respawnIn = 200;
            respawn();
        }
    }

    private void stop() {
        stopped = true;
        RUNNING.remove(this);
        if (trial != null) trial.end();
        for (Entity entity : level.getEntitiesOfClass(Entity.class, arena().inflate(4.0), e -> e.entityTags().contains(TAG))) entity.discard();
    }

    private void say(Trial trial, String text) {
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, trial.arena())) player.sendSystemMessage(Component.literal(text));
    }

    // --- What the trial tells it

    @Override
    public boolean alive() {
        return !stopped;
    }

    @Override
    public void onWipe(ServerLevel level, Trial trial) {
        restartIn = 100;
        for (EternalGeneral general : ours(EternalGeneral.class)) general.scaleBody(1.0F);
    }

    @Override
    public void onPlayers(ServerLevel level, Trial trial, int players) {
        float scale = Trial.bodyScale(players);
        for (EternalGeneral general : ours(EternalGeneral.class)) general.scaleBody(scale);
        say(trial, "Sandbox: " + players + " player(s), body x" + scale + ", " + trial.neededWards() + " ward(s) to hold, bank "
                + trial.bankTarget());
    }

    @Override
    public void onBankFilled(ServerLevel level, Trial trial, ServerPlayer by) {
        say(trial, "Sandbox: the bank is full (" + by.getScoreboardName() + " filled it)");
        level.playSound(null, at(0, 0, -14), net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void onWandererKilled(ServerLevel level, Trial trial, Entity wanderer, boolean onMark) {
        say(trial, onMark ? "Sandbox: the stray died on its mark (good)" : "Sandbox: the stray died off its mark (bad)");
        respawnIn = Math.min(respawnIn, 60);
    }
}
