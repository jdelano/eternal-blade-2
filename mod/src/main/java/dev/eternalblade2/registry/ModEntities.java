package dev.eternalblade2.registry;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.entity.ArcBlade;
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

    private ModEntities() {}
}
