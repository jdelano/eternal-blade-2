package dev.eternalblade2.home;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;

/**
 * Eternal Hall's trophies (DESIGN.md, "Home"), in the great hall: a bay for each of the nine generals, its figure (a
 * Jonn's Trophies trophy of it, its own model a block and a half tall) on a plinth of chiseled quartz, and in front of
 * it, on a stand, the Relic its fall woke, hovering and lit, with a sign naming the two. Down the west aisle the first
 * four in fortress order from the door, back up the east aisle the next four (the side doors left clear), and the
 * Herald, the last, in the middle of the hall under the chandelier. Jonn's Trophies is placed by name, so only run
 * here; without it the plinths stand empty. The generals' trophies never drop by chance (the mod's drop rate map), so
 * these are the only ones.
 *
 * <p>And the first pack's trophies, in the long gallery along the top floor of the back range: its story in eleven
 * paintings (tools/gen/painting_art.py), the prologue, the nine chapters and the finale, along the courtyard wall
 * between its windows, reading left to right.
 */
public final class Trophies {
    /** A bay: the general, the Relic it woke, where (local x, z of the figure), and how many lines its sign takes. */
    private record Bay(String general, String relic, int x, int z, int lines) {}

    private static final Bay[] BAYS = {
            new Bay("stoker", "purity_censer", -11, 2, 2), new Bay("quartermaster", "tidewalkers_astrolabe", -11, 4, 4),
            new Bay("drowned_smith", "ember_core", -11, 8, 3), new Bay("crucible_lord", "leadheart_filter", -11, 10, 4),
            new Bay("gardener", "stormeye_anchor", 11, 10, 3), new Bay("beastmaster", "lumen_lens", 11, 8, 3),
            new Bay("siegebreaker", "skyward_gyroscope", 11, 4, 4), new Bay("wayfinder", "dynamo_heart", 11, 2, 2),
            new Bay("herald", "last_breath_locket", 0, 7, 3)};
    /** How tall a figure stands, in blocks. */
    private static final double FIGURE = 1.5;
    /** A tag on the Relics' displays, so they're found again. */
    private static final String RELIC_TAG = "eternalblade2_relic";

    /**
     * The long gallery's paintings in the story's order, each with the west of the two blocks of wall it hangs on (local
     * x): east to west, so they read left to right to someone in the gallery facing them.
     */
    private static final String[] PAINTINGS = {"first_page", "salt_and_iron", "root_and_rot", "shrouded_manor", "ember_and_steam",
            "wyrms_hoard", "half_life", "halcyon", "beyond_the_sky", "deep_archive", "the_fold"};
    private static final int[] PAINTING_X = {27, 23, 15, 7, 3, -1, -5, -9, -17, -25, -29};
    /** The gallery's courtyard wall (local z) and the paintings' middle height (local y: the top floor's windows). */
    private static final int GALLERY_WALL = Hall.DEPTH - Hall.RANGE, PAINTING_Y = 2 * Hall.STOREY + 3;

    private Trophies() {}

    /** Which way a bay faces: across the hall from the aisles, down it to the door from the middle. */
    private static Direction facing(Canvas c, Bay bay) {
        return bay.x() < 0 ? c.right : bay.x() > 0 ? c.left : c.front;
    }

    /** A bay's step toward the hall (local x, z): its stand and sign stand that way of its figure. */
    private static int[] step(Bay bay) {
        return bay.x() < 0 ? new int[] {1, 0} : bay.x() > 0 ? new int[] {-1, 0} : new int[] {0, -1};
    }

