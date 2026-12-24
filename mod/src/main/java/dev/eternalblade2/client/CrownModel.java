package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * The Eternal Crown as worn: the armor helm with a crest down its middle, and standing on its rim nine bronze points
 * tipped with violet, one for each Relic fused into the Crown. Three points face front (the middle one taller, rising
 * from the crest), two each face left, right and back.
 *
 * <p>It wraps the helmet model of whatever wears it, so the head it sits on moves as that model's head does. The
 * texture is the Eternal Armor's own ({@code eternalblade:eternium}): the helm where any helmet's is, the crest and
 * the points in the corner a helmet's hat layer would use.
 */
public final class CrownModel<S extends HumanoidRenderState> extends Model<S> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(EternalBlade2.id("eternal_crown"), "main");

    /** Renders the Crown in place of the usual helmet model. */
    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        private final Map<Model<?>, Model<?>> crowns = new WeakHashMap<>();

        @Override
        @SuppressWarnings("rawtypes")
        public Model getGenericArmorModel(ItemStack stack, EquipmentClientInfo.LayerType layer, Model original) {
            if (layer != EquipmentClientInfo.LayerType.HUMANOID || !(original instanceof HumanoidModel<?> helmet)) return original;
            return crowns.computeIfAbsent(helmet, m -> wrap((HumanoidModel<?>) m));
        }
    };

    private final HumanoidModel<S> helmet;
    private final ModelPart head;

    private CrownModel(HumanoidModel<S> helmet) {
        super(Minecraft.getInstance().getEntityModels().bakeLayer(LAYER), RenderTypes::armorCutoutNoCull);
        this.helmet = helmet;
        this.head = root.getChild("head");
    }

    private static <S extends HumanoidRenderState> CrownModel<S> wrap(HumanoidModel<S> helmet) {
        return new CrownModel<>(helmet);
    }

    @Override
    public void setupAnim(S state) {
        helmet.setupAnim(state);
        ModelPart from = helmet.head;
        head.x = from.x;
        head.y = from.y;
        head.z = from.z;
        head.xRot = from.xRot;
        head.yRot = from.yRot;
        head.zRot = from.zRot;
        head.xScale = from.xScale;
        head.yScale = from.yScale;
        head.zScale = from.zScale;
        head.visible = from.visible;
    }

    /** The helm as a vanilla helmet has it, 1 pixel out from the head, and the points on its top rim. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition head = mesh.getRoot().addOrReplaceChild("head",
            CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(1.0F)),
            PartPose.ZERO);
        // The crest: a ridge over the top from front to back, and down the face to the eye slit, 1 proud of the helm.
        head.addOrReplaceChild("crest", CubeListBuilder.create()
            .texOffs(32, 4).addBox(-1.0F, -10.0F, -5.0F, 2.0F, 1.0F, 10.0F)
            .texOffs(56, 4).addBox(-1.0F, -9.0F, -6.0F, 2.0F, 4.0F, 1.0F), PartPose.ZERO);
        // A point is a 3-wide base and a 1-wide tip, 1 thick, standing on the rim (y = -9) with its face outward.
        CubeListBuilder point = CubeListBuilder.create()
            .texOffs(32, 0).addBox(-1.5F, -2.0F, 0.0F, 3.0F, 2.0F, 1.0F)
            .texOffs(40, 0).addBox(-0.5F, -4.0F, 0.0F, 1.0F, 2.0F, 1.0F);
        CubeListBuilder tallest = CubeListBuilder.create()
            .texOffs(44, 0).addBox(-1.5F, -3.0F, 0.0F, 3.0F, 3.0F, 1.0F)
            .texOffs(52, 0).addBox(-0.5F, -5.0F, 0.0F, 1.0F, 2.0F, 1.0F);
        float rim = -9.0F, edge = 5.0F, quarter = (float) (Math.PI / 2);
        head.addOrReplaceChild("point_front", tallest, PartPose.offset(0.0F, rim, -edge - 1.0F)); // on the crest
        head.addOrReplaceChild("point_front_right", point, PartPose.offset(-3.25F, rim, -edge));
        head.addOrReplaceChild("point_front_left", point, PartPose.offset(3.25F, rim, -edge));
        for (int i = 0; i < 2; i++) {
            float along = i == 0 ? -2.5F : 2.5F;
            head.addOrReplaceChild("point_back_" + i, point, PartPose.offsetAndRotation(along, rim, edge, 0, 2 * quarter, 0));
            head.addOrReplaceChild("point_right_" + i, point, PartPose.offsetAndRotation(-edge, rim, along, 0, quarter, 0));
            head.addOrReplaceChild("point_left_" + i, point, PartPose.offsetAndRotation(edge, rim, along, 0, -quarter, 0));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }
}
