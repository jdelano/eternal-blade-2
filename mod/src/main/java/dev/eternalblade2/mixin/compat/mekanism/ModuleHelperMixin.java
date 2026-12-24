package dev.eternalblade2.mixin.compat.mekanism;

import dev.eternalblade2.armor.EternalMekaSuit;
import dev.eternalblade2.item.EternalMekaTool;
import java.util.Map;
import java.util.Set;
import mekanism.api.gear.ModuleData;
import mekanism.common.content.gear.ModuleHelper;
import net.minecraft.world.item.Item;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Once Mekanism has read which modules every mod adds to which MekaSuit piece, gives the Eternal pieces the same
 * ({@link EternalMekaSuit#shareModules}). Mekanism hands each module container its own list, filled only by the mods
 * that know of it, so without this an Eternal piece would take only the modules sent to it by name.
 */
@Mixin(ModuleHelper.class)
public abstract class ModuleHelperMixin {
    @Shadow
    @Final
    private Map<Item, Set<ModuleData<?>>> supportedModules;
    @Shadow
    @Final
    private Map<ModuleData<?>, Set<Item>> supportedContainers;

    @Inject(method = "processIMC", at = @At("TAIL"))
    private void eternalblade$shareMekaSuitModules(InterModProcessEvent event, CallbackInfo ci) {
        EternalMekaSuit.shareModules(supportedModules, supportedContainers);
        EternalMekaTool.shareModules(supportedModules, supportedContainers);
    }
}
