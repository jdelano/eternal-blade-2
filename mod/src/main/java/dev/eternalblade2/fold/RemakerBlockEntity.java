package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModBlockEntities;
import dev.eternalblade2.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * The Remaker (DESIGN.md, "Salvage instead of mining"): Entropy's unmaking run backwards. Fed ash, the Fold's unmade
 * ground, and power, it remakes each ash into a little of what it was ({@link RemakeTable}): {@link #WORK_TICKS} ticks
 * and {@link #COST_PER_TICK} FE a tick each (drafts). One slot takes ash, six hold what it makes; hoppers and pipes put
 * ash in from any side and take the rest out. It stays asleep until the Drowned Smith falls ({@link FortressSites}).
 */
public class RemakerBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int INPUT = 0, OUTPUTS = 6, SLOTS = 1 + OUTPUTS;
    public static final int CAPACITY = 100_000, WORK_TICKS = 40, COST_PER_TICK = 50;
    /** What the menu is told: progress, the charge in two halves, and whether it's awake. */
    public static final int DATA_COUNT = 4;
    private static final int[] ALL = {0, 1, 2, 3, 4, 5, 6};

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private int progress;
    private boolean awake;
    private final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, 2_000, 0) {
        @Override
        protected void onEnergyChanged(int previousAmount) {
            setChanged();
        }
    };
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> energy.getAmountAsInt() & 0xFFFF;
                case 2 -> energy.getAmountAsInt() >>> 16;
                default -> awake ? 1 : 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public RemakerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REMAKER.get(), pos, state);
    }

    public EnergyHandler energy() {
        return energy;
    }

    public static boolean isAsh(ItemStack stack) {
        return stack.is(ModBlocks.ASH.get().asItem());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RemakerBlockEntity remaker) {
        if (!(level instanceof ServerLevel server)) return;
        remaker.awake = FortressSites.get(server.getServer()).smithDefeated();
        boolean working = remaker.awake && isAsh(remaker.items.get(INPUT)) && remaker.energy.getAmountAsInt() >= COST_PER_TICK
                && (remaker.progress > 0 || remaker.hasEmptyOutput());
        if (working) {
            try (Transaction transaction = Transaction.openRoot()) {
                remaker.energy.extract(COST_PER_TICK, transaction);
                transaction.commit();
            }
            if (++remaker.progress >= WORK_TICKS) {
                remaker.progress = 0;
                remaker.items.get(INPUT).shrink(1);
                remaker.store(RemakeTable.roll(level.getRandom()));
            }
            remaker.setChanged();
        }
        if (state.getValue(RemakerBlock.LIT) != working) level.setBlock(pos, state.setValue(RemakerBlock.LIT, working), Block.UPDATE_ALL);
    }

    private boolean hasEmptyOutput() {
        for (int i = 1; i < SLOTS; i++) if (items.get(i).isEmpty()) return true;
        return false;
    }

    /** Into the outputs: onto a matching stack first, then an empty slot (one is always free when a job starts). */
    private void store(ItemStack made) {
        for (int i = 1; i < SLOTS && !made.isEmpty(); i++) {
            ItemStack there = items.get(i);
            if (!there.isEmpty() && ItemStack.isSameItemSameComponents(there, made)) {
                int moved = Math.min(made.getCount(), there.getMaxStackSize() - there.getCount());
                there.grow(moved);
                made.shrink(moved);
            }
        }
        for (int i = 1; i < SLOTS && !made.isEmpty(); i++) {
            if (items.get(i).isEmpty()) {
                items.set(i, made.copy());
                made.setCount(0);
            }
        }
    }

    public ContainerData data() {
        return data;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.eternalblade2.remaker");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new RemakerMenu(id, inventory, this, data);
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT && isAsh(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot != INPUT;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        energy.serialize(output);
        output.putInt("progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        energy.deserialize(input);
        progress = input.getIntOr("progress", 0);
    }
}
