package dev.eternalblade2.armor;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.power.GearPower;
import dev.eternalblade2.registry.ModItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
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
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

/**
 * What makes each Eternal piece a MekaSuit piece (DESIGN.md, "The Eternal Armor"). Mekanism wires all this up for its
 * own items as it registers them; the Eternal pieces are registered here, so this does the same for them:
 * <ul>
 *   <li>They're module containers: the Modification Station takes them, and each takes every module the matching
 *       MekaSuit piece takes, Mekanism Generators' and the Space Modules included, except the Energy Unit, since a
 *       piece's power is its own ({@link #shareModules}, from {@code ModuleHelperMixin} once Mekanism has read every
 *       mod's modules).</li>
 *   <li>Their tanks: the chestplate's hydrogen for the Jetpack Unit, the Crown's nutritional paste.</li>
 *   <li>The modules' power is the piece's own ({@link Energy}): the shield's charge on the chestplate, the charge the
 *       others keep ({@link GearPower}). Only the modules draw on it; nothing else takes it out.</li>
 *   <li>Radiation shielding and laser dissipation, while their modules are fitted.</li>
 *   <li>The Eternium look and numbers in place of the MekaSuit's.</li>
 *   <li>Forging one from a MekaSuit piece, keeping what it carries ({@link #forge}).</li>
 * </ul>
 */
public final class EternalMekaSuit {
    private EternalMekaSuit() {}

    public static void register(IEventBus modBus) {
        // After the items are registered, as Mekanism does it for its own.
        modBus.addListener(EventPriority.LOWEST, RegisterEvent.class, event -> {
            if (event.getRegistryKey().equals(Registries.ITEM)) {
                for (var piece : ModItems.ETERNAL_ARMOR.values()) piece.get().attachAttachments(modBus);
            }
        });
        modBus.addListener(EventPriority.LOWEST, ModifyDefaultComponentsEvent.class, EternalMekaSuit::onModifyComponents);
        modBus.addListener(EternalMekaSuit::onRegisterCapabilities);
        modBus.addListener(EternalMekaSuit::sendIMC);
    }

    /** The MekaSuit piece the Eternal piece for {@code slot} is forged from. */
    public static Item mekaSuitPiece(EquipmentSlot slot) {
        return mekaSuit().get(slot);
    }

    /** What forging a MekaSuit piece makes: the Eternal piece, and the modules it can't take, given back as items. */
    public record Forged(ItemStack piece, List<ItemStack> returned) {}

    /**
     * The Eternal piece for {@code slot} forged from {@code mekaSuitPiece} (the Eternal Forge's armor jobs). It keeps
     * everything the MekaSuit piece carries beyond a new one's: its modules and their settings, its tanks, its
     * enchantments and its name. Its power goes into the piece's own charge, or the shield's on the chestplate. Modules
     * an Eternal piece doesn't take (Energy Units) come back out, as items.
     */
    public static Forged forge(ItemStack mekaSuitPiece, EquipmentSlot slot, HolderLookup.Provider registries) {
        Item eternal = ModItems.ETERNAL_ARMOR.get(slot).get();
        ItemStack piece = new ItemStack(eternal);
        IEnergyContainer energy = StorageUtils.getEnergyContainer(mekaSuitPiece, 0);
        long fe = energy == null ? 0 : IEnergyConversionHelper.INSTANCE.feConversion().convertTo(energy.getEnergy());
        piece.applyComponents(mekaSuitPiece.getComponentsPatch());
        // The MekaSuit's own store of power: an Eternal piece keeps its power in its charge instead.
        piece.remove(ContainerType.ENERGY.getComponentType().get());
        if (slot == EquipmentSlot.CHEST) {
            EternalShield.setCharge(piece, fe);
        } else {
            GearPower.setCharge(piece, fe);
        }
        List<ItemStack> returned = new ArrayList<>();
        ModuleContainer container = ModuleHelper.get().getModuleContainer(piece);
        if (container != null) {
            Set<ModuleData<?>> takes = ModuleHelper.get().getSupported(eternal);
            for (Module<?> module : List.copyOf(container.modules())) {
                Holder<ModuleData<?>> type = module.getDataHolder();
                if (takes.contains(type.value())) continue;
                int count = module.getInstalledCount();
                returned.add(new ItemStack(type.value().getItemHolder(), count));
                ModuleHelper.get().getModuleContainer(piece).removeModule(registries, piece, type, count);
            }
        }
        return new Forged(piece, returned);
    }

    /** The MekaSuit piece each Eternal piece is made from. */
    private static Map<EquipmentSlot, Item> mekaSuit() {
        Map<EquipmentSlot, Item> pieces = new EnumMap<>(EquipmentSlot.class);
        pieces.put(EquipmentSlot.HEAD, MekanismItems.MEKASUIT_HELMET.get());
        pieces.put(EquipmentSlot.CHEST, MekanismItems.MEKASUIT_BODYARMOR.get());
        pieces.put(EquipmentSlot.LEGS, MekanismItems.MEKASUIT_PANTS.get());
        pieces.put(EquipmentSlot.FEET, MekanismItems.MEKASUIT_BOOTS.get());
        return pieces;
    }

