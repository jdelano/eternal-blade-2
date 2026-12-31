package dev.eternalblade2.client.construct;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The Resonator: it bobs as its jet pack holds it up, leans into its flight with its legs trailing, swings its right
 * fist to punch, and raises both arms toward its humming forks before an arc.
 */
public class ResonatorModel extends EntityModel<ResonatorRenderState> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart rightFork;
    private final ModelPart leftFork;

    public ResonatorModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightArm = body.getChild("right_arm");
        this.leftArm = body.getChild("left_arm");
        this.rightLeg = body.getChild("right_leg");
        this.leftLeg = body.getChild("left_leg");
        this.rightFork = body.getChild("right_fork");
        this.leftFork = body.getChild("left_fork");
    }

    @Override
    public void setupAnim(ResonatorRenderState state) {
        super.setupAnim(state);
        float t = state.ageInTicks;
        body.y += Mth.sin(t * 0.15F) * 0.8F;
        body.xRot += state.lean * 0.5F;
        head.yRot = state.yRot * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD - body.xRot;
        rightLeg.xRot += 0.15F + state.lean * 0.6F + Mth.sin(t * 0.1F) * 0.08F;
        leftLeg.xRot += 0.05F + state.lean * 0.5F + Mth.sin(t * 0.1F + 1.3F) * 0.08F;
        rightArm.zRot += 0.12F + Mth.sin(t * 0.09F) * 0.04F;
        leftArm.zRot -= 0.12F + Mth.sin(t * 0.09F) * 0.04F;
        rightArm.xRot += state.lean * 0.4F + Mth.sin(t * 0.12F) * 0.06F;
        leftArm.xRot += state.lean * 0.4F - Mth.sin(t * 0.12F) * 0.06F;
        if (state.charging) {
            rightArm.xRot = -2.7F;
            leftArm.xRot = -2.7F;
            rightArm.zRot = 0.35F;
            leftArm.zRot = -0.35F;
            rightFork.zRot = Mth.sin(t * 3.1F) * 0.05F;
            leftFork.zRot = Mth.sin(t * 2.7F + 1.0F) * 0.05F;
        }
        if (state.attackTime > 0.0F) {
            float swing = Mth.sin(state.attackTime * Mth.PI);
            rightArm.xRot -= swing * 1.8F;
            body.yRot = Mth.sin(Mth.sqrt(state.attackTime) * Mth.TWO_PI) * 0.2F;
        }
    }
}
