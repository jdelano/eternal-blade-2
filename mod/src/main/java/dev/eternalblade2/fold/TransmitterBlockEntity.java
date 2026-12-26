package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModBlockEntities;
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
 * The transmitter's charge ({@link TransmitterBlock}): it takes power on any side, as fast as it comes, and once it holds
 * {@link #LIGHT_AT} and the Herald has fallen it lights, for good, and sends the plans for the way out
 * ({@link FortressSites#markTransmitterLit}).
 */
public class TransmitterBlockEntity extends BlockEntity {
    /** What it holds, and what it must hold to send (drafts): the last fortress wants a real grid behind it. */
    public static final int CAPACITY = 2_000_000;
    public static final int LIGHT_AT = 500_000;

    private final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, CAPACITY, 0) {
        @Override
        protected void onEnergyChanged(int previousAmount) {
            setChanged();
        }
    };

    public TransmitterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRANSMITTER.get(), pos, state);
    }

    public EnergyHandler energy() {
        return energy;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TransmitterBlockEntity transmitter) {
        if (!(level instanceof ServerLevel server) || state.getValue(TransmitterBlock.LIT)) return;
        if (transmitter.energy.getAmountAsInt() < LIGHT_AT || !FortressSites.get(server.getServer()).heraldDefeated()) return;
        level.setBlock(pos, state.setValue(TransmitterBlock.LIT, true), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 3.0F, 0.8F);
        level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.5F, 1.4F);
        FortressSites.get(server.getServer()).markTransmitterLit();
    }

    public Component status() {
        NumberFormat format = NumberFormat.getIntegerInstance(Locale.ROOT);
        if (getBlockState().getValue(TransmitterBlock.LIT)) return Component.translatable("message.eternalblade2.transmitter.sent");
        if (level instanceof ServerLevel server && !FortressSites.get(server.getServer()).heraldDefeated()) {
            return Component.translatable("message.eternalblade2.transmitter.held");
        }
        return Component.translatable("message.eternalblade2.transmitter.charging", format.format(energy.getAmountAsInt()), format.format(LIGHT_AT));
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
