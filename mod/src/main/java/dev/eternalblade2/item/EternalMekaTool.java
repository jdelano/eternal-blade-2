package dev.eternalblade2.item;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.power.GearPower;
import dev.eternalblade2.registry.ModItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.MekanismIMC;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.energy.IEnergyConversion;
import mekanism.api.energy.IEnergyConversionHelper;
import mekanism.api.energy.IMekanismStrictEnergyHandler;
import mekanism.api.gear.ModuleData;
import mekanism.common.attachments.containers.ContainerType;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.content.gear.Module;
import mekanism.common.content.gear.ModuleContainer;
import mekanism.common.content.gear.ModuleHelper;
import mekanism.common.registries.MekanismItems;
import mekanism.common.registries.MekanismModules;
import mekanism.common.util.StorageUtils;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jspecify.annotations.Nullable;

/**
 * What makes the Eternal Blade and the Eternium Paxel Meka-Tools underneath (DESIGN.md, "The Eternal Blade" and "The
 * Eternium tools"), as {@link dev.eternalblade2.armor.EternalMekaSuit} does for the armor:
 * <ul>
 *   <li>They're module containers. The Paxel takes every module the Meka-Tool takes but the Energy Unit, since its power
 *       is its own. The Blade, a sword, takes the Meka-Tool's that aren't for digging or the Energy Unit (the
 *       Teleportation Unit, and any another mod adds), and its own {@link ArcBladeUnit}; the Attack Amplification Unit
 *       stays off it too, since a few points on a 10,000-point hit are nothing.</li>
 *   <li>Their modules run on their own charge ({@link GearPower}), which only the modules draw on.</li>
 *   <li>The Blade is forged from a Meka-Tool, keeping its modules, enchantments and name, its power going into the
 *       charge, and giving back as items the modules it doesn't take ({@link #forge}). The Paxel is crafted from the
 *       Eternium tools, and starts bare.</li>
 * </ul>
 */
public final class EternalMekaTool {
    /** The Meka-Tool's modules the Blade doesn't take: the Energy Unit, the digging ones and Attack Amplification. */
    private static final List<Holder<ModuleData<?>>> NOT_ON_THE_BLADE = List.of(MekanismModules.ENERGY_UNIT,
            MekanismModules.EXCAVATION_ESCALATION_UNIT, MekanismModules.ATTACK_AMPLIFICATION_UNIT, MekanismModules.FARMING_UNIT,
            MekanismModules.SHEARING_UNIT, MekanismModules.SILK_TOUCH_UNIT, MekanismModules.FORTUNE_UNIT, MekanismModules.BLASTING_UNIT,
            MekanismModules.VEIN_MINING_UNIT);

