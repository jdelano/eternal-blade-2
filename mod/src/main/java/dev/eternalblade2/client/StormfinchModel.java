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
 * The Stormfinch ({@link dev.eternalblade2.animal.Stormfinch}): a small round body, a head with a short beak and a
 * ragged crest, wings folded along its sides (spread and beating in flight), a fanned tail, and two thin legs that tuck
 * back as it flies. Texture 32 by 32 (textures/entity/stormfinch.png, from tools/gen/textures.py). It hops along the
 * ground.
 */
public class StormfinchModel extends EntityModel<StormfinchModel.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("stormfinch"), "main");

    /** A living thing's usual, whether it's on the wing, and its wingbeat (as a parrot's). */
    public static class State extends LivingEntityRenderState {
        public boolean flying;
        public float flapAngle;
    }

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightWing, leftWing, rightLeg, leftLeg;

    public StormfinchModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, -2.0F, -2.5F, 3.0F, 3.0F, 5.0F), PartPose.offset(0.0F, 21.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(16, 0).addBox(-1.5F, -3.0F, -2.5F, 3.0F, 3.0F, 3.0F)
                .texOffs(28, 0).addBox(-0.5F, -1.5F, -3.5F, 1.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 19.5F, -2.0F));
        head.addOrReplaceChild("crest", CubeListBuilder.create()
                .texOffs(16, 6).addBox(0.0F, -2.0F, -1.0F, 0.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -3.0F, -1.0F, -0.4F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(0, 8).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 2.0F, 5.0F), PartPose.offset(-1.5F, 19.2F, -1.5F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                .texOffs(0, 8).mirror().addBox(0.0F, 0.0F, 0.0F, 1.0F, 2.0F, 5.0F), PartPose.offset(1.5F, 19.2F, -1.5F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 0.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 20.0F, 2.5F, 0.25F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(14, 16).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 2.0F, 0.0F), PartPose.offset(-0.8F, 22.0F, 0.5F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(14, 16).mirror().addBox(-0.5F, 0.0F, 0.0F, 1.0F, 2.0F, 0.0F), PartPose.offset(0.8F, 22.0F, 0.5F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        head.yRot = state.yRot * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD;
        if (state.flying) {
            rightWing.zRot = 0.2F + state.flapAngle * 1.1F;
            leftWing.zRot = -rightWing.zRot;
            rightLeg.xRot = leftLeg.xRot = 1.2F;
            tail.xRot = 0.1F;
            return;
        }
        // Hopping: a little bounce of the whole bird as it goes, the tail flicking.
        float hop = Math.abs(Mth.sin(state.walkAnimationPos * 1.6F)) * Math.min(1.0F, state.walkAnimationSpeed * 2.0F) * 1.5F;
        for (ModelPart part : new ModelPart[] {body, head, tail, rightWing, leftWing, rightLeg, leftLeg}) part.y -= hop;
        tail.xRot = 0.25F + Mth.sin(state.ageInTicks * 0.4F) * 0.08F;
    }
}
