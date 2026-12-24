package dev.eternalblade2.mixin.compat.mekanism;

import dev.eternalblade2.armor.EternalArmorItem;
import mekanism.client.render.RenderTickHandler;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mekanism draws a player's arm in first person in the MekaSuit's own model whenever their chestplate is a MekaSuit
 * piece, and assumes that model is there. The Eternal Chestplate is a MekaSuit piece without it (it's drawn as the
 * Eternium armor), so the cast would crash the game; its wearer's arm is drawn as usual instead.
 */
@Mixin(RenderTickHandler.class)
public abstract class RenderTickHandlerMixin {
    @Inject(method = "renderArm", at = @At("HEAD"), cancellable = true)
    private void eternalblade2$plainArmInEternalChestplate(RenderArmEvent event, CallbackInfo ci) {
        if (event.getPlayer().getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof EternalArmorItem) ci.cancel();
    }
}
