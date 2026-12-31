package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/**
 * The Lanternmoth ({@link dev.eternalblade2.animal.Lanternmoth}): a furred thorax and head, feathered antennae, a long
 * abdomen glowing like a lantern's flame, and two pairs of broad flat wings marked with pale eyes. It hovers half a block
 * up, bobbing, its wings a fast blur of beats; settled, they fold back over its body. Texture 64 by 32
 * (textures/entity/lanternmoth.png, and lanternmoth_glow.png for its light, from tools/gen/textures.py).
 */
public class LanternmothModel extends EntityModel<LanternmothModel.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("lanternmoth"), "main");

    /** A living thing's usual, and whether it's on the wing. */
    public static class State extends LivingEntityRenderState {
        public boolean flying;
    }

    private final ModelPart body;
    private final ModelPart abdomen;
    private final ModelPart rightWing, leftWing, rightHindwing, leftHindwing;

    public LanternmothModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.abdomen = body.getChild("abdomen");
        this.rightWing = body.getChild("right_wing");
        this.leftWing = body.getChild("left_wing");
        this.rightHindwing = body.getChild("right_hindwing");
        this.leftHindwing = body.getChild("left_hindwing");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, -1.5F, -2.5F, 3.0F, 3.0F, 4.0F)
                .texOffs(16, 0).addBox(-1.0F, -1.0F, -4.5F, 2.0F, 2.0F, 2.0F)
                .texOffs(0, 18).addBox(-1.5F, 1.5F, -1.5F, 3.0F, 2.0F, 0.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
        body.addOrReplaceChild("abdomen", CubeListBuilder.create()
                .texOffs(0, 8).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 1.5F, -0.25F, 0.0F, 0.0F));
        body.addOrReplaceChild("right_antenna", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-2.0F, -4.0F, 0.0F, 2.0F, 4.0F, 0.0F), PartPose.offsetAndRotation(-0.5F, -1.0F, -4.0F, -0.5F, 0.4F, 0.0F));
        body.addOrReplaceChild("left_antenna", CubeListBuilder.create()
                .texOffs(24, 0).mirror().addBox(0.0F, -4.0F, 0.0F, 2.0F, 4.0F, 0.0F), PartPose.offsetAndRotation(0.5F, -1.0F, -4.0F, -0.5F, -0.4F, 0.0F));
        // The wings: flat, hinged at the thorax's sides.
        body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(20, 4).addBox(-9.0F, 0.0F, -2.0F, 9.0F, 0.0F, 7.0F), PartPose.offset(-1.5F, -1.5F, -1.0F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create()
                .texOffs(20, 4).mirror().addBox(0.0F, 0.0F, -2.0F, 9.0F, 0.0F, 7.0F), PartPose.offset(1.5F, -1.5F, -1.0F));
        body.addOrReplaceChild("right_hindwing", CubeListBuilder.create()
                .texOffs(20, 12).addBox(-7.0F, 0.0F, 0.0F, 7.0F, 0.0F, 6.0F), PartPose.offset(-1.5F, -1.0F, 1.5F));
        body.addOrReplaceChild("left_hindwing", CubeListBuilder.create()
                .texOffs(20, 12).mirror().addBox(0.0F, 0.0F, 0.0F, 7.0F, 0.0F, 6.0F), PartPose.offset(1.5F, -1.0F, 1.5F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float t = state.ageInTicks;
        body.yRot = state.yRot * Mth.DEG_TO_RAD * 0.5F;
        if (state.flying) {
            // A blur of beats, the hindwings a little behind; bobbing as it hovers.
            float beat = 0.5F + 0.5F * Mth.sin(t * 2.2F), lag = 0.5F + 0.5F * Mth.sin(t * 2.2F - 0.8F);
            rightWing.zRot = 0.1F + 0.9F * beat;
            leftWing.zRot = -rightWing.zRot;
            rightHindwing.zRot = 0.1F + 0.7F * lag;
            leftHindwing.zRot = -rightHindwing.zRot;
            body.y += Mth.sin(t * 0.25F) * 0.8F;
            body.xRot = -0.1F + Mth.sin(t * 0.25F + 1.0F) * 0.05F;
            abdomen.xRot = -0.25F + Mth.sin(t * 0.25F) * 0.08F;
        } else {
            // Settled: on the ground, wings folded back like a roof.
            body.y = 22.5F;
            rightWing.zRot = 0.35F;
            rightWing.yRot = 0.6F;
            leftWing.zRot = -0.35F;
            leftWing.yRot = -0.6F;
            rightHindwing.zRot = 0.3F;
            rightHindwing.yRot = 0.5F;
            leftHindwing.zRot = -0.3F;
            leftHindwing.yRot = -0.5F;
        }
    }
}
