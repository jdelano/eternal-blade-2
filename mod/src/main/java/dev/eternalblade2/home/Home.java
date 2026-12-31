package dev.eternalblade2.home;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.eternalblade2.gate.Gate;
import dev.eternalblade2.gate.SteppingOut;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Home (gate/SteppingOut's dimension) and Eternal Hall at its middle ({@link Hall}): where the hall stands, built once
 * the gate has opened wide. Its grounds are loaded a few chunks at a time in the meantime, so the build is one quick
 * pass when they're ready, before anyone crosses (or at the first crossing, if someone is quicker). It's the same in
 * every world, and {@code /eternalblade2 home rebuild} puts it back. Walking into a room names it over the hotbar.
 */
@EventBusSubscriber(modid = EternalBlade2.MODID)
public final class Home {
    /** The front door's local position: the courtyard's middle falls on the middle of the world. */
    private static final int ORIGIN_Z = 28;
    /** The chunks under the grounds, from the middle chunk: enough to cover the house, the glasshouse, the lawns and their slopes. */
    private static final int CENTER_CHUNK_Z = -2, RADIUS = 7;
    private static final Map<UUID, String> ROOM = new HashMap<>();
    /** A hall just built, whose multiblocks are formed a moment later (home/PowerHall), and when. */
    private static Canvas formAt;
    private static int formTick;

    private Home() {}

    /** Where Eternal Hall stands, once built, and its Flux network. */
    static final class Site extends SavedData {
        private static final Codec<Site> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.optionalFieldOf("hall").forGetter(site -> site.hall),
                Codec.INT.optionalFieldOf("flux", -1).forGetter(site -> site.flux)).apply(i, Site::new));
        private static final SavedDataType<Site> TYPE = new SavedDataType<>(EternalBlade2.id("home"), Site::new, CODEC);
        private Optional<BlockPos> hall = Optional.empty();
        private int flux = -1;

        private Site() {}

        private Site(Optional<BlockPos> hall, int flux) {
            this.hall = hall;
            this.flux = flux;
        }

        static Site get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(TYPE);
        }
    }

    private static Canvas canvas(ServerLevel home, BlockPos origin) {
        return new Canvas(home, origin, Direction.NORTH);
    }

    /** Eternal Hall's canvas, building it now if it isn't yet. */
    public static Canvas hall(ServerLevel home) {
        Site site = Site.get(home.getServer());
        if (site.hall.isPresent()) return canvas(home, site.hall.get());
        return build(home, site, null);
    }

    /** The hall's canvas if it's built, else null. */
    public static Canvas built(ServerLevel home) {
        return Site.get(home.getServer()).hall.map(origin -> canvas(home, origin)).orElse(null);
    }

    private static Canvas build(ServerLevel home, Site site, BlockPos origin) {
        if (origin == null) origin = new BlockPos(0, ground(home), ORIGIN_Z);
        Canvas c = canvas(home, origin);
        // Nothing left to be buried in the walls: the animals and loose items on the grounds go first.
        BlockPos a = c.pos(-Hall.SITE_X - Hall.SLOPE, Hall.CELLAR - 2, Hall.SITE_Z0 - Hall.SLOPE);
        BlockPos b = c.pos(Hall.SITE_X + Hall.SLOPE, Hall.CLEAR, Hall.SITE_Z1 + Hall.SLOPE);
        for (Entity entity : home.getEntitiesOfClass(Entity.class, AABB.encapsulatingFullBlocks(a, b), e -> !(e instanceof Player))) entity.discard();
        Wards.takeDown(c);
        Hall.build(c);
        // Clearing the old hall breaks what hung on its walls before the walls themselves (a ladder, a sign), and those
        // drop: sweep them up too.
        for (ItemEntity item : home.getEntitiesOfClass(ItemEntity.class, AABB.encapsulatingFullBlocks(a, b))) item.discard();
        site.flux = PowerHall.power(c, site.flux);
        ServerRoom.stock(c);
        Glasshouse.plant(c);
        OreWorks.run(c);
        FactoryFloor.run(c);
        Lab.run(c);
        Armory.run(c);
        TravelHall.run(c);
        Wards.run(c);
        Observatory.run(c);
        Stables.run(c);
        Trophies.run(c);
        Study.run(c);
        Furnishings.run(c);
        formAt = c;
        formTick = home.getServer().getTickCount() + 40;
        site.hall = Optional.of(origin);
        site.setDirty();
        // Anyone standing on the grounds when it's built (or put back) is brought in through the gate room.
        BlockPos at = Hall.arrival(c);
        for (ServerPlayer player : home.players()) {
            BlockPos d = player.blockPosition().subtract(origin);
            if (Math.abs(d.getX()) <= Hall.SITE_X + Hall.SLOPE && Math.abs(d.getZ()) <= Hall.SITE_Z1 + Hall.SLOPE) {
                player.teleportTo(home, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), Hall.arrivalYaw(c), 0.0F, true);
            }
        }
        return c;
    }

    /** The ground the hall is built on: the middle height of the land under it, at sea level at the least. */
    private static int ground(ServerLevel home) {
        int[] heights = new int[49];
        int i = 0;
        for (int gx = -3; gx <= 3; gx++) {
            for (int gz = -3; gz <= 3; gz++) {
                heights[i++] = home.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx * 10, ORIGIN_Z - 28 + gz * 12) - 1;
            }
        }
        Arrays.sort(heights);
        return Math.max(home.getSeaLevel(), heights[heights.length / 2]);
    }

    /** Once the gate has opened wide, home's grounds load, and the hall is built when they have. */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (formAt != null && server.getTickCount() >= formTick) {
            PowerHall.form(formAt);
            formAt = null;
        }
        if (server.getTickCount() % 40 != 0 || !Gate.State.get(server).ended()) return;
        ServerLevel home = server.getLevel(SteppingOut.HOME);
        if (home == null || Site.get(server).hall.isPresent()) return;
        ChunkPos middle = new ChunkPos(0, CENTER_CHUNK_Z);
        home.getChunkSource().addTicketWithRadius(TicketType.PORTAL, middle, RADIUS);
        for (int cx = -RADIUS + 1; cx < RADIUS; cx++) {
            for (int cz = CENTER_CHUNK_Z - RADIUS + 1; cz < CENTER_CHUNK_Z + RADIUS; cz++) {
                if (!home.getChunkSource().hasChunk(cx, cz)) return;
            }
        }
        build(home, Site.get(server), null);
    }

    /** A room's name over the hotbar as a player walks into it. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        if (player.level().dimension() != SteppingOut.HOME) {
            ROOM.remove(player.getUUID());
            return;
        }
        Canvas c = built((ServerLevel) player.level());
        if (c == null) return;
        // Whoever comes home is let through the wards (home/Wards).
        if (player.tickCount % 100 == 0) Wards.admit(c, player);
        BlockPos d = player.blockPosition().subtract(c.origin);
        int x = d.getX() * c.right.getStepX() + d.getZ() * c.right.getStepZ();
        int z = d.getX() * c.back.getStepX() + d.getZ() * c.back.getStepZ();
        Hall.Room room = Hall.roomAt(x, d.getY(), z);
        String id = room == null ? "" : room.id();
        if (id.equals(ROOM.put(player.getUUID(), id)) || id.isEmpty()) return;
        player.sendOverlayMessage(Component.translatable("room.eternalblade2." + id).withStyle(ChatFormatting.GOLD));
        // And Ada's word about it, the first time (home/Study).
        Study.greet(player, id);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(EternalBlade2.MODID)
                .then(Commands.literal("home").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("rebuild").executes(context -> {
                            ServerLevel home = context.getSource().getServer().getLevel(SteppingOut.HOME);
                            if (home == null) return 0;
                            Site site = Site.get(home.getServer());
                            Canvas c = build(home, site, site.hall.orElse(null));
                            context.getSource().sendSuccess(() -> Component.literal("Rebuilt Eternal Hall at " + c.origin.toShortString()), true);
                            return 1;
                        }))
                        .then(Commands.literal("network").executes(context -> {
                            ServerLevel home = context.getSource().getServer().getLevel(SteppingOut.HOME);
                            Canvas c = home == null ? null : built(home);
                            if (c == null) return 0;
                            String report = ServerRoom.report(c);
                            context.getSource().sendSuccess(() -> Component.literal(report), false);
                            return 1;
                        }))
                        .then(Commands.literal("count").then(Commands.argument("item", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(context -> {
                            ServerLevel home = context.getSource().getServer().getLevel(SteppingOut.HOME);
                            Canvas c = home == null ? null : built(home);
                            String id = com.mojang.brigadier.arguments.StringArgumentType.getString(context, "item");
                            net.minecraft.resources.Identifier key = net.minecraft.resources.Identifier.tryParse(id);
                            if (c == null || key == null || !net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(key)) return 0;
                            long count = ServerRoom.count(c, net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(key));
                            context.getSource().sendSuccess(() -> Component.literal(count + " " + id + " in the network"), false);
                            return (int) Math.min(Integer.MAX_VALUE, count);
                        })))
                        .then(Commands.literal("dark").executes(context -> {
                            ServerLevel home = context.getSource().getServer().getLevel(SteppingOut.HOME);
                            Canvas c = home == null ? null : built(home);
                            if (c == null) return 0;
                            List<int[]> dark = Hall.darkSpots(c);
                            StringBuilder out = new StringBuilder(dark.size() + " dark places in the rooms");
                            for (int i = 0; i < Math.min(8, dark.size()); i++) {
                                BlockPos p = c.pos(dark.get(i)[0], dark.get(i)[1], dark.get(i)[2]);
                                out.append(i == 0 ? ": " : ", ").append(p.toShortString());
                            }
                            context.getSource().sendSuccess(() -> Component.literal(out.toString()), false);
                            return dark.size();
                        }))));
    }
}
