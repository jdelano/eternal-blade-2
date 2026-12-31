package dev.eternalblade2.mixin.compat.trophies;

import cy.jdkdigital.trophymanager.client.render.block.TrophyBlockEntityRenderer;
import cy.jdkdigital.trophymanager.client.render.block.state.TrophyRenderState;
import cy.jdkdigital.trophymanager.common.blockentity.TrophyBlockEntity;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Jonn's Trophies draws a mob's trophy from one stand-in of the mob, kept for every trophy of it and never put
 * anywhere, so the figure is lit as the world is at its origin: at home that's deep underground, and every figure whose
 * renderer doesn't light itself (most of the generals in the great hall, home/Trophies) came out black. A figure is lit
 * as its trophy block is.
 */
@Mixin(value = TrophyBlockEntityRenderer.class, remap = false)
public abstract class TrophyRendererMixin {
    @Inject(method = "extractRenderState(Lcy/jdkdigital/trophymanager/common/blockentity/TrophyBlockEntity;Lcy/jdkdigital/trophymanager/client/render/block/state/TrophyRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
            at = @At("RETURN"))
    private void eternalblade2$lightAsTheBlock(TrophyBlockEntity trophy, TrophyRenderState state, float partialTick, Vec3 camera,
                                               ModelFeatureRenderer.CrumblingOverlay crumbling, CallbackInfo ci) {
        if (state.entityRenderState != null) state.entityRenderState.lightCoords = state.lightCoords;
        for (TrophyRenderState.Passenger passenger : state.passengers) {
            if (passenger.state != null) passenger.state.lightCoords = state.lightCoords;
        }
    }
}
