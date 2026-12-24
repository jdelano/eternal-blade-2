package dev.eternalblade2.armor;

import dev.eternalblade2.relic.CrownCore;
import dev.eternalblade2.relic.Relics;
import dev.eternalblade2.item.LoreItem;
import dev.eternalblade2.mixin.compat.mekanism.ItemMekaSuitArmorAccessor;
import dev.eternalblade2.power.GearPower;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import mekanism.api.text.EnumColor;
import mekanism.client.key.MekKeyHandler;
import mekanism.client.key.MekanismKeyHandler;
import mekanism.common.MekanismLang;
import mekanism.common.item.gear.ItemMekaSuitArmor;
import mekanism.common.util.StorageUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * A piece of the Eternal Armor. Each piece is a MekaSuit piece underneath, so it takes the same modules at the
 * Modification Station and they work as they do in a MekaSuit ({@link EternalMekaSuit}). What's its own: the Eternium
 * look and numbers ({@link EternalArmor}), the Relic perks in the Crown, the shield on the chestplate in place of the
 * MekaSuit's own damage absorption ({@link EternalShield}), and its power, shown as a pale blue bar under its icon and
 * a line in its tooltip ({@link GearPower}): on the chestplate, the shield's charge; on the others, what they hold.
 * The modules run on that same power.
 */
public class EternalArmorItem extends ItemMekaSuitArmor {
    private final EquipmentSlot slot;

    public EternalArmorItem(EquipmentSlot slot, Properties properties) {
        super(EternalArmor.armorType(slot), properties);
        this.slot = slot;
        // The shield takes the hits a MekaSuit would soak up on its own power, so the MekaSuit's share of each hit is
        // nothing. (Modules that turn damage aside, such as the Inhalation Purification Unit, still do.)
        ((ItemMekaSuitArmorAccessor) this).eternalblade$setAbsorption(0F);
    }

    public EquipmentSlot slot() {
        return slot;
    }

    private boolean chest() {
        return slot == EquipmentSlot.CHEST;
    }

    @Override
    public int getDefense() {
        return EternalArmor.armor(slot);
    }

    @Override
    public float getToughness() {
        return (float) EternalArmor.toughness();
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return chest() ? GearPower.barWidth(EternalShield.charge(stack), EternalShield.CAPACITY)
                : GearPower.barWidth(GearPower.charge(stack), GearPower.CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return EternalShield.COLOR;
    }

    /**
     * The lore, the power (and the shield's points on the chestplate), then the MekaSuit's own lines: what its tanks
     * hold, and its modules while the details key is held. The MekaSuit's energy line is left out, since the power
     * line above is the same power.
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        LoreItem.addLore(getDescriptionId(), tooltip);
        if (Relics.isCrown(stack)) CrownCore.tooltip(stack, tooltip);
        if (chest()) {
            tooltip.accept(Component.translatable("tooltip.eternalblade2.shield", (int) Math.floor(EternalShield.points(stack)),
                    EternalShield.POINTS).withColor(EternalShield.COLOR));
            GearPower.tooltip(tooltip, EternalShield.charge(stack), EternalShield.CAPACITY);
        } else {
            GearPower.tooltip(tooltip, GearPower.charge(stack), GearPower.CAPACITY);
        }
        List<Component> lines = new ArrayList<>();
        if (MekKeyHandler.isKeyPressed(MekanismKeyHandler.detailsKey)) {
            addModuleDetails(stack, lines);
        } else {
            if (!getChemicalTankSpecs().isEmpty()) StorageUtils.addStoredChemical(stack, lines);
            if (!getFluidTankSpecs().isEmpty()) StorageUtils.addStoredFluid(stack, lines);
            lines.add(MekanismLang.HOLD_FOR_MODULES.translateColored(EnumColor.GRAY, EnumColor.INDIGO,
                    MekanismKeyHandler.detailsKey.getTranslatedKeyMessage()));
        }
        lines.forEach(tooltip);
    }
}
