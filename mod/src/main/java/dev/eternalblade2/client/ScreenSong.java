package dev.eternalblade2.client;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * A song a screen plays from its start and keeps time to (ported from The Eternal Blade): the ending
 * ({@link EndingScreen}). The screen plays it itself rather than through the music manager, so it starts from the top
 * whatever was playing before, the screen can pace itself to the song's length, and it can tell when the song has ended.
 */
public final class ScreenSong {
    /** Each song's length in ticks, read once from its file. */
    private static final Map<Identifier, Integer> LENGTHS = new HashMap<>();

    private final SoundEvent sound;
    private final Screen screen;
    private @Nullable SoundInstance playing;

    public ScreenSong(SoundEvent sound, Screen screen) {
        this.sound = sound;
        this.screen = screen;
    }

    /** Starts it from the top, the first time only, stopping whatever music was on. */
    public void start() {
        if (playing != null) return;
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getMusicManager().stopPlaying();
        playing = SimpleSoundInstance.forMusic(sound);
        minecraft.getSoundManager().play(playing);
    }

    /** Still playing: false before it starts, once it has ended, and when the game can't play sound at all. */
    public boolean isPlaying() {
        return playing != null && Minecraft.getInstance().getSoundManager().isActive(playing);
    }

    /** Stops it: its screen is gone. */
    public void stop() {
        if (playing == null) return;
        Minecraft.getInstance().getSoundManager().stop(playing);
    }

    /** Its length in ticks, or 0 if its file can't be read. */
    public int ticks() {
        return LENGTHS.computeIfAbsent(sound.location(), id -> readTicks(Minecraft.getInstance(), id));
    }

    /** An Ogg Vorbis file's length: the last page's sample count over the sample rate in its first. */
    private static int readTicks(Minecraft minecraft, Identifier id) {
        WeighedSoundEvents event = minecraft.getSoundManager().getSoundEvent(id);
        if (event == null) return 0;
        try (InputStream in = minecraft.getResourceManager().open(event.getSound(RandomSource.create()).getPath())) {
            ByteBuffer ogg = ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
            int header = 27 + (ogg.get(26) & 0xFF);
            byte[] magic = new byte[7];
            ogg.get(header, magic);
            if (!new String(magic, 1, 6, StandardCharsets.US_ASCII).equals("vorbis")) return 0;
            int rate = ogg.getInt(header + 12);
            for (int i = ogg.limit() - 27; i >= 0 && rate > 0; i--) {
                if (ogg.get(i) == 'O' && ogg.get(i + 1) == 'g' && ogg.get(i + 2) == 'g' && ogg.get(i + 3) == 'S') {
                    return (int) (ogg.getLong(i + 6) * 20L / rate);
                }
            }
        } catch (Exception e) {
            // Unreadable: the screen keeps its own pace.
        }
        return 0;
    }
}
