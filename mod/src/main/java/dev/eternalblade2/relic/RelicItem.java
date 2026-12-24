package dev.eternalblade2.relic;

import dev.eternalblade2.EternalBlade2;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.common.NeoForgeMod;
import top.theillusivec4.curios.api.CurioAttributeModifiers;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * A Relic: worn in the Relic slots Curios adds for the pack. Its perks last as long as it's worn, in every chapter after
 * the one that made it. The Eternal Crown gives every Relic's perk at once ({@link CrownPerks}), through the same code.
 */
public class RelicItem extends Item implements ICurioItem {
    /** How long the effects a Relic keeps up last. Night vision starts to flicker below 200 ticks, so this stays above. */
    private static final int EFFECT_TICKS = 400;
    private static final int EFFECT_REFRESH_BELOW = 300;
    private static final Identifier PURITY = Identifier.fromNamespaceAndPath("undergarden", "purity");
    /** Purity V: the Undergarden's own cure, strong enough to keep the infection at zero. */
    private static final int PURITY_LEVEL = 4;

    private final Relic relic;

    public RelicItem(Relic relic, Properties properties) {
        super(properties);
        this.relic = relic;
    }

    public Relic relic() {
        return relic;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        String base = getDescriptionId() + ".perk.";
        for (int i = 1; Language.getInstance().has(base + i); i++) {
            tooltip.accept(Component.translatable(base + i).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    @Override
    public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
        CurioAttributeModifiers.Builder modifiers = CurioAttributeModifiers.builder();
        for (AttributePerk perk : attributePerks(relic)) {
            modifiers.addModifier(perk.attribute(), new AttributeModifier(EternalBlade2.id("relic/" + perk.name()), perk.amount(), perk.op()));
        }
        return modifiers.build();
    }

    /** The part of a Relic's perk that's an attribute modifier. The Crown carries them all, under IDs of its own. */
    public record AttributePerk(Holder<Attribute> attribute, String name, double amount, Operation op) {}

    public static List<AttributePerk> attributePerks(Relic relic) {
        List<AttributePerk> perks = new ArrayList<>();
        switch (relic) {
            case TIDEWALKERS_ASTROLABE -> {
                // Mining underwater runs at 20% speed by default; this brings it to full speed.
                perks.add(new AttributePerk(Attributes.SUBMERGED_MINING_SPEED, "submerged_mining", 0.8, Operation.ADD_VALUE));
                perks.add(new AttributePerk(NeoForgeMod.SWIM_SPEED, "swim_speed", 1.0, Operation.ADD_MULTIPLIED_BASE));
                perks.add(new AttributePerk(Attributes.WATER_MOVEMENT_EFFICIENCY, "water_movement", 1.0, Operation.ADD_VALUE));
            }
            case SKYWARD_GYROSCOPE -> {
                perks.add(new AttributePerk(NeoForgeMod.CREATIVE_FLIGHT, "flight", 1.0, Operation.ADD_VALUE));
                perks.add(new AttributePerk(Attributes.FALL_DAMAGE_MULTIPLIER, "no_fall_damage", -1.0, Operation.ADD_MULTIPLIED_TOTAL));
                perks.add(new AttributePerk(Attributes.KNOCKBACK_RESISTANCE, "knockback", 1.0, Operation.ADD_VALUE));
                perks.add(new AttributePerk(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, "explosion_knockback", 1.0, Operation.ADD_VALUE));
            }
            case STORMEYE_ANCHOR -> {
                // Storms' shelter attributes (Storms 1.11.0): at 1 the wind can't move the wearer, earthquakes can't
                // throw them, and blizzards, sand storms and eyewalls don't blind them. Looked up by name, so the mod
                // runs without Storms.
                for (String name : List.of("wind_resistance", "quake_resistance", "storm_sight")) {
                    BuiltInRegistries.ATTRIBUTE.get(Identifier.fromNamespaceAndPath("storms", name))
                            .ifPresent(attribute -> perks.add(new AttributePerk(attribute, name, 1.0, Operation.ADD_VALUE)));
                }
            }
            default -> {}
        }
        return perks;
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        LivingEntity wearer = slotContext.entity();
        // Under a Crown with this Relic awake, CrownPerks keeps its perk up already.
        if (wearer.level().isClientSide() || Relics.crownGives(wearer, relic)) return;
        keepPerk(wearer, relic);
    }

    /** Keeps a Relic's perk up, each tick the Relic (or the Crown) is worn. Server side only. */
    public static void keepPerk(LivingEntity wearer, Relic relic) {
        // Effects the Relic blocks can't be applied (see RelicEvents), but the wearer may already have had them.
        wearer.getActiveEffects().stream()
                .map(MobEffectInstance::getEffect)
                .filter(effect -> effect.is(relic.blocks()))
                .toList()
                .forEach(wearer::removeEffect);

        switch (relic) {
            case EMBER_CORE -> {
                // Fire Resistance is what lets the wearer see clearly in lava.
                keepEffect(wearer, MobEffects.FIRE_RESISTANCE);
                if (wearer.isOnFire()) wearer.clearFire();
            }
            case LUMEN_LENS -> keepEffect(wearer, MobEffects.NIGHT_VISION);
            // Purity wears the Utheric Infection down faster than the Undergarden builds it up. It's looked up by name,
            // so the mod runs without the Undergarden; its Virulence and Brittleness are blocked by the Relic's tag.
            case PURITY_CENSER -> BuiltInRegistries.MOB_EFFECT.get(PURITY).ifPresent(purity -> keepEffect(wearer, purity, PURITY_LEVEL));
            case STORMEYE_ANCHOR -> {
                if (wearer instanceof ServerPlayer player) VoidRescue.tick(player);
            }
            default -> {}
        }
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        LivingEntity wearer = slotContext.entity();
        if (wearer.level().isClientSide() || newStack.is(this) || Relics.crownGives(wearer, relic)) return;
        dropPerk(wearer, relic);
    }

    /** Takes away the effects {@link #keepPerk} kept up, once nothing worn gives them any more. Server side only. */
    public static void dropPerk(LivingEntity wearer, Relic relic) {
        switch (relic) {
            case EMBER_CORE -> dropEffect(wearer, MobEffects.FIRE_RESISTANCE);
            case LUMEN_LENS -> dropEffect(wearer, MobEffects.NIGHT_VISION);
            default -> {}
        }
    }

    /** Keeps an effect up without particles. A stronger or longer effect the wearer already has is left alone. */
    private static void keepEffect(LivingEntity wearer, Holder<MobEffect> effect) {
        keepEffect(wearer, effect, 0);
    }

    private static void keepEffect(LivingEntity wearer, Holder<MobEffect> effect, int amplifier) {
        MobEffectInstance current = wearer.getEffect(effect);
        if (current == null || (current.isAmbient() && current.getDuration() < EFFECT_REFRESH_BELOW)) {
            wearer.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, amplifier, true, false, true));
        }
    }

    /** Takes away an effect the Relic kept up, but not one from a potion or a beacon. */
    private static void dropEffect(LivingEntity wearer, Holder<MobEffect> effect) {
        MobEffectInstance current = wearer.getEffect(effect);
        if (current != null && current.isAmbient() && !current.isVisible() && current.getDuration() <= EFFECT_TICKS) {
            wearer.removeEffect(effect);
        }
    }
}
