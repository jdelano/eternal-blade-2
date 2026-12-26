package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Beastmaster;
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
 * The Beastmaster: a huge hunched keeper. A broad body in a leather jerkin under a mantle of shaggy fur over its
 * shoulders and back; a wolf's skull for a helm, its snout jutting forward, horns curling out from its sides; thick
 * arms, the right holding the coiled whip's handle with a length of lash hanging from it, the left bare-fisted, bound
 * in leather; heavy legs in fur leggings. About three blocks tall, drawn a fifth bigger ({@link BeastmasterRenderer}),
 * its texture 128 square (textures/entity/beastmaster.png, from tools/gen/textures.py, which lays out the same boxes).
 *
 * <p>It lumbers; lashes with its right arm; cracks the whip overhead; stamps with its head down before a charge,
 * charges head-first with its arms back, and dazed, sways with its arms hanging.
 */
public class BeastmasterModel extends EntityModel<BeastmasterRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("beastmaster"), "main");

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public BeastmasterModel(ModelPart root) {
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
        // The body and its fur mantle. Model space: up is -y, the front is -z.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, -18.0F, -6.0F, 18.0F, 18.0F, 12.0F)
                .texOffs(0, 100).addBox(-11.0F, -20.0F, -7.0F, 22.0F, 8.0F, 14.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        // The skull helm: the skull, its snout forward, a horn out of each side.
        body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-5.0F, -9.0F, -5.0F, 10.0F, 9.0F, 10.0F)
                .texOffs(40, 30).addBox(-3.0F, -5.0F, -10.0F, 6.0F, 5.0F, 5.0F)
                .texOffs(64, 30).addBox(5.0F, -10.0F, -1.0F, 6.0F, 2.0F, 2.0F)
                .texOffs(64, 30).addBox(-11.0F, -10.0F, -1.0F, 6.0F, 2.0F, 2.0F)
                .texOffs(80, 30).addBox(9.0F, -15.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(80, 30).addBox(-11.0F, -15.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offset(0.0F, -18.0F, -3.0F));
        // The right arm, the whip's handle in its fist and the lash hanging from it.
        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 18.0F, 6.0F)
                .texOffs(48, 50).addBox(-1.0F, 13.0F, -8.0F, 2.0F, 2.0F, 6.0F)
                .texOffs(64, 50).addBox(-0.5F, 14.0F, -9.0F, 1.0F, 12.0F, 1.0F), PartPose.offset(-12.0F, -16.0F, 0.0F));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(24, 50).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 18.0F, 6.0F), PartPose.offset(12.0F, -16.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 76).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 16.0F, 7.0F), PartPose.offset(-5.0F, 8.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(28, 76).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 16.0F, 7.0F), PartPose.offset(5.0F, 8.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(BeastmasterRenderState state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos * 0.6F, amount = Math.min(1.0F, state.walkAnimationSpeed);
        head.yRot = Mth.clamp(state.yRot, -35.0F, 35.0F) * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.4F;
        rightLeg.xRot = Mth.cos(stride) * 0.8F * amount;
        leftLeg.xRot = Mth.cos(stride + Mth.PI) * 0.8F * amount;
        rightArm.xRot = Mth.cos(stride + Mth.PI) * 0.4F * amount;
        leftArm.xRot = Mth.cos(stride) * 0.5F * amount;
        rightArm.zRot = 0.12F;
        leftArm.zRot = -0.12F;
        body.xRot = 0.25F + Mth.sin(state.ageInTicks * 0.05F) * 0.02F;
        body.zRot = Mth.cos(stride) * 0.05F * amount;
        switch (state.charge) {
            case Beastmaster.WINDING -> {
                // Head down, stamping.
                body.xRot = 0.6F;
                head.xRot = 0.5F;
                rightLeg.xRot = Mth.sin(state.ageInTicks * 0.9F) * 0.5F;
                rightArm.xRot = 0.6F;
                leftArm.xRot = 0.6F;
            }
            case Beastmaster.CHARGING -> {
                // Head-first, arms swept back.
                body.xRot = 0.8F;
                head.xRot = 0.4F;
                rightArm.xRot = 1.2F;
                leftArm.xRot = 1.2F;
                rightLeg.xRot = Mth.cos(state.ageInTicks * 1.2F) * 1.1F;
                leftLeg.xRot = Mth.cos(state.ageInTicks * 1.2F + Mth.PI) * 1.1F;
            }
            case Beastmaster.DAZED -> {
                // Swaying, arms hanging.
                body.xRot = 0.1F;
                body.zRot = Mth.sin(state.ageInTicks * 0.25F) * 0.15F;
                head.zRot = Mth.sin(state.ageInTicks * 0.25F + 1.0F) * 0.3F;
                rightArm.xRot = 0.0F;
                leftArm.xRot = 0.0F;
            }
            default -> head.zRot = 0.0F;
        }
        if (state.crackAnim > 0.0F) {
            float through = 1.0F - state.crackAnim;
            rightArm.xRot = -2.8F * Mth.sin(through * Mth.PI) + through * 0.6F;
        }
        if (state.attackTime > 0.0F) {
            float swing = Mth.sin(state.attackTime * Mth.PI);
            rightArm.xRot -= swing * 2.2F;
            rightArm.yRot = swing * 0.4F;
        } else {
            rightArm.yRot = 0.0F;
        }
    }
}