    /** Tells Mekanism the pieces hold modules; which modules is filled in by {@link #shareModules}. */
    private static void sendIMC(InterModEnqueueEvent event) {
        for (var piece : ModItems.ETERNAL_ARMOR.values()) {
            Holder<Item> holder = piece;
            MekanismIMC.addModuleContainer(holder, EternalBlade2.MODID + "_" + piece.getId().getPath() + "_modules");
        }
    }

    /**
     * Gives each Eternal piece every module its MekaSuit piece takes, but the Energy Unit. Run once, when Mekanism has
     * read every mod's modules: {@code supportedModules} is what each container takes, {@code supportedContainers}
     * what takes each module (for the modules' tooltips and which modules exclude which).
     */
    public static void shareModules(Map<Item, Set<ModuleData<?>>> supportedModules, Map<ModuleData<?>, Set<Item>> supportedContainers) {
        Map<EquipmentSlot, Item> mekaSuit = mekaSuit();
        for (var entry : ModItems.ETERNAL_ARMOR.entrySet()) {
            Item eternal = entry.getValue().get();
            Set<ModuleData<?>> modules = new LinkedHashSet<>(supportedModules.getOrDefault(mekaSuit.get(entry.getKey()), Set.of()));
            modules.remove(MekanismModules.ENERGY_UNIT.value());
            supportedModules.put(eternal, Collections.unmodifiableSet(modules));
            for (ModuleData<?> module : modules) {
                Set<Item> items = new LinkedHashSet<>(supportedContainers.getOrDefault(module, Set.of()));
                items.add(eternal);
                supportedContainers.put(module, Collections.unmodifiableSet(items));
            }
            EternalBlade2.LOGGER.info("The {} takes {} MekaSuit modules", entry.getValue().getId().getPath(), modules.size());
        }
    }

    /** The Eternium look and numbers in place of the MekaSuit's, and the MekaSuit's empty tanks. */
    private static void onModifyComponents(ModifyDefaultComponentsEvent event) {
        for (var entry : ModItems.ETERNAL_ARMOR.entrySet()) {
            EquipmentSlot slot = entry.getKey();
            var piece = entry.getValue();
            event.modify(piece, (components, context, item) -> {
                components.set(DataComponents.EQUIPPABLE, EternalArmor.equippable(slot));
                components.set(DataComponents.ATTRIBUTE_MODIFIERS, EternalArmor.attributes(slot));
                DataComponentPatch.Builder tanks = DataComponentPatch.builder();
                for (ContainerType<?, ?, ?> type : ContainerType.TYPES) type.addDefault(piece, tanks);
                for (var tank : tanks.build().entrySet()) tank.getValue().ifPresent(value -> set(components, tank.getKey(), value));
            });
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> void set(DataComponentMap.Builder components, DataComponentType<T> type, Object value) {
        components.set(type, (T) value);
    }

    private static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        for (var piece : ModItems.ETERNAL_ARMOR.values()) {
            EternalArmorItem item = piece.get();
            item.attachCapabilities(event);
            boolean chest = item.slot() == EquipmentSlot.CHEST;
            event.registerItem(Capabilities.STRICT_ENERGY.item(), (stack, context) -> new Energy(stack, chest), item);
        }
    }

    /**
     * A piece's power as Mekanism sees it, in joules: the shield's charge on the chestplate, the piece's own charge on
     * the others, both kept in FE. The others fill from anything that charges items; the shield takes nothing here, since
     * a charger would fill it with no limit (see {@link EternalShield#RECHARGE_POINTS}). Only the piece's modules
     * take any out (Mekanism's manual use), as a MekaSuit's power: no cable, discharge slot or Breach drains it.
     */
    private static final class Energy implements IMekanismStrictEnergyHandler {
        private final Container container;

        Energy(ItemStack stack, boolean chest) {
            container = new Container(stack, chest);
        }

        @Override
        public List<IEnergyContainer> getEnergyContainers(@Nullable Direction side) {
            return List.of(container);
        }

        @Override
        public void onContentsChanged() {}
    }

    private record Container(ItemStack stack, boolean chest) implements IEnergyContainer {
        private static IEnergyConversion fe() {
            return IEnergyConversionHelper.INSTANCE.feConversion();
        }

        private long capacity() {
            return chest ? EternalShield.CAPACITY : GearPower.CAPACITY;
        }

        @Override
        public long getEnergy() {
            return fe().convertFrom(chest ? EternalShield.charge(stack) : GearPower.charge(stack));
        }

        @Override
        public void setEnergy(long joules) {
            long fe = Math.min(capacity(), fe().convertTo(joules));
            if (chest) {
                EternalShield.setCharge(stack, fe);
            } else {
                GearPower.setCharge(stack, fe);
            }
        }

        @Override
        public long getMaxEnergy() {
            return fe().convertFrom(capacity());
        }

        /** Returns what it didn't take: all of it, on the chestplate. */
        @Override
        public long insert(long amount, Action action, AutomationType automationType) {
            return chest ? amount : IEnergyContainer.super.insert(amount, action, automationType);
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
