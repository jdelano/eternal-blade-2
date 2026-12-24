package dev.eternalblade2.armor;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModComponents;
import dev.eternalblade2.registry.ModSounds;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.level.ExplosionKnockbackEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The Eternal Armor's energy shield (DESIGN.md, "The Eternal Armor"). Its charge is FE kept on the chestplate
 * ({@link ModComponents#SHIELD}). In The Eternal Blade only the Dynamo Heart filled it, from the wearer's Uplink
 * reserve, at most {@link #RECHARGE_POINTS} points a second, however much power there was; here nothing fills it yet
 * (DESIGN.md, "The empty start"). A full shield is {@link #POINTS} points of damage, {@link #FE_PER_POINT} FE a point (drafts, to be tuned in
 * play).
 *
 * <p>A player in the full set takes every hit on the shield first, in every dimension: each point of damage a hit
 * does, before armor, costs a point of shield, and only what the shield can't cover reaches the armor. Nothing gets
 * past it while it holds: blows, arrows, blasts and fire, and what goes through armor too (falls, drowning, poison,
 * wither, the void, Entropy's weapons and the Verdict).
 *
 * <p>A hit it soaks whole doesn't move its wearer or shake their view (John's call, as a charged MekaSuit's doesn't): no
 * flinch, no red flash, no knockback, no blast's push. The hit still counts as one, though, where a MekaSuit cancels it,
 * since Entropy's attacks and the arcs' paralysis go by whether they landed: so {@code
 * mixin.entity.LivingEntityShieldMixin} leaves out what a hit does to its victim, and this class stops the pushes that
 * come after it. What Entropy throws or drags on purpose, it still does ({@link #thrown}). The hit that empties the
 * shield, whose rest gets through, is felt in full.
 *
 * <p>Suffocating off Earth ({@code stellaris:oxygen_deprivation}) is the one thing it doesn't take: the air runs out
 * inside the suit, not outside it. The suit breathes through its Space Modules ({@link SpaceModule}), like any MekaSuit.
 *
 * <p>It soaks the hit at the armor step of the damage, so the moment's grace after a hit works as usual: a second hit
 * inside it costs the shield only what it does beyond the first, as it would cost health.
 */
@EventBusSubscriber(modid = EternalBlade2.MODID)
public final class EternalShield {
    public static final int POINTS = 1_000;
    public static final long FE_PER_POINT = 5_000_000L;
    /** A full shield: five billion FE. */
    public static final long CAPACITY = POINTS * FE_PER_POINT;
    /**
     * The most the shield recharges a second, in points, whatever feeds it (John's call in The Eternal Blade): 25, so
     * it runs down while its wearer trades blows (Entropy's slam alone was 200 every few seconds) and builds back once
     * they get clear. Without a limit, a creative power source refills it faster than anything could empty it.
     */
    public static final int RECHARGE_POINTS = 25;
    /** {@link #RECHARGE_POINTS} a second, in FE a tick: 6.25 million. */
    public static final long RECHARGE_PER_TICK = RECHARGE_POINTS * FE_PER_POINT / 20;
    /** The pale blue of the shield, its bar and its sparks: Ada's color. */
    public static final int COLOR = 0x8FD8FF;
    /** The pitch of a hit on a full shield, and on one about to go. */
    private static final float FULL_PITCH = 1.2F, EMPTY_PITCH = 0.6F;
    private static final DustParticleOptions SPARK = new DustParticleOptions(COLOR, 1.2F);
    /** How each player hit this tick stands; forgotten when the tick ends. */
    private static final Map<ServerPlayer, Stance> STANCES = new HashMap<>();

    private static final class Stance {
        /** The shield took all of the latest hit. */
        private boolean soaked;
        /** The shield took all of the latest hit that did any damage, so nothing pushes its wearer this tick. */
        private boolean steady;
        /** Entropy has hold of them, or is throwing them: this tick's pushes go through. */
        private boolean thrown;
    }

    private EternalShield() {}

    /** The Eternal Chestplate, which carries the shield's charge. */
    public static boolean isChestplate(ItemStack stack) {
        var chest = dev.eternalblade2.registry.ModItems.ETERNAL_ARMOR.get(EquipmentSlot.CHEST);
        return chest != null && chest.isBound() && stack.is(chest.get());
    }

    /** The FE in a chestplate's shield. */
    public static long charge(ItemStack chest) {
        return Math.max(0, Math.min(CAPACITY, chest.getOrDefault(ModComponents.SHIELD.get(), 0L)));
    }

    public static void setCharge(ItemStack chest, long fe) {
        long value = Math.max(0, Math.min(CAPACITY, fe));
        if (value != charge(chest)) chest.set(ModComponents.SHIELD.get(), value);
    }

    /** The shield's points left: a point for each {@link #FE_PER_POINT}. */
    public static float points(ItemStack chest) {
        return charge(chest) / (float) FE_PER_POINT;
    }

    /** Whether the shield stands between this player and harm: in the full set, in any dimension. */
    public static boolean guards(Player player) {
        return EternalArmor.wearsFullSet(player);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !guards(player)) return;
        Stance before = STANCES.get(player);
        if (before != null) before.soaked = false;
        if (charge(player.getItemBySlot(EquipmentSlot.CHEST)) <= 0) return;
        // The armor step, which every hit passes through (a hit that goes through armor has no armor share): the damage
        // arriving there is what's left after the moment's grace, before armor.
        event.getContainer().addModifier(DamageContainer.Reduction.ARMOR, (container, armorReduction) -> {
            float incoming = container.getNewDamage();
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            long fe = charge(chest);
            if (incoming <= 0 || fe <= 0 || !isChestplate(chest)) return armorReduction;
            float absorbed = Math.min(incoming, fe / (float) FE_PER_POINT);
            long left = Math.max(0, fe - (long) Math.ceil(absorbed * (double) FE_PER_POINT));
            setCharge(chest, left);
            soaked(player, absorbed, left);
            float past = incoming - absorbed;
            Stance stance = STANCES.computeIfAbsent(player, p -> new Stance());
            stance.soaked = stance.steady = past <= 0;
            // The armor takes its usual share of what got past.
            return absorbed + past * (armorReduction / incoming);
        });
    }

    /** Whether the hit this entity is taking went wholly into its shield, so it shows none of it (LivingEntityShieldMixin). */
    public static boolean soaked(Entity entity) {
        return entity instanceof ServerPlayer player && STANCES.get(player) instanceof Stance stance && stance.soaked;
    }

    /** For Entropy, before it throws or drags a victim: the shield doesn't stop this tick's pushes on them. */
    public static void thrown(LivingEntity victim) {
        if (victim instanceof ServerPlayer player) STANCES.computeIfAbsent(player, p -> new Stance()).thrown = true;
    }

    private static boolean steady(Entity entity) {
        return entity instanceof ServerPlayer player && STANCES.get(player) instanceof Stance stance && stance.steady && !stance.thrown;
    }

    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        if (steady(event.getEntity())) event.setCanceled(true);
    }

    /** A blast pushes everyone it reaches just after it hurts them. */
    @SubscribeEvent
    public static void onExplosionKnockback(ExplosionKnockbackEvent event) {
        if (steady(event.getAffectedEntity())) event.setKnockbackVelocity(Vec3.ZERO);
    }

    /**
     * Some mobs push a player themselves once they've hit (a hoglin's toss), and mark them to be told of it on the next
     * tick. A steady player isn't told, so they don't move: a player's own game moves them, not the server.
     */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (STANCES.isEmpty()) return;
        for (ServerPlayer player : STANCES.keySet()) {
            if (steady(player)) player.hurtMarked = false;
        }
        STANCES.clear();
    }

    /** Sparks and the shield's own sound where it took a hit; if that emptied it, it goes down with a crack. */
    private static void soaked(ServerPlayer player, float absorbed, long left) {
        ServerLevel level = player.level();
        double x = player.getX(), y = player.getY() + player.getBbHeight() / 2, z = player.getZ();
        int sparks = Math.min(40, 6 + (int) (absorbed / 10));
        level.sendParticles(SPARK, x, y, z, sparks, 0.45, 0.6, 0.45, 0.02);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, sparks / 2, 0.4, 0.6, 0.4, 0.1);
        // Louder the harder the hit was, from a burn's tick (a point) to Entropy's slam (200). Its pitch is only ever the
        // charge left, so it warns by ear: it falls an octave from a full shield to an empty one (John's call).
        float volume = 0.4F + 0.6F * (float) Math.sqrt(Math.min(1.0F, absorbed / 100.0F));
        float pitch = FULL_PITCH - (FULL_PITCH - EMPTY_PITCH) * (1.0F - left / (float) CAPACITY);
        level.playSound(null, x, y, z, ModSounds.SHIELD_HIT.get(), SoundSource.PLAYERS, volume, pitch);
        if (left == 0) {
            level.playSound(null, x, y, z, SoundEvents.SHIELD_BREAK.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
            level.playSound(null, x, y, z, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.6F);
            player.sendOverlayMessage(Component.translatable("message.eternalblade2.shield.down"));
        }
    }
}
