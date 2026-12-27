package dev.eternalblade2.registry;

import com.mojang.serialization.Codec;
import dev.eternalblade2.EternalBlade2;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, EternalBlade2.MODID);

    /** On the Eternal Chestplate: the FE in the Eternal Armor's shield. See {@link dev.eternalblade2.armor.EternalShield}. */
    public static final Supplier<DataComponentType<Long>> SHIELD = COMPONENTS.registerComponentType("shield",
            builder -> builder.persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));

    /** On the rest of the Eternal gear (Crown, leggings, boots, Blade, Paxel): the FE it holds. See {@link dev.eternalblade2.power.GearPower}. */
    public static final Supplier<DataComponentType<Long>> ENERGY = COMPONENTS.registerComponentType("energy",
            builder -> builder.persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));

    /** On the Eternal Crown: the Relics its cracked Relic Core has woken, by ID. See {@link dev.eternalblade2.relic.CrownCore}. */
    public static final Supplier<DataComponentType<List<String>>> AWAKE_RELICS = COMPONENTS.registerComponentType("awake_relics",
            builder -> builder.persistent(Codec.STRING.listOf()).networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())));

    /** On a burden (trial/BurdenItem): how many ticks of light it has left, carried. */
    public static final Supplier<DataComponentType<Integer>> BURDEN_LIGHT = COMPONENTS.registerComponentType("burden_light",
            builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** On a burden: the pedestal it goes home to. */
    public static final Supplier<DataComponentType<net.minecraft.core.BlockPos>> BURDEN_HOME = COMPONENTS.registerComponentType("burden_home",
            builder -> builder.persistent(net.minecraft.core.BlockPos.CODEC).networkSynchronized(net.minecraft.core.BlockPos.STREAM_CODEC));

    private ModComponents() {}
}
