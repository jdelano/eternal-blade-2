package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Siegebreaker;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** The Siegebreaker, with its own model ({@link SiegebreakerModel}), drawn three tenths bigger. */
public class SiegebreakerRenderer extends MobRenderer<Siegebreaker, SiegebreakerRenderState, SiegebreakerModel> {
    private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/siegebreaker.png");
    public static final float SCALE = 1.3F;

    public SiegebreakerRenderer(EntityRendererProvider.Context context) {
        super(context, new SiegebreakerModel(context.bakeLayer(SiegebreakerModel.LAYER)), 1.5F);
    }

    @Override
    public SiegebreakerRenderState createRenderState() {
        return new SiegebreakerRenderState();
    }

    @Override
    public void extractRenderState(Siegebreaker breaker, SiegebreakerRenderState state, float partialTicks) {
        super.extractRenderState(breaker, state, partialTicks);
        state.attackTime = breaker.getAttackAnim(partialTicks);
        state.state = breaker.state();
    }

    @Override
    public Identifier getTextureLocation(SiegebreakerRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(SiegebreakerRenderState state, PoseStack pose) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
