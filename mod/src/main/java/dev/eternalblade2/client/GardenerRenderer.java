package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Gardener;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/**
 * The Gardener, with its own model ({@link GardenerModel}), drawn a fifth bigger; stuck fast after it bursts up out of
 * the ground, it's drawn sunk to its knees in it. Burrowed, it's invisible, so not drawn at all.
 */
public class GardenerRenderer extends MobRenderer<Gardener, GardenerRenderState, GardenerModel> {
    private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/gardener.png");
    public static final float SCALE = 1.2F;

    public GardenerRenderer(EntityRendererProvider.Context context) {
        super(context, new GardenerModel(context.bakeLayer(GardenerModel.LAYER)), 0.9F);
    }

    @Override
    public GardenerRenderState createRenderState() {
        return new GardenerRenderState();
    }

    @Override
    public void extractRenderState(Gardener gardener, GardenerRenderState state, float partialTicks) {
        super.extractRenderState(gardener, state, partialTicks);
        state.attackTime = gardener.getAttackAnim(partialTicks);
        state.throwAnim = gardener.getThrowAnim(partialTicks);
        state.stuck = gardener.burrow() == Gardener.STUCK;
    }

    @Override
    public Identifier getTextureLocation(GardenerRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(GardenerRenderState state, PoseStack pose) {
        if (state.stuck) pose.translate(0.0F, -0.7F / SCALE, 0.0F);
        pose.scale(SCALE, SCALE, SCALE);
    }
}
