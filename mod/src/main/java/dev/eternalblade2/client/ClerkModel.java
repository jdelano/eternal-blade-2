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
 * One of the Quartermaster's clerks ({@link dev.eternalblade2.fold.Clerk}): a little iron-banded strongbox on two short
 * legs, its lid a crack open with two violet eyes glinting under it, a quill standing up behind the lid. About a block
 * tall; its texture 64 by 32 (textures/entity/clerk.png, from tools/gen/textures.py, which lays out the same boxes).
 * It scuttles, rocking side to side, and its lid flips up when it flicks a quill.
 */
public class ClerkModel extends EntityModel<ClerkModel.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("clerk"), "main");

    /** A living thing's usual, and its throw. */
    public static class State extends LivingEntityRenderState {
        public float attackTime;
    }

    private final ModelPart box;
    private final ModelPart lid;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public ClerkModel(ModelPart root) {
        super(root);
        this.box = root.getChild("box");
        this.lid = box.getChild("lid");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // The box, its lock plate, on its legs. Model space: up is -y, the front is -z.
        PartDefinition box = root.addOrReplaceChild("box", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -8.0F, -4.0F, 10.0F, 8.0F, 8.0F)
                .texOffs(36, 0).addBox(-1.0F, -6.0F, -5.0F, 2.0F, 3.0F, 1.0F), PartPose.offset(0.0F, 20.0F, 0.0F));
        // The lid, hinged at the back, and the quill standing up behind it.
        box.addOrReplaceChild("lid", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-5.0F, -3.0F, -8.0F, 10.0F, 3.0F, 8.0F)
                .texOffs(36, 16).addBox(2.0F, -12.0F, -1.0F, 1.0F, 9.0F, 3.0F), PartPose.offset(0.0F, -8.0F, 4.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(46, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offset(-2.5F, 20.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(46, 6).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offset(2.5F, 20.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos * 1.2F, amount = Math.min(1.0F, state.walkAnimationSpeed);
        rightLeg.xRot = Mth.cos(stride) * 1.1F * amount;
        leftLeg.xRot = Mth.cos(stride + Mth.PI) * 1.1F * amount;
        box.zRot = Mth.cos(stride) * 0.12F * amount;
        box.yRot = state.yRot * Mth.DEG_TO_RAD * 0.3F;
        // A crack open, breathing; flipped up as it throws.
        lid.xRot = -0.25F - Mth.sin(state.ageInTicks * 0.15F) * 0.05F - Mth.sin(state.attackTime * Mth.PI) * 0.9F;
    }
}
