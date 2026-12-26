package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * The Wayfinder (and its echoes): tall and gaunt, in a long travelling robe that hides its legs and sweeps the
 * ground, a cloak hanging down its back, a satchel at its hip; a deep hood over a face of shadow with two pale lights
 * for eyes; long sleeves, the right hand gripping a staff taller than it is with a lantern at its head. About two and a
 * half blocks tall, drawn a little bigger ({@link WayfinderRenderer}), its texture 128 square
 * (textures/entity/wayfinder.png and wayfinder_echo.png, from tools/gen/textures.py, which lays out the same boxes).
 *
 * <p>It glides, its robe swaying; swings its staff down at whoever's close; and marking a spot, holds the staff high.
 */
public class WayfinderModel extends EntityModel<WayfinderRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("wayfinder"), "main");

    private final ModelPart skirt;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;

    public WayfinderModel(ModelPart root) {
        super(root);
        this.skirt = root.getChild("skirt");
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightArm = body.getChild("right_arm");
        this.leftArm = body.getChild("left_arm");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Model space: up is -y, the front is -z, its right is -x.
        root.addOrReplaceChild("skirt", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, 0.0F, -4.0F, 12.0F, 14.0F, 8.0F), PartPose.offset(0.0F, 10.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(44, 0).addBox(-5.0F, -12.0F, -3.0F, 10.0F, 12.0F, 6.0F)
                .texOffs(80, 0).addBox(-6.0F, -12.0F, 3.0F, 12.0F, 24.0F, 1.0F)
                .texOffs(84, 42).addBox(5.0F, -3.0F, -2.5F, 3.0F, 5.0F, 5.0F), PartPose.offset(0.0F, 10.0F, 0.0F));
        body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(32, 24).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.7F)), PartPose.offset(0.0F, -12.0F, 0.0F));
        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 42).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 13.0F, 5.0F)
                .texOffs(48, 42).addBox(-1.0F, -16.0F, -4.5F, 2.0F, 34.0F, 2.0F)
                .texOffs(60, 42).addBox(-2.5F, -21.0F, -6.0F, 5.0F, 5.0F, 5.0F), PartPose.offset(-7.5F, -10.0F, 0.0F));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(24, 42).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 13.0F, 5.0F), PartPose.offset(7.5F, -10.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(WayfinderRenderState state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos * 0.6F, amount = Math.min(1.0F, state.walkAnimationSpeed);
        head.yRot = Mth.clamp(state.yRot, -45.0F, 45.0F) * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F;
        skirt.xRot = Mth.cos(stride) * 0.08F * amount + 0.04F;
        skirt.zRot = Mth.sin(state.ageInTicks * 0.06F) * 0.03F;
        body.xRot = 0.08F;
        body.zRot = Mth.cos(stride) * 0.03F * amount;
        // The staff held upright beside it; the free arm swinging a little.
        rightArm.xRot = -0.25F + Mth.cos(stride + Mth.PI) * 0.15F * amount;
        rightArm.yRot = 0.0F;
        rightArm.zRot = 0.05F;
        leftArm.xRot = Mth.cos(stride) * 0.4F * amount;
        leftArm.zRot = -0.1F;
        if (state.marking) {
            // The staff thrust high, the other hand reaching out.
            rightArm.xRot = -2.7F;
            rightArm.zRot = -0.2F;
            leftArm.xRot = -1.3F;
            leftArm.zRot = -0.5F;
        }
        if (state.attackTime > 0.0F) {
            float swing = Mth.sin(state.attackTime * Mth.PI);
            rightArm.xRot = -0.25F - swing * 1.9F;
            rightArm.yRot = swing * 0.3F;
        }
    }
}
