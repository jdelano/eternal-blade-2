package dev.eternalblade2.fold;

import dev.eternalblade2.armor.EternalShield;
import dev.eternalblade2.power.GearPower;
import dev.eternalblade2.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.relic.Relics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import java.text.NumberFormat;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

/**
 * Ada's relay's charge. It takes power on any side, as fast as it comes, and lights once it has held
 * {@link #LIGHT_AT}, but not while the Stoker holds the Stokehold; lit, it stays lit. Lighting it is what lets Ada
 * through ({@link FortressSites#markRelayLit}).
 *
 * <p>Lit, it also charges the Eternal gear of everyone within {@link #REACH} blocks from what it holds (DESIGN.md, "The
 * empty start"): the Blade or Paxel in hand first, then the armor, the chestplate's shield no faster than
 * {@link EternalShield#RECHARGE_PER_TICK}, then the rest of the inventory's Eternal gear. It's the one thing that
 * fills the shield. Anyone wearing the Dynamo Heart is charged so wherever they are.
 */
public class RelayBlockEntity extends BlockEntity {
    /** What it holds (a draft). */
    public static final int CAPACITY = 1_000_000;
    /** FE it must hold to light (a draft): about sixty coal through the Heat Generators. */
    public static final int LIGHT_AT = 20_000;
    public static final double REACH = 4.0;

    private final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, CAPACITY, 0) {
        @Override
        protected void onEnergyChanged(int previousAmount) {
            setChanged();
        }
    };

    public RelayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RELAY.get(), pos, state);
    }

    public EnergyHandler energy() {
        return energy;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RelayBlockEntity relay) {
        if (!(level instanceof ServerLevel server)) return;
        if (state.getValue(RelayBlock.LIT)) {
            relay.chargeGear(server, pos);
            return;
        }
        if (relay.energy.getAmountAsInt() < LIGHT_AT || !FortressSites.get(server.getServer()).stokerDefeated()) return;
        level.setBlock(pos, state.setValue(RelayBlock.LIT, true), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 1.2F);
        FortressSites.get(server.getServer()).markRelayLit();
        dev.eternalblade2.story.Milestones.awardAll(server.getServer(), "relay_lit");
    }

    /**
     * Passes what it holds to the Eternal gear of the players near it, and of everyone wearing the Dynamo Heart, wherever
     * they are (DESIGN.md, "The nine fortresses": its perk, gear recharging from your grid anywhere; the Waystation keeps
     * this chunk loaded once the Heart can wake).
     */
    private void chargeGear(ServerLevel level, BlockPos pos) {
        if (energy.getAmountAsInt() <= 0) return;
        AABB area = new AABB(pos).inflate(REACH);
        Set<Player> players = new LinkedHashSet<>(level.getEntitiesOfClass(Player.class, area, Player::isAlive));
        for (Player player : level.getServer().getPlayerList().getPlayers()) {
            if (player.isAlive() && Relics.isWearing(player, Relic.DYNAMO_HEART)) players.add(player);
        }
        for (Player player : players) {
            List<ItemStack> gear = new ArrayList<>();
            gear.add(player.getMainHandItem());
            for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
                gear.add(player.getItemBySlot(slot));
            }
            for (ItemStack stack : player.getInventory()) gear.add(stack);
            for (ItemStack stack : gear) {
                int left = energy.getAmountAsInt();
                if (left <= 0) return;
                long given = give(stack, left);
                if (given > 0) energy.set(left - (int) given);
            }
        }
    }

    /** Charges one stack from up to {@code fe}, if it's Eternal gear; how much it took. */
    private static long give(ItemStack stack, int fe) {
        if (EternalShield.isChestplate(stack)) {
            long room = Math.min(EternalShield.CAPACITY - EternalShield.charge(stack), EternalShield.RECHARGE_PER_TICK);
            long given = Math.min(room, fe);
            if (given > 0) EternalShield.setCharge(stack, EternalShield.charge(stack) + given);
            return Math.max(0, given);
        }
        if (!GearPower.isEternalGear(stack)) return 0;
        long given = Math.min(GearPower.CAPACITY - GearPower.charge(stack), fe);
        if (given > 0) GearPower.setCharge(stack, GearPower.charge(stack) + given);
        return Math.max(0, given);
    }

    public Component status() {
        NumberFormat format = NumberFormat.getIntegerInstance(Locale.ROOT);
        if (getBlockState().getValue(RelayBlock.LIT)) {
            return Component.translatable("message.eternalblade2.relay.live", format.format(energy.getAmountAsInt()), format.format(CAPACITY));
        }
        if (level instanceof ServerLevel server && !FortressSites.get(server.getServer()).stokerDefeated()) {
            return Component.translatable("message.eternalblade2.relay.held");
        }
        return Component.translatable("message.eternalblade2.relay.charging", format.format(energy.getAmountAsInt()), format.format(LIGHT_AT));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        energy.serialize(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        energy.deserialize(input);
    }
}
