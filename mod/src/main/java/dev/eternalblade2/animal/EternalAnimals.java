package dev.eternalblade2.animal;

import dev.eternalblade2.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/**
 * The Fold's eternal animals (DESIGN.md, "Eternal animals"): where each may spawn (each biome's own spawn list names
 * them), and the lightning that sends the Stormfinches up.
 */
public final class EternalAnimals {
    private EternalAnimals() {}

    public static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener(EternalAnimals::onSpawnPlacements);
        gameBus.addListener(EternalAnimals::onEntityJoin);
    }

    private static void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        RegisterSpawnPlacementsEvent.Operation replace = RegisterSpawnPlacementsEvent.Operation.REPLACE;
        Heightmap.Types ground = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        event.register(ModEntities.ASHGRAZER.get(), SpawnPlacementTypes.ON_GROUND, ground, FoldAnimal::checkGroundSpawn, replace);
        event.register(ModEntities.GLASSBACK.get(), SpawnPlacementTypes.ON_GROUND, ground, FoldAnimal::checkGroundSpawn, replace);
        event.register(ModEntities.CINDER_GOAT.get(), SpawnPlacementTypes.ON_GROUND, ground, FoldAnimal::checkGroundSpawn, replace);
        event.register(ModEntities.STORMFINCH.get(), SpawnPlacementTypes.ON_GROUND, ground, FoldAnimal::checkGroundSpawn, replace);
        event.register(ModEntities.LANTERNMOTH.get(), SpawnPlacementTypes.ON_GROUND, ground, FoldAnimal::checkDarkSpawn, replace);
        event.register(ModEntities.TIDESKATE.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR, FoldAnimal::checkWaterSpawn, replace);
    }

    /** Lightning, from a storm (not a trident's): the Stormfinches near it flee. */
    private static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getEntity() instanceof LightningBolt bolt) || !(event.getLevel() instanceof ServerLevel level)) return;
        if (bolt.getCause() != null) return;
        Stormfinch.lightningAt(level, bolt.position());
    }
}
