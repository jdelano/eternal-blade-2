package dev.eternalblade2.fold;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModEffects;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.relic.Relics;
import dev.eternalblade2.story.Ada;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Static Sea (DESIGN.md, "The Fold, unfolded"): a sunken sea of dead-still water, its waves frozen mid-break
 * ({@link StillWaveFeature}), drowned Meridian towers on its floor ({@link DrownedTowerFeature}). Its danger is the water
 * itself. Anyone in it without the Tidewalker's Astrolabe is held by {@link StillwaterEffect}, which sinks them, for as
 * long as they're in it; the first time, Ada warns them off. A Tideskate's rider sits above it, out of its hold. The
 * still water won't bear a boat: one that floats on it breaks up and throws its riders in.
 */
public final class StaticSea {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, EternalBlade2.id("static_sea"));
    private static final int EFFECT_TICKS = 60;

    private StaticSea() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(StaticSea::onPlayerTick);
        gameBus.addListener(StaticSea::onEntityTick);
    }

    /** Every tick, so the hold comes off the moment they leave the water and they can climb out. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        boolean held = !player.isCreative() && !player.isSpectator() && player.isInWater()
                && player.level().getBiome(player.blockPosition()).is(BIOME) && !Relics.isWearing(player, Relic.TIDEWALKERS_ASTROLABE)
                && !(player.getVehicle() instanceof dev.eternalblade2.animal.Tideskate);
        MobEffectInstance current = player.getEffect(ModEffects.STILLWATER);
        if (!held) {
            if (current != null) player.removeEffect(ModEffects.STILLWATER);
            return;
        }
        if (current != null && current.getDuration() > 20) return;
        player.addEffect(new MobEffectInstance(ModEffects.STILLWATER, EFFECT_TICKS, 0, false, true, true));
        if (current != null) return;
        player.sendOverlayMessage(Component.translatable("message.eternalblade2.stillwater"));
        int hints = player.getData(ModAttachments.ADA_HINTS);
        if ((hints & Ada.HINT_STILLWATER) == 0) {
            player.setData(ModAttachments.ADA_HINTS, hints | Ada.HINT_STILLWATER);
            boolean clear = FortressSites.get(player.level().getServer()).relayLit();
            Ada.say(player, clear ? "ada.eternalblade2.stillwater" : "ada.eternalblade2.fragment.stillwater", !clear);
        }
    }

    /** A boat on the still water breaks up, twice a second's check, and its riders go in. */
    private static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractBoat boat) || !(boat.level() instanceof ServerLevel level) || boat.tickCount % 10 != 0) return;
        if (!level.getFluidState(boat.blockPosition()).is(FluidTags.WATER) && !level.getFluidState(boat.blockPosition().below()).is(FluidTags.WATER)) return;
        if (!level.getBiome(boat.blockPosition()).is(BIOME)) return;
        for (Entity rider : boat.getPassengers()) {
            if (rider instanceof ServerPlayer player) player.sendOverlayMessage(Component.translatable("message.eternalblade2.boat_sinks"));
        }
        boat.ejectPassengers();
        level.playSound(null, boat.blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.NEUTRAL, 1.0F, 0.6F);
        boat.hurtServer(level, boat.damageSources().generic(), 1000.0F);
    }
}
