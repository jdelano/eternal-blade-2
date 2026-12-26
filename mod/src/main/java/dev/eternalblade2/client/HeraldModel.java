package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Herald;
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
 * The Herald: a tall, faceless shape. A narrow body in pale tattered robes that taper below it to a trailing point (it
 * has no legs: it hovers), two long ribbons hanging down its back; a light burning in its chest, where it speaks from;
 * a smooth mask for a head, a slit of light across it, and a crown of five antenna spines; long thin arms ending in
 * open hands. About two and a half blocks from crown to tail, drawn a quarter bigger ({@link HeraldRenderer}), its
 * texture 128 square (textures/entity/herald.png and herald_silent.png, from tools/gen/textures.py).
 *
 * <p>It bobs as it hovers, its robe and ribbons swaying; holds its hands out as it speaks; raises them high to cast;
 * and struck dumb, sags, head bowed and arms hanging.
 */
public class HeraldModel extends EntityModel<HeraldRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("herald"), "main");

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart robe;
    private final ModelPart tail;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightRibbon;
    private final ModelPart leftRibbon;

    public HeraldModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.robe = body.getChild("robe");
        this.tail = robe.getChild("tail");
        this.rightArm = body.getChild("right_arm");
        this.leftArm = body.getChild("left_arm");
        this.rightRibbon = body.getChild("right_ribbon");
        this.leftRibbon = body.getChild("left_ribbon");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Model space: up is -y, the front is -z, its right is -x.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -14.0F, -3.0F, 10.0F, 14.0F, 6.0F)
                .texOffs(34, 0).addBox(-2.0F, -11.0F, -4.0F, 4.0F, 4.0F, 1.0F), PartPose.offset(0.0F, 2.0F, 0.0F));
        PartDefinition robe = body.addOrReplaceChild("robe", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-5.0F, 0.0F, -3.0F, 10.0F, 8.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        robe.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(34, 22).addBox(-3.5F, 0.0F, -2.0F, 7.0F, 8.0F, 4.0F)
                .texOffs(58, 22).addBox(-1.5F, 8.0F, -1.0F, 3.0F, 6.0F, 2.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(34, 40).addBox(-0.5F, -15.0F, -0.5F, 1.0F, 7.0F, 1.0F)
                .texOffs(34, 40).addBox(-3.5F, -13.0F, -0.5F, 1.0F, 7.0F, 1.0F)
                .texOffs(34, 40).addBox(2.5F, -13.0F, -0.5F, 1.0F, 7.0F, 1.0F)
                .texOffs(34, 40).addBox(-0.5F, -13.0F, -3.5F, 1.0F, 7.0F, 1.0F)
                .texOffs(34, 40).addBox(-0.5F, -13.0F, 2.5F, 1.0F, 7.0F, 1.0F), PartPose.offset(0.0F, -14.0F, 0.0F));
        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 58).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 16.0F, 3.0F)
                .texOffs(28, 58).addBox(-2.0F, 15.0F, -2.0F, 4.0F, 3.0F, 4.0F), PartPose.offset(-6.5F, -12.0F, 0.0F));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(14, 58).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 16.0F, 3.0F)
                .texOffs(28, 58).addBox(-2.0F, 15.0F, -2.0F, 4.0F, 3.0F, 4.0F), PartPose.offset(6.5F, -12.0F, 0.0F));
        body.addOrReplaceChild("right_ribbon", CubeListBuilder.create()
                .texOffs(48, 40).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 22.0F, 1.0F), PartPose.offset(-2.5F, -13.0F, 3.0F));
        body.addOrReplaceChild("left_ribbon", CubeListBuilder.create()
                .texOffs(48, 40).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 22.0F, 1.0F), PartPose.offset(2.5F, -13.0F, 3.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(HeraldRenderState state) {
        super.setupAnim(state);
        float t = state.ageInTicks;
        body.y = 2.0F + Mth.sin(t * 0.08F) * 1.2F;
        body.xRot = 0.05F;
        head.yRot = Mth.clamp(state.yRot, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F;
        robe.xRot = 0.08F + Mth.sin(t * 0.07F) * 0.05F;
        tail.xRot = 0.12F + Mth.sin(t * 0.07F + 0.8F) * 0.1F;
        rightRibbon.xRot = 0.25F + Mth.sin(t * 0.09F) * 0.15F;
        leftRibbon.xRot = 0.25F + Mth.sin(t * 0.09F + 1.3F) * 0.15F;
        // Speaking: its hands held out, palms forward.
        rightArm.xRot = -0.7F + Mth.sin(t * 0.06F) * 0.08F;
        leftArm.xRot = -0.7F + Mth.sin(t * 0.06F + 1.0F) * 0.08F;
        rightArm.zRot = 0.35F;
        leftArm.zRot = -0.35F;
        switch (state.state) {
            case Herald.CASTING -> {
                rightArm.xRot = -2.9F;
                leftArm.xRot = -2.9F;
                rightArm.zRot = 0.25F;
                leftArm.zRot = -0.25F;
                head.xRot = -0.4F;
            }
            case Herald.SILENT -> {
                body.xRot = 0.35F;
                head.xRot = 0.7F;
                rightArm.xRot = 0.1F;
                leftArm.xRot = 0.1F;
                rightArm.zRot = 0.05F;
                leftArm.zRot = -0.05F;
            }
            default -> {}
        }
    }
}
