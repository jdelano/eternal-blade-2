package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.CrucibleLord;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

/**
 * The Crucible Lord, with its own model ({@link CrucibleLordModel}), drawn a quarter bigger. Fed, its molten figure
 * glows and is drawn full bright; with its feeds shut it's crusted over and dark, its texture changed to show it.
 */
public class CrucibleLordRenderer extends MobRenderer<CrucibleLord, CrucibleLordRenderState, CrucibleLordModel> {
    private static final Identifier FED = EternalBlade2.id("textures/entity/crucible_lord.png");
    private static final Identifier CRUSTED = EternalBlade2.id("textures/entity/crucible_lord_crusted.png");
    public static final float SCALE = 1.25F;

    public CrucibleLordRenderer(EntityRendererProvider.Context context) {
        super(context, new CrucibleLordModel(context.bakeLayer(CrucibleLordModel.LAYER)), 1.4F);
    }

    @Override
    public CrucibleLordRenderState createRenderState() {
        return new CrucibleLordRenderState();
    }

    @Override
    public void extractRenderState(CrucibleLord lord, CrucibleLordRenderState state, float partialTicks) {
        super.extractRenderState(lord, state, partialTicks);
        state.attackTime = lord.getAttackAnim(partialTicks);
        state.castAnim = lord.getCastAnim(partialTicks);
        state.standing = lord.isStanding();
        state.fed = lord.isFed();
    }

    @Override
    public Identifier getTextureLocation(CrucibleLordRenderState state) {
        return state.fed ? FED : CRUSTED;
    }

    @Override
    protected int getBlockLightLevel(CrucibleLord lord, BlockPos pos) {
        return lord.isFed() ? 15 : Math.max(8, super.getBlockLightLevel(lord, pos));
    }

    @Override
    protected void scale(CrucibleLordRenderState state, PoseStack pose) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
