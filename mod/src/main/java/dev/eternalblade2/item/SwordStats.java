package dev.eternalblade2.item;

import java.util.List;
import mekanism.common.config.MekanismConfig;
import dev.eternalblade2.registry.ModItems;
import mekanism.api.energy.IEnergyContainer;
import mekanism.common.registries.MekanismItems;
import mekanism.common.util.StorageUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import org.jspecify.annotations.Nullable;

/**
 * The sword chain's numbers (DESIGN.md, "The sword chain"): each tier's attack damage, so every sword hits harder than
 * the one it's crafted from, as {@link dev.eternalblade2.armor.ArmorStats} does for armor. The damage is what a hit does,
 * the player's own 1 included, as the tooltip shows it. Copper, iron, supremium and dragonsteel keep their mods' own,
 * which already climb; each sword keeps its own speed. Ice and Fire's dragonbone swords, off the chain, are set below
 * diamond.
 *
 * <p>The swords' default components are changed, so it reaches every sword, old ones included, except one whose
 * attribute modifiers were changed by hand. The Atomic Disassembler and the Meka-Tool set their damage themselves as
 * their power changes, so theirs is scaled after Mekanism's: an empty Disassembler still does Mekanism's least, and a
 * charged one {@link #DISASSEMBLER}; a charged Meka-Tool does {@link #MEKA_TOOL} before its Attack Amplification Units,
 * which add Mekanism's own 4 to 32 on top. The Eternium Paxel, a Meka-Tool underneath, hits as one.
 */
public final class SwordStats {
    private record Tier(String id, double damage) {}

    private static final List<Tier> TIERS = List.of(
            new Tier("undergarden:cloggrum_sword", 7),
            new Tier("undergarden:utherium_sword", 8),
            new Tier("minecraft:diamond_sword", 9),
            new Tier("minecraft:netherite_sword", 10),
            new Tier("mysticalagriculture:inferium_sword", 11),
            new Tier("mysticalagriculture:prudentium_sword", 13),
            new Tier("mysticalagriculture:tertium_sword", 15),
            new Tier("mysticalagriculture:imperium_sword", 17),
            // Off the chain: Ice and Fire's dragonbone sword is two dragon bones and a wither bone, and dragon skeletons
            // lie about the Overworld, so it comes easily. It goes below diamond (it was 8; John's call), and its
            // dragon-blood versions (fire, ice and lightning, 9.5) stay over it but under diamond too, with their bonus
            // against dragons.
            new Tier("iceandfire:dragonbone_sword", 7),
            new Tier("iceandfire:dragonbone_sword_fire", 8.5),
            new Tier("iceandfire:dragonbone_sword_ice", 8.5),
            new Tier("iceandfire:dragonbone_sword_lightning", 8.5));
    /** A charged Atomic Disassembler's hit (Mekanism's own is 21): over dragonsteel's 28, as each tier is over the last. */
    public static final double DISASSEMBLER = 32;
    /**
     * A charged Meka-Tool's hit without its Attack Amplification Units (Mekanism's own is 5): the Disassembler's it's made
     * from. With the units at their most, 64.
     */
    public static final double MEKA_TOOL = 32;
    private static final Identifier BASE_DAMAGE = Item.BASE_ATTACK_DAMAGE_ID;

    private SwordStats() {}