    private EternalMekaTool() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(EternalMekaTool::onRegisterCapabilities);
        modBus.addListener(EternalMekaTool::sendIMC);
    }

    private static List<Item> tools() {
        return List.of(ModItems.ETERNAL_BLADE.get(), ModItems.ETERNIUM_PAXEL.get());
    }

    private static String containerName(Item tool) {
        return EternalBlade2.MODID + "_" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(tool).getPath() + "_modules";
    }

    /** Tells Mekanism both hold modules, and lets the Arc Blade Unit go in the Blade; the rest come in {@link #shareModules}. */
    private static void sendIMC(InterModEnqueueEvent event) {
        for (Holder<Item> tool : List.<Holder<Item>>of(ModItems.ETERNAL_BLADE, ModItems.ETERNIUM_PAXEL)) {
            MekanismIMC.addModuleContainer(tool, containerName(tool.value()));
        }
        MekanismIMC.sendModuleIMC(containerName(ModItems.ETERNAL_BLADE.get()), ArcBladeUnit.MODULE);
    }

    /**
     * Gives the Paxel and the Blade the Meka-Tool's modules, less those each doesn't take, on top of any sent to them by
     * name. Run once, when Mekanism has read every mod's modules (from {@code ModuleHelperMixin}).
     */
    public static void shareModules(Map<Item, Set<ModuleData<?>>> supportedModules, Map<ModuleData<?>, Set<Item>> supportedContainers) {
        Set<ModuleData<?>> mekaTool = supportedModules.getOrDefault(MekanismItems.MEKA_TOOL.get(), Set.of());
        for (Item tool : tools()) {
            Set<ModuleData<?>> modules = new LinkedHashSet<>(supportedModules.getOrDefault(tool, Set.of()));
            modules.addAll(mekaTool);
            modules.remove(MekanismModules.ENERGY_UNIT.value());
            if (tool instanceof EternalBladeItem) {
                for (Holder<ModuleData<?>> module : NOT_ON_THE_BLADE) modules.remove(module.value());
            }
            supportedModules.put(tool, Collections.unmodifiableSet(modules));
            for (ModuleData<?> module : modules) {
                Set<Item> items = new LinkedHashSet<>(supportedContainers.getOrDefault(module, Set.of()));
                items.add(tool);
                supportedContainers.put(module, Collections.unmodifiableSet(items));
            }
            EternalBlade2.LOGGER.info("The {} takes {} Meka-Tool modules", containerName(tool), modules.size());
        }
    }

    /** What forging a Meka-Tool makes: the Blade, and the modules it can't take, given back as items. */
    public record Forged(ItemStack tool, List<ItemStack> returned) {}

    /**
     * The Blade ({@code into}) forged from {@code mekaTool} (the Eternal Forge's recipe). It keeps what the
     * Meka-Tool carries (its modules and their settings, its enchantments and its name), its power goes into the new
     * tool's own charge, and modules it doesn't take come back out as items.
     */
    public static Forged forge(ItemStack mekaTool, Item into, HolderLookup.Provider registries) {
        ItemStack tool = new ItemStack(into);
        IEnergyContainer energy = StorageUtils.getEnergyContainer(mekaTool, 0);
        long fe = energy == null ? 0 : IEnergyConversionHelper.INSTANCE.feConversion().convertTo(energy.getEnergy());
        tool.applyComponents(mekaTool.getComponentsPatch());
        // The Meka-Tool's own store of power: the new tool keeps its power in its charge instead.
        tool.remove(ContainerType.ENERGY.getComponentType().get());
        GearPower.setCharge(tool, fe);
        List<ItemStack> returned = new ArrayList<>();
        ModuleContainer container = ModuleHelper.get().getModuleContainer(tool);
        if (container != null) {
            Set<ModuleData<?>> takes = ModuleHelper.get().getSupported(into);
            for (Module<?> module : List.copyOf(container.modules())) {
                Holder<ModuleData<?>> type = module.getDataHolder();
                if (takes.contains(type.value())) continue;
                int count = module.getInstalledCount();
                returned.add(new ItemStack(type.value().getItemHolder(), count));
                ModuleHelper.get().getModuleContainer(tool).removeModule(registries, tool, type, count);
            }
        }
        return new Forged(tool, returned);
    }

    private static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        for (Item tool : tools()) {
            event.registerItem(Capabilities.STRICT_ENERGY.item(), (stack, context) -> new Energy(stack), tool);
        }
    }

    /**
     * The tool's charge as Mekanism sees it, in joules (it's kept in FE). It fills from anything that charges items, but
     * only the tool's own use takes any out (Mekanism's manual use): no cable, discharge slot or Breach drains it.
     */
    private static final class Energy implements IMekanismStrictEnergyHandler {
        private final Container container;

        Energy(ItemStack stack) {
            container = new Container(stack);
        }

        @Override
        public List<IEnergyContainer> getEnergyContainers(@Nullable Direction side) {
            return List.of(container);
        }

        @Override
        public void onContentsChanged() {}
    }

    private record Container(ItemStack stack) implements IEnergyContainer {
        private static IEnergyConversion fe() {
            return IEnergyConversionHelper.INSTANCE.feConversion();
        }

        @Override
        public long getEnergy() {
            return fe().convertFrom(GearPower.charge(stack));
        }

        @Override
        public void setEnergy(long joules) {
            GearPower.setCharge(stack, Math.min(GearPower.CAPACITY, fe().convertTo(joules)));
        }

        @Override
        public long getMaxEnergy() {
            return fe().convertFrom(GearPower.CAPACITY);
        }

        @Override
        public long extract(long amount, Action action, AutomationType automationType) {
            return automationType == AutomationType.MANUAL ? IEnergyContainer.super.extract(amount, action, automationType) : 0;
        }

        @Override
        public void onContentsChanged() {}

        @Override
        public void deserialize(ValueInput input) {}
    }
}
