package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** The companion mod's entity renderers (the Arc Blade, the Stoker) and the Eternal Crown's model. */
@EventBusSubscriber(modid = EternalBlade2.MODID, value = Dist.CLIENT)
public final class ClientRenderers {
    private ClientRenderers() {}

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.ARC_BLADE.get(), SpinningGlowRenderer::arcBlade);
        event.registerEntityRenderer(ModEntities.STOKER.get(), StokerRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CrownModel.LAYER, CrownModel::createLayer);
        event.registerLayerDefinition(StokerModel.LAYER, StokerModel::createLayer);
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(CrownModel.EXTENSIONS, ModItems.ETERNAL_ARMOR.get(EquipmentSlot.HEAD).get());
    }
}
