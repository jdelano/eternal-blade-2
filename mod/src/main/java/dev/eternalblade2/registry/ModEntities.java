package dev.eternalblade2.registry;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.entity.ArcBlade;
import dev.eternalblade2.fold.Stoker;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(EternalBlade2.MODID);

    /** The Eternal Blade's Arc Blade, thrown by its Arc Blade Units (item/ArcBladeUnit). */
    public static final DeferredHolder<EntityType<?>, EntityType<ArcBlade>> ARC_BLADE = ENTITIES.registerEntityType("arc_blade",
            ArcBlade::new, MobCategory.MISC, builder -> builder.sized(0.5F, 0.5F).noSave().noSummon().noLootTable().fireImmune()
                    .clientTrackingRange(8).updateInterval(10));

    /** The Stokehold's general (fold/Stoker). */
    public static final DeferredHolder<EntityType<?>, EntityType<Stoker>> STOKER = ENTITIES.registerEntityType("stoker",
            Stoker::new, MobCategory.MONSTER, builder -> builder.sized(1.2F, 3.4F).fireImmune().clientTrackingRange(6));

    private ModEntities() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(STOKER.get(), Stoker.createAttributes().build()));
    }
}
