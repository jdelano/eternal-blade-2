package dev.eternalblade2.client.construct;

import dev.eternalblade2.client.GlowLayer;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.construct.Resonator;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class ResonatorRenderer extends MobRenderer<Resonator, ResonatorRenderState, ResonatorModel> {
    private static final Identifier TEXTURE = ConstructModels.texture("resonator");
    /** It's drawn a quarter bigger than its model, a head taller than a player. */
    private static final float SCALE = 1.25F;

    public ResonatorRenderer(EntityRendererProvider.Context context) {
        super(context, new ResonatorModel(context.bakeLayer(ConstructModels.RESONATOR)), 0.6F);
        addLayer(new GlowLayer<>(this, ConstructModels.glow("resonator")));
    }

    @Override
    public ResonatorRenderState createRenderState() {
        return new ResonatorRenderState();
    }

    @Override
    public void extractRenderState(Resonator entity, ResonatorRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.attackTime = entity.getAttackAnim(partialTicks);
        state.charging = entity.isCharging();
        state.lean = (float) Math.min(1.0, entity.getDeltaMovement().horizontalDistance() / 0.8);
    }

    @Override
    protected void scale(ResonatorRenderState state, PoseStack poseStack) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public Identifier getTextureLocation(ResonatorRenderState state) {
        return TEXTURE;
    }
}
