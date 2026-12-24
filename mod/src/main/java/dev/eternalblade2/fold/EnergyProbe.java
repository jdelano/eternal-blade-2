package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;

/**
 * {@code /eternalblade2 energy <pos>}: what a block's FE looks like from each side, as other mods' cables see it. For
 * operators setting up or checking a fortress's power.
 */
public final class EnergyProbe {
    private EnergyProbe() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(EnergyProbe::onRegisterCommands);
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(EternalBlade2.MODID)
                .then(Commands.literal("energy").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(context -> probe(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "pos"))))));
    }

    private static int probe(CommandSourceStack source, BlockPos pos) {
        ServerLevel level = source.getLevel();
        StringBuilder out = new StringBuilder(level.getBlockState(pos).getBlock().getDescriptionId());
        for (Direction side : Direction.values()) {
            EnergyHandler handler = level.getCapability(Capabilities.Energy.BLOCK, pos, side);
            out.append(" | ").append(side.getName()).append(": ")
                    .append(handler == null ? "none" : handler.getAmountAsLong() + "/" + handler.getCapacityAsLong());
        }
        source.sendSuccess(() -> Component.literal(out.toString()), false);
        return 1;
    }
}
