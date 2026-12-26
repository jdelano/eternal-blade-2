package dev.eternalblade2.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the Herald's model needs beyond a living thing's usual: whether it's speaking, struck dumb or casting. */
public class HeraldRenderState extends LivingEntityRenderState {
    /** fold/Herald's SPEAKING, SILENT or CASTING. */
    public int state;
}
