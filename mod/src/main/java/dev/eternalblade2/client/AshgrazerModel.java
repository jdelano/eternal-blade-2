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
 * The Ashgrazer ({@link dev.eternalblade2.animal.Ashgrazer}): a low, heavy body on four short legs under a shaggy fleece
 * with a hump over the shoulders, a long soot-dark face with a blunt muzzle, two short horns curling back and down, ears
 * drooping out to the sides. Shorn, the fleece and its forelock are gone and the charcoal body shows. Texture 128 by 64
 * (textures/entity/ashgrazer.png, from tools/gen/textures.py, which lays out the same boxes). Its head goes down to the
 * ground as it grazes.
 */
public class AshgrazerModel extends EntityModel<AshgrazerModel.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("ashgrazer"), "main");

    /** A living thing's usual, its fleece, and its head as it grazes. */
    public static class State extends LivingEntityRenderState {
        public boolean shorn;
        public float grazePosition;
        public float grazeAngle;
    }

    private final ModelPart fleece;
    private final ModelPart head;
    private final ModelPart forelock;
    private final ModelPart rightHind, leftHind, rightFront, leftFront;

    public AshgrazerModel(ModelPart root) {
        super(root);
        this.fleece = root.getChild("body").getChild("fleece");
        this.head = root.getChild("head");
        this.forelock = head.getChild("forelock");
        this.rightHind = root.getChild("right_hind_leg");
        this.leftHind = root.getChild("left_hind_leg");
        this.rightFront = root.getChild("right_front_leg");
        this.leftFront = root.getChild("left_front_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Model space: up is -y, the front is -z, the ground at y 24.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -8.0F, 8.0F, 8.0F, 16.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
        // The fleece over it, the hump over the shoulders, a tuft of a tail.
        body.addOrReplaceChild("fleece", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-5.5F, -10.0F, -9.0F, 11.0F, 11.0F, 18.0F)
                .texOffs(64, 24).addBox(-4.0F, -13.0F, -7.0F, 8.0F, 3.0F, 9.0F)
                .texOffs(100, 24).addBox(-1.5F, -9.0F, 9.0F, 3.0F, 4.0F, 2.0F), PartPose.ZERO);
        // The long face and muzzle, the horns curling back and down, the drooping ears.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-2.5F, -4.0F, -6.0F, 5.0F, 5.0F, 7.0F)
                .texOffs(72, 0).addBox(-2.0F, -2.0F, -9.0F, 4.0F, 4.0F, 3.0F)
                .texOffs(88, 0).addBox(-4.5F, -5.0F, -3.0F, 2.0F, 2.0F, 4.0F)
                .texOffs(88, 6).addBox(-5.0F, -4.0F, 1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(100, 0).addBox(-5.0F, -2.0F, -2.0F, 2.0F, 1.0F, 2.0F)
                .mirror()
                .texOffs(88, 0).addBox(2.5F, -5.0F, -3.0F, 2.0F, 2.0F, 4.0F)
                .texOffs(88, 6).addBox(3.0F, -4.0F, 1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(100, 0).addBox(3.0F, -2.0F, -2.0F, 2.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 10.0F, -8.0F));
        head.addOrReplaceChild("forelock", CubeListBuilder.create()
                .texOffs(100, 6).addBox(-3.0F, -5.0F, -5.0F, 6.0F, 2.0F, 4.0F), PartPose.ZERO);
        CubeListBuilder leg = CubeListBuilder.create().texOffs(64, 40).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F);
        CubeListBuilder mirrored = CubeListBuilder.create().texOffs(64, 40).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.5F, 16.0F, 6.0F));
        root.addOrReplaceChild("left_hind_leg", mirrored, PartPose.offset(2.5F, 16.0F, 6.0F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.5F, 16.0F, -6.0F));
        root.addOrReplaceChild("left_front_leg", mirrored, PartPose.offset(2.5F, 16.0F, -6.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos * 0.6662F, amount = state.walkAnimationSpeed;
        rightHind.xRot = Mth.cos(stride) * 1.2F * amount;
        leftHind.xRot = Mth.cos(stride + Mth.PI) * 1.2F * amount;
        rightFront.xRot = Mth.cos(stride + Mth.PI) * 1.2F * amount;
        leftFront.xRot = Mth.cos(stride) * 1.2F * amount;
        head.yRot = state.yRot * Mth.DEG_TO_RAD;
        head.xRot = state.grazeAngle;
        head.y += state.grazePosition * 7.0F;
        fleece.visible = !state.shorn;
        forelock.visible = !state.shorn;
    }
}
