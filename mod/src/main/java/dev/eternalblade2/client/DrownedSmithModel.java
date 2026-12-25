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
 * The Drowned Smith: a smith in a diving helmet. A broad, hunched body of dark iron under a leather apron; a round
 * helmet of verdigris copper sunk between the shoulders, a violet porthole on its front and a valve on top; copper
 * pauldrons; heavy arms, the right holding a great hammer forward like a club; short legs; kelp hanging off the
 * helmet and down its back. About two and a half blocks tall, drawn two-fifths bigger ({@link DrownedSmithRenderer}),
 * its texture 128 square (textures/entity/drowned_smith.png, from tools/gen/textures.py, which lays out the same
 * boxes).
 *
 * <p>It plods, brings the hammer down overhead, swings its free arm forward to fling slag, and works the bellows with
 * both arms high and its body thrown back.
 */
public class DrownedSmithModel extends EntityModel<DrownedSmithRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("drowned_smith"), "main");

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public DrownedSmithModel(ModelPart root) {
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
        // The body, its apron, and kelp down its back. Model space: up is -y, the front is -z, the right is -x.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-10.0F, -16.0F, -6.0F, 20.0F, 16.0F, 12.0F)
                .texOffs(64, 0).addBox(-9.0F, -10.0F, -7.0F, 18.0F, 14.0F, 1.0F)
                .texOffs(84, 75).addBox(4.0F, -15.0F, 6.0F, 1.0F, 8.0F, 1.0F)
                .texOffs(84, 75).addBox(-6.0F, -13.0F, 6.0F, 1.0F, 8.0F, 1.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        // The helmet, sunk between the shoulders: porthole, valve, kelp off its sides.
        body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 28).addBox(-6.0F, -10.0F, -6.0F, 12.0F, 12.0F, 12.0F)
                .texOffs(102, 0).addBox(-3.0F, -7.0F, -7.0F, 6.0F, 6.0F, 1.0F)
                .texOffs(116, 0).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(84, 75).addBox(6.0F, -5.0F, -2.0F, 1.0F, 8.0F, 1.0F)
                .texOffs(84, 75).addBox(-7.0F, -4.0F, 2.0F, 1.0F, 8.0F, 1.0F), PartPose.offset(0.0F, -16.0F, -1.0F));
        // The right arm, its pauldron, and the hammer: the haft forward out of the fist, the head at its end.
        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(48, 28).addBox(-3.5F, -2.0F, -3.5F, 7.0F, 16.0F, 7.0F)
                .texOffs(76, 28).addBox(-4.0F, 13.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(88, 75).addBox(-4.0F, -5.0F, -4.5F, 8.0F, 4.0F, 9.0F)
                .texOffs(0, 75).addBox(-1.0F, 16.0F, -24.0F, 2.0F, 2.0F, 22.0F)
                .texOffs(48, 75).addBox(-5.0F, 13.0F, -30.0F, 10.0F, 8.0F, 8.0F), PartPose.offset(-13.0F, -13.0F, 0.0F));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 52).addBox(-3.5F, -2.0F, -3.5F, 7.0F, 16.0F, 7.0F)
                .texOffs(28, 52).addBox(-4.0F, 13.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(88, 75).addBox(-4.0F, -5.0F, -4.5F, 8.0F, 4.0F, 9.0F), PartPose.offset(13.0F, -13.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(60, 52).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 12.0F, 7.0F), PartPose.offset(-5.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(88, 52).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 12.0F, 7.0F), PartPose.offset(5.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(DrownedSmithRenderState state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos * 0.6662F, amount = Math.min(1.0F, state.walkAnimationSpeed);
        head.yRot = Mth.clamp(state.yRot, -35.0F, 35.0F) * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.4F;
        rightLeg.xRot = Mth.cos(stride) * 0.9F * amount;
        leftLeg.xRot = Mth.cos(stride + Mth.PI) * 0.9F * amount;
        rightArm.xRot = Mth.cos(stride + Mth.PI) * 0.4F * amount;
        leftArm.xRot = Mth.cos(stride) * 0.6F * amount;
        rightArm.zRot = 0.1F;
        leftArm.zRot = -0.1F;
        // A heavy, hunched plod, swaying a little in the water at rest.
        body.xRot = 0.15F;
        body.zRot = Mth.cos(stride) * 0.06F * amount + Mth.sin(state.ageInTicks * 0.05F) * 0.03F;
        if (state.bellows) {
            // Both arms high, the hammer over its head, the body thrown back.
            rightArm.xRot = -2.8F + Mth.sin(state.ageInTicks * 0.3F) * 0.1F;
            leftArm.xRot = -2.6F;
            body.xRot = -0.25F;
        }
        if (state.throwAnim > 0.0F) {
            float through = 1.0F - state.throwAnim;
            leftArm.xRot = -2.4F * Mth.sin(through * Mth.PI) + through * 0.4F;
        }
        if (state.attackTime > 0.0F) {
            float swing = Mth.sin(state.attackTime * Mth.PI);
            rightArm.xRot -= swing * 2.6F;
            body.xRot = 0.15F + swing * 0.3F;
        }
    }
}
