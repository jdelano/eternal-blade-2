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
 * The Glassback ({@link dev.eternalblade2.animal.Glassback}): a stocky body low on four stumpy legs under a domed shell
 * of glassy plates, five crystals standing from its ridge at angles (the middle one the tallest), a small blunt head and a short tail. Texture 64 by
 * 64 (textures/entity/glassback.png, and glassback_glow.png for the crystals' light, from tools/gen/textures.py). It
 * sways from side to side as it plods.
 */
public class GlassbackModel extends EntityModel<LivingEntityRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("glassback"), "main");

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightHind, leftHind, rightFront, leftFront;

    public GlassbackModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.rightHind = root.getChild("right_hind_leg");
        this.leftHind = root.getChild("left_hind_leg");
        this.rightFront = root.getChild("right_front_leg");
        this.leftFront = root.getChild("left_front_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -4.0F, -5.0F, 7.0F, 4.0F, 10.0F), PartPose.offset(0.0F, 21.0F, 0.0F));
        PartDefinition shell = body.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 14).addBox(-4.5F, -8.0F, -6.0F, 9.0F, 5.0F, 12.0F), PartPose.ZERO);
        // The crystals along the ridge, each at its own angle, the tallest in the middle.
        shell.addOrReplaceChild("crystal_a", CubeListBuilder.create().texOffs(44, 0).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -7.5F, -3.5F, 0.3F, 0.4F, 0.1F));
        shell.addOrReplaceChild("crystal_b", CubeListBuilder.create().texOffs(44, 0).addBox(-1.5F, -6.0F, -1.5F, 3.0F, 6.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -7.5F, 0.5F, -0.1F, 0.7F, 0.0F));
        shell.addOrReplaceChild("crystal_c", CubeListBuilder.create().texOffs(56, 0).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(-3.0F, -7.0F, -0.5F, 0.0F, 0.0F, -0.55F));
        shell.addOrReplaceChild("crystal_d", CubeListBuilder.create().texOffs(56, 0).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(3.0F, -7.0F, 2.0F, 0.0F, 0.0F, 0.55F));
        shell.addOrReplaceChild("crystal_e", CubeListBuilder.create().texOffs(56, 0).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -7.5F, 4.5F, -0.55F, 0.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(44, 12).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 3.0F, 4.0F), PartPose.offset(0.0F, 19.0F, -5.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(14, 32).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 20.0F, 5.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 32).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F);
        CubeListBuilder mirrored = CubeListBuilder.create().texOffs(0, 32).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.5F, 21.0F, 3.5F));
        root.addOrReplaceChild("left_hind_leg", mirrored, PartPose.offset(2.5F, 21.0F, 3.5F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.5F, 21.0F, -3.5F));
        root.addOrReplaceChild("left_front_leg", mirrored, PartPose.offset(2.5F, 21.0F, -3.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos * 1.1F, amount = state.walkAnimationSpeed;
        rightHind.xRot = Mth.cos(stride) * 1.0F * amount;
        leftHind.xRot = Mth.cos(stride + Mth.PI) * 1.0F * amount;
        rightFront.xRot = Mth.cos(stride + Mth.PI) * 1.0F * amount;
        leftFront.xRot = Mth.cos(stride) * 1.0F * amount;
        body.zRot = Mth.cos(stride) * 0.08F * amount;
        head.yRot = state.yRot * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD;
        tail.yRot = Mth.cos(stride) * 0.3F * amount;
    }
}
