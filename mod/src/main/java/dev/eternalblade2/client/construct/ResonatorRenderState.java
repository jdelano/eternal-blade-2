package dev.eternalblade2.client.construct;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class ResonatorRenderState extends LivingEntityRenderState {
    /** How far through a punch, 0 to 1. */
    public float attackTime;
    /** Whether the forks are humming before an arc. */
    public boolean charging;
    /** How hard it's flying, 0 to 1: it leans into its flight and its legs trail. */
    public float lean;
}
