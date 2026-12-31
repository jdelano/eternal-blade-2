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
 * The Tideskate ({@link dev.eternalblade2.animal.Tideskate}): a ray, a flat body with two cephalic lobes at the front,
 * broad wings in two joints that ripple as it swims, the tips a beat behind, and a long whip of a tail. Saddled, a
 * saddle and its strap. Texture 128 by 64 (textures/entity/tideskate.png, and tideskate_glow.png for the static points
 * on its back, from tools/gen/textures.py).
 */
public class TideskateModel extends EntityModel<TideskateModel.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("tideskate"), "main");

    /** A living thing's usual, its saddle, and whether it's in the water. */
    public static class State extends LivingEntityRenderState {
        public boolean saddled;
        public boolean inWater;
    }

    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart saddle;
    private final ModelPart rightWing, leftWing, rightTip, leftTip;

    public TideskateModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.tail = body.getChild("tail");
        this.saddle = body.getChild("saddle");
        this.rightWing = body.getChild("right_wing");
        this.leftWing = body.getChild("left_wing");
        this.rightTip = rightWing.getChild("right_wing_tip");
        this.leftTip = leftWing.getChild("left_wing_tip");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -2.0F, -7.0F, 8.0F, 3.0F, 14.0F)
                .texOffs(46, 0).addBox(-3.5F, -1.5F, -9.0F, 7.0F, 2.0F, 2.0F)
                .texOffs(66, 0).addBox(-4.0F, -1.5F, -11.0F, 2.0F, 2.0F, 3.0F)
                .texOffs(66, 0).mirror().addBox(2.0F, -1.5F, -11.0F, 2.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 22.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 14.0F), PartPose.offset(0.0F, -0.5F, 7.0F));
        PartDefinition right = body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(46, 6).addBox(-8.0F, -1.0F, -5.0F, 8.0F, 2.0F, 10.0F), PartPose.offset(-4.0F, 0.0F, 0.0F));
        right.addOrReplaceChild("right_wing_tip", CubeListBuilder.create()
                .texOffs(46, 20).addBox(-7.0F, -0.5F, -3.0F, 7.0F, 1.0F, 6.0F), PartPose.offset(-8.0F, 0.0F, 0.0F));
        PartDefinition left = body.addOrReplaceChild("left_wing", CubeListBuilder.create()
                .texOffs(46, 6).mirror().addBox(0.0F, -1.0F, -5.0F, 8.0F, 2.0F, 10.0F), PartPose.offset(4.0F, 0.0F, 0.0F));
        left.addOrReplaceChild("left_wing_tip", CubeListBuilder.create()
                .texOffs(46, 20).mirror().addBox(0.0F, -0.5F, -3.0F, 7.0F, 1.0F, 6.0F), PartPose.offset(8.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("saddle", CubeListBuilder.create()
                .texOffs(84, 0).addBox(-3.0F, -3.5F, -3.0F, 6.0F, 2.0F, 7.0F)
                .texOffs(84, 10).addBox(-4.5F, -2.5F, -0.5F, 9.0F, 4.0F, 1.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float t = state.ageInTicks;
        // Faster beats when it's going (ridden, or swimming hard); slow flops ashore.
        float pace = state.inWater ? 0.18F + Math.min(1.0F, state.walkAnimationSpeed) * 0.25F : 0.08F;
        float reach = state.inWater ? 0.35F : 0.12F;
        float wave = Mth.sin(t * pace), behind = Mth.sin(t * pace - 0.9F);
        rightWing.zRot = wave * reach;
        leftWing.zRot = -rightWing.zRot;
        rightTip.zRot = behind * reach * 1.3F;
        leftTip.zRot = -rightTip.zRot;
        tail.yRot = Mth.sin(t * 0.12F) * 0.25F;
        tail.xRot = -0.05F + Mth.sin(t * pace - 1.6F) * 0.06F;
        body.xRot = state.inWater ? state.xRot * Mth.DEG_TO_RAD : 0.0F;
        body.y += state.inWater ? wave * -0.4F : 0.0F;
        saddle.visible = state.saddled;
    }
}
