package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Wayfinder;
import dev.eternalblade2.fold.WayfinderEcho;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/**
 * The Wayfinder, with its own model ({@link WayfinderModel}), drawn a little bigger; and its echoes ({@link Echo}), on
 * the same model but for their texture, whose lantern is dark.
 */
public class WayfinderRenderer extends MobRenderer<Wayfinder, WayfinderRenderState, WayfinderModel> {
    private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/wayfinder.png");
    public static final float SCALE = 1.15F;

    public WayfinderRenderer(EntityRendererProvider.Context context) {
        super(context, new WayfinderModel(context.bakeLayer(WayfinderModel.LAYER)), 0.7F);
    }

    @Override
    public WayfinderRenderState createRenderState() {
        return new WayfinderRenderState();
    }

    @Override
    public void extractRenderState(Wayfinder wayfinder, WayfinderRenderState state, float partialTicks) {
        super.extractRenderState(wayfinder, state, partialTicks);
        state.attackTime = wayfinder.getAttackAnim(partialTicks);
        state.marking = wayfinder.state() == Wayfinder.MARKING;
    }

    @Override
    public Identifier getTextureLocation(WayfinderRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(WayfinderRenderState state, PoseStack pose) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    /** An echo: the Wayfinder to the life, but that its lantern is dark. */
    public static class Echo extends MobRenderer<WayfinderEcho, WayfinderRenderState, WayfinderModel> {
        private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/wayfinder_echo.png");

        public Echo(EntityRendererProvider.Context context) {
            super(context, new WayfinderModel(context.bakeLayer(WayfinderModel.LAYER)), 0.7F);
        }

        @Override
        public WayfinderRenderState createRenderState() {
            return new WayfinderRenderState();
        }

        @Override
        public void extractRenderState(WayfinderEcho echo, WayfinderRenderState state, float partialTicks) {
            super.extractRenderState(echo, state, partialTicks);
            state.attackTime = echo.getAttackAnim(partialTicks);
        }

        @Override
        public Identifier getTextureLocation(WayfinderRenderState state) {
            return TEXTURE;
        }

        @Override
        protected void scale(WayfinderRenderState state, PoseStack pose) {
            pose.scale(SCALE, SCALE, SCALE);
        }
    }
}
