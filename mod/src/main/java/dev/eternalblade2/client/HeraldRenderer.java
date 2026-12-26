package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Herald;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** The Herald, with its own model ({@link HeraldModel}), drawn a quarter bigger; its light out while it's struck dumb. */
public class HeraldRenderer extends MobRenderer<Herald, HeraldRenderState, HeraldModel> {
    private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/herald.png");
    private static final Identifier SILENT = EternalBlade2.id("textures/entity/herald_silent.png");
    public static final float SCALE = 1.25F;

    public HeraldRenderer(EntityRendererProvider.Context context) {
        super(context, new HeraldModel(context.bakeLayer(HeraldModel.LAYER)), 0.6F);
    }

    @Override
    public HeraldRenderState createRenderState() {
        return new HeraldRenderState();
    }

    @Override
    public void extractRenderState(Herald herald, HeraldRenderState state, float partialTicks) {
        super.extractRenderState(herald, state, partialTicks);
        state.state = herald.state();
    }

    @Override
    public Identifier getTextureLocation(HeraldRenderState state) {
        return state.state == Herald.SILENT ? SILENT : TEXTURE;
    }

    @Override
    protected void scale(HeraldRenderState state, PoseStack pose) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
