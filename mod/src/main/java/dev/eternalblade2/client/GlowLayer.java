package dev.eternalblade2.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** The parts of a creature that shine in the dark, as a spider's eyes do: its own texture, drawn at full brightness. */
public class GlowLayer<S extends EntityRenderState, M extends EntityModel<S>> extends EyesLayer<S, M> {
    private final RenderType type;

    public GlowLayer(RenderLayerParent<S, M> parent, Identifier texture) {
        super(parent);
        this.type = RenderTypes.eyes(texture);
    }

    @Override
    public RenderType renderType() {
        return type;
    }
}
