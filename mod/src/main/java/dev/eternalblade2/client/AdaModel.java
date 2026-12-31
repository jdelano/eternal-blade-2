package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;

/**
 * Ada on the slim player model, with shapes of her own so she doesn't read as just another player: long hair down
 * her back, a braid over her right shoulder, flying goggles pushed up on her forehead, and her long coat's tail
 * behind her legs, which lifts as she walks so her legs don't swing through it. Brought over from the first pack for
 * her place at home (home/AdaAtHome), where she sits at her desk: the coat's tail then hangs down behind the chair.
 *
 * <p>Her texture is 128 x 64: the left half is laid out like any slim player skin, the right half holds the extra
 * shapes ({@code tools/gen/ada_art.py} draws both). Asleep, she's held still mid-breath: head bowed a little, arms a
 * little out from her sides, nothing swaying.
 */
public class AdaModel extends HumanoidModel<AdaRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("ada"), "main");
    /** How far the coat's tail hangs back from straight down. */
    private static final float TAIL_REST = 0.06F;
    private final ModelPart tail;

    public AdaModel(ModelPart root) {
        super(root);
        tail = body.getChild("coat_tail");
    }

    /** The slim player model and Ada's own shapes. The texture offsets past 64 are in the texture's right half. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, true);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        PartDefinition body = root.getChild("body");
        // Her hair's fullness behind her head, a little wider than the hat layer so their sides don't meet.
        head.addOrReplaceChild("hair_back", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-4.0F, -8.0F, 4.0F, 8.0F, 8.0F, 1.0F, new CubeDeformation(0.6F)),
                PartPose.ZERO);
        // The goggles' two lenses, standing out from the strap painted on the hat layer (just clear of its face).
        head.addOrReplaceChild("goggles", CubeListBuilder.create()
                .texOffs(104, 0).addBox(-3.0F, -8.25F, -5.6F, 2.0F, 2.0F, 1.0F)
                .texOffs(104, 0).addBox(1.0F, -8.25F, -5.6F, 2.0F, 2.0F, 1.0F),
                PartPose.ZERO);
        // The rest of her hair falls down her back from the nape, thick at the top, to a point between her shoulder
        // blades. On the body, so it stays down her back however she turns her head.
        body.addOrReplaceChild("hair_fall", CubeListBuilder.create()
                .texOffs(64, 10).addBox(-4.5F, -0.5F, 2.5F, 9.0F, 4.0F, 3.0F)
                .texOffs(64, 18).addBox(-4.0F, 3.5F, 2.5F, 8.0F, 6.0F, 2.0F),
                PartPose.ZERO);
        // Her braid, brought over her right shoulder: down the front of her coat from under her chin to the ribbon.
        body.addOrReplaceChild("braid", CubeListBuilder.create()
                .texOffs(90, 0).addBox(-3.5F, -0.5F, -3.35F, 2.0F, 9.0F, 1.0F),
                PartPose.ZERO);
        // The coat's tail, hung from the back of her waist to her shins.
        body.addOrReplaceChild("coat_tail", CubeListBuilder.create()
                .texOffs(64, 28).addBox(-4.5F, 0.0F, -0.2F, 9.0F, 9.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 2.5F, TAIL_REST, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(AdaRenderState state) {
        super.setupAnim(state);
        if (state.asleep) {
            head.xRot = 0.32F;
            head.yRot = 0.0F;
            head.zRot = 0.04F;
            body.xRot = 0.0F;
            rightArm.xRot = 0.08F;
            rightArm.yRot = 0.0F;
            rightArm.zRot = 0.2F;
            leftArm.xRot = -0.05F;
            leftArm.yRot = 0.0F;
            leftArm.zRot = -0.24F;
            rightLeg.xRot = 0.06F;
            rightLeg.zRot = 0.03F;
            leftLeg.xRot = -0.04F;
            leftLeg.zRot = -0.03F;
        }
        // The tail swings back with whichever leg is behind her (a leg's xRot is positive as it swings back), so it
        // stays just behind it, and falls back as the leg comes forward.
        tail.xRot = state.isPassenger ? TAIL_REST : TAIL_REST + Math.max(0.0F, Math.max(rightLeg.xRot, leftLeg.xRot));
    }
}
