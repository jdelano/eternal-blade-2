package dev.eternalblade2.construct;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jspecify.annotations.Nullable;

/**
 * Paralysis, from the Resonator's arc: while it lasts nothing moves, jumps, flies, attacks, mines or uses an item.
 *
 * <p>Its modifiers take away walking, jumping and flying speed. A player's own movement is worked out by their game,
 * so {@code client.entropy.ParalysisClient} also drops their movement keys and their attack and use clicks; this
 * class refuses on the server what a player's attacks, clicks and mining would do anyway.
 */
public class Paralysis extends MobEffect {
    public Paralysis() {
        super(MobEffectCategory.HARMFUL, 0x7E6BFF, ParticleTypes.ELECTRIC_SPARK);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, EternalBlade2.id("paralysis"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.FLYING_SPEED, EternalBlade2.id("paralysis"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, EternalBlade2.id("paralysis"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    public static boolean isParalyzed(Entity entity) {
        return entity instanceof LivingEntity living && living.hasEffect(ModEffects.PARALYSIS);
    }

    @EventBusSubscriber(modid = EternalBlade2.MODID)
    public static final class Events {
        /**
         * Ticks after a paralysis ends before another can take hold, and while one lasts, another arc doesn't stretch
         * it: arcs from several constructs (the Resonators' and the Blazes') can't chain it.
         */
        public static final int GRACE = 40;
        private static final String GRACE_UNTIL = "eternalblade2:paralysis_grace";

        private Events() {}

        @SubscribeEvent
        public static void onApplicable(MobEffectEvent.Applicable event) {
            if (!event.getEffectInstance().is(ModEffects.PARALYSIS)) return;
            LivingEntity entity = event.getEntity();
            if (entity.hasEffect(ModEffects.PARALYSIS) || entity.level().getGameTime() < entity.getPersistentData().getLongOr(GRACE_UNTIL, 0L)) {
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            }
        }

        @SubscribeEvent
        public static void onExpired(MobEffectEvent.Expired event) {
            graceAfter(event.getEntity(), event.getEffectInstance());
        }

        @SubscribeEvent
        public static void onRemoved(MobEffectEvent.Remove event) {
            graceAfter(event.getEntity(), event.getEffectInstance());
        }

        private static void graceAfter(LivingEntity entity, @Nullable MobEffectInstance effect) {
            if (effect != null && effect.is(ModEffects.PARALYSIS)) {
                entity.getPersistentData().putLong(GRACE_UNTIL, entity.level().getGameTime() + GRACE);
            }
        }

        /** A paralyzed creature's blows land on nothing; its arrows and bolts already in flight still fly. */
        @SubscribeEvent
        public static void onIncomingDamage(LivingIncomingDamageEvent event) {
            Entity attacker = event.getSource().getDirectEntity();
            if (attacker == event.getSource().getEntity() && isParalyzed(attacker)) event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onAttack(AttackEntityEvent event) {
            if (isParalyzed(event.getEntity())) event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
            if (isParalyzed(event.getEntity())) event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
            if (isParalyzed(event.getEntity())) event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onHitBlock(PlayerInteractEvent.LeftClickBlock event) {
            if (isParalyzed(event.getEntity())) event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
            if (isParalyzed(event.getEntity())) event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onUseEntityAt(PlayerInteractEvent.EntityInteractSpecific event) {
            if (isParalyzed(event.getEntity())) event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
            if (isParalyzed(event.getEntity())) event.setCanceled(true);
        }
    }
}
