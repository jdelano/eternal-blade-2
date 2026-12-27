package dev.eternalblade2.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the Quartermaster's model needs beyond a living thing's usual: its key swing, its throw and its count. */
public class QuartermasterRenderState extends LivingEntityRenderState {
    public float attackTime;
    /** From 1 as a throw starts down to 0. */
    public float throwAnim;
    public boolean counting;
    /** Its books thrown out by its trial. */
    public boolean dazed;
}
