package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.su5ed.mffs.api.card.CardIdentity;
import dev.su5ed.mffs.api.security.FieldPermission;
import dev.su5ed.mffs.blockentity.BiometricIdentifierBlockEntity;
import dev.su5ed.mffs.blockentity.FortronBlockEntity;
import dev.su5ed.mffs.blockentity.FortronCapacitorBlockEntity;
import dev.su5ed.mffs.blockentity.InterdictionMatrixBlockEntity;
import dev.su5ed.mffs.blockentity.ProjectorBlockEntity;
import dev.su5ed.mffs.setup.ModBlocks;
import dev.su5ed.mffs.setup.ModDataComponentTypes;
import dev.su5ed.mffs.util.inventory.InventorySlot;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Eternal Hall's wards (DESIGN.md, "Home"): a Modular Force Field Systems dome over the house and its grounds, and an
 * interdiction matrix, run from a ward room on the lookout of the front-right tower, reached by a ladder up from the
 * bedroom under it. On the lookout: a fortron capacitor running on an infinite power card; the projector, in sphere
 * mode, its translation modules moving the sphere's middle from the tower down to the ground in the middle of the
 * grounds and its scale modules giving it a radius of {@link #RADIUS}, so the half above ground is a dome over the
 * house, the towers and the glasshouse (a field is only raised where there's air, water or a plant, so the buried half
 * is nothing); a silence module, so the room is quiet, and speed modules, so the dome rises in half a minute; the
 * interdiction matrix, with an anti-spawn module (nothing spawns in its reach, animals included: the stables and pens
 * are stocked by hand), an anti-hostile module for any monster that gets in otherwise, and the scale modules to reach
 * the whole dome; and the biometric identifier. They share one frequency. (MFFS's dome module cuts a field at the
 * projector's own height, which up here would leave only a cap over the roofs.) A force field lets through only those
 * the identifier holds a card for (and a server's operators), so whoever comes home is given one, with every
 * permission, the first in its master slot; it holds ten.
 */
public final class Wards {
    /** The tower (local x, z of its middle) and the ward room's floor (the lookout's). */
    private static final int TOWER_X = Hall.HALF, TOWER_Z = 0, FLOOR = Hall.LOOKOUT;
    /** The machines round the lookout, as offsets from the tower's middle: projector in the middle, under the lantern. */
    private static final int[] PROJECTOR = {0, 0}, CAPACITOR = {-2, -2}, MATRIX = {2, -2}, IDENTIFIER = {2, 2};
    /** The ladder up from the bedroom under the tower (local x, z), and where it starts. */
    private static final int LADDER_X = Hall.HALF - 1, LADDER_Z = 2, LADDER_Y0 = 2 * Hall.STOREY + 1;
    /**
     * The dome: its middle (local x, z, on the ground) and radius, wide enough to keep the front towers' caps (54 blocks
     * out, 42 up) and the glasshouse's far corners inside, with 13 blocks to spare over the caps: a tornado passing over
     * (home/Observatory) tears at no more than 12 blocks under the top of whatever it crosses, here the field, which
     * nothing breaks. The interdiction matrix's reach, a cube round it, enough to take in the whole dome from the tower.
     */
    private static final int CENTRE_X = 0, CENTRE_Z = 44, RADIUS = 77, REACH = 121;
    /** The projector's speed modules: 28 field blocks a half second, and 28 more for each. */
    private static final int SPEED = 32;
    /** The wards' frequency, on every machine's card. */
    private static final int FREQUENCY = 2026;

    private Wards() {}

    /** The ward room's machines and the ladder up to it (home/Hall's one pass, after the towers). */
    static void build(Canvas c) {
        set(c, PROJECTOR, "mffs:projector");
        set(c, CAPACITOR, "mffs:fortron_capacitor");
        set(c, MATRIX, "mffs:interdiction_matrix");
        set(c, IDENTIFIER, "mffs:biometric_identifier");
        // Up the bedroom's corner, through the tower, out through the lookout's floor.
        for (int y = LADDER_Y0; y < FLOOR; y++) {
            c.set(LADDER_X, y, LADDER_Z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, c.left));
        }
    }

    private static void set(Canvas c, int[] at, String id) {
        c.set(TOWER_X + at[0], FLOOR, TOWER_Z + at[1], OreWorks.block(id));
    }

    private static BlockEntity at(Canvas c, int[] at) {
        return c.level.getBlockEntity(c.pos(TOWER_X + at[0], FLOOR, TOWER_Z + at[1]));
    }

    /** The wards switched on, once placed: cards and modules in, the field raised, whoever is home let through. */
    static void run(Canvas c) {
        ServerLevel level = c.level;
        if (!(at(c, CAPACITOR) instanceof FortronCapacitorBlockEntity capacitor) || !(at(c, PROJECTOR) instanceof ProjectorBlockEntity projector)
                || !(at(c, MATRIX) instanceof InterdictionMatrixBlockEntity matrix) || !(at(c, IDENTIFIER) instanceof BiometricIdentifierBlockEntity identifier)) {
            EternalBlade2.LOGGER.warn("Modular Force Field Systems is missing: the wards are down");
            return;
        }
        // A machine's frequency is its own: a card put in its slot is written with it.
        for (FortronBlockEntity machine : List.of(capacitor, projector, matrix, identifier)) {
            machine.fortronStorage.setFrequency(FREQUENCY);
            machine.frequencySlot.setItem(OreWorks.item("mffs:frequency_card"));
        }
        capacitor.secondaryCard.setItem(OreWorks.item("mffs:infinite_power_card"));
        // The projector: a sphere, its middle moved from here to the grounds' middle, scaled to the radius.
        projector.projectorModeSlot.setItem(OreWorks.item("mffs:sphere_mode"));
        projector.upgradeSlots.get(0).setItem(OreWorks.item("mffs:silence_module"));
        // Speed modules, so the dome is up in half a minute, not ten.
        projector.upgradeSlots.get(1).setItem(OreWorks.item("mffs:speed_module").copyWithCount(SPEED));
        BlockPos from = projector.getBlockPos(), to = c.pos(CENTRE_X, 1, CENTRE_Z);
        List<InventorySlot> free = new ArrayList<>();
        int[][] moves = {{to.getX() - from.getX(), 0}, {to.getY() - from.getY(), 1}, {to.getZ() - from.getZ(), 2}};
        Direction[][] axes = {{Direction.EAST, Direction.WEST}, {Direction.UP, Direction.DOWN}, {Direction.SOUTH, Direction.NORTH}};
        for (int[] move : moves) {
            Direction toward = move[0] >= 0 ? axes[move[1]][0] : axes[move[1]][1], away = toward.getOpposite();
            fill(projector.fieldModuleSlots.get(toward), "mffs:translation_module", Math.abs(move[0]));
            free.addAll(projector.fieldModuleSlots.get(away));
        }
        int scale = (int) Math.ceil(RADIUS * 4.2), left = fill(free, "mffs:scale_module", scale);
        if (left > 0) EternalBlade2.LOGGER.warn("The wards' projector had no room for {} of its scale modules", left);
        // The interdiction matrix: nothing spawns in its reach (the caves under the grounds included, where killing what
        // spawned left hundreds of drops lying about), and any monster that gets in some other way is killed.
        matrix.upgradeSlots.get(0).setItem(OreWorks.item("mffs:anti_spawn_module"));
        matrix.upgradeSlots.get(1).setItem(OreWorks.item("mffs:anti_hostile_module"));
        fill(matrix.upgradeSlots.subList(2, matrix.upgradeSlots.size()), "mffs:scale_module", REACH);
        for (FortronBlockEntity machine : List.of(capacitor, projector, matrix, identifier)) {
            machine.setActive(true);
            machine.setChanged();
        }
        for (ServerPlayer player : level.players()) admit(c, player);
    }

    /**
     * The wards' field taken down before the hall is built again: the canvas replaces the projector without its own
     * clearing up, which would leave its field standing for good. Every force field block in reach of the dome goes
     * (home/Home, before the build).
     */
    static void takeDown(Canvas c) {
        Block field = ModBlocks.FORCE_FIELD.get();
        BlockPos mid = c.pos(CENTRE_X, 1, CENTRE_Z);
        int reach = RADIUS + 2, removed = 0;
        for (int cx = (mid.getX() - reach) >> 4; cx <= (mid.getX() + reach) >> 4; cx++) {
            for (int cz = (mid.getZ() - reach) >> 4; cz <= (mid.getZ() + reach) >> 4; cz++) {
                LevelChunk chunk = c.level.getChunk(cx, cz);
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection section = sections[i];
                    if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(field))) continue;
                    int y0 = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
                    for (int y = 0; y < 16; y++) {
                        for (int z = 0; z < 16; z++) {
                            for (int x = 0; x < 16; x++) {
                                if (!section.getBlockState(x, y, z).is(field)) continue;
                                BlockPos pos = new BlockPos((cx << 4) + x, y0 + y, (cz << 4) + z);
                                if (pos.distSqr(mid) > (double) reach * reach) continue;
                                c.level.setBlock(pos, Blocks.AIR.defaultBlockState(), Canvas.FLAGS);
                                removed++;
                            }
                        }
                    }
                }
            }
        }
        if (removed > 0) EternalBlade2.LOGGER.info("Took down the wards' field: {} blocks", removed);
    }

    /** Some of a module across some slots, a stack to a slot; how many there wasn't room for. */
    private static int fill(List<InventorySlot> slots, String module, int count) {
        for (InventorySlot slot : slots) {
            if (count <= 0) break;
            ItemStack stack = OreWorks.item(module);
            int here = Math.min(count, stack.getMaxStackSize());
            slot.setItem(stack.copyWithCount(here));
            count -= here;
        }
        return count;
    }

    /** A player let through the wards: a card in the identifier for them, if they haven't one (home/Home, as they come home). */
    static void admit(Canvas c, ServerPlayer player) {
        if (!(at(c, IDENTIFIER) instanceof BiometricIdentifierBlockEntity identifier)) return;
        List<InventorySlot> slots = new ArrayList<>();
        slots.add(identifier.masterSlot);
        slots.addAll(identifier.identitySlots);
        InventorySlot empty = null;
        for (InventorySlot slot : slots) {
            CardIdentity identity = slot.getItem().get(ModDataComponentTypes.ID_CARD_PROFILE.get());
            if (identity != null && identity.matches(player)) return;
            if (empty == null && slot.isEmpty()) empty = slot;
        }
        if (empty == null) {
            EternalBlade2.LOGGER.warn("The wards' identifier is full: {} isn't let through", player.getName().getString());
            return;
        }
        // MFFS's card capabilities aren't there for a card made in code, so its data is set as the card keeps it.
        ItemStack stack = OreWorks.item("mffs:id_card");
        stack.set(ModDataComponentTypes.ID_CARD_PROFILE.get(), new CardIdentity.PlayerCardIdentity(player.getGameProfile()));
        stack.set(ModDataComponentTypes.ID_CARD_PERMISSIONS.get(), List.of(FieldPermission.values()));
        empty.setItem(stack);
        identifier.setActive(true);
        identifier.setChanged();
    }
}
