package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.entity.ArcBlade;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;

/**
 * Draws a glowing projectile as a sprite facing the camera, at full brightness and spinning, with two fainter copies
 * trailing the spin: the Blade's {@link ArcBlade} (textures/entity/arc_blade.png, from The Eternal Blade).
 */
public class SpinningGlowRenderer<T extends Entity> extends EntityRenderer<T, EntityRenderState> {
    private final RenderType renderType;
    /** Blocks across. */
    private final float size;
    /** Degrees a tick. */
    private final float spin;
    /** The blade, then each trailing copy: how far behind in the spin, and how opaque. */
    private static final float[] LAG = {0.0F, 28.0F, 56.0F};
    private static final int[] ALPHA = {255, 110, 45};

    public SpinningGlowRenderer(EntityRendererProvider.Context context, Identifier texture, float size, float spin) {
        super(context);
        this.renderType = RenderTypes.entityTranslucentEmissive(texture);
        this.size = size;
        this.spin = spin;
    }

    public static SpinningGlowRenderer<ArcBlade> arcBlade(EntityRendererProvider.Context context) {
        return new SpinningGlowRenderer<>(context, EternalBlade2.id("textures/entity/arc_blade.png"), 1.5F, 45.0F);
    }

    @Override
    protected int getBlockLightLevel(T entity, BlockPos blockPos) {
        return 15;
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.0F, state.boundingBoxHeight / 2, 0.0F);
        poseStack.mulPose(camera.orientation);
        float turn = state.ageInTicks * spin;
        for (int i = LAG.length - 1; i >= 0; i--) {
            int color = ARGB.color(ALPHA[i], 255, 255, 255);
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.0F, i * 0.01F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(LAG[i] - turn));
            poseStack.scale(size, size, size);
            submitNodeCollector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
                vertex(buffer, pose, state.lightCoords, color, -0.5F, -0.5F, 0, 1);
                vertex(buffer, pose, state.lightCoords, color, 0.5F, -0.5F, 1, 1);
                vertex(buffer, pose, state.lightCoords, color, 0.5F, 0.5F, 1, 0);
                vertex(buffer, pose, state.lightCoords, color, -0.5F, 0.5F, 0, 0);
            });
            poseStack.popPose();
        }
        poseStack.popPose();
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, int light, int color, float x, float y, int u, int v) {
        buffer.addVertex(pose, x, y, 0.0F)
            .setColor(color)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }
}
