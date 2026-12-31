package dev.eternalblade2.client.construct;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.construct.Paralysis;
import dev.eternalblade2.mixin.client.ClientInputAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;

/** A paralyzed player's own game: no movement keys, no attack or use clicks, and no zoom from the lost speed. */
@EventBusSubscriber(modid = EternalBlade2.MODID, value = Dist.CLIENT)
public final class ParalysisClient {
    private ParalysisClient() {}

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!Paralysis.isParalyzed(event.getEntity())) return;
        event.getInput().keyPresses = Input.EMPTY;
        ((ClientInputAccessor) event.getInput()).eternalblade2$setMoveVector(Vec2.ZERO);
    }

    @SubscribeEvent
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (Paralysis.isParalyzed(Minecraft.getInstance().player)) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    /**
     * Losing all walking speed would zoom the view in, as slowness does; paralysis shouldn't. Vanilla scales the view
     * by (speed / walking speed + 1) / 2, a half at no speed: this takes that half back out.
     */
    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent event) {
        if (Paralysis.isParalyzed(event.getPlayer()) && event.getPlayer().getAbilities().getWalkingSpeed() != 0.0F) {
            event.setNewFovModifier(Mth.lerp(event.getFovScale(), 1.0F, event.getFovModifier() * 2.0F));
        }
    }
}
