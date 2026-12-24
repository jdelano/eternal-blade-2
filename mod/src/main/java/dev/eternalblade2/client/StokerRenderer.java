package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Stoker;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.blaze.BlazeModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

/**
 * The Stoker: the blaze's own model, nearly twice the size, so its rods circle as a blaze's do, in charred iron
 * with a furnace's mouth (textures/entity/stoker.png, from tools/gen/textures.py). It burns, so it's always lit.
 */
public class StokerRenderer extends MobRenderer<Stoker, LivingEntityRenderState, BlazeModel> {
    private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/stoker.png");
    private static final float SCALE = 1.8F;

    public StokerRenderer(EntityRendererProvider.Context context) {
        super(context, new BlazeModel(context.bakeLayer(ModelLayers.BLAZE)), 0.9F);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack pose) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected int getBlockLightLevel(Stoker stoker, BlockPos pos) {
        return 15;
    }
}
