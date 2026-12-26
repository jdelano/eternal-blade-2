package dev.eternalblade2.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the Beastmaster's model needs beyond a living thing's usual: its whip swing and crack, and its charge. */
public class BeastmasterRenderState extends LivingEntityRenderState {
    public float attackTime;
    /** From 1 as a crack starts down to 0. */
    public float crackAnim;
    /** fold/Beastmaster's NONE, WINDING, CHARGING or DAZED. */
    public int charge;
}
