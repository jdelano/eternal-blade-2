package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.armor.EternalShield;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The Eternal Armor's shield on the screen: in the full set, a pale blue bar the width of the armor row,
 * just over it, shows the shield's charge, with a shield and its points beside it. It pulses once it's below a quarter;
 * empty, only its dark track is left.
 *
 * <p>Mekanism's MekaSuit energy bar makes way for it: each Eternal piece is a MekaSuit piece underneath, so that bar
 * showed the power of all four added up, more than half of it the shield's own charge, and looked like a second shield
 * (John couldn't tell which was which). Each piece's power is still under its icon and in its tooltip.
 */
@EventBusSubscriber(modid = EternalBlade2.MODID, value = Dist.CLIENT)
public final class ShieldHud {
    static final int WIDTH = 81, ROW = 10, ICON = 9;
    private static final Identifier SHIELD = EternalBlade2.id("hud/shield");
    private static final Identifier MEKASUIT_BAR = Identifier.fromNamespaceAndPath("mekanism", "energy_level");
    private static final int FULL = 0xFF000000 | EternalShield.COLOR, LOW = 0xFFFF6A6A;
    static final int TRACK = 0xC0101828, EDGE = 0xFF05070C;

    private ShieldHud() {}

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.ARMOR_LEVEL, EternalBlade2.id("eternal_shield"), ShieldHud::render);
    }

    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        Player player = Minecraft.getInstance().player;
        if (player != null && event.getName().equals(MEKASUIT_BAR) && EternalShield.guards(player)) event.setCanceled(true);
    }

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
        if (!EternalShield.guards(player)) return;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        float share = Mth.clamp(EternalShield.charge(chest) / (float) EternalShield.CAPACITY, 0.0F, 1.0F);
        Gui gui = mc.gui;
        int x = graphics.guiWidth() / 2 - 91;
        int top = graphics.guiHeight() - gui.leftHeight + 1;
        graphics.fill(x, top, x + WIDTH, top + 7, EDGE);
        graphics.fill(x + 1, top + 1, x + WIDTH - 1, top + 6, TRACK);
        int filled = Math.round((WIDTH - 2) * share);
        if (filled > 0) {
            int color = share < 0.25F ? ARGB.srgbLerp((0.25F - share) * 4.0F, FULL, LOW) : FULL;
            if (share < 0.25F && (player.tickCount / 4) % 2 == 0) color = ARGB.srgbLerp(0.45F, color, 0xFFFFFFFF);
            graphics.fill(x + 1, top + 1, x + 1 + filled, top + 6, color);
            graphics.fill(x + 1, top + 1, x + 1 + filled, top + 2, ARGB.srgbLerp(0.5F, color, 0xFFFFFFFF));
        }
        String points = Integer.toString(Mth.ceil(EternalShield.points(chest)));
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SHIELD, x - ICON - 2, top - 1, ICON, ICON);
        graphics.text(mc.font, points, x - ICON - 4 - mc.font.width(points), top, share < 0.25F ? LOW : FULL);
        gui.leftHeight += ROW;
    }
}
