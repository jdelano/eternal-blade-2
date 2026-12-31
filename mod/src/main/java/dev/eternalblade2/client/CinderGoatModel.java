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
 * The Cinder goat ({@link dev.eternalblade2.animal.CinderGoat}): rangy, long-legged, its head held high on a short neck,
 * a shaggy mane over the shoulders, a beard, and long horns sweeping up and back in two joints, their tips glowing.
 * Texture 128 by 64 (textures/entity/cinder_goat.png, and cinder_goat_glow.png for the embers, from
 * tools/gen/textures.py).
 */
public class CinderGoatModel extends EntityModel<LivingEntityRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("cinder_goat"), "main");

    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightHind, leftHind, rightFront, leftFront;

    public CinderGoatModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.tail = root.getChild("body").getChild("tail");
        this.rightHind = root.getChild("right_hind_leg");
        this.leftHind = root.getChild("left_hind_leg");
        this.rightFront = root.getChild("right_front_leg");
        this.leftFront = root.getChild("left_front_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -7.0F, -7.0F, 8.0F, 7.0F, 14.0F)
                .texOffs(0, 21).addBox(-4.5F, -8.0F, -7.5F, 9.0F, 5.0F, 5.0F), PartPose.offset(0.0F, 15.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(30, 21).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -7.0F, 7.0F, 0.5F, 0.0F, 0.0F));
        // The head high, the muzzle, the beard, the ears out to the sides.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-2.5F, -7.0F, -5.0F, 5.0F, 6.0F, 6.0F)
                .texOffs(72, 0).addBox(-2.0F, -5.0F, -9.0F, 4.0F, 4.0F, 4.0F)
                .texOffs(72, 8).addBox(-1.0F, -1.0F, -8.0F, 2.0F, 3.0F, 1.0F)
                .texOffs(90, 0).addBox(-5.0F, -6.0F, -2.0F, 3.0F, 1.0F, 2.0F)
                .texOffs(90, 0).mirror().addBox(2.0F, -6.0F, -2.0F, 3.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 9.0F, -7.0F));
        // The horns, up and back, then back again to the glowing tips.
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right_horn" : "left_horn";
            PartDefinition horn = head.addOrReplaceChild(name, CubeListBuilder.create().texOffs(100, 0).mirror(side > 0)
                    .addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(side * 1.5F, -7.0F, -2.0F, -0.7F, 0.0F, side * 0.3F));
            horn.addOrReplaceChild(name + "_tip", CubeListBuilder.create().texOffs(108, 0).mirror(side > 0)
                    .addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, -0.7F, 0.0F, 0.0F));
        }
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 32).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F);
        CubeListBuilder mirrored = CubeListBuilder.create().texOffs(0, 32).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.5F, 15.0F, 5.5F));
        root.addOrReplaceChild("left_hind_leg", mirrored, PartPose.offset(2.5F, 15.0F, 5.5F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.5F, 15.0F, -5.5F));
        root.addOrReplaceChild("left_front_leg", mirrored, PartPose.offset(2.5F, 15.0F, -5.5F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos * 0.6662F, amount = state.walkAnimationSpeed;
        rightHind.xRot = Mth.cos(stride) * 1.3F * amount;
        leftHind.xRot = Mth.cos(stride + Mth.PI) * 1.3F * amount;
        rightFront.xRot = Mth.cos(stride + Mth.PI) * 1.3F * amount;
        leftFront.xRot = Mth.cos(stride) * 1.3F * amount;
        head.yRot = state.yRot * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD + Mth.cos(stride * 2.0F) * 0.05F * amount;
        tail.zRot = Mth.sin(state.ageInTicks * 0.3F) * 0.25F;
    }
}
