package dev.eternalblade2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Wayfinder;
import dev.eternalblade2.fold.WayfinderEcho;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/**
 * The Wayfinder, with its own model ({@link WayfinderModel}), drawn a little bigger; and its echoes ({@link Echo}), on
 * the same model but for their texture, whose lantern is dark.
 */
public class WayfinderRenderer extends MobRenderer<Wayfinder, WayfinderRenderState, WayfinderModel> {
    private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/wayfinder.png");
    public static final float SCALE = 1.15F;

    private final net.minecraft.client.renderer.item.ItemModelResolver items;

    public WayfinderRenderer(EntityRendererProvider.Context context) {
        super(context, new WayfinderModel(context.bakeLayer(WayfinderModel.LAYER)), 0.7F);
        this.items = context.getItemModelResolver();
    }

    /** The runes it shows (one bit each), as the rune item drawn for each. */
    static void extractRunes(net.minecraft.client.renderer.item.ItemModelResolver items, net.minecraft.world.entity.Entity entity, int mask, WayfinderRenderState state) {
        state.runeCount = 0;
        for (int i = 0; i < 6; i++) {
            if ((mask & (1 << i)) == 0) continue;
            net.minecraft.world.item.ItemStack rune = new net.minecraft.world.item.ItemStack(dev.eternalblade2.registry.ModItems.WAY_RUNE.get());
            rune.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                    new net.minecraft.world.item.component.CustomModelData(java.util.List.of((float) i), java.util.List.of(), java.util.List.of(), java.util.List.of()));
            items.updateForNonLiving(state.runes[state.runeCount++], rune, net.minecraft.world.item.ItemDisplayContext.GROUND, entity);
        }
    }

    /** The runes burning in the air over its head, facing whoever looks, side by side. */
    static void submitRunes(WayfinderRenderState state, PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector,
            net.minecraft.client.renderer.state.level.CameraRenderState camera) {
        for (int i = 0; i < state.runeCount; i++) {
            pose.pushPose();
            pose.translate(0.0F, state.boundingBoxHeight * SCALE + 0.5F, 0.0F);
            pose.mulPose(camera.orientation);
            pose.translate((i - (state.runeCount - 1) / 2.0F) * 1.5F, 0.0F, 0.0F);
            pose.scale(3.0F, 3.0F, 3.0F);
            state.runes[i].submit(pose, collector, net.minecraft.util.LightCoordsUtil.FULL_BRIGHT,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.popPose();
        }
    }

    @Override
    public void submit(WayfinderRenderState state, PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector,
            net.minecraft.client.renderer.state.level.CameraRenderState camera) {
        super.submit(state, pose, collector, camera);
        submitRunes(state, pose, collector, camera);
    }

    @Override
    public WayfinderRenderState createRenderState() {
        return new WayfinderRenderState();
    }

    @Override
    public void extractRenderState(Wayfinder wayfinder, WayfinderRenderState state, float partialTicks) {
        super.extractRenderState(wayfinder, state, partialTicks);
        state.attackTime = wayfinder.getAttackAnim(partialTicks);
        state.marking = wayfinder.state() == Wayfinder.MARKING;
        extractRunes(items, wayfinder, wayfinder.runes(), state);
    }

    @Override
    public Identifier getTextureLocation(WayfinderRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(WayfinderRenderState state, PoseStack pose) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    /** An echo: the Wayfinder to the life, but that its lantern is dark. */
    public static class Echo extends MobRenderer<WayfinderEcho, WayfinderRenderState, WayfinderModel> {
        private static final Identifier TEXTURE = EternalBlade2.id("textures/entity/wayfinder_echo.png");

        private final net.minecraft.client.renderer.item.ItemModelResolver items;

        public Echo(EntityRendererProvider.Context context) {
            super(context, new WayfinderModel(context.bakeLayer(WayfinderModel.LAYER)), 0.7F);
            this.items = context.getItemModelResolver();
        }

        @Override
        public void submit(WayfinderRenderState state, PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector,
                net.minecraft.client.renderer.state.level.CameraRenderState camera) {
            super.submit(state, pose, collector, camera);
            submitRunes(state, pose, collector, camera);
        }

        @Override
        public WayfinderRenderState createRenderState() {
            return new WayfinderRenderState();
        }

        @Override
        public void extractRenderState(WayfinderEcho echo, WayfinderRenderState state, float partialTicks) {
            super.extractRenderState(echo, state, partialTicks);
            state.attackTime = echo.getAttackAnim(partialTicks);
            extractRunes(items, echo, echo.runes(), state);
        }

        @Override
        public Identifier getTextureLocation(WayfinderRenderState state) {
            return TEXTURE;
        }

        @Override
        protected void scale(WayfinderRenderState state, PoseStack pose) {
            pose.scale(SCALE, SCALE, SCALE);
        }
    }
}