        /** The plinths, the figures, the stands and the signs (home/Hall's one pass, after the great hall). */
    static void build(Canvas c) {
        BlockState trophy = Canvas.modBlock("trophymanager:trophy");
        if (trophy == null) EternalBlade2.LOGGER.warn("Jonn's Trophies is missing: the great hall's plinths stand empty");
        for (Bay bay : BAYS) {
            Direction toward = facing(c, bay);
            int sx = step(bay)[0], sz = step(bay)[1];
            // The figure's plinth, the Relic's stand in front of it, the sign on the stand.
            c.set(bay.x(), 1, bay.z(), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
            c.set(bay.x() + sx, 1, bay.z() + sz, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            c.set(bay.x() + 2 * sx, 1, bay.z() + 2 * sz, Blocks.DARK_OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, toward));
            sign(c, c.pos(bay.x() + 2 * sx, 1, bay.z() + 2 * sz), bay);
            if (trophy == null) continue;
            BlockPos at = c.pos(bay.x(), 2, bay.z());
            c.set(bay.x(), 2, bay.z(), Canvas.facing(trophy, toward));
            figure(c, at, bay.general());
        }
    }

    /** A trophy of a general: its model, scaled to {@link #FIGURE}, on a slab of polished blackstone. */
    private static void figure(Canvas c, BlockPos at, String general) {
        Identifier id = EternalBlade2.id(general);
        BlockEntity entity = c.level.getBlockEntity(at);
        if (entity == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id)) return;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
        CompoundTag subject = new CompoundTag();
        subject.putString("entityType", id.toString());
        CompoundTag data = new CompoundTag();
        data.putString("TrophyType", "entity");
        data.put("TrophyEntity", subject);
        data.putFloat("Scale", (float) (FIGURE / type.getHeight()));
        data.putDouble("OffsetY", 0.5);
        data.putString("BaseBlock", "minecraft:polished_blackstone_slab");
        data.putString("Subject", type.getDescriptionId());
        CompoundTag tag = new CompoundTag();
        tag.put("TrophyData", data);
        entity.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, c.level.registryAccess(), tag));
        entity.setChanged();
        c.level.sendBlockUpdated(at, c.level.getBlockState(at), c.level.getBlockState(at), 3);
    }

    /** A bay's sign: the general, then its Relic, over as many lines as they need. */
    private static void sign(Canvas c, BlockPos pos, Bay bay) {
        if (!(c.level.getBlockEntity(pos) instanceof SignBlockEntity board)) return;
        SignText text = new SignText().setColor(DyeColor.WHITE).setHasGlowingText(true);
        int first = (4 - bay.lines()) / 2;
        for (int line = 0; line < bay.lines(); line++) {
            text = text.setMessage(first + line, Component.translatable("sign.eternalblade2.trophy." + bay.general() + "." + (line + 1)));
        }
        board.setText(text, true);
        board.setText(text, false);
        board.setWaxed(true);
        board.setChanged();
    }

    /** The Relics on their stands, once the hall is built: each its item, hovering over its stand, turned to the viewer. */
    static void run(Canvas c) {
        ServerLevel level = c.level;
        BlockPos a = c.pos(-Hall.INNER, 0, 0), b = c.pos(Hall.INNER, Hall.STOREY, Hall.RANGE);
        AABB hall = new AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
        for (Display.ItemDisplay old : level.getEntitiesOfClass(Display.ItemDisplay.class, hall, d -> d.entityTags().contains(RELIC_TAG))) old.discard();
        int shown = 0;
        for (Bay bay : BAYS) {
            Identifier relic = EternalBlade2.id(bay.relic());
            if (!BuiltInRegistries.ITEM.containsKey(relic)) continue;
            Direction toward = facing(c, bay);
            int sx = step(bay)[0], sz = step(bay)[1];
            BlockPos stand = c.pos(bay.x() + sx, 1, bay.z() + sz);
            Display.ItemDisplay display = EntityType.ITEM_DISPLAY.create(level, EntitySpawnReason.EVENT);
            if (display == null) continue;
            CompoundTag item = new CompoundTag();
            item.putString("id", relic.toString());
            item.putInt("count", 1);
            CompoundTag brightness = new CompoundTag();
            brightness.putInt("sky", 15);
            brightness.putInt("block", 15);
            CompoundTag transformation = new CompoundTag();
            transformation.put("translation", floats(0, 0, 0));
            transformation.put("left_rotation", floats(0, 0, 0, 1));
            transformation.put("scale", floats(0.6F, 0.6F, 0.6F));
            transformation.put("right_rotation", floats(0, 0, 0, 1));
            CompoundTag tag = new CompoundTag();
            tag.put("item", item);
            tag.putString("billboard", "vertical");
            tag.put("brightness", brightness);
            tag.put("transformation", transformation);
            ListTag tags = new ListTag();
            tags.add(net.minecraft.nbt.StringTag.valueOf(RELIC_TAG));
            tag.put("Tags", tags);
            display.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
            display.snapTo(stand.getX() + 0.5, stand.getY() + 1.45, stand.getZ() + 0.5, 0.0F, 0.0F);
            if (level.addFreshEntity(display)) shown++;
        }
        EternalBlade2.LOGGER.info("The great hall's Relics on their stands: {} of {}", shown, BAYS.length);
        gallery(c);
    }

    /** The paintings in the long gallery, each hung on its two blocks of wall (which way a two-wide one spreads depends
     * on how it faces, so both are tried). */
    private static void gallery(Canvas c) {
        ServerLevel level = c.level;
        var variants = level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT);
        int hung = 0;
        for (int i = 0; i < PAINTINGS.length; i++) {
            var variant = variants.get(ResourceKey.create(Registries.PAINTING_VARIANT, EternalBlade2.id(PAINTINGS[i])));
            if (variant.isEmpty()) continue;
            for (int dx : new int[] {1, 0}) {
                Painting painting = new Painting(level, c.pos(PAINTING_X[i] + dx, PAINTING_Y, GALLERY_WALL + 1), c.back, variant.get());
                if (painting.survives()) {
                    if (level.addFreshEntity(painting)) hung++;
                    break;
                }
            }
        }
        EternalBlade2.LOGGER.info("The long gallery's paintings: {} of {}", hung, PAINTINGS.length);
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) list.add(FloatTag.valueOf(v));
        return list;
    }
}
