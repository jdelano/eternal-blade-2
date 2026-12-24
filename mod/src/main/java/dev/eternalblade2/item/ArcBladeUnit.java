package dev.eternalblade2.item;

import com.mojang.serialization.Codec;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModComponents;
import dev.eternalblade2.registry.ModItems;
import java.util.function.Supplier;
import mekanism.api.MekanismAPI;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleContainer;
import mekanism.api.gear.IModuleHelper;
import mekanism.api.gear.ModuleData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Arc Blade Unit: the Mekanism module, fitted to the Eternal Blade at the Modification Station, that throws its Arc
 * Blades. The Blade throws one only with a unit installed and enabled, and they stack: each one more shortens the rest
 * between throws ({@link #cooldown}), {@value #MAX} at most. Only the Blade takes it ({@link EternalMekaTool}).
 *
 * <p>A Blade is forged without one: the unit is made and fitted like any other module (John's call; the Forge used to
 * fit the first). A Blade that was given one then keeps it.
 */
public final class ArcBladeUnit {
    /** The most units a Blade takes. */
    public static final int MAX = 4;

    public static final DeferredRegister<ModuleData<?>> MODULES = DeferredRegister.create(MekanismAPI.MODULE_REGISTRY_NAME, EternalBlade2.MODID);
    public static final DeferredItem<Item> ITEM = ModItems.ITEMS.registerItem("arc_blade_unit",
            props -> IModuleHelper.INSTANCE.createModuleItem(() -> ArcBladeUnit.MODULE, props),
            () -> new Item.Properties().rarity(Rarity.EPIC).fireResistant());
    public static final DeferredHolder<ModuleData<?>, ModuleData<?>> MODULE = MODULES.register("arc_blade_unit",
            () -> new ModuleData<>(ModuleData.ModuleDataBuilder.marker(ITEM).maxStackSize(MAX)));
    /**
     * Unused, and here only so older Blades still load: it marked a Blade that had been given its first unit, back when
     * each one was, and a stack carrying a component the game doesn't know is lost.
     */
    public static final Supplier<DataComponentType<Boolean>> FITTED = ModComponents.COMPONENTS.registerComponentType("arc_blade_fitted",
            builder -> builder.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    private ArcBladeUnit() {}

    public static void register(IEventBus modBus) {
        MODULES.register(modBus);
    }

    /** The units installed in {@code blade}, if they're enabled; 0 if they're switched off or there are none. */
    public static int units(ItemStack blade) {
        IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(blade);
        if (container == null) return 0;
        IModule<?> module = container.getIfEnabled(MODULE);
        return module == null ? 0 : module.getInstalledCount();
    }

    /** Ticks between Arc Blades with {@code units} installed: {@link EternalBladeItem#ARC_COOLDOWN} shared out among them. */
    public static int cooldown(int units) {
        return Math.round((float) EternalBladeItem.ARC_COOLDOWN / Math.max(1, units));
    }
}
