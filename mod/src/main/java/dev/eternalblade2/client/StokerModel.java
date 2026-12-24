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
 * The Stoker: a furnace that walks. A firebox for a body, its barred grate glowing; a hooded head with two eye slits
 * set on its front; long arms ending in fists bigger than they are; short thick legs; and a chimney on its back (its
 * smoke is the entity's own, fold/Stoker). Its model is about three blocks tall, drawn a quarter bigger
 * ({@link StokerRenderer}), its texture 128 square
 * (textures/entity/stoker.png, from tools/gen/textures.py, which lays out the same boxes).
 *
 * <p>It sways as it lumbers, swings its arms against its stride, and brings both fists down together when it slams.
 */
public class StokerModel extends EntityModel<StokerRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("stoker"), "main");

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public StokerModel(ModelPart root) {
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
        // The firebox and its chimney, pivoting at the waist. Model space: up is -y, the front is -z, the right is -x.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-10.0F, -22.0F, -7.0F, 20.0F, 22.0F, 14.0F)
                .texOffs(104, 0).addBox(2.0F, -36.0F, 2.0F, 6.0F, 14.0F, 6.0F), PartPose.offset(0.0F, 10.0F, 0.0F));
        body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(68, 0).addBox(-5.0F, -7.0F, -6.0F, 10.0F, 7.0F, 8.0F), PartPose.offset(0.0F, -22.0F, -2.0F));
        // Each arm: an upper arm, then a fist bigger than it.
        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 36).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 18.0F, 6.0F)
                .texOffs(0, 64).addBox(-4.0F, 15.0F, -4.0F, 8.0F, 9.0F, 8.0F), PartPose.offset(-14.0F, -20.0F, 0.0F));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(24, 36).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 18.0F, 6.0F)
                .texOffs(32, 64).addBox(-4.0F, 15.0F, -4.0F, 8.0F, 9.0F, 8.0F), PartPose.offset(14.0F, -20.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(48, 36).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 14.0F, 7.0F), PartPose.offset(-5.0F, 10.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(76, 36).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 14.0F, 7.0F), PartPose.offset(5.0F, 10.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(StokerRenderState state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos * 0.6662F, amount = Math.min(1.0F, state.walkAnimationSpeed);
        head.yRot = Mth.clamp(state.yRot, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F;
        rightLeg.xRot = Mth.cos(stride) * 1.1F * amount;
        leftLeg.xRot = Mth.cos(stride + Mth.PI) * 1.1F * amount;
        rightArm.xRot = Mth.cos(stride + Mth.PI) * 0.7F * amount;
        leftArm.xRot = Mth.cos(stride) * 0.7F * amount;
        // A lumbering sway, and a slow breath at rest.
        body.zRot = Mth.cos(stride) * 0.06F * amount;
        body.y += Mth.sin(state.ageInTicks * 0.08F) * 0.4F;
        rightArm.zRot = 0.08F;
        leftArm.zRot = -0.08F;
        if (state.attackTime > 0.0F) {
            // Both fists up over its head, then down.
            float slam = Mth.sin(state.attackTime * Mth.PI);
            rightArm.xRot -= slam * 2.6F;
            leftArm.xRot -= slam * 2.6F;
            body.xRot = slam * 0.25F;
        }
    }
}
