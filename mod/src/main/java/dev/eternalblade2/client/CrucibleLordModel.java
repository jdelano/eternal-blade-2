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
 * The Crucible Lord: a great iron crucible on four short legs splayed at its corners, a rim round its mouth and a spout
 * at its front, its top a pool of molten metal; out of the pool rises a figure of molten metal to the waist, broad
 * shouldered, crusted plates on its shoulders, a head with burning eyes, and a ladle in its right fist. About three
 * blocks tall, drawn a quarter bigger ({@link CrucibleLordRenderer}), its texture 128 square
 * (textures/entity/crucible_lord.png and crucible_lord_crusted.png, from tools/gen/textures.py, which lays out the
 * same boxes).
 *
 * <p>It stumps along on its legs, the figure swaying over its pot; swings the ladle down; flicks it forward to cast
 * slag; and stands with both arms raised to tip its crucible or stoke its feeds.
 */
public class CrucibleLordModel extends EntityModel<CrucibleLordRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("crucible_lord"), "main");

    private final ModelPart pot;
    private final ModelPart figure;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart[] legs = new ModelPart[4];

    public CrucibleLordModel(ModelPart root) {
        super(root);
        this.pot = root.getChild("pot");
        this.figure = pot.getChild("figure");
        this.head = figure.getChild("head");
        this.rightArm = figure.getChild("right_arm");
        this.leftArm = figure.getChild("left_arm");
        for (int i = 0; i < 4; i++) legs[i] = root.getChild("leg" + i);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // The pot, its rim (four walls round its molten top) and its spout. Model space: up is -y, the front is -z, the right is -x.
        PartDefinition pot = root.addOrReplaceChild("pot", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-10.0F, -14.0F, -10.0F, 20.0F, 14.0F, 20.0F)
                .texOffs(0, 34).addBox(-11.0F, -16.0F, -11.0F, 22.0F, 3.0F, 1.0F)
                .texOffs(0, 34).addBox(-11.0F, -16.0F, 10.0F, 22.0F, 3.0F, 1.0F)
                .texOffs(84, 0).addBox(-11.0F, -16.0F, -10.0F, 1.0F, 3.0F, 20.0F)
                .texOffs(84, 0).addBox(10.0F, -16.0F, -10.0F, 1.0F, 3.0F, 20.0F)
                .texOffs(48, 34).addBox(-2.0F, -16.0F, -14.0F, 4.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 14.0F, 0.0F));
        // The molten figure, sunk to the waist in the pot; crusted plates on its shoulders.
        PartDefinition figure = pot.addOrReplaceChild("figure", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-6.0F, -14.0F, -4.0F, 12.0F, 16.0F, 8.0F)
                .texOffs(64, 64).addBox(-9.0F, -15.0F, -3.0F, 6.0F, 3.0F, 6.0F)
                .texOffs(64, 64).addBox(3.0F, -15.0F, -3.0F, 6.0F, 3.0F, 6.0F), PartPose.offset(0.0F, -14.0F, 0.0F));
        figure.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(40, 40).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, -14.0F, -1.0F));
        // The right arm and the ladle: its haft forward out of the fist, the cup at its end.
        figure.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(72, 40).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 16.0F, 5.0F)
                .texOffs(0, 64).addBox(-1.0F, 12.0F, -20.0F, 2.0F, 2.0F, 18.0F)
                .texOffs(40, 64).addBox(-3.0F, 10.0F, -26.0F, 6.0F, 4.0F, 6.0F), PartPose.offset(-9.0F, -12.0F, 0.0F));
        figure.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(92, 40).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 16.0F, 5.0F), PartPose.offset(9.0F, -12.0F, 0.0F));
        // Four short legs at the pot's corners, splayed out.
        float[][] corners = {{-7.0F, -7.0F}, {7.0F, -7.0F}, {-7.0F, 7.0F}, {7.0F, 7.0F}};
        for (int i = 0; i < 4; i++) {
            root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(112, 40).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F),
                    PartPose.offsetAndRotation(corners[i][0], 14.0F, corners[i][1], corners[i][1] < 0 ? 0.25F : -0.25F, 0.0F,
                            corners[i][0] < 0 ? 0.25F : -0.25F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(CrucibleLordRenderState state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos * 0.8F, amount = Math.min(1.0F, state.walkAnimationSpeed);
        head.yRot = Mth.clamp(state.yRot, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F;
        // Diagonal pairs of legs step together.
        for (int i = 0; i < 4; i++) {
            float phase = (i == 0 || i == 3) ? 0.0F : Mth.PI;
            legs[i].xRot = (i < 2 ? 0.25F : -0.25F) + Mth.cos(stride + phase) * 0.6F * amount;
        }
        // The pot rocks as it stumps along; the figure sways over it, breathing.
        pot.zRot = Mth.cos(stride) * 0.05F * amount;
        pot.y = 14.0F - Math.abs(Mth.sin(stride)) * 1.0F * amount;
        figure.xRot = 0.1F + Mth.sin(state.ageInTicks * 0.06F) * 0.03F;
        figure.zRot = Mth.sin(state.ageInTicks * 0.045F) * 0.04F;
        rightArm.xRot = -0.3F + Mth.cos(stride + Mth.PI) * 0.3F * amount;
        leftArm.xRot = Mth.cos(stride) * 0.4F * amount;
        rightArm.zRot = 0.15F;
        leftArm.zRot = -0.15F;
        if (state.standing) {
            // Both arms high, the figure thrown back.
            rightArm.xRot = -2.7F + Mth.sin(state.ageInTicks * 0.3F) * 0.1F;
            leftArm.xRot = -2.7F + Mth.cos(state.ageInTicks * 0.3F) * 0.1F;
            rightArm.zRot = 0.4F;
            leftArm.zRot = -0.4F;
            figure.xRot = -0.3F;
        }
        if (state.castAnim > 0.0F) {
            float through = 1.0F - state.castAnim;
            rightArm.xRot = -0.3F - 1.6F * Mth.sin(through * Mth.PI);
        }
        if (state.attackTime > 0.0F) {
            float swing = Mth.sin(state.attackTime * Mth.PI);
            rightArm.xRot -= swing * 2.4F;
            figure.xRot = 0.1F + swing * 0.35F;
        }
    }
}
