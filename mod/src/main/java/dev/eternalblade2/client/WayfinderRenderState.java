package dev.eternalblade2.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the Wayfinder's model needs beyond a living thing's usual: its staff swing, and whether it's marking a spot. */
public class WayfinderRenderState extends LivingEntityRenderState {
    public float attackTime;
    public boolean marking;
    /** The runes burning over its lantern (its trial's stops): how many, and each one's drawing. */
    public int runeCount;
    public final net.minecraft.client.renderer.item.ItemStackRenderState[] runes = {
            new net.minecraft.client.renderer.item.ItemStackRenderState(), new net.minecraft.client.renderer.item.ItemStackRenderState(),
            new net.minecraft.client.renderer.item.ItemStackRenderState(), new net.minecraft.client.renderer.item.ItemStackRenderState(),
            new net.minecraft.client.renderer.item.ItemStackRenderState(), new net.minecraft.client.renderer.item.ItemStackRenderState()};
}
