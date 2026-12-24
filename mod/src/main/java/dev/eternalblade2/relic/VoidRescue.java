package dev.eternalblade2.relic;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The Stormeye Anchor pulls its wearer back up if they fall into the void (an earthquake can open the ground to it in
 * Halcyon). It remembers where they last stood on solid ground in this dimension and puts them back there.
 */
final class VoidRescue {
    private static final String POS = "eternalblade2:anchor_pos";
    private static final String DIM = "eternalblade2:anchor_dim";
    /** How far below the world's floor the wearer falls before the Anchor catches them. Void damage starts at 64. */
    private static final int CATCH_BELOW = 16;

    private VoidRescue() {}

    static void tick(ServerPlayer player) {
        ServerLevel level = player.level();
        String dim = level.dimension().identifier().toString();
        var data = player.getPersistentData();

        if (player.onGround() && !player.isInLiquid() && player.tickCount % 10 == 0) {
            data.putLong(POS, player.blockPosition().asLong());
            data.putString(DIM, dim);
            return;
        }
        if (player.getY() >= level.getMinY() - CATCH_BELOW) return;

        BlockPos target = null;
        if (dim.equals(data.getStringOr(DIM, ""))) {
            target = BlockPos.of(data.getLongOr(POS, 0));
        } else {
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ());
            if (top > level.getMinY()) target = new BlockPos(player.getBlockX(), top, player.getBlockZ());
        }
        if (target == null) return;

        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.teleportTo(level, target.getX() + 0.5, target.getY() + 0.1, target.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), false);
        level.playSound(null, target, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 0.6f);
        player.sendOverlayMessage(Component.translatable("message.eternalblade2.anchor_rescue"));
    }
}
