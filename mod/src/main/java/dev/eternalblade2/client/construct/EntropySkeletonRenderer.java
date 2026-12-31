package dev.eternalblade2.client.construct;

import dev.eternalblade2.client.GlowLayer;

import dev.eternalblade2.construct.EntropySkeleton;
import net.minecraft.client.model.monster.skeleton.SkeletonModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import net.minecraft.resources.Identifier;

/** Drawn with the skeleton's own model; its blade is a part of the right arm, so it swings as the arm does. */
public class EntropySkeletonRenderer extends HumanoidMobRenderer<EntropySkeleton, SkeletonRenderState, SkeletonModel<SkeletonRenderState>> {
    private static final Identifier TEXTURE = ConstructModels.texture("entropy_skeleton");

    public EntropySkeletonRenderer(EntityRendererProvider.Context context) {
        super(context, new SkeletonModel<>(context.bakeLayer(ConstructModels.SKELETON)), 0.5F);
        addLayer(new GlowLayer<>(this, ConstructModels.glow("entropy_skeleton")));
    }

    @Override
    public SkeletonRenderState createRenderState() {
        return new SkeletonRenderState();
    }

    @Override
    public void extractRenderState(EntropySkeleton entity, SkeletonRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.isAggressive = entity.isAggressive();
        state.isHoldingBow = false;
    }

    @Override
    public Identifier getTextureLocation(SkeletonRenderState state) {
        return TEXTURE;
    }
}
