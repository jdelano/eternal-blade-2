package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.gate.Remnant;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** The Remnant, on its own model ({@link RemnantModel}), drawn half again as big. */
public class RemnantRenderer extends MobRenderer<Remnant, RemnantRenderState, RemnantModel> {
    private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/remnant.png");
    public static final float SCALE = 1.5F;

    public RemnantRenderer(EntityRendererProvider.Context context) {
        super(context, new RemnantModel(context.bakeLayer(RemnantModel.LAYER)), 1.2F);
    }

    @Override
    public RemnantRenderState createRenderState() {
        return new RemnantRenderState();
    }

    @Override
    public void extractRenderState(Remnant remnant, RemnantRenderState state, float partialTicks) {
        super.extractRenderState(remnant, state, partialTicks);
        state.attackTime = remnant.getAttackAnim(partialTicks);
        state.held = remnant.state() == Remnant.HELD;
        state.marking = remnant.state() == Remnant.MARKING;
    }

    @Override
    public Identifier getTextureLocation(RemnantRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(RemnantRenderState state, PoseStack pose) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
