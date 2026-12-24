package dev.eternalblade2.relic;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModComponents;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * The Relic Core in the Eternal Crown, cracked by Entropy's failsafe: its nine Relics sleep, and each general's defeat
 * wakes one (DESIGN.md, "The empty start"). Which are awake is kept on the Crown ({@link ModComponents#AWAKE_RELICS}),
 * so it goes where the Crown goes. A Crown without the component, as every Crown starts, has none awake.
 *
 * <p>{@code /eternalblade2 relics wake|sleep <relic|all> [targets]} sets them by hand, for testing and for operators.
 */
public final class CrownCore {
    private CrownCore() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(CrownCore::onRegisterCommands);
    }

    public static boolean isAwake(ItemStack crown, Relic relic) {
        return awake(crown).contains(relic);
    }

    /** The Relics awake in {@code crown}, in their order; none if it isn't the Crown. */
    public static Set<Relic> awake(ItemStack crown) {
        Set<Relic> awake = EnumSet.noneOf(Relic.class);
        if (!Relics.isCrown(crown)) return awake;
        List<String> ids = crown.getOrDefault(ModComponents.AWAKE_RELICS.get(), List.of());
        for (Relic relic : Relic.values()) {
            if (ids.contains(relic.id())) awake.add(relic);
        }
        return awake;
    }

    public static void setAwake(ItemStack crown, Set<Relic> awake) {
        List<String> ids = new ArrayList<>();
        for (Relic relic : Relic.values()) {
            if (awake.contains(relic)) ids.add(relic.id());
        }
        crown.set(ModComponents.AWAKE_RELICS.get(), List.copyOf(ids));
    }

    /**
     * The Crown {@code player} wears, or else the first in their inventory; {@link ItemStack#EMPTY} if they have none.
     */
    public static ItemStack crownOf(ServerPlayer player) {
        ItemStack worn = player.getItemBySlot(EquipmentSlot.HEAD);
        if (Relics.isCrown(worn)) return worn;
        for (ItemStack stack : player.getInventory()) {
            if (Relics.isCrown(stack)) return stack;
        }
        return ItemStack.EMPTY;
    }

    /** Wakes {@code relics} in {@code player}'s Crown. False if they have no Crown. */
    public static boolean wake(ServerPlayer player, Collection<Relic> relics) {
        ItemStack crown = crownOf(player);
        if (crown.isEmpty()) return false;
        Set<Relic> awake = awake(crown);
        awake.addAll(relics);
        setAwake(crown, awake);
        return true;
    }

    /** Puts {@code relics} in {@code player}'s Crown back to sleep, taking away the effects they kept up. */
    public static boolean sleep(ServerPlayer player, Collection<Relic> relics) {
        ItemStack crown = crownOf(player);
        if (crown.isEmpty()) return false;
        Set<Relic> awake = awake(crown);
        awake.removeAll(relics);
        setAwake(crown, awake);
        for (Relic relic : relics) {
            if (!Relics.isWearing(player, relic)) RelicItem.dropPerk(player, relic);
        }
        return true;
    }

    /** The Crown's tooltip: how many Relics are awake, and which. */
    public static void tooltip(ItemStack crown, Consumer<Component> tooltip) {
        Set<Relic> awake = awake(crown);
        tooltip.accept(Component.translatable("tooltip.eternalblade2.relics_awake", awake.size(), Relic.values().length)
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        for (Relic relic : awake) {
            tooltip.accept(Component.literal("  ").append(Component.translatable(relic.item().getDescriptionId())).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(EternalBlade2.MODID)
                .then(Commands.literal("relics").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(change("wake", true))
                        .then(change("sleep", false))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> change(String name, boolean wake) {
        var node = Commands.literal(name);
        List<LiteralArgumentBuilder<CommandSourceStack>> choices = new ArrayList<>();
        choices.add(choice("all", List.of(Relic.values()), wake));
        for (Relic relic : Relic.values()) choices.add(choice(relic.id(), List.of(relic), wake));
        choices.forEach(node::then);
        return node;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> choice(String name, List<Relic> relics, boolean wake) {
        return Commands.literal(name)
                .executes(context -> apply(context.getSource(), List.of(context.getSource().getPlayerOrException()), relics, wake))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(context -> apply(context.getSource(), EntityArgument.getPlayers(context, "targets"), relics, wake)));
    }

    private static int apply(CommandSourceStack source, Collection<ServerPlayer> players, List<Relic> relics, boolean wake) {
        int done = 0;
        for (ServerPlayer player : players) {
            boolean ok = wake ? wake(player, relics) : sleep(player, relics);
            if (ok) {
                done++;
                int count = awake(crownOf(player)).size();
                source.sendSuccess(() -> Component.literal(player.getScoreboardName() + "'s Crown has " + count + " of 9 Relics awake"), true);
            } else {
                source.sendFailure(Component.literal(player.getScoreboardName() + " has no Eternal Crown"));
            }
        }
        return done;
    }
}
