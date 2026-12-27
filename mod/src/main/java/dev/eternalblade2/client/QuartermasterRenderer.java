package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Quartermaster;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** The Quartermaster, with its own model ({@link QuartermasterModel}), drawn a third bigger: under the Hoard's doors. */
public class QuartermasterRenderer extends MobRenderer<Quartermaster, QuartermasterRenderState, QuartermasterModel> {
    private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/quartermaster.png");
    public static final float SCALE = 1.35F;

    public QuartermasterRenderer(EntityRendererProvider.Context context) {
        super(context, new QuartermasterModel(context.bakeLayer(QuartermasterModel.LAYER)), 1.2F);
    }

    @Override
    public QuartermasterRenderState createRenderState() {
        return new QuartermasterRenderState();
    }

    @Override
    public void extractRenderState(Quartermaster quartermaster, QuartermasterRenderState state, float partialTicks) {
        super.extractRenderState(quartermaster, state, partialTicks);
        state.attackTime = quartermaster.getAttackAnim(partialTicks);
        state.throwAnim = quartermaster.getThrowAnim(partialTicks);
        state.counting = quartermaster.isCounting();
        state.dazed = quartermaster.isDazed();
    }

    @Override
    public Identifier getTextureLocation(QuartermasterRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(QuartermasterRenderState state, PoseStack pose) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
