package dev.eternalblade2.gate;

import dev.eternalblade2.fold.Canvas;
import dev.eternalblade2.fold.FortressSites;
import dev.eternalblade2.fold.SignalSpire;
import dev.eternalblade2.registry.ModBlocks;
import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.story.Ada;
import dev.eternalblade2.trial.WardBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The last stand (DESIGN.md, "The way out"): the hall changing as the gate starts to open (shards of seamstone up
 * through its floor round the edge for cover, four wards lit before the arch, the bank beside the battery), the
 * Remnant ({@link Remnant}) dragged together in front of it, and, when it's gone, the gate opening wide.
 */
public final class LastStand {
    private static final int[] SHARD_ANGLES = {45, 90, 135, 225, 270, 315};
    private static final int SHARD_RING = 12, SPOT_RING = 14, SHARD_HEIGHT = 4;
    private static final int WARD_Z = 11, BANK_X = -3, BANK_Z = 13, REMNANT_Z = 9, ARCH_Z = 14;

    private LastStand() {}

    private static BlockPos around(Canvas c, int degrees, double radius, int y) {
        double a = Math.toRadians(degrees);
        return c.pos((int) Math.round(-Math.sin(a) * radius), y, SignalSpire.CENTER_Z - (int) Math.round(Math.cos(a) * radius));
    }

    public static List<BlockPos> wards(Canvas c) {
        List<BlockPos> list = new ArrayList<>();
        for (int x = -3; x <= 3; x += 2) list.add(c.pos(x, 1, WARD_Z));
        return list;
    }

    public static BlockPos bank(Canvas c) {
        return c.pos(BANK_X, 1, BANK_Z);
    }

    /** Where bearers rise: behind each shard, against the wall. */
    public static List<BlockPos> bearerSpots(Canvas c) {
        List<BlockPos> list = new ArrayList<>();
        for (int a : SHARD_ANGLES) list.add(around(c, a, SPOT_RING - 0.5, 1));
        return list;
    }

    /** The gate starts to open: the hall changes, the Cores burn, and what's left of Entropy comes. */
    public static void begin(ServerLevel level, Canvas c) {
        BlockState seamstone = ModBlocks.SEAMSTONE.get().defaultBlockState();
        for (int a : SHARD_ANGLES) {
            BlockPos base = around(c, a, SHARD_RING, 1);
            for (BlockPos pos : BlockPos.betweenClosed(base, base.offset(1, SHARD_HEIGHT - 1 + (a % 2), 1))) {
                if (level.getBlockState(pos).canBeReplaced()) level.setBlock(pos, seamstone, Block.UPDATE_ALL);
            }
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, base.getX() + 1.0, base.getY() + 2.0, base.getZ() + 1.0, 40, 0.6, 1.5, 0.6, 0.1);
        }
        for (BlockPos pos : wards(c)) {
            if (!(level.getBlockState(pos).getBlock() instanceof WardBlock)) level.setBlock(pos, ModBlocks.WARD.get().defaultBlockState(), Block.UPDATE_ALL);
        }
        if (!level.getBlockState(bank(c)).is(ModBlocks.BANK.get())) level.setBlock(bank(c), ModBlocks.BANK.get().defaultBlockState(), Block.UPDATE_ALL);
        Remnant remnant = ModEntities.REMNANT.get().create(level, EntitySpawnReason.EVENT);
        if (remnant == null) return;
        BlockPos at = c.pos(0, 1, REMNANT_Z);
        remnant.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, c.front.toYRot(), 0.0F);
        remnant.setHome(at);
        remnant.setSite(wards(c), bank(c), bearerSpots(c));
        remnant.setTrialArena(SignalSpire.arena(c));
        level.addFreshEntity(remnant);
        level.playSound(null, at, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 5.0F, 0.5F);
        level.playSound(null, at, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 3.0F, 0.6F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.getX() + 0.5, at.getY() + 2.0, at.getZ() + 0.5, 120, 1.0, 2.0, 1.0, 0.3);
        boolean clear = FortressSites.get(level.getServer()).relayLit();
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, SignalSpire.arena(c))) {
            player.sendSystemMessage(Component.translatable("gate.eternalblade2.begins").withStyle(ChatFormatting.DARK_PURPLE));
            Ada.say(player, clear ? "ada.eternalblade2.last_stand" : "ada.eternalblade2.fragment.last_stand", !clear);
            dev.eternalblade2.story.Milestones.award(player, "last_stand");
        }
    }

    /** The Remnant is gone: the gate opens wide, its light taking the last of the Cores; Ada stands in it. */
    public static void end(ServerLevel level) {
        Canvas c = FortressSites.get(level.getServer()).spireCanvas(level);
        if (c == null) return;
        Gate.State.get(level.getServer()).setEnded();
        BlockState light = ModBlocks.GATE_LIGHT.get().defaultBlockState();
        for (int x = -2; x <= 2; x++) {
            for (int y = 1; y <= 6; y++) {
                if (y == 6 && Math.abs(x) == 2) continue;
                if (c.get(x, y, ARCH_Z).canBeReplaced()) c.set(x, y, ARCH_Z, light);
            }
        }
        // The Cores burn away in their pylons.
        for (BlockPos pos : Gate.sockets(c, SignalSpire.CENTER_Z)) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof PylonSocketBlock)) continue;
            level.setBlock(pos, state.setValue(PylonSocketBlock.STAGE, PylonSocketBlock.Stage.BUILT), Block.UPDATE_ALL);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 12, 0.2, 0.4, 0.2, 0.02);
        }
        BlockPos arch = c.pos(0, 3, ARCH_Z);
        level.playSound(null, arch, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 5.0F, 0.8F);
        level.playSound(null, arch, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 5.0F, 0.6F);
        level.sendParticles(ParticleTypes.END_ROD, arch.getX() + 0.5, arch.getY(), arch.getZ() + 0.5, 200, 2.0, 2.5, 0.5, 0.1);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            player.sendSystemMessage(Component.translatable("gate.eternalblade2.opens").withStyle(ChatFormatting.LIGHT_PURPLE));
            Ada.say(player, "ada.eternalblade2.gate_open", false);
            dev.eternalblade2.story.Milestones.award(player, "gate_open");
        }
    }
}
