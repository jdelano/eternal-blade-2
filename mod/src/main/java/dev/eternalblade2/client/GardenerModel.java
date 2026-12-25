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
 * The Gardener: a tall, gaunt figure of wicker and vine. A narrow body of woven withies with a crystal heart glowing
 * in its chest; a head like a closed bud, a ruff of petals round its neck; a flower on each shoulder; long thin arms,
 * the right holding a pruning hook, a long haft forward and down with a curved blade at its end; long legs ending in
 * splayed roots. About three blocks tall, drawn a fifth bigger ({@link GardenerRenderer}), its texture 128 square
 * (textures/entity/gardener.png, from tools/gen/textures.py, which lays out the same boxes).
 *
 * <p>It stalks with long strides, sweeps the hook down, lobs seed pods underarm with its left hand, and stuck fast in
 * the ground strains with both arms up.
 */
public class GardenerModel extends EntityModel<GardenerRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("gardener"), "main");

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public GardenerModel(ModelPart root) {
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
        // The body, its crystal heart, the petal ruff and the shoulder flowers. Model space: up is -y, the front is -z.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -16.0F, -3.0F, 10.0F, 16.0F, 6.0F)
                .texOffs(36, 0).addBox(-2.0F, -13.0F, -4.0F, 4.0F, 4.0F, 1.0F)
                .texOffs(32, 24).addBox(-5.0F, -18.0F, -5.0F, 10.0F, 3.0F, 10.0F)
                .texOffs(72, 44).addBox(-9.0F, -19.0F, -2.0F, 4.0F, 4.0F, 4.0F)
                .texOffs(72, 44).addBox(5.0F, -19.0F, -2.0F, 4.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 2.0F, 0.0F));
        body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-4.0F, -10.0F, -4.0F, 8.0F, 10.0F, 8.0F), PartPose.offset(0.0F, -17.0F, -0.5F));
        // The right arm and the hook: the haft forward out of the fist, the blade hanging from its end.
        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 44).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 18.0F, 4.0F)
                .texOffs(0, 70).addBox(-1.0F, 14.0F, -26.0F, 2.0F, 2.0F, 26.0F)
                .texOffs(60, 70).addBox(-0.5F, 14.0F, -32.0F, 1.0F, 8.0F, 6.0F), PartPose.offset(-7.0F, -14.0F, 0.0F));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(16, 44).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 18.0F, 4.0F), PartPose.offset(7.0F, -14.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(32, 44).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 20.0F, 5.0F)
                .texOffs(88, 44).addBox(-3.5F, 20.0F, -3.5F, 7.0F, 2.0F, 7.0F), PartPose.offset(-3.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(52, 44).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 20.0F, 5.0F)
                .texOffs(88, 44).addBox(-3.5F, 20.0F, -3.5F, 7.0F, 2.0F, 7.0F), PartPose.offset(3.0F, 2.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(GardenerRenderState state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos * 0.5F, amount = Math.min(1.0F, state.walkAnimationSpeed);
        head.yRot = Mth.clamp(state.yRot, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F + 0.15F;
        rightLeg.xRot = Mth.cos(stride) * 0.7F * amount;
        leftLeg.xRot = Mth.cos(stride + Mth.PI) * 0.7F * amount;
        rightArm.xRot = -0.35F + Mth.cos(stride + Mth.PI) * 0.25F * amount;
        leftArm.xRot = Mth.cos(stride) * 0.5F * amount;
        rightArm.zRot = 0.08F;
        leftArm.zRot = -0.12F + Mth.sin(state.ageInTicks * 0.05F) * 0.04F;
        // A stooped, swaying stalk.
        body.xRot = 0.18F + Mth.sin(state.ageInTicks * 0.04F) * 0.03F;
        body.zRot = Mth.cos(stride) * 0.05F * amount;
        if (state.stuck) {
            // Stuck fast: both arms up, straining, the body thrown back.
            rightArm.xRot = -2.6F + Mth.sin(state.ageInTicks * 0.5F) * 0.15F;
            leftArm.xRot = -2.7F + Mth.cos(state.ageInTicks * 0.5F) * 0.15F;
            body.xRot = -0.2F;
            rightLeg.xRot = 0.0F;
            leftLeg.xRot = 0.0F;
        }
        if (state.throwAnim > 0.0F) {
            float through = 1.0F - state.throwAnim;
            leftArm.xRot = 0.6F - 2.2F * Mth.sin(through * Mth.PI);
        }
        if (state.attackTime > 0.0F) {
            float swing = Mth.sin(state.attackTime * Mth.PI);
            rightArm.xRot -= swing * 1.8F;
            body.xRot = 0.18F + swing * 0.4F;
        }
    }
}
