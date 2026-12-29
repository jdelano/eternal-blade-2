package dev.eternalblade2.registry;

import dev.eternalblade2.EternalBlade2;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The companion mod's sounds; assets/eternalblade2/sounds.json says which files each plays. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, EternalBlade2.MODID);

    /** A hit on the Eternal Armor's shield (sounds/shield_hit1 to 4.ogg). See armor.EternalShield. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SHIELD_HIT = SOUNDS.register("shield.hit",
            () -> SoundEvent.createVariableRangeEvent(EternalBlade2.id("shield.hit")));

    /** "The Final Homecoming", the first pack's ending song, under the ending (client/EndingScreen; sounds/music/ending.ogg). */
    public static final DeferredHolder<SoundEvent, SoundEvent> ENDING = SOUNDS.register("music.ending",
            () -> SoundEvent.createVariableRangeEvent(EternalBlade2.id("music.ending")));

    private ModSounds() {}
}
