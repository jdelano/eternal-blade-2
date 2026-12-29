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
import net.minecraft.util.Mth;

/**
 * The Remnant: a towering patchwork of Entropy's generals' broken pieces. A chest of riveted iron with the Stoker's
 * furnace burning in it for a heart; the Drowned Smith's helm, a crown of the Herald's antenna spines on it; the
 * Siegebreaker's tower shield on its left arm; the Wayfinder's lantern hanging from its right hand. Its texture is 128
 * square (textures/entity/remnant.png, from tools/gen/textures.py, which lays out the same boxes); drawn half again as
 * big ({@link RemnantRenderer}).
 *
 * <p>It lumbers, swings its right arm at whoever's close, holds its lantern high marking a spot, and caught in the
 * gate's light it's dragged upright, arms flung wide.
 */
public class RemnantModel extends EntityModel<RemnantRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("remnant"), "main");

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public RemnantModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightArm = body.getChild("right_arm");
        this.leftArm = body.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Model space: up is -y, the front is -z, its right is -x.
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 72).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 16.0F, 7.0F), PartPose.offset(-4.5F, 8.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(28, 72).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 16.0F, 7.0F), PartPose.offset(4.5F, 8.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, -18.0F, -5.0F, 18.0F, 18.0F, 10.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        CubeListBuilder head = CubeListBuilder.create().texOffs(56, 0).addBox(-5.0F, -10.0F, -5.0F, 10.0F, 10.0F, 10.0F);
        // The Herald's crown of spines.
        float[][] spines = {{-4.0F, -15.0F}, {-2.0F, -17.0F}, {0.0F, -18.0F}, {2.0F, -17.0F}, {4.0F, -15.0F}};
        for (float[] spine : spines) head.texOffs(96, 0).addBox(spine[0] - 0.5F, spine[1], -0.5F, 1.0F, -spine[1] - 10.0F, 1.0F);
        body.addOrReplaceChild("head", head, PartPose.offset(0.0F, -18.0F, 0.0F));
        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(64, 28).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 18.0F, 6.0F)
                .texOffs(88, 28).addBox(-2.5F, 16.0F, -2.5F, 5.0F, 6.0F, 5.0F), PartPose.offset(-12.0F, -16.0F, 0.0F));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 28).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 18.0F, 6.0F)
                .texOffs(24, 28).addBox(3.0F, -4.0F, -9.0F, 2.0F, 22.0F, 18.0F), PartPose.offset(12.0F, -16.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(RemnantRenderState state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos * 0.45F, amount = Math.min(1.0F, state.walkAnimationSpeed);
        head.yRot = Mth.clamp(state.yRot, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F;
        rightLeg.xRot = Mth.cos(stride) * 0.6F * amount;
        leftLeg.xRot = Mth.cos(stride + Mth.PI) * 0.6F * amount;
        body.xRot = 0.12F;
        body.zRot = Mth.cos(stride) * 0.04F * amount;
        rightArm.xRot = Mth.cos(stride + Mth.PI) * 0.4F * amount;
        rightArm.zRot = 0.1F;
        leftArm.xRot = -0.15F + Mth.cos(stride) * 0.2F * amount;
        leftArm.zRot = -0.05F;
        if (state.attackTime > 0.0F) {
            float swing = Mth.sin(state.attackTime * Mth.PI);
            rightArm.xRot = -1.8F * swing;
            body.yRot = 0.3F * swing;
        } else {
            body.yRot = 0.0F;
        }
        if (state.marking) {
            rightArm.xRot = -2.8F;
            rightArm.zRot = 0.2F;
        }
        if (state.held) {
            // Dragged upright by the gate's light, arms flung wide.
            float shake = Mth.sin(state.ageInTicks * 0.9F) * 0.04F;
            body.xRot = -0.25F + shake;
            head.xRot = -0.6F;
            rightArm.xRot = -0.3F;
            rightArm.zRot = 1.3F + shake;
            leftArm.xRot = -0.3F;
            leftArm.zRot = -1.3F - shake;
            rightLeg.xRot = 0.0F;
            leftLeg.xRot = 0.0F;
        }
    }
}
