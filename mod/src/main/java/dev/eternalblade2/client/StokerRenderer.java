package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Stoker;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

/**
 * The Stoker, with its own model ({@link StokerModel}), drawn a quarter bigger than it, nearly four blocks tall: just
 * under the height of the doors it comes through. It burns, so it's always lit.
 */
public class StokerRenderer extends MobRenderer<Stoker, StokerRenderState, StokerModel> {
    private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/stoker.png");
    public static final float SCALE = 1.25F;

    public StokerRenderer(EntityRendererProvider.Context context) {
        super(context, new StokerModel(context.bakeLayer(StokerModel.LAYER)), 1.4F);
    }

    @Override
    public StokerRenderState createRenderState() {
        return new StokerRenderState();
    }

    @Override
    public void extractRenderState(Stoker stoker, StokerRenderState state, float partialTicks) {
        super.extractRenderState(stoker, state, partialTicks);
        state.attackTime = stoker.getAttackAnim(partialTicks);
    }

    @Override
    public Identifier getTextureLocation(StokerRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(StokerRenderState state, PoseStack pose) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected int getBlockLightLevel(Stoker stoker, BlockPos pos) {
        return 15;
    }
}
