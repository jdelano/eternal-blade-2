package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.animal.Ashgrazer;
import dev.eternalblade2.animal.CinderGoat;
import dev.eternalblade2.animal.FoldAnimal;
import dev.eternalblade2.animal.Glassback;
import dev.eternalblade2.animal.Lanternmoth;
import dev.eternalblade2.animal.Stormfinch;
import dev.eternalblade2.animal.Tideskate;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * The renderers of the Fold's eternal animals ({@link dev.eternalblade2.animal}): each with its own model and texture,
 * the young drawn at half size, and a glow layer for what shines (the Cinder goat's embers, the Glassback's crystals,
 * the Lanternmoth's light, the Tideskate's static).
 */
public final class AnimalRenderers {
    private AnimalRenderers() {}

    static Identifier texture(String name) {
        return EternalBlade2.id("textures/entity/" + name + ".png");
    }

    /** An eternal animal's renderer: the young are its model at half size. */
    abstract static class Base<T extends FoldAnimal, S extends LivingEntityRenderState, M extends EntityModel<S>> extends MobRenderer<T, S, M> {
        private final Identifier texture;

        Base(EntityRendererProvider.Context context, M model, float shadow, String name, boolean glows) {
            super(context, model, shadow);
            this.texture = texture(name);
            if (glows) addLayer(new GlowLayer<>(this, texture(name + "_glow")));
        }

        @Override
        protected void scale(S state, PoseStack poseStack) {
            poseStack.scale(state.ageScale, state.ageScale, state.ageScale);
        }

        @Override
        public Identifier getTextureLocation(S state) {
            return texture;
        }
    }

    public static class AshgrazerRenderer extends Base<Ashgrazer, AshgrazerModel.State, AshgrazerModel> {
        public AshgrazerRenderer(EntityRendererProvider.Context context) {
            super(context, new AshgrazerModel(context.bakeLayer(AshgrazerModel.LAYER)), 0.6F, "ashgrazer", false);
        }

        @Override
        public AshgrazerModel.State createRenderState() {
            return new AshgrazerModel.State();
        }

        @Override
        public void extractRenderState(Ashgrazer grazer, AshgrazerModel.State state, float partialTicks) {
            super.extractRenderState(grazer, state, partialTicks);
            state.shorn = grazer.isShorn();
            state.grazePosition = grazer.getHeadGrazePosition(partialTicks);
            state.grazeAngle = grazer.getHeadGrazeAngle(partialTicks, state.xRot);
        }
    }

    public static class CinderGoatRenderer extends Base<CinderGoat, LivingEntityRenderState, CinderGoatModel> {
        public CinderGoatRenderer(EntityRendererProvider.Context context) {
            super(context, new CinderGoatModel(context.bakeLayer(CinderGoatModel.LAYER)), 0.55F, "cinder_goat", true);
        }

        @Override
        public LivingEntityRenderState createRenderState() {
            return new LivingEntityRenderState();
        }
    }

    public static class GlassbackRenderer extends Base<Glassback, LivingEntityRenderState, GlassbackModel> {
        public GlassbackRenderer(EntityRendererProvider.Context context) {
            super(context, new GlassbackModel(context.bakeLayer(GlassbackModel.LAYER)), 0.45F, "glassback", true);
        }

        @Override
        public LivingEntityRenderState createRenderState() {
            return new LivingEntityRenderState();
        }
    }

    public static class LanternmothRenderer extends Base<Lanternmoth, LanternmothModel.State, LanternmothModel> {
        public LanternmothRenderer(EntityRendererProvider.Context context) {
            super(context, new LanternmothModel(context.bakeLayer(LanternmothModel.LAYER)), 0.25F, "lanternmoth", true);
        }

        @Override
        public LanternmothModel.State createRenderState() {
            return new LanternmothModel.State();
        }

        @Override
        public void extractRenderState(Lanternmoth moth, LanternmothModel.State state, float partialTicks) {
            super.extractRenderState(moth, state, partialTicks);
            state.flying = moth.isFlying();
        }

        /** It makes its own light: never darker than dusk, bright as a torch while it's lighting the way. */
        @Override
        protected int getBlockLightLevel(Lanternmoth moth, BlockPos pos) {
            return moth.isLit() ? 15 : Math.max(10, super.getBlockLightLevel(moth, pos));
        }
    }

    public static class TideskateRenderer extends Base<Tideskate, TideskateModel.State, TideskateModel> {
        public TideskateRenderer(EntityRendererProvider.Context context) {
            super(context, new TideskateModel(context.bakeLayer(TideskateModel.LAYER)), 0.7F, "tideskate", true);
        }

        @Override
        public TideskateModel.State createRenderState() {
            return new TideskateModel.State();
        }

        @Override
        public void extractRenderState(Tideskate skate, TideskateModel.State state, float partialTicks) {
            super.extractRenderState(skate, state, partialTicks);
            state.saddled = skate.isSaddled();
            state.inWater = skate.isInWater();
        }
    }

    public static class StormfinchRenderer extends Base<Stormfinch, StormfinchModel.State, StormfinchModel> {
        public StormfinchRenderer(EntityRendererProvider.Context context) {
            super(context, new StormfinchModel(context.bakeLayer(StormfinchModel.LAYER)), 0.2F, "stormfinch", false);
        }

        @Override
        public StormfinchModel.State createRenderState() {
            return new StormfinchModel.State();
        }

        @Override
        public void extractRenderState(Stormfinch finch, StormfinchModel.State state, float partialTicks) {
            super.extractRenderState(finch, state, partialTicks);
            state.flying = finch.isFlying();
            float flap = Mth.lerp(partialTicks, finch.oFlap, finch.flap);
            float speed = Mth.lerp(partialTicks, finch.oFlapSpeed, finch.flapSpeed);
            state.flapAngle = (Mth.sin(flap) + 1.0F) * speed;
        }
    }
}
