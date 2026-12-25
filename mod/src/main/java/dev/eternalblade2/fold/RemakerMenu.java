package dev.eternalblade2.fold;

import dev.eternalblade2.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Remaker's screen's contents ({@link RemakerBlockEntity}): the ash slot, six outputs, its progress and charge. */
public class RemakerMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 26, INPUT_Y = 35, OUTPUT_X = 98, OUTPUT_Y = 26;
    private static final int INVENTORY_START = RemakerBlockEntity.SLOTS;

    private final Container container;
    private final ContainerData data;

    public RemakerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(RemakerBlockEntity.SLOTS), new SimpleContainerData(RemakerBlockEntity.DATA_COUNT));
    }

    public RemakerMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenus.REMAKER.get(), id);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, RemakerBlockEntity.INPUT, INPUT_X, INPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return RemakerBlockEntity.isAsh(stack);
            }
        });
        for (int i = 0; i < RemakerBlockEntity.OUTPUTS; i++) {
            addSlot(new Slot(container, 1 + i, OUTPUT_X + (i % 3) * 18, OUTPUT_Y + (i / 3) * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        addStandardInventorySlots(inventory, 8, 84);
        addDataSlots(data);
    }

    public int progress() {
        return data.get(0);
    }

    public int energy() {
        return (data.get(1) & 0xFFFF) | (data.get(2) & 0xFFFF) << 16;
    }

    public boolean awake() {
        return data.get(3) != 0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index < INVENTORY_START) {
            if (!moveItemStackTo(stack, INVENTORY_START, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!RemakerBlockEntity.isAsh(stack) || !moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
