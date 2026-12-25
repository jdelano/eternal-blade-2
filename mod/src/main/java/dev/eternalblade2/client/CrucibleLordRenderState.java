package dev.eternalblade2.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the Crucible Lord's model needs beyond a living thing's usual: its ladle swing, its cast, its stance and its feeds. */
public class CrucibleLordRenderState extends LivingEntityRenderState {
    public float attackTime;
    /** From 1 as a cast starts down to 0. */
    public float castAnim;
    /** Tipping its crucible or stoking its feeds. */
    public boolean standing;
    public boolean fed;
}
