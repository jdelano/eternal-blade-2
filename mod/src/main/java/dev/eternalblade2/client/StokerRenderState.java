package dev.eternalblade2.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the Stoker's model needs to know beyond a living thing's usual: how far through a slam it is. */
public class StokerRenderState extends LivingEntityRenderState {
    public float attackTime;
}
