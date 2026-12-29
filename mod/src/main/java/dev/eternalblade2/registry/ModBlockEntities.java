package dev.eternalblade2.registry;

import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import dev.eternalblade2.fold.RemakerBlockEntity;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.RelayBlockEntity;
import dev.eternalblade2.fold.TransmitterBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EternalBlade2.MODID);

    public static final Supplier<BlockEntityType<RelayBlockEntity>> RELAY = BLOCK_ENTITIES.register("relay",
            () -> new BlockEntityType<>(RelayBlockEntity::new, ModBlocks.RELAY.get()));
    public static final Supplier<BlockEntityType<dev.eternalblade2.gate.GateBatteryBlockEntity>> GATE_BATTERY = BLOCK_ENTITIES.register("gate_battery",
            () -> new BlockEntityType<>(dev.eternalblade2.gate.GateBatteryBlockEntity::new, ModBlocks.GATE_BATTERY.get()));
    public static final Supplier<BlockEntityType<TransmitterBlockEntity>> TRANSMITTER = BLOCK_ENTITIES.register("transmitter",
            () -> new BlockEntityType<>(TransmitterBlockEntity::new, ModBlocks.TRANSMITTER.get()));

    public static final Supplier<BlockEntityType<RemakerBlockEntity>> REMAKER = BLOCK_ENTITIES.register("remaker",
            () -> new BlockEntityType<>(RemakerBlockEntity::new, ModBlocks.REMAKER.get()));

    private ModBlockEntities() {}

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(ModBlockEntities::onRegisterCapabilities);
    }

    private static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Energy.BLOCK, RELAY.get(), (relay, side) -> relay.energy());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, TRANSMITTER.get(), (transmitter, side) -> transmitter.energy());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, GATE_BATTERY.get(), (battery, side) -> battery.energy());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, REMAKER.get(), (remaker, side) -> remaker.energy());
        event.registerBlockEntity(Capabilities.Item.BLOCK, REMAKER.get(), WorldlyContainerWrapper::new);
    }
}
