package dev.eternalblade2.client;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/**
 * Ada, drawn: at her desk, blinking now and then. A humanoid's state, not a player's: the game draws every player's
 * state (AvatarRenderState) with its own player renderer and skin, whatever entity it came from.
 */
public class AdaRenderState extends HumanoidRenderState {
    /** Asleep (the first pack's stasis pose), never at home. */
    public boolean asleep;
    public boolean eyesClosed;
}
