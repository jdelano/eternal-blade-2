package dev.eternalblade2.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the Gardener's model needs beyond a living thing's usual: its hook swing, its throw, and whether it's stuck in the ground. */
public class GardenerRenderState extends LivingEntityRenderState {
    public float attackTime;
    /** From 1 as a throw starts down to 0. */
    public float throwAnim;
    public boolean stuck;
}
