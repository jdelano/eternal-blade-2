package dev.eternalblade2.relic;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.relic.RelicItem.AttributePerk;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.GatherSkippedAttributeTooltipsEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Eternal Crown is the nine Relics fused, so a player wearing it has the perk of every Relic awake in its cracked
 * core ({@link CrownCore}), in every dimension, with or without the rest of the Eternal Armor. Every check for a
 * Relic's perk goes through {@link Relics#isWearing}, which counts the Crown; this keeps up the parts a worn Relic
 * keeps up each tick, and gives the Crown the awake Relics' attribute modifiers.
 */
@EventBusSubscriber(modid = EternalBlade2.MODID)
public final class CrownPerks {
    private CrownPerks() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !Relics.wearsCrown(player)) return;
        for (Relic relic : CrownCore.awake(player.getItemBySlot(EquipmentSlot.HEAD))) RelicItem.keepPerk(player, relic);
    }

    /** Taking the Crown off takes away the effects it kept up, except those a Relic in a Curios slot still gives. */
    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        LivingEntity entity = event.getEntity();
        if (event.getSlot() != EquipmentSlot.HEAD || entity.level().isClientSide() || !(entity instanceof Player)) return;
        if (!Relics.isCrown(event.getFrom()) || Relics.isCrown(event.getTo())) return;
        for (Relic relic : Relic.values()) {
            if (!Relics.inCurioSlot(entity, relic)) RelicItem.dropPerk(entity, relic);
        }
    }

    @SubscribeEvent
    public static void onModifiers(ItemAttributeModifierEvent event) {
        if (!Relics.isCrown(event.getItemStack())) return;
        for (Relic relic : CrownCore.awake(event.getItemStack())) {
            for (AttributePerk perk : RelicItem.attributePerks(relic)) {
                event.addModifier(perk.attribute(), new AttributeModifier(id(perk), perk.amount(), perk.op()), EquipmentSlotGroup.HEAD);
            }
        }
    }

    /** The Crown's tooltip names the perks in words (its lore) rather than listing seven attributes. */
    @SubscribeEvent
    public static void onTooltip(GatherSkippedAttributeTooltipsEvent event) {
        if (!Relics.isCrown(event.getStack())) return;
        for (Relic relic : Relic.values()) {
            for (AttributePerk perk : RelicItem.attributePerks(relic)) event.skipId(id(perk));
        }
    }

    private static Identifier id(AttributePerk perk) {
        return EternalBlade2.id("crown/" + perk.name());
    }
}
