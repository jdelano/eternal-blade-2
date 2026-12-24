package dev.eternalblade2.mixin.compat.mekanism;

import mekanism.common.item.gear.ItemMekaSuitArmor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Sets how much of a hit a MekaSuit piece soaks up on its own power (15%, 40%, 30% and 15% of it, helmet to boots, a
 * whole suit all of it). The Eternal pieces set theirs to nothing: their shield takes the hits instead
 * ({@link dev.eternalblade2.armor.EternalArmorItem}).
 */
@Mixin(ItemMekaSuitArmor.class)
public interface ItemMekaSuitArmorAccessor {
    @Mutable
    @Accessor("absorption")
    void eternalblade$setAbsorption(float absorption);
}
