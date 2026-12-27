package dev.eternalblade2.trial;

import dev.eternalblade2.registry.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A burden ({@link Trial}), carried: the sun lamp, for now the only one (the Gardener's, DESIGN.md "The generals"). Its
 * carrier holds it in both hands ({@link Burdens}); while carried its light runs down over {@link #LIGHT} ticks, and
 * when it's out the lamp goes home to its pedestal ({@link PedestalBlock}). Used, it's set down where its carrier
 * stands ({@link SetBurden}), shining there for a while.
 */
public class BurdenItem extends Item {
    /** How long it shines carried (20 seconds). */
    public static final int LIGHT = 400;

    public BurdenItem(Properties properties) {
        super(properties);
    }

    /** A full lamp from the pedestal at {@code home}. */
    public static ItemStack fresh(Item item, BlockPos home) {
        ItemStack stack = new ItemStack(item);
        stack.set(ModComponents.BURDEN_LIGHT.get(), LIGHT);
        stack.set(ModComponents.BURDEN_HOME.get(), home.immutable());
        return stack;
    }

    public static int light(ItemStack stack) {
        return stack.getOrDefault(ModComponents.BURDEN_LIGHT.get(), LIGHT);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        if (!(owner instanceof ServerPlayer player)) return;
        int light = light(stack) - 1;
        if (light <= 0) {
            BlockPos home = stack.get(ModComponents.BURDEN_HOME.get());
            stack.setCount(0);
            Burdens.goHome(level, home, player.position());
            return;
        }
        stack.set(ModComponents.BURDEN_LIGHT.get(), light);
    }

    /** Set down where its carrier stands. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server) {
            ItemStack stack = player.getItemInHand(hand);
            Burdens.setDown(server, player, stack.copy());
            stack.setCount(0);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Mth.clamp(Math.round(13.0F * light(stack) / LIGHT), 0, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xFFD84A;
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }
}
