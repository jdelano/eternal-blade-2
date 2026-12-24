package dev.eternalblade2.relic;

import dev.eternalblade2.registry.ModAttachments;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The Relic perks that work through game events rather than a worn item's tick. */
public final class RelicEvents {
    /** The Last Breath Locket saves its wearer at most once in this many ticks (10 minutes). */
    public static final int LOCKET_COOLDOWN = 10 * 60 * 20;
    /** How long the Locket's full row of Absorption hearts and its Resistance IV last after it saves someone (5 seconds). */
    public static final int LOCKET_GUARD = 5 * 20;
    /** The tag Storms puts on the lightning bolts its storms throw. */
    private static final String STORM_LIGHTNING = "storms.storm_lightning";
    /** How much slower Minecraft mines off the ground ({@code Player.getDestroySpeed}). */
    private static final float AIRBORNE_PENALTY = 5.0F;

    private RelicEvents() {}

    public static void register(IEventBus bus) {
        bus.addListener(RelicEvents::onIncomingDamage);
        bus.addListener(RelicEvents::onEffectApplicable);
        bus.addListener(RelicEvents::onBreathe);
        bus.addListener(RelicEvents::onDeath);
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> showLocketCooldown(event.getEntity()));
        bus.addListener((PlayerEvent.PlayerRespawnEvent event) -> showLocketCooldown(event.getEntity()));
        bus.addListener(RelicEvents::onChangedDimension);
        bus.addListener(RelicEvents::onGameEvent);
        bus.addListener(RelicEvents::onStruckByLightning);
        bus.addListener(RelicEvents::onBreakSpeed);
    }

    /** Damage types in a worn Relic's {@code relic_immune} tag do nothing. */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        for (Relic relic : Relic.values()) {
            if (event.getSource().is(relic.immuneTo()) && Relics.isWearing(event.getEntity(), relic)) {
                event.setCanceled(true);
                return;
            }
        }
    }

    /** Effects in a worn Relic's {@code relic_blocks} tag can't be applied. */
    private static void onEffectApplicable(MobEffectEvent.Applicable event) {
        var effect = event.getEffectInstance().getEffect();
        for (Relic relic : Relic.values()) {
            if (effect.is(relic.blocks()) && Relics.isWearing(event.getEntity(), relic)) {
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
                return;
            }
        }
    }

    /** The Astrolabe breathes water. */
    private static void onBreathe(LivingBreatheEvent event) {
        if (event.canBreathe()) return;
        LivingEntity entity = event.getEntity();
        if (entity.isEyeInFluid(FluidTags.WATER) && Relics.isWearing(entity, Relic.TIDEWALKERS_ASTROLABE)) {
            event.setCanBreathe(true);
        }
    }

    /**
     * The Last Breath Locket: once every 10 minutes, a killing blow leaves its wearer on one heart instead, brought back
     * as a Totem of Undying does it, and more ({@link #revive}). Entropy's Verdict is the blow it was made for, but it
     * counts like any other (John's call): if the Locket has just saved its wearer from something else, the Verdict
     * kills them, so a team holds off the last tenth of Entropy's body until everyone's is ready.
     */
    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // Like a Totem of Undying, it can't save anyone from /kill or the void.
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (!Relics.isWearing(player, Relic.LAST_BREATH_LOCKET)) return;
        if (locketLeft(player) > 0) return;

        event.setCanceled(true);
        revive(player);
        player.setData(ModAttachments.LOCKET_READY, player.level().getGameTime() + LOCKET_COOLDOWN);
        showLocketCooldown(player);
        player.sendOverlayMessage(Component.translatable("message.eternalblade2.locket_saved"));
    }

    /**
     * Ticks until {@code player}'s Locket (or Crown) can save them again; 0 if it can now. It runs on through death,
     * logging out and other dimensions, and a player's own game knows it too, for the timer on their screen.
     */
    public static int locketLeft(Player player) {
        long left = player.getExistingData(ModAttachments.LOCKET_READY).orElse(0L) - player.level().getGameTime();
        // More than a whole cooldown can only come from a world whose clock was set back.
        return left <= 0 || left > LOCKET_COOLDOWN ? 0 : (int) left;
    }

    /**
     * A player's game starts its player over in another dimension, so it has to be told the Locket's timer again. The
     * game's own teleport does that, but Corail Tombstone's (a grave's key) does without it, and the Locket looked ready
     * to someone back at their grave when it wasn't.
     */
    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        event.getEntity().syncData(ModAttachments.LOCKET_READY);
        showLocketCooldown(event.getEntity());
    }

    /** The cooldown sweep over the Locket's icon, which the game forgets when a player dies, logs out or changes dimension. */
    private static void showLocketCooldown(Player player) {
        int left = locketLeft(player);
        if (left > 0) player.getCooldowns().addCooldown(new ItemStack(Relic.LAST_BREATH_LOCKET.item()), left);
    }

    /**
     * Back from a killing blow, as a Totem of Undying brings you back, so it's plain you were hit hard but the next
     * blow won't finish you: one heart, the harmful effects gone (the good ones stay), Regeneration II for 45 seconds
     * and Fire Resistance for 40, as the Totem gives; and, for the first {@link #LOCKET_GUARD} ticks, a full row of
     * Absorption hearts (Absorption V) and Resistance IV. The Locket (or the Crown) flashes up on screen.
     */
    private static void revive(ServerPlayer player) {
        player.setHealth(2.0F);
        for (MobEffectInstance effect : List.copyOf(player.getActiveEffects())) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) player.removeEffect(effect.getEffect());
        }
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 45 * 20, 1));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40 * 20, 0));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, LOCKET_GUARD, 4));
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, LOCKET_GUARD, 3));
        player.level().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.level().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 60, 0.4, 0.8, 0.4, 0.4);
        boolean crown = !Relics.inCurioSlot(player, Relic.LAST_BREATH_LOCKET);
        PacketDistributor.sendToPlayer(player, new RelicNet.LocketSaved(crown));
    }

    /**
     * The Skyward Gyroscope: its wearer mines as fast off the ground (flying, jumping, falling, floating) as on it.
     * Minecraft otherwise mines at a fifth of the speed, which would make building and mining in flight a chore. This
     * runs on both sides, as the speed has to agree between them.
     */
    private static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (!player.onGround() && Relics.isWearing(player, Relic.SKYWARD_GYROSCOPE)) {
            event.setNewSpeed(event.getNewSpeed() * AIRBORNE_PENALTY);
        }
    }

    /**
     * The Stormeye Anchor: a storm's lightning can't strike its wearer at all. Its damage is already in the Anchor's
     * {@code relic_immune} tag, but a strike also sets its target alight; cancelling it stops both. Storms marks its
     * own bolts with this tag (Storms 1.11.0); a Weather Controller's, a trident's or a summoned bolt still strikes.
     */
    private static void onStruckByLightning(EntityStruckByLightningEvent event) {
        if (event.getLightning().entityTags().contains(STORM_LIGHTNING) && event.getEntity() instanceof LivingEntity entity
                && Relics.isWearing(entity, Relic.STORMEYE_ANCHOR)) {
            event.setCanceled(true);
        }
    }

    /** The Lumen Lens: sculk can't hear its wearer, because the vibrations they make never happen. */
    private static void onGameEvent(VanillaGameEvent event) {
        if (event.getCause() instanceof LivingEntity entity && Relics.isWearing(entity, Relic.LUMEN_LENS)) {
            event.setCanceled(true);
        }
    }
}
