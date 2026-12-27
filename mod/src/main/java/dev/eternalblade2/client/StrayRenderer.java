package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.trial.Stray;
import net.minecraft.client.model.animal.cow.CowModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** The trials' wanderer ({@link Stray}): a pale, ash-coated grazer with a brand glowing on its flank. */
public class StrayRenderer extends MobRenderer<Stray, LivingEntityRenderState, CowModel> {
    private final Identifier texture;

    public StrayRenderer(EntityRendererProvider.Context context) {
        this(context, "stray");
    }

    /** The Beastmaster's branded stags are drawn the same way, darker, their brands burning. */
    public static StrayRenderer stag(EntityRendererProvider.Context context) {
        return new StrayRenderer(context, "branded_stag");
    }

    private StrayRenderer(EntityRendererProvider.Context context, String name) {
        super(context, new CowModel(context.bakeLayer(ModelLayers.COW)), 0.6F);
        this.texture = EternalBlade2.id("textures/entity/" + name + ".png");
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return texture;
    }
}
