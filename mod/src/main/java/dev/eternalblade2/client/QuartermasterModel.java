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
 * The Quartermaster: a strongbox on legs. An iron-banded chest for a body with a brass lock plate on its front; two
 * crates of stock strapped on its back; a brass head with one violet lens, under a clerk's cap; long arms, the right
 * holding a great key like a club, the left its ledger; short legs. About two and a half blocks tall, drawn a third
 * bigger ({@link QuartermasterRenderer}), its texture 128 square (textures/entity/quartermaster.png, from
 * tools/gen/textures.py, which lays out the same boxes).
 *
 * <p>It plods, brings its key down overhead, reaches back over its shoulder to hurl a crate, and
 * while it takes its count it holds its ledger up to its lens and taps the key against its leg.
 */
public class QuartermasterModel extends EntityModel<QuartermasterRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("quartermaster"), "main");

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public QuartermasterModel(ModelPart root) {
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
        // The strongbox, its lock plate, and the two crates on its back, pivoting at the waist. Model space: up is -y,
        // the front is -z, the right is -x.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, -18.0F, -6.0F, 18.0F, 18.0F, 12.0F)
                .texOffs(60, 0).addBox(-2.5F, -11.0F, -7.0F, 5.0F, 6.0F, 1.0F)
                .texOffs(0, 30).addBox(-8.0F, -17.0F, 6.0F, 16.0F, 12.0F, 8.0F)
                .texOffs(48, 30).addBox(-6.0F, -27.0F, 7.0F, 12.0F, 10.0F, 7.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        // The head: brass, one lens, a cap with a short visor.
        body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(72, 0).addBox(-4.5F, -8.0F, -4.5F, 9.0F, 8.0F, 9.0F)
                .texOffs(108, 0).addBox(-2.0F, -6.0F, -6.5F, 4.0F, 4.0F, 2.0F)
                .texOffs(86, 17).addBox(-5.0F, -10.0F, -5.0F, 10.0F, 2.0F, 10.0F)
                .texOffs(86, 47).addBox(-4.0F, -8.5F, -8.0F, 8.0F, 1.0F, 3.0F), PartPose.offset(0.0F, -18.0F, -1.0F));
        // The right arm and its key: the shaft runs forward out of the fist, the bit hangs at its far end, the bow
        // stands out behind the fist.
        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 16.0F, 5.0F)
                .texOffs(0, 71).addBox(-3.0F, 13.0F, -3.0F, 6.0F, 7.0F, 6.0F)
                .texOffs(0, 84).addBox(-1.0F, 16.0F, -22.0F, 2.0F, 2.0F, 19.0F)
                .texOffs(42, 84).addBox(-1.0F, 18.0F, -22.0F, 2.0F, 5.0F, 4.0F)
                .texOffs(54, 84).addBox(-1.0F, 18.0F, -16.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(62, 84).addBox(-1.0F, 12.0F, 3.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(-11.5F, -15.0F, 0.0F));
        // The left arm and its ledger, held against the outside of the hand.
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(20, 50).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 16.0F, 5.0F)
                .texOffs(24, 71).addBox(-3.0F, 13.0F, -3.0F, 6.0F, 7.0F, 6.0F)
                .texOffs(82, 84).addBox(3.0F, 11.0F, -5.0F, 2.0F, 10.0F, 9.0F), PartPose.offset(11.5F, -15.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(40, 51).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 12.0F, 7.0F), PartPose.offset(-5.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(68, 51).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 12.0F, 7.0F), PartPose.offset(5.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(QuartermasterRenderState state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos * 0.6662F, amount = Math.min(1.0F, state.walkAnimationSpeed);
        head.yRot = Mth.clamp(state.yRot, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F;
        rightLeg.xRot = Mth.cos(stride) * 0.9F * amount;
        leftLeg.xRot = Mth.cos(stride + Mth.PI) * 0.9F * amount;
        rightArm.xRot = Mth.cos(stride + Mth.PI) * 0.5F * amount;
        leftArm.xRot = Mth.cos(stride) * 0.5F * amount;
        rightArm.zRot = 0.06F;
        leftArm.zRot = -0.06F;
        // A heavy plod, and the load on its back shifting at rest.
        body.zRot = Mth.cos(stride) * 0.05F * amount;
        body.y += Mth.sin(state.ageInTicks * 0.07F) * 0.3F;
        if (state.counting) {
            // The ledger up before its lens, head bowed to it; the key tapping.
            leftArm.xRot = -1.35F;
            leftArm.yRot = 0.55F;
            head.xRot = 0.4F;
            rightArm.xRot = -0.25F + Mth.sin(state.ageInTicks * 0.6F) * 0.18F;
        }
        if (state.dazed) {
            // Its books out: slumped and swaying, head hung, the torn ledger dangling, the key dragging.
            body.xRot = 0.3F;
            body.zRot = Mth.sin(state.ageInTicks * 0.12F) * 0.12F;
            head.xRot = 0.8F;
            head.zRot = Mth.sin(state.ageInTicks * 0.2F) * 0.2F;
            leftArm.xRot = 0.35F;
            leftArm.zRot = -0.3F;
            rightArm.xRot = 0.2F;
            rightArm.zRot = 0.25F;
        }
        if (state.throwAnim > 0.0F) {
            // Back over its shoulder to the pack, then forward and down.
            float through = 1.0F - state.throwAnim;
            leftArm.xRot = -3.0F * Mth.sin(through * Mth.PI) + through * 0.6F;
            body.yRot = -0.35F * Mth.sin(through * Mth.PI);
        }
        if (state.attackTime > 0.0F) {
            // The key up overhead and down.
            float swing = Mth.sin(state.attackTime * Mth.PI);
            rightArm.xRot -= swing * 2.5F;
            body.xRot = swing * 0.2F;
            body.yRot = swing * 0.25F;
        }
    }
}
