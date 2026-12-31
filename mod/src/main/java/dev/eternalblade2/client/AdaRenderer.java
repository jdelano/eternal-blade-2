package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.home.AdaAtHome;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;

/**
 * Ada Vane at home (home/AdaAtHome): her own model and texture ({@link AdaModel}), sitting at her desk, as a rider
 * sits, and blinking every few seconds.
 */
public class AdaRenderer extends HumanoidMobRenderer<AdaAtHome, AdaRenderState, AdaModel> {
    private static final Identifier AWAKE = EternalBlade2.id("textures/entity/ada/ada.png");
    private static final Identifier EYES_CLOSED = EternalBlade2.id("textures/entity/ada/ada_asleep.png");
    /** A blink: this many ticks with her eyes shut, every so many. */
    private static final int BLINK = 3, BLINK_EVERY = 90;

    public AdaRenderer(EntityRendererProvider.Context context) {
        super(context, new AdaModel(context.bakeLayer(AdaModel.LAYER)), 0.5F);
    }

    @Override
    public AdaRenderState createRenderState() {
        return new AdaRenderState();
    }

    @Override
    public void extractRenderState(AdaAtHome ada, AdaRenderState state, float partialTicks) {
        super.extractRenderState(ada, state, partialTicks);
        state.isPassenger = true;
        state.asleep = false;
        // Each Ada blinks on her own beat.
        state.eyesClosed = Math.floorMod(ada.tickCount + ada.getId() * 37, BLINK_EVERY) < BLINK;
    }

    @Override
    public Identifier getTextureLocation(AdaRenderState state) {
        return state.eyesClosed ? EYES_CLOSED : AWAKE;
    }
}
