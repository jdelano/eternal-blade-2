package dev.eternalblade2.trial;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Charges ({@link Trial}): sparks of the Fold's making, dropped by the foes a trial names ({@link ChargeMote}) and
 * carried to its bank ({@link BankBlock}). They're not items: a player carries a count of them, at most {@link #MAX},
 * which no chest or hand can take but the bank. Each one carried slows its carrier a little and makes them glow (so a
 * general goes after them); one held {@link #LIFE} ticks without being banked burns out, hurting its carrier. Dying
 * loses them. Their game is told, for the count on the screen.
 */
public final class Charges {
    public static final int MAX = 5;
    /** How long a charge lasts carried before it burns out (30 seconds). */
    public static final int LIFE = 600;
    private static final float BURN = 4.0F;
    private static final double SLOW = 0.06;
    private static final Identifier SLOWED = EternalBlade2.id("charges");

    private Charges() {}

    static void register(IEventBus gameBus) {
        gameBus.addListener(Charges::onPlayerTick);
    }

    /** When each charge a player carries was picked up, oldest first. */
    public static List<Long> held(Player player) {
        return player.getData(ModAttachments.CHARGES);
    }

    public static int count(Player player) {
        return held(player).size();
    }

    /** Gives a player a charge, if they have room. */
    public static boolean add(ServerPlayer player) {
        List<Long> held = held(player);
        if (held.size() >= MAX) return false;
        List<Long> more = new ArrayList<>(held);
        more.add(player.level().getGameTime());
        set(player, more);
        return true;
    }

    /** Takes every charge a player carries, and says how many. */
    public static int takeAll(ServerPlayer player) {
        int count = count(player);
        if (count > 0) set(player, List.of());
        return count;
    }

    private static void set(ServerPlayer player, List<Long> held) {
        player.setData(ModAttachments.CHARGES, List.copyOf(held));
        apply(player, held.size());
    }

    /** The slowing and the glow that go with what they carry. */
    private static void apply(ServerPlayer player, int count) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(SLOWED);
            if (count > 0) speed.addTransientModifier(new AttributeModifier(SLOWED, -SLOW * count, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        player.setGlowingTag(count > 0);
    }

    /** {@code count} charges, scattered out of {@code at}, for anyone to pick up. */
    public static void drop(ServerLevel level, Vec3 at, int count) {
        for (int i = 0; i < count; i++) {
            ChargeMote mote = new ChargeMote(ModEntities.CHARGE_MOTE.get(), level);
            mote.setPos(at.x, at.y + 0.5, at.z);
            double angle = level.getRandom().nextDouble() * Math.PI * 2;
            mote.setDeltaMovement(Math.cos(angle) * 0.18, 0.3, Math.sin(angle) * 0.18);
            level.addFreshEntity(mote);
        }
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.0F, 1.4F);
    }

    /** Burns out what has been held too long. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        List<Long> held = held(player);
        if (held.isEmpty()) {
            if (player.hasGlowingTag() && player.tickCount % 20 == 0) player.setGlowingTag(false);
            return;
        }
        long now = player.level().getGameTime();
        if (held.get(0) + LIFE > now) return;
        List<Long> left = new ArrayList<>();
        int burnt = 0;
        for (long t : held) {
            if (t + LIFE <= now) burnt++;
            else left.add(t);
        }
        set(player, left);
        ServerLevel level = player.level();
        level.sendParticles(ParticleTypes.WITCH, player.getX(), player.getY(1.0), player.getZ(), 12 * burnt, 0.4, 0.5, 0.4, 0.05);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 1.6F);
        player.hurtServer(level, level.damageSources().magic(), BURN * burnt);
    }
}
