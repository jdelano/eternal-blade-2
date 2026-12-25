package dev.eternalblade2.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the Drowned Smith's model needs beyond a living thing's usual: its hammer swing, its throw and its bellows. */
public class DrownedSmithRenderState extends LivingEntityRenderState {
    public float attackTime;
    /** From 1 as a throw starts down to 0. */
    public float throwAnim;
    public boolean bellows;
}
