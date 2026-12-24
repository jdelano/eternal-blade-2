package dev.eternalblade2.armor;

import dev.eternalblade2.registry.ModItems;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Eternal Armor's defense (DESIGN.md, "The Eternal Armor"), the same in every dimension. A player wearing all four
 * pieces takes every hit on the chestplate's shield first ({@link EternalShield}); what the shield can't cover is
 * worked out as for any armor, from the pieces' armor and toughness: each piece a point of each above its dragonsteel
 * counterpart ({@link ArmorStats}), so it's never a step back. With a piece off, there's no shield, only the armor.
 */
public final class EternalArmor {
    /** The full set's armor and toughness: 6, 16, 12 and 6 armor and 6 toughness a piece, to dragonsteel's 5, 15, 11, 5 and 5. */
    private static final int ARMOR = 40;
    private static final double TOUGHNESS = 24;

    private EternalArmor() {}

    /**
     * A piece for {@code slot}: wearable, with its share of the set's armor and toughness. Each piece is a MekaSuit
     * underneath ({@link EternalArmorItem}), whose constructor puts the MekaSuit's look and numbers in place of these;
     * {@link EternalMekaSuit} puts these back as the item's default components.
     */
    public static Item.Properties properties(EquipmentSlot slot) {
        return new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()
                .component(DataComponents.EQUIPPABLE, equippable(slot))
                .attributes(attributes(slot));
    }

    public static ArmorType armorType(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> ArmorType.HELMET;
            case CHEST -> ArmorType.CHESTPLATE;
            case LEGS -> ArmorType.LEGGINGS;
            default -> ArmorType.BOOTS;
        };
    }

    /** The piece's own look: the Eternium armor, worn with netherite's sound. */
    public static Equippable equippable(EquipmentSlot slot) {
        return Equippable.builder(slot).setEquipSound(SoundEvents.ARMOR_EQUIP_NETHERITE).setAsset(ModItems.ETERNIUM_ARMOR).build();
    }

    /** The piece's armor points. */
    public static int armor(EquipmentSlot slot) {
        // ArmorStats.split gives helmet, chestplate, leggings and boots: ArmorType's own order.
        return ArmorStats.split(ARMOR)[armorType(slot).ordinal()];
    }

    /** The piece's toughness: a quarter of the set's. */
    public static double toughness() {
        return TOUGHNESS / 4;
    }

    /** The piece's armor and toughness, under vanilla's modifier IDs. */
    public static ItemAttributeModifiers attributes(EquipmentSlot slot) {
        Identifier modifierId = Identifier.withDefaultNamespace("armor." + armorType(slot).getName());
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(slot);
        return ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(modifierId, armor(slot), AttributeModifier.Operation.ADD_VALUE), group)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(modifierId, toughness(), AttributeModifier.Operation.ADD_VALUE),
                        group)
                .build();
    }

    /** All four pieces: any one missing, and the set protects only as armor does, with no shield. */
    public static boolean wearsFullSet(LivingEntity entity) {
        for (Map.Entry<EquipmentSlot, DeferredItem<EternalArmorItem>> piece : ModItems.ETERNAL_ARMOR.entrySet()) {
            if (!entity.getItemBySlot(piece.getKey()).is(piece.getValue().get())) return false;
        }
        return true;
    }
}
