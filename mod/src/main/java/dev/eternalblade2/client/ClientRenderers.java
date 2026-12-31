package dev.eternalblade2.client;

import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import dev.eternalblade2.registry.ModMenus;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** The companion mod's entity renderers (the Arc Blade, the generals, the Quartermaster's crates) and the Eternal Crown's model. */
@EventBusSubscriber(modid = EternalBlade2.MODID, value = Dist.CLIENT)
public final class ClientRenderers {
    private ClientRenderers() {}

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.ARC_BLADE.get(), SpinningGlowRenderer::arcBlade);
        event.registerEntityRenderer(ModEntities.STOKER.get(), StokerRenderer::new);
        event.registerEntityRenderer(ModEntities.QUARTERMASTER.get(), QuartermasterRenderer::new);
        event.registerEntityRenderer(ModEntities.DROWNED_SMITH.get(), DrownedSmithRenderer::new);
        event.registerEntityRenderer(ModEntities.CRUCIBLE_LORD.get(), CrucibleLordRenderer::new);
        event.registerEntityRenderer(ModEntities.GARDENER.get(), GardenerRenderer::new);
        event.registerEntityRenderer(ModEntities.BEASTMASTER.get(), BeastmasterRenderer::new);
        event.registerEntityRenderer(ModEntities.SIEGEBREAKER.get(), SiegebreakerRenderer::new);
        event.registerEntityRenderer(ModEntities.WAYFINDER.get(), WayfinderRenderer::new);
        event.registerEntityRenderer(ModEntities.REMNANT.get(), RemnantRenderer::new);
        event.registerEntityRenderer(ModEntities.WAYFINDER_ECHO.get(), WayfinderRenderer.Echo::new);
        event.registerEntityRenderer(ModEntities.HERALD.get(), HeraldRenderer::new);
        event.registerEntityRenderer(ModEntities.GLYPH.get(), context -> new ThrownItemRenderer<>(context, 1.8F, true));
        event.registerEntityRenderer(ModEntities.SIEGE_SHELL.get(), context -> new ThrownItemRenderer<>(context, 2.0F, true));
        event.registerEntityRenderer(ModEntities.SENTRY_BOLT.get(), TippableArrowRenderer::new);
        // The trials' pieces: charges, bolts and a set-down lamp drawn as their items, glowing; the bearer and the stray.
        event.registerEntityRenderer(ModEntities.CHARGE_MOTE.get(), context -> new ThrownItemRenderer<>(context, 1.0F, true));
        event.registerEntityRenderer(ModEntities.UNMAKING_BOLT.get(), context -> new ThrownItemRenderer<>(context, 0.8F, true));
        event.registerEntityRenderer(ModEntities.SET_BURDEN.get(), context -> new ThrownItemRenderer<>(context, 1.6F, true));
        event.registerEntityRenderer(ModEntities.BEARER.get(), BearerRenderer::new);
        event.registerEntityRenderer(ModEntities.STRAY.get(), StrayRenderer::new);
        event.registerEntityRenderer(ModEntities.CLERK.get(), ClerkRenderer::new);
        event.registerEntityRenderer(ModEntities.BRANDED_STAG.get(), StrayRenderer::stag);
        event.registerEntityRenderer(ModEntities.ADA.get(), AdaRenderer::new);
        event.registerEntityRenderer(ModEntities.ASHGRAZER.get(), AnimalRenderers.AshgrazerRenderer::new);
        event.registerEntityRenderer(ModEntities.CINDER_GOAT.get(), AnimalRenderers.CinderGoatRenderer::new);
        event.registerEntityRenderer(ModEntities.GLASSBACK.get(), AnimalRenderers.GlassbackRenderer::new);
        event.registerEntityRenderer(ModEntities.LANTERNMOTH.get(), AnimalRenderers.LanternmothRenderer::new);
        event.registerEntityRenderer(ModEntities.TIDESKATE.get(), AnimalRenderers.TideskateRenderer::new);
        event.registerEntityRenderer(ModEntities.STORMFINCH.get(), AnimalRenderers.StormfinchRenderer::new);
        event.registerEntityRenderer(ModEntities.ENTROPY_ZOMBIE.get(), dev.eternalblade2.client.construct.EntropyZombieRenderer::new);
        event.registerEntityRenderer(ModEntities.ENTROPY_SKELETON.get(), dev.eternalblade2.client.construct.EntropySkeletonRenderer::new);
        event.registerEntityRenderer(ModEntities.ENTROPY_BLAZE.get(), dev.eternalblade2.client.construct.EntropyBlazeRenderer::new);
        event.registerEntityRenderer(ModEntities.RESONATOR.get(), dev.eternalblade2.client.construct.ResonatorRenderer::new);
        event.registerEntityRenderer(ModEntities.ENTROPY_BOLT.get(), context -> new SpinningGlowRenderer<>(context,
                dev.eternalblade2.client.construct.ConstructModels.texture("entropy_bolt"), 0.6F, 20.0F));
        event.registerEntityRenderer(ModEntities.RESONANT_ARC.get(), context -> new SpinningGlowRenderer<>(context,
                dev.eternalblade2.client.construct.ConstructModels.texture("resonant_arc"), 1.3F, 50.0F));
        // A seed pod is drawn as the pitcher pod it is, as a thrown item is.
        event.registerEntityRenderer(ModEntities.SEED_POD.get(), context -> new ThrownItemRenderer<>(context, 1.4F, false));
        // Slag is drawn as a small block of magma, as a thrown item is.
        event.registerEntityRenderer(ModEntities.SLAG.get(), context -> new ThrownItemRenderer<>(context, 1.6F, true));
        // A crate is drawn as a barrel the size of a crate, as a thrown item is.
        event.registerEntityRenderer(ModEntities.CRATE.get(), context -> new ThrownItemRenderer<>(context, 3.5F, false));
    }

    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.REMAKER.get(), RemakerScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CrownModel.LAYER, CrownModel::createLayer);
        event.registerLayerDefinition(AdaModel.LAYER, AdaModel::createLayer);
        event.registerLayerDefinition(AshgrazerModel.LAYER, AshgrazerModel::createLayer);
        event.registerLayerDefinition(CinderGoatModel.LAYER, CinderGoatModel::createLayer);
        event.registerLayerDefinition(GlassbackModel.LAYER, GlassbackModel::createLayer);
        event.registerLayerDefinition(LanternmothModel.LAYER, LanternmothModel::createLayer);
        event.registerLayerDefinition(TideskateModel.LAYER, TideskateModel::createLayer);
        event.registerLayerDefinition(StormfinchModel.LAYER, StormfinchModel::createLayer);
        dev.eternalblade2.client.construct.ConstructModels.register(event);
        event.registerLayerDefinition(StokerModel.LAYER, StokerModel::createLayer);
        event.registerLayerDefinition(QuartermasterModel.LAYER, QuartermasterModel::createLayer);
        event.registerLayerDefinition(DrownedSmithModel.LAYER, DrownedSmithModel::createLayer);
        event.registerLayerDefinition(CrucibleLordModel.LAYER, CrucibleLordModel::createLayer);
        event.registerLayerDefinition(GardenerModel.LAYER, GardenerModel::createLayer);
        event.registerLayerDefinition(BeastmasterModel.LAYER, BeastmasterModel::createLayer);
        event.registerLayerDefinition(SiegebreakerModel.LAYER, SiegebreakerModel::createLayer);
        event.registerLayerDefinition(WayfinderModel.LAYER, WayfinderModel::createLayer);
        event.registerLayerDefinition(RemnantModel.LAYER, RemnantModel::createLayer);
        event.registerLayerDefinition(HeraldModel.LAYER, HeraldModel::createLayer);
        event.registerLayerDefinition(ClerkModel.LAYER, ClerkModel::createLayer);
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(CrownModel.EXTENSIONS, ModItems.ETERNAL_ARMOR.get(EquipmentSlot.HEAD).get());
    }
}
