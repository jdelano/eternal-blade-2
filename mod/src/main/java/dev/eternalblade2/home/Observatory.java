package dev.eternalblade2.home;

import dev.eternalblade2.fold.Canvas;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Eternal Hall's observatory (DESIGN.md, "Home"): a weather station on the lookout of the front left tower, the ward
 * room's twin, reached by a ladder up from the bedroom under it. Storms' weather radar against the outer parapet, its
 * screen to the room, with a redstone lamp on it that its warning lights; Storms' weather controller in the outer
 * front corner, so whoever calls up a storm with it stands facing out over the land (an earthquake's fault is laid
 * across their view beyond it, away from the house); a copper telescope on a stand trained on the horizon; and
 * Storms' tornado siren on the cap's peak. The home has Storms' weather but none comes on its own (the pack's Storms
 * config): what's watched is what the controller calls up, and the wards' dome keeps it off the house.
 */
public final class Observatory {
    /** The tower (local x, z of its middle) and the observatory's floor (the lookout's). */
    private static final int TOWER_X = -Hall.HALF, TOWER_Z = 0, FLOOR = Hall.LOOKOUT;
    /** Offsets from the tower's middle: the radar (its lamp on it), the controller and the telescope. */
    private static final int[] RADAR = {-3, 0}, CONTROLLER = {-3, -3}, TELESCOPE = {0, -3};
    /** The ladder up from the bedroom under the tower (local x, z), and where it starts. */
    private static final int LADDER_X = -Hall.HALF + 1, LADDER_Z = 2, LADDER_Y0 = 2 * Hall.STOREY + 1;
    /** The siren, on the cap's peak. */
    private static final int SIREN_Y = Hall.CAP + Hall.TOWER + 2;

    private Observatory() {}

    /** The observatory's instruments and the ladder up to it (home/Hall's one pass, after the towers). */
    static void build(Canvas c) {
        BlockState radar = OreWorks.block("storms:weather_radar");
        if (radar.hasProperty(HorizontalDirectionalBlock.FACING)) radar = radar.setValue(HorizontalDirectionalBlock.FACING, c.right);
        set(c, RADAR, 0, radar);
        set(c, RADAR, 1, Blocks.REDSTONE_LAMP.defaultBlockState());
        set(c, CONTROLLER, 0, OreWorks.block("storms:weather_controller"));
        // The telescope: a waxed copper rod on a stand, pointing out over the front parapet.
        BlockState rod = OreWorks.block("minecraft:waxed_lightning_rod");
        if (rod.isAir()) rod = Blocks.LIGHTNING_ROD.defaultBlockState();
        set(c, TELESCOPE, 0, Blocks.DARK_OAK_FENCE.defaultBlockState());
        set(c, TELESCOPE, 1, rod.setValue(LightningRodBlock.FACING, c.front));
        c.set(TOWER_X, SIREN_Y, TOWER_Z, OreWorks.block("storms:tornado_siren"));
        for (int y = LADDER_Y0; y < FLOOR; y++) {
            c.set(LADDER_X, y, LADDER_Z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, c.right));
        }
    }

    private static void set(Canvas c, int[] at, int up, BlockState state) {
        c.set(TOWER_X + at[0], FLOOR + up, TOWER_Z + at[1], state);
    }

    /** The radar and the siren keeping watch from the start (they look round once a second, then on their own). */
    static void run(Canvas c) {
        ServerLevel level = c.level;
        for (BlockPos pos : new BlockPos[] {c.pos(TOWER_X + RADAR[0], FLOOR, TOWER_Z + RADAR[1]), c.pos(TOWER_X, SIREN_Y, TOWER_Z)}) {
            Block block = level.getBlockState(pos).getBlock();
            if (block != Blocks.AIR) level.scheduleTick(pos, block, 1);
        }
    }
}
