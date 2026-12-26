package dev.eternalblade2.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the Siegebreaker's model needs beyond a living thing's usual: its hammer swing, and whether it's guarding, staggered or bracing. */
public class SiegebreakerRenderState extends LivingEntityRenderState {
    public float attackTime;
    /** fold/Siegebreaker's GUARDING, STAGGERED or BRACING. */
    public int state;
}
