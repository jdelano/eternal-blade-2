package dev.eternalblade2.trial;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

/** The trials running now ({@link Trial}): ticked with the server, and found by where something is. */
public final class Trials {
    private static final List<Trial> ACTIVE = new ArrayList<>();

    private Trials() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener((ServerTickEvent.Post event) -> {
            for (Trial trial : List.copyOf(ACTIVE)) trial.tick();
        });
        gameBus.addListener((ServerStoppingEvent event) -> {
            for (Trial trial : List.copyOf(ACTIVE)) trial.end();
            ACTIVE.clear();
        });
        TrialKeep.register(gameBus);
        Charges.register(gameBus);
        Burdens.register(gameBus);
        TrialSandbox.register(gameBus);
        // Any blow at a general stops its mending, even one its guard turns.
        gameBus.addListener((net.neoforged.neoforge.event.entity.player.AttackEntityEvent event) -> {
            if (event.getTarget() instanceof dev.eternalblade2.fold.EternalGeneral general) general.struck();
        });
    }

    static void add(Trial trial) {
        ACTIVE.add(trial);
    }

    static void remove(Trial trial) {
        ACTIVE.remove(trial);
    }

    /** The trial running over {@code pos}, if any. */
    public static @Nullable Trial at(Level level, Vec3 pos) {
        for (Trial trial : ACTIVE) {
            if (trial.level() == level && !trial.ended() && trial.contains(pos)) return trial;
        }
        return null;
    }

    public static @Nullable Trial at(Level level, BlockPos pos) {
        return at(level, Vec3.atCenterOf(pos));
    }

    public static List<Trial> all() {
        return List.copyOf(ACTIVE);
    }
}
