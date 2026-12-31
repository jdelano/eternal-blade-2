package dev.eternalblade2.construct;

import dev.eternalblade2.fold.FortressSites;
import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.vault.General;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/**
 * Entropy's constructs out in the Fold (DESIGN.md, "Entropy's constructs"): they grow with the player's progress. None
 * comes until Ada's relay is lit (the Blade can't be charged before, and nothing else breaks them); after that they
 * come out of the dark as monsters do, sparser than the overworld's and never more than {@link #LOCAL_CAP} in
 * {@link #LOCAL_RANGE} blocks, each kind only from its stage on ({@link #firstStage}), and each made at the stage
 * the world is at ({@link #stage}). Each biome of the Fold's spawn list names them. Drafts.
 */
public final class Constructs {
    /** No more than this many constructs within this many blocks of where another would come. */
    public static final int LOCAL_CAP = 4, LOCAL_RANGE = 64;
    /** One spawn in this many that would otherwise come does: they're rarer than the overworld's monsters. */
    private static final int RARITY = 4;

    private Constructs() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(Constructs::onSpawnPlacements);
    }

    /** The world's stage: how many of the nine generals have fallen. */
    public static int stage(MinecraftServer server) {
        FortressSites sites = FortressSites.get(server);
        int fallen = 0;
        for (General general : General.values()) {
            if (sites.defeated(general)) fallen++;
        }
        return fallen;
    }

    /** The stage from which each kind comes out in the Fold: zombies first, then skeletons, blazes, Resonators. */
    public static int firstStage(EntityType<?> type) {
        if (type == ModEntities.ENTROPY_SKELETON.get()) return 1;
        if (type == ModEntities.ENTROPY_BLAZE.get()) return 3;
        if (type == ModEntities.RESONATOR.get()) return 5;
        return 0;
    }

    private static void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        for (EntityType<? extends Construct> type : java.util.List.<EntityType<? extends Construct>>of(ModEntities.ENTROPY_ZOMBIE.get(),
                ModEntities.ENTROPY_SKELETON.get(), ModEntities.ENTROPY_BLAZE.get(), ModEntities.RESONATOR.get())) {
            event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Constructs::checkSpawn,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    /**
     * In the dark, as any monster; and out in the Fold only once the relay is lit, from the kind's stage on, rarely, and
     * never a crowd. A spawner (a command, an egg on a spawner) isn't held back.
     */
    public static boolean checkSpawn(EntityType<? extends Construct> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos,
            RandomSource random) {
        if (!Monster.checkMonsterSpawnRules(type, level, reason, pos, random)) return false;
        if (EntitySpawnReason.isSpawner(reason)) return true;
        MinecraftServer server = level.getLevel().getServer();
        if (!FortressSites.get(server).relayLit() || stage(server) < firstStage(type)) return false;
        if (random.nextInt(RARITY) != 0) return false;
        return level.getEntitiesOfClass(Construct.class, new AABB(pos).inflate(LOCAL_RANGE)).size() < LOCAL_CAP;
    }
}
