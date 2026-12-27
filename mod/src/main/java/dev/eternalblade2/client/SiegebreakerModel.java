package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Siegebreaker;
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
 * The Siegebreaker: a hulk of riveted iron plate. A barrel body with great pauldrons, a shut helm sunk between them,
 * its visor slit glowing; a mortar on its back over the right shoulder; on the left arm a tower shield from shoulder
 * to ground, covering its front; in the right fist a hammer held head-forward like a ram; thick armored legs. About
 * three and a half blocks tall, drawn three tenths bigger ({@link SiegebreakerRenderer}), its texture 128 square
 * (textures/entity/siegebreaker.png, from tools/gen/textures.py, which lays out the same boxes).
 *
 * <p>It tramps with its shield up; swings the hammer overhead and down; plants its feet and raises the mortar upright
 * to fire; and staggered, reels back with its shield swung wide.
 */
public class SiegebreakerModel extends EntityModel<SiegebreakerRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("siegebreaker"), "main");

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart mortar;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public SiegebreakerModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.mortar = body.getChild("mortar");
        this.rightArm = body.getChild("right_arm");
        this.leftArm = body.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Model space: up is -y, the front is -z, its right is -x.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-11.0F, -20.0F, -7.0F, 22.0F, 20.0F, 14.0F), PartPose.offset(0.0F, 10.0F, 0.0F));
        body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(76, 0).addBox(-5.0F, -10.0F, -5.0F, 10.0F, 11.0F, 10.0F), PartPose.offset(0.0F, -20.0F, -1.0F));
        body.addOrReplaceChild("mortar", CubeListBuilder.create()
                .texOffs(76, 72).addBox(-3.0F, -12.0F, -3.0F, 6.0F, 12.0F, 6.0F), PartPose.offsetAndRotation(-5.0F, -17.0F, 6.0F, -0.7F, 0.0F, 0.0F));
        // The right arm, its pauldron, and the hammer held forward from its fist.
        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 36).addBox(-4.0F, -2.0F, -4.0F, 8.0F, 20.0F, 8.0F)
                .texOffs(76, 96).addBox(-6.0F, -4.0F, -5.0F, 10.0F, 5.0F, 10.0F)
                .texOffs(0, 96).addBox(-1.0F, 15.0F, -18.0F, 2.0F, 2.0F, 16.0F)
                .texOffs(40, 96).addBox(-4.0F, 12.0F, -26.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(-14.0F, -17.0F, 0.0F));
        // The left arm, its pauldron, and the tower shield before it.
        PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(32, 36).addBox(-4.0F, -2.0F, -4.0F, 8.0F, 18.0F, 8.0F)
                .texOffs(76, 96).addBox(-4.0F, -4.0F, -5.0F, 10.0F, 5.0F, 10.0F), PartPose.offset(14.0F, -17.0F, 0.0F));
        leftArm.addOrReplaceChild("shield", CubeListBuilder.create()
                .texOffs(64, 36).addBox(-22.0F, -6.0F, -2.0F, 26.0F, 32.0F, 2.0F), PartPose.offset(0.0F, 4.0F, -8.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 72).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 14.0F, 8.0F), PartPose.offset(-5.5F, 10.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(32, 72).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 14.0F, 8.0F), PartPose.offset(5.5F, 10.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(SiegebreakerRenderState state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos * 0.5F, amount = Math.min(1.0F, state.walkAnimationSpeed);
        head.yRot = Mth.clamp(state.yRot, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.4F;
        head.zRot = 0.0F;
        rightLeg.xRot = Mth.cos(stride) * 0.6F * amount;
        leftLeg.xRot = Mth.cos(stride + Mth.PI) * 0.6F * amount;
        rightLeg.zRot = 0.0F;
        leftLeg.zRot = 0.0F;
        body.xRot = 0.05F + Mth.sin(state.ageInTicks * 0.04F) * 0.015F;
        body.zRot = Mth.cos(stride) * 0.04F * amount;
        rightArm.xRot = Mth.cos(stride + Mth.PI) * 0.25F * amount;
        rightArm.yRot = 0.0F;
        rightArm.zRot = 0.05F;
        // The shield held square before it.
        leftArm.xRot = -0.12F;
        leftArm.yRot = 0.0F;
        leftArm.zRot = 0.0F;
        mortar.xRot = -0.7F;
        switch (state.state) {
            case Siegebreaker.BRACING, Siegebreaker.BARRAGE -> {
                // Feet planted wide, leaning in, the mortar upright.
                rightLeg.zRot = 0.18F;
                leftLeg.zRot = -0.18F;
                rightLeg.xRot = 0.0F;
                leftLeg.xRot = 0.0F;
                body.xRot = 0.15F;
                mortar.xRot = -0.05F;
            }
            case Siegebreaker.STAGGERED -> {
                // Reeling back, the shield swung wide and low.
                body.xRot = -0.22F + Mth.sin(state.ageInTicks * 0.3F) * 0.05F;
                body.zRot = Mth.sin(state.ageInTicks * 0.2F) * 0.1F;
                head.zRot = Mth.sin(state.ageInTicks * 0.2F + 1.0F) * 0.2F;
                leftArm.xRot = 0.35F;
                leftArm.zRot = -0.95F;
                rightArm.xRot = 0.3F;
            }
            default -> {}
        }
        if (state.attackTime > 0.0F) {
            float swing = Mth.sin(state.attackTime * Mth.PI);
            rightArm.xRot -= swing * 2.4F;
            rightArm.yRot = swing * 0.3F;
        }
    }
}
