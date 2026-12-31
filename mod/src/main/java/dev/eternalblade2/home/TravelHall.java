package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.compat.WaystoneNetwork;
import dev.eternalblade2.fold.Canvas;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.AABB;

/**
 * Eternal Hall's travel hall (DESIGN.md, "Home"): a way to every fortress back in the Fold. In the middle, a Waystones
 * waystone, "Eternal Hall", open to everyone, so any waystone in the Fold can bring a player home; round it, on an
 * ellipse, a Waystones warp plate for each fortress, on a square of that fortress's stone with a sign naming it (short
 * names, which fit a sign), holding
 * a shard attuned to the fortress's waystone (the Waystation's network, fold/FortressSites): stand on it and you're
 * there. A fortress whose waystone isn't up yet gets its plate unbound, and the log says so.
 */
public final class TravelHall {
    /** The middle of the room (local x, z), where the home waystone stands. */
    private static final int CX = 22, CZ = 6;
    /** The plates' ellipse: its half-widths across and back, and the angle of the first plate (degrees, from across). */
    private static final double RX = 7, RZ = 3.5, FIRST = 70;
    /** The fortresses in the network's order (fold/FortressSites), each with the stone its plate stands on. */
    private static final String[][] FORTRESSES = {
            {"stokehold", "minecraft:polished_blackstone_bricks"}, {"hoard", "minecraft:mossy_stone_bricks"},
            {"foundry", "minecraft:prismarine_bricks"}, {"crucible", "minecraft:red_nether_bricks"},
            {"garden", "minecraft:polished_andesite"}, {"menagerie", "minecraft:mud_bricks"},
            {"bastion", "minecraft:deepslate_tiles"}, {"waystation", "minecraft:end_stone_bricks"},
            {"spire", "eternalblade2:seamstone"}};

    private TravelHall() {}

    /** A plate's spot: the i-th of the fortresses round the ellipse. */
    private static int[] spot(int i) {
        double angle = Math.toRadians(FIRST + 360.0 * i / FORTRESSES.length);
        return new int[] {(int) Math.round(CX + RX * Math.cos(angle)), (int) Math.round(CZ + RZ * Math.sin(angle))};
    }

    /** The floor under the waystone and the plates, and the plates' signs (home/Hall's one pass). */
    static void build(Canvas c) {
        for (int x = CX - 1; x <= CX + 1; x++) for (int z = CZ - 1; z <= CZ + 1; z++) c.set(x, 0, z, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        for (int i = 0; i < FORTRESSES.length; i++) {
            int[] at = spot(i);
            BlockState stone = OreWorks.block(FORTRESSES[i][1]);
            for (int x = at[0] - 1; x <= at[0] + 1; x++) for (int z = at[1] - 1; z <= at[1] + 1; z++) c.set(x, 0, z, stone);
            // The sign on the plate's far side from the middle, facing the middle.
            int dx = at[0] - CX, dz = at[1] - CZ;
            int sx = at[0] + (Math.abs(dx) * RZ >= Math.abs(dz) * RX ? Integer.signum(dx) : 0);
            int sz = at[1] + (Math.abs(dx) * RZ >= Math.abs(dz) * RX ? 0 : Integer.signum(dz));
            BlockPos sign = c.pos(sx, 1, sz), middle = c.pos(CX, 1, CZ);
            float yaw = (float) Math.toDegrees(Math.atan2(-(middle.getX() - sign.getX()), middle.getZ() - sign.getZ()));
            c.set(sx, 1, sz, Blocks.DARK_OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, RotationSegment.convertToSegment(yaw)));
            if (c.level.getBlockEntity(sign) instanceof SignBlockEntity board) {
                SignText text = new SignText().setMessage(1, Component.translatable("sign.eternalblade2." + FORTRESSES[i][0]))
                        .setColor(DyeColor.WHITE).setHasGlowingText(true);
                board.setText(text, true);
                board.setText(text, false);
            }
        }
    }

    /** The waystone and the plates, once the room is built: Waystones' old records of them cleared first. */
    static void run(Canvas c) {
        ServerLevel level = c.level;
        if (!WaystoneNetwork.available()) {
            EternalBlade2.LOGGER.warn("Waystones is missing: the travel hall stays empty");
            return;
        }
        WaystoneNetwork.forget(level, new AABB(corner(c, Hall.INNER + 1, 0, 1), corner(c, Hall.HALF, Hall.STOREY, Hall.RANGE)));
        WaystoneNetwork.place(level, c.pos(CX, 1, CZ), WaystoneNetwork.Style.SANDSTONE, Component.translatable("waystone.eternalblade2.home"));
        int bound = 0;
        StringBuilder unbound = new StringBuilder();
        for (int i = 0; i < FORTRESSES.length; i++) {
            int[] at = spot(i);
            String key = "waystone.eternalblade2." + FORTRESSES[i][0];
            Optional<UUID> target = WaystoneNetwork.named(level, key);
            if (WaystoneNetwork.warpPlate(level, c.pos(at[0], 1, at[1]), Component.translatable("waystone.eternalblade2.to", Component.translatable(key)),
                    target.orElse(null))) {
                bound++;
            } else {
                unbound.append(' ').append(FORTRESSES[i][0]);
            }
        }
        EternalBlade2.LOGGER.info("The travel hall's warp plates: {} of {} bound{}", bound, FORTRESSES.length,
                unbound.length() == 0 ? "" : " (not yet:" + unbound + ")");
    }

    private static net.minecraft.world.phys.Vec3 corner(Canvas c, int x, int y, int z) {
        BlockPos at = c.pos(x, y, z);
        return new net.minecraft.world.phys.Vec3(at.getX(), at.getY(), at.getZ());
    }
}
