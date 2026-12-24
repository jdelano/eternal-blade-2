package dev.eternalblade2.power;

import dev.eternalblade2.armor.EternalShield;
import dev.eternalblade2.registry.ModComponents;
import dev.eternalblade2.registry.ModItems;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * The power the Eternal gear keeps on itself, each piece in a 64-bit data component, with a bar under its icon and a
 * line in its tooltip. The chestplate's is the shield's charge ({@link EternalShield}, {@link ModComponents#SHIELD});
 * the Crown, leggings, boots, Blade and Eternium Paxel each hold up to {@link #CAPACITY} ({@link ModComponents#ENERGY}). The
 * Blade's pays for its Arc Blades, the Paxel's for its digging; the armor's runs the MekaSuit modules fitted to it, as a MekaSuit's power does
 * ({@link dev.eternalblade2.armor.EternalMekaSuit}), so the chestplate's modules draw on the shield.
 *
 * <p>Each but the chestplate takes FE from anything that charges items (a Mekanism chargepad, an energy cube's charge
 * slot), and nothing takes it back out but the gear's own use: it's for the gear's own powers. The chestplate's shield
 * takes FE from no charger: a charger, or a mod that charges items wirelessly, fed by creative power would refill it as
 * fast as anything could empty it. In The Eternal Blade the Dynamo Heart filled it, at most
 * {@link EternalShield#RECHARGE_POINTS} points a second; what fills it here is still open (DESIGN.md, "The empty start").
 */
public final class GearPower {
    /** What each piece but the chestplate holds: a billion FE, ten Arc Blades in the Blade. */
    public static final long CAPACITY = 1_000_000_000L;

    private GearPower() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(GearPower::onRegisterCapabilities);
    }

    private static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        for (var entry : ModItems.ETERNAL_ARMOR.entrySet()) {
            Item item = entry.getValue().get();
            if (entry.getKey() == EquipmentSlot.CHEST) {
                event.registerItem(Capabilities.Energy.ITEM, (stack, access) -> new Handler(access, item, ModComponents.SHIELD.get(),
                        EternalShield.CAPACITY, false), item);
            } else {
                event.registerItem(Capabilities.Energy.ITEM, (stack, access) -> new Handler(access, item, ModComponents.ENERGY.get(), CAPACITY, true), item);
            }
        }
        for (Item tool : List.of(ModItems.ETERNAL_BLADE.get(), ModItems.ETERNIUM_PAXEL.get())) {
            event.registerItem(Capabilities.Energy.ITEM, (stack, access) -> new Handler(access, tool, ModComponents.ENERGY.get(), CAPACITY, true), tool);
        }
    }

    /** The Eternal Armor's pieces, the Blade or the Paxel. */
    public static boolean isEternalGear(ItemStack stack) {
        if (stack.is(ModItems.ETERNAL_BLADE.get()) || stack.is(ModItems.ETERNIUM_PAXEL.get())) return true;
        return ModItems.ETERNAL_ARMOR.values().stream().anyMatch(piece -> stack.is(piece.get()));
    }

    /** The FE on a piece (not the chestplate: see {@link EternalShield#charge}). */
    public static long charge(ItemStack stack) {
        return Math.max(0, Math.min(CAPACITY, stack.getOrDefault(ModComponents.ENERGY.get(), 0L)));
    }

    public static void setCharge(ItemStack stack, long fe) {
        long value = Math.max(0, Math.min(CAPACITY, fe));
        if (value != charge(stack)) stack.set(ModComponents.ENERGY.get(), value);
    }

    /** How long a bar under an icon is, out of 13, for {@code fe} of {@code capacity}. */
    public static int barWidth(long fe, long capacity) {
        return Math.round(13.0F * fe / capacity);
    }

    /** The tooltip line: the charge and what it holds at most. */
    public static void tooltip(Consumer<Component> tooltip, long fe, long capacity) {
        tooltip.accept(Component.translatable("tooltip.eternalblade2.charge", Power.format(fe), Power.format(capacity))
                .withColor(EternalShield.COLOR));
    }

    /**
     * A piece's power, as anything that charges items sees it: it takes FE up to its capacity, unless it's the shield
     * ({@code charges} false), and gives none back.
     */
    private static final class Handler implements EnergyHandler {
        private final ItemAccess access;
        private final Item item;
        private final DataComponentType<Long> component;
        private final long capacity;
        private final boolean charges;

        Handler(ItemAccess access, Item item, DataComponentType<Long> component, long capacity, boolean charges) {
            this.access = access;
            this.item = item;
            this.component = component;
            this.capacity = capacity;
            this.charges = charges;
        }

        private long storedIn(ItemResource resource) {
            return resource.is(item) ? Math.max(0, Math.min(capacity, resource.getOrDefault(component, 0L))) : 0;
        }

        @Override
        public long getAmountAsLong() {
            return access.getAmount() * storedIn(access.getResource());
        }

        @Override
        public long getCapacityAsLong() {
            return access.getResource().is(item) ? access.getAmount() * capacity : 0;
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonNegative(amount);
            int count = access.getAmount();
            ItemResource resource = access.getResource();
            if (!charges || count == 0 || !resource.is(item)) return 0;
            long stored = storedIn(resource);
            int each = (int) Math.min(amount / count, capacity - stored);
            if (each <= 0) return 0;
            return each * access.exchange(resource.with(component, stored + each), count, transaction);
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonNegative(amount);
            return 0;
        }
    }
}
