package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Clerk;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** The Quartermaster's clerks, with their own model ({@link ClerkModel}). */
public class ClerkRenderer extends MobRenderer<Clerk, ClerkModel.State, ClerkModel> {
    private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/clerk.png");

    public ClerkRenderer(EntityRendererProvider.Context context) {
        super(context, new ClerkModel(context.bakeLayer(ClerkModel.LAYER)), 0.4F);
    }

    @Override
    public ClerkModel.State createRenderState() {
        return new ClerkModel.State();
    }

    @Override
    public void extractRenderState(Clerk clerk, ClerkModel.State state, float partialTicks) {
        super.extractRenderState(clerk, state, partialTicks);
        state.attackTime = clerk.getAttackAnim(partialTicks);
    }

    @Override
    public Identifier getTextureLocation(ClerkModel.State state) {
        return TEXTURE;
    }
}
