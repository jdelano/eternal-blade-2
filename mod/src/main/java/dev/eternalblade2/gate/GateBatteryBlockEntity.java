package dev.eternalblade2.gate;

import dev.eternalblade2.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

/** The arch's battery (DESIGN.md, "The gate"): it takes power on any side, as fast as it comes, up to {@link #CAPACITY}. */
public class GateBatteryBlockEntity extends BlockEntity {
    /** What the gate wants before it can open (a draft: the late game's whole grid). */
    public static final int CAPACITY = 100_000_000;

    private final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, CAPACITY, 0) {
        @Override
        protected void onEnergyChanged(int previousAmount) {
            setChanged();
        }
    };

    public GateBatteryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GATE_BATTERY.get(), pos, state);
    }

    public EnergyHandler energy() {
        return energy;
    }

    public int stored() {
        return energy.getAmountAsInt();
    }

    public boolean full() {
        return stored() >= CAPACITY;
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