    public static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener(SwordStats::onModifyComponents);
        gameBus.addListener(EventPriority.LOW, SwordStats::onItemAttributes);
        gameBus.addListener(SwordStats::onAnvil);
    }

    private static void onModifyComponents(ModifyDefaultComponentsEvent event) {
        for (Tier tier : TIERS) {
            Identifier id = Identifier.parse(tier.id());
            // A tier whose mod isn't installed is skipped.
            if (!BuiltInRegistries.ITEM.containsKey(id)) continue;
            double bonus = tier.damage() - 1;
            event.modify(BuiltInRegistries.ITEM.getValue(id), (components, context, item) -> components.set(
                    DataComponents.ATTRIBUTE_MODIFIERS, withDamage(components.get(DataComponents.ATTRIBUTE_MODIFIERS), bonus)));
        }
    }

    /** The sword's modifiers with its attack damage replaced, under vanilla's modifier ID; its speed and the rest stay. */
    private static ItemAttributeModifiers withDamage(@Nullable ItemAttributeModifiers old, double bonus) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_DAMAGE, bonus, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND);
        if (old != null) {
            for (ItemAttributeModifiers.Entry entry : old.modifiers()) {
                if (entry.attribute().is(Attributes.ATTACK_DAMAGE) && entry.modifier().id().equals(BASE_DAMAGE)) continue;
                builder.add(entry.attribute(), entry.modifier(), entry.slot(), entry.display());
            }
        }
        return builder.build();
    }

    /**
     * At an anvil, a book of sword enchantments goes on the Atomic Disassembler or the Meka-Tool, as it would on a sword:
     * Mekanism keeps either from taking any, so one made from a bare sword could never get Sharpness, and the Blade
     * forged at the end keeps what it has. Enchantments that only keep a tool from wearing out (Unbreaking, Mending) stay
     * off: they don't wear. Levels add up as at any anvil: two of the same level make the next, up to the most.
     */
    private static void onAnvil(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft(), right = event.getRight();
        if (!(left.is(MekanismItems.ATOMIC_DISASSEMBLER.get()) || left.is(MekanismItems.MEKA_TOOL.get())) || !right.is(Items.ENCHANTED_BOOK)) return;
        ItemEnchantments book = right.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments.Mutable result = new ItemEnchantments.Mutable(left.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
        int cost = 0;
        for (var entry : book.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            int level = entry.getIntValue();
            if (!enchantment.value().isSupportedItem(sword)) continue;
            if (enchantment.value().definition().supportedItems().unwrapKey().filter(ItemTags.DURABILITY_ENCHANTABLE::equals).isPresent()) continue;
            boolean clash = false;
            for (Holder<Enchantment> other : result.keySet()) {
                if (!other.equals(enchantment) && !Enchantment.areCompatible(other, enchantment)) clash = true;
            }
            if (clash) continue;
            int current = result.getLevel(enchantment);
            int next = current == level ? Math.min(level + 1, enchantment.value().getMaxLevel()) : Math.max(current, level);
            if (next <= current) continue;
            result.set(enchantment, next);
            cost += next * Math.max(1, enchantment.value().getAnvilCost() / 2);
        }
        if (cost == 0) return;
        ItemStack out = left.copy();
        out.set(DataComponents.ENCHANTMENTS, result.toImmutable());
        String name = event.getName();
        if (name != null && !name.isBlank()) out.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        event.setOutput(out);
        event.setXpCost(Math.min(39, cost));
        event.setMaterialCost(1);
    }

    /**
     * After Mekanism has set the Disassembler's damage for its power (its least when empty, rising to its most once it
     * holds a hit's worth), the same share of the way from its least to {@link #DISASSEMBLER}. After it has set the
     * Meka-Tool's (its base, and its Attack Amplification Units' as its power allows), the base raised toward
     * {@link #MEKA_TOOL} by the same share of a hit's worth of power.
     */
    private static void onItemAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.is(MekanismItems.MEKA_TOOL.get()) || stack.is(ModItems.ETERNIUM_PAXEL.get())) {
            mekaTool(event, stack);
            return;
        }
        if (!stack.is(MekanismItems.ATOMIC_DISASSEMBLER.get())) return;
        double least = MekanismConfig.gear.disassemblerMinDamage.get(), most = MekanismConfig.gear.disassemblerMaxDamage.get();
        double target = DISASSEMBLER - 1;
        for (ItemAttributeModifiers.Entry entry : event.getModifiers()) {
            if (!entry.attribute().is(Attributes.ATTACK_DAMAGE) || !entry.modifier().id().equals(BASE_DAMAGE)) continue;
            double share = most > least ? (entry.modifier().amount() - least) / (most - least) : 1.0;
            double amount = least + Math.max(0.0, Math.min(1.0, share)) * (target - least);
            event.replaceModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_DAMAGE, amount, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
            return;
        }
    }

    private static void mekaTool(ItemAttributeModifierEvent event, ItemStack stack) {
        IEnergyContainer energy = StorageUtils.getEnergyContainer(stack, 0);
        long hit = MekanismConfig.gear.mekaToolEnergyUsageWeapon.get();
        double share = energy == null ? 0.0 : hit <= 0 ? 1.0 : Math.min(1.0, (double) energy.getEnergy() / hit);
        double raise = share * (MEKA_TOOL - 1 - MekanismConfig.gear.mekaToolBaseDamage.get());
        for (ItemAttributeModifiers.Entry entry : event.getModifiers()) {
            if (!entry.attribute().is(Attributes.ATTACK_DAMAGE) || !entry.modifier().id().equals(BASE_DAMAGE)) continue;
            event.replaceModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_DAMAGE, entry.modifier().amount() + raise,
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            return;
        }
    }
}
