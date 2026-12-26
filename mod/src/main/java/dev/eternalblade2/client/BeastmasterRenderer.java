package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Beastmaster;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** The Beastmaster, with its own model ({@link BeastmasterModel}), drawn a fifth bigger. */
public class BeastmasterRenderer extends MobRenderer<Beastmaster, BeastmasterRenderState, BeastmasterModel> {
    private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/beastmaster.png");
    public static final float SCALE = 1.2F;

    public BeastmasterRenderer(EntityRendererProvider.Context context) {
        super(context, new BeastmasterModel(context.bakeLayer(BeastmasterModel.LAYER)), 1.3F);
    }

    @Override
    public BeastmasterRenderState createRenderState() {
        return new BeastmasterRenderState();
    }

    @Override
    public void extractRenderState(Beastmaster beastmaster, BeastmasterRenderState state, float partialTicks) {
        super.extractRenderState(beastmaster, state, partialTicks);
        state.attackTime = beastmaster.getAttackAnim(partialTicks);
        state.crackAnim = beastmaster.getCrackAnim(partialTicks);
        state.charge = beastmaster.charge();
    }

    @Override
    public Identifier getTextureLocation(BeastmasterRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(BeastmasterRenderState state, PoseStack pose) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
