package dev.eternalblade2.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the Remnant's model needs beyond a living thing's usual: its swing, and whether the gate holds it or it's marking a spot. */
public class RemnantRenderState extends LivingEntityRenderState {
    public float attackTime;
    public boolean held, marking;
}
