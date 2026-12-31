package dev.eternalblade2.client.construct;

import dev.eternalblade2.EternalBlade2;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The model layers of Entropy's constructs (from assets/eternalblade2/geometry, tools/gen/construct_art.py), and where their textures are. */
public final class ConstructModels {
    public static final ModelLayerLocation ZOMBIE = layer("entropy_zombie");
    public static final ModelLayerLocation SKELETON = layer("entropy_skeleton");
    public static final ModelLayerLocation BLAZE = layer("entropy_blaze");
    public static final ModelLayerLocation RESONATOR = layer("resonator");

    private ConstructModels() {}

    public static void register(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (ModelLayerLocation layer : new ModelLayerLocation[] {ZOMBIE, SKELETON, BLAZE, RESONATOR}) {
            event.registerLayerDefinition(layer, () -> Geometry.load(layer.model().getPath()));
        }
    }

    public static Identifier texture(String name) {
        return EternalBlade2.id("textures/entity/construct/" + name + ".png");
    }

    static Identifier glow(String name) {
        return EternalBlade2.id("textures/entity/construct/" + name + "_glow.png");
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(EternalBlade2.id(name), "main");
    }
}
