package dev.eternalblade2.trial;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * Carrying a burden ({@link BurdenItem}): it takes both hands. It stays in the hand whatever slot its carrier turns
 * to; they can't strike, break, use anything else or open anything while they hold it, and they walk slowly. Dropped,
 * it's set down ({@link SetBurden}); its carrier dying or leaving sends it home to its pedestal. Its light reaches
 * {@link #REACH} blocks, carried or set down ({@link #lightNear}).
 */
public final class Burdens {
    /** How far the sun lamp's light reaches, carried or set down. */
    public static final double REACH = 6.0;
    private static final double SLOW = 0.35;
    private static final Identifier SLOWED = EternalBlade2.id("burden");

    private Burdens() {}

    static void register(IEventBus gameBus) {
        gameBus.addListener(Burdens::onPlayerTick);
        gameBus.addListener((AttackEntityEvent event) -> {
            if (carrying(event.getEntity())) event.setCanceled(true);
        });
        gameBus.addListener((PlayerInteractEvent.LeftClickBlock event) -> {
            if (carrying(event.getEntity())) event.setCanceled(true);
        });
        gameBus.addListener((net.neoforged.neoforge.event.level.block.BreakBlockEvent event) -> {
            if (carrying(event.getPlayer())) event.setCanceled(true);
        });
        gameBus.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (carrying(event.getEntity()) && !(event.getItemStack().getItem() instanceof BurdenItem)) event.setCanceled(true);
        });
        gameBus.addListener((PlayerInteractEvent.RightClickItem event) -> {
            if (carrying(event.getEntity()) && !(event.getItemStack().getItem() instanceof BurdenItem)) event.setCanceled(true);
        });
        gameBus.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (carrying(event.getEntity()) && !(event.getTarget() instanceof SetBurden)) event.setCanceled(true);
        });
        gameBus.addListener(Burdens::onToss);
        gameBus.addListener(EventPriority.HIGH, (LivingDeathEvent event) -> {
            if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) sendAllHome(player);
        });
        gameBus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) sendAllHome(player);
        });
    }

    /** Whether {@code player} holds a burden. */
    public static boolean carrying(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).getItem() instanceof BurdenItem) return true;
        }
        return false;
    }

    /** Puts a burden in {@code player}'s hands, moving aside whatever they held. */
    public static boolean giveToHands(ServerPlayer player, ItemStack burden) {
        Inventory inventory = player.getInventory();
        ItemStack held = inventory.getSelectedItem();
        if (!held.isEmpty()) {
            int free = inventory.getFreeSlot();
            if (free < 0 || free == inventory.getSelectedSlot()) {
                player.sendOverlayMessage(Component.translatable("trial.eternalblade2.hands_full"));
                return false;
            }
            inventory.setItem(free, held.copy());
        }
        inventory.setSelectedItem(burden);
        return true;
    }

    /** Sets a burden down at {@code player}'s feet, a little in front of them. */
    public static void setDown(ServerLevel level, Player player, ItemStack burden) {
        SetBurden set = new SetBurden(ModEntities.SET_BURDEN.get(), level);
        Vec3 front = player.position().add(player.getLookAngle().multiply(0.8, 0.0, 0.8));
        set.setPos(front.x, player.getY() + 0.2, front.z);
        set.setStack(burden);
        level.addFreshEntity(set);
        level.playSound(null, player.blockPosition(), SoundEvents.LANTERN_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** A burden goes home to its pedestal, a streak of light flying back from {@code from}. */
    public static void goHome(ServerLevel level, @Nullable BlockPos home, Vec3 from) {
        level.sendParticles(ParticleTypes.END_ROD, from.x, from.y + 1.0, from.z, 16, 0.3, 0.3, 0.3, 0.1);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 1.6F);
        if (home != null && level.isLoaded(home)) PedestalBlock.fill(level, home);
    }

    private static void sendAllHome(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof BurdenItem) {
                goHome(player.level(), stack.get(dev.eternalblade2.registry.ModComponents.BURDEN_HOME.get()), player.position());
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    /** Thrown down, it's set down where it fell. */
    private static void onToss(ItemTossEvent event) {
        ItemStack stack = event.getEntity().getItem();
        if (!(stack.getItem() instanceof BurdenItem) || !(event.getPlayer().level() instanceof ServerLevel level)) return;
        event.setCanceled(true);
        setDown(level, event.getPlayer(), stack.copy());
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Inventory inventory = player.getInventory();
        int burden = -1;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).getItem() instanceof BurdenItem) {
                burden = i;
                break;
            }
        }
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (burden < 0) {
            if (speed != null && speed.getModifier(SLOWED) != null) speed.removeModifier(SLOWED);
            return;
        }
        // Both hands: it's always the one in hand.
        if (burden != inventory.getSelectedSlot()) {
            ItemStack lamp = inventory.getItem(burden);
            inventory.setItem(burden, inventory.getSelectedItem().copy());
            inventory.setSelectedItem(lamp);
        }
        if (!player.getOffhandItem().isEmpty() && player.getOffhandItem().getItem() instanceof BurdenItem) {
            ItemStack lamp = player.getOffhandItem().copy();
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            if (!inventory.add(lamp)) setDown(player.level(), player, lamp);
        }
        if (speed != null && speed.getModifier(SLOWED) == null) {
            speed.addTransientModifier(new AttributeModifier(SLOWED, -SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (player.containerMenu != player.inventoryMenu) player.closeContainer();
        if (player.tickCount % 4 == 0) {
            player.level().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY(1.2), player.getZ(), 1, 0.5, 0.4, 0.5, 0.01);
        }
    }

    /** Whether the sun lamp's light reaches {@code pos}: carried by someone, or set down, within {@link #REACH} blocks. */
    public static boolean lightNear(Level level, Vec3 pos) {
        AABB around = new AABB(pos, pos).inflate(REACH);
        for (Player player : level.getEntitiesOfClass(Player.class, around, Player::isAlive)) {
            if (player.distanceToSqr(pos) <= REACH * REACH && carrying(player)) return true;
        }
        for (SetBurden set : level.getEntitiesOfClass(SetBurden.class, around)) {
            if (set.distanceToSqr(pos) <= REACH * REACH) return true;
        }
        return false;
    }
}
