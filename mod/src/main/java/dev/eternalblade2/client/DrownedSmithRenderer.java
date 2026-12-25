package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.DrownedSmith;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** The Drowned Smith, with its own model ({@link DrownedSmithModel}), drawn two-fifths bigger: under the Foundry's doors. */
public class DrownedSmithRenderer extends MobRenderer<DrownedSmith, DrownedSmithRenderState, DrownedSmithModel> {
    private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/drowned_smith.png");
    public static final float SCALE = 1.4F;

    public DrownedSmithRenderer(EntityRendererProvider.Context context) {
        super(context, new DrownedSmithModel(context.bakeLayer(DrownedSmithModel.LAYER)), 1.3F);
    }

    @Override
    public DrownedSmithRenderState createRenderState() {
        return new DrownedSmithRenderState();
    }

    @Override
    public void extractRenderState(DrownedSmith smith, DrownedSmithRenderState state, float partialTicks) {
        super.extractRenderState(smith, state, partialTicks);
        state.attackTime = smith.getAttackAnim(partialTicks);
        state.throwAnim = smith.getThrowAnim(partialTicks);
        state.bellows = smith.isWorkingBellows();
    }

    @Override
    public Identifier getTextureLocation(DrownedSmithRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(DrownedSmithRenderState state, PoseStack pose) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
