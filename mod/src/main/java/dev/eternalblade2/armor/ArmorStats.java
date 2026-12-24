package dev.eternalblade2.armor;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import org.jspecify.annotations.Nullable;

/**
 * The armor chain's numbers (DESIGN.md, "The armor chain"): each tier's full-set armor and toughness, so every tier is a
 * clear step up from the one it's crafted from. Copper and iron already have the table's numbers. Ice and Fire's config
 * (config/iceandfire/iaf-common.json) holds the same numbers for dragonsteel and dragon scale armor as this does. AttributeFix lifts vanilla's
 * caps on armor (30) and toughness (20).
 *
 * <p>This changes the pieces' default components, so it reaches every piece, old ones included, except one whose
 * attribute modifiers were changed by hand (a command or an anvil mod), which keeps its own.
 */
public final class ArmorStats {
    private record Tier(String prefix, int armor, double toughness) {}

    private static final List<Tier> CHAIN = List.of(
            new Tier("undergarden:cloggrum_", 20, 2),
            new Tier("undergarden:utherium_", 21, 3),
            new Tier("minecraft:diamond_", 22, 4),
            new Tier("minecraft:netherite_", 23, 6),
            new Tier("mysticalagriculture:inferium_", 24, 8),
            new Tier("mysticalagriculture:prudentium_", 26, 10),
            new Tier("mysticalagriculture:tertium_", 28, 12),
            new Tier("mysticalagriculture:imperium_", 30, 14),
            new Tier("mysticalagriculture:supremium_", 32, 16),
            new Tier("iceandfire:dragonsteel_fire_", 36, 20),
            new Tier("iceandfire:dragonsteel_ice_", 36, 20),
            new Tier("iceandfire:dragonsteel_lightning_", 36, 20));
    /**
     * Ice and Fire's dragon scale armor, a set for each dragon colour (iceandfire:armor_&lt;colour&gt;_helmet and so on), is
     * off the chain: scales turn up in chests early on, and a sleeping cave dragon can be killed long before the story's
     * dragons. It was 26 armor and 8 toughness, Prudentium's; it's copper's here, 10 and none (John's call), and keeps its
     * cut to dragon breath. Ice and Fire's config holds the same numbers.
     */
    private static final List<String> SCALE_COLOURS = List.of("red", "green", "bronze", "gray", "blue", "white", "sapphire",
            "silver", "electric", "amythest", "copper", "black");
    private static final List<Tier> TIERS = Stream.concat(CHAIN.stream(),
            SCALE_COLOURS.stream().map(colour -> new Tier("iceandfire:armor_" + colour + "_", 10, 0))).toList();

    /** The pieces, in the order of {@link #split}'s result. */
    private static final ArmorType[] PIECES = {ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS};
    /** Vanilla's diamond and netherite share of a set's armor: 3, 8, 6 and 3 of every 20. */
    private static final int[] SHARE = {3, 8, 6, 3};
    /** When pieces are owed a leftover point equally, the chestplate gets it first, then the helmet, the leggings, the boots. */
    private static final int[] TIE_ORDER = {1, 0, 2, 3};

    private ArmorStats() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(ArmorStats::onModifyComponents);
    }

    /**
     * Splits a set's armor among helmet, chestplate, leggings and boots in vanilla's 3:8:6:3, in whole points: each
     * piece gets its share rounded down, and the points left over go to the pieces whose shares were rounded down the
     * most. This gives vanilla's own copper (2, 4, 3, 1) and iron (2, 6, 5, 2) splits.
     */
    static int[] split(int total) {
        int[] armor = new int[4];
        int[] rest = new int[4];
        int left = total;
        for (int i = 0; i < 4; i++) {
            armor[i] = total * SHARE[i] / 20;
            rest[i] = total * SHARE[i] % 20;
            left -= armor[i];
        }
        for (; left > 0; left--) {
            int best = -1;
            for (int i : TIE_ORDER) {
                if (best < 0 || rest[i] > rest[best]) best = i;
            }
            armor[best]++;
            rest[best] = -1;
        }
        return armor;
    }

    private static void onModifyComponents(ModifyDefaultComponentsEvent event) {
        for (Tier tier : TIERS) {
            int[] armor = split(tier.armor());
            for (int i = 0; i < 4; i++) {
                ArmorType type = PIECES[i];
                Identifier id = Identifier.parse(tier.prefix() + type.getName());
                // A tier whose mod isn't installed is skipped.
                if (!BuiltInRegistries.ITEM.containsKey(id)) continue;
                double pieceArmor = armor[i];
                double pieceToughness = tier.toughness() / 4;
                event.modify(BuiltInRegistries.ITEM.getValue(id), (components, context, item) -> components.set(
                        DataComponents.ATTRIBUTE_MODIFIERS,
                        withArmor(components.get(DataComponents.ATTRIBUTE_MODIFIERS), type, pieceArmor, pieceToughness)));
            }
        }
    }

    /**
     * The piece's modifiers with its armor and toughness replaced, under vanilla's modifier IDs. Everything else (a
     * netherite piece's knockback resistance, say) stays as it was.
     */
    private static ItemAttributeModifiers withArmor(@Nullable ItemAttributeModifiers old, ArmorType type, double armor,
                                                    double toughness) {
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(type.getSlot());
        Identifier modifierId = Identifier.withDefaultNamespace("armor." + type.getName());
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(modifierId, armor, AttributeModifier.Operation.ADD_VALUE), slot)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(modifierId, toughness, AttributeModifier.Operation.ADD_VALUE), slot);
        if (old != null) {
            for (ItemAttributeModifiers.Entry entry : old.modifiers()) {
                if (entry.attribute().is(Attributes.ARMOR) || entry.attribute().is(Attributes.ARMOR_TOUGHNESS)) continue;
                builder.add(entry.attribute(), entry.modifier(), entry.slot(), entry.display());
            }
        }
        return builder.build();
    }
}
