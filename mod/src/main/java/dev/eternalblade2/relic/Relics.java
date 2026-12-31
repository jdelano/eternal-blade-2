package dev.eternalblade2.relic;

import dev.eternalblade2.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Answers whether someone has a Relic's perk: a Relic only works from a Curios slot, not from the inventory, and a
 * player wearing the Eternal Crown, the nine Relics fused, has the perk of every Relic its cracked core has woken
 * ({@link CrownCore}).
 */
public final class Relics {
    private Relics() {}

    public static boolean isWearing(LivingEntity entity, Relic relic) {
        // A wave that has broken its fortress's vault puts it to sleep for everyone until the wave ends (fold/Waves).
        return entity != null && (crownGives(entity, relic) || inCurioSlot(entity, relic)) && !dev.eternalblade2.fold.Waves.silenced(entity, relic);
    }

    /** A player wearing the Eternal Crown with {@code relic} awake in it. */
    public static boolean crownGives(LivingEntity entity, Relic relic) {
        return wearsCrown(entity) && CrownCore.isAwake(entity.getItemBySlot(EquipmentSlot.HEAD), relic);
    }

    /** The Relic itself, in a Curios slot. */
    public static boolean inCurioSlot(LivingEntity entity, Relic relic) {
        var curios = CuriosApi.getCuriosInventoryOrNull(entity);
        return curios != null && curios.isEquipped(relic.item());
    }

    /** A player with the Eternal Crown on. Only players: a mob that picks it up wears it as a helmet. */
    public static boolean wearsCrown(LivingEntity entity) {
        return entity instanceof Player && isCrown(entity.getItemBySlot(EquipmentSlot.HEAD));
    }

    public static boolean isCrown(ItemStack stack) {
        var crown = ModItems.ETERNAL_ARMOR.get(EquipmentSlot.HEAD);
        return crown != null && crown.isBound() && stack.is(crown.get());
    }
}
