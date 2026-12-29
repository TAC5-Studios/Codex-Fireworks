package com.tac5studios.codexfireworks.client;

import com.tac5studios.codexfireworks.show.Cue;
import com.tac5studios.codexfireworks.show.ShowMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.Map;

/** The songs playing from Show Controllers (under the Jukebox/Note Blocks volume slider). */
public final class ShowSounds {

    private static final Map<BlockPos, SoundInstance> PLAYING = new HashMap<>();

    private ShowSounds() {}

    /** Start a song at this controller in place of the one playing there, or end it when music is "stop". */
    public static void play(BlockPos pos, String music, float volume) {
        stop(pos);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || music.equals(Cue.STOP_MUSIC)) return;
        ShowMusic.find(mc.level.registryAccess(), music).ifPresent(song -> {
            SoundInstance sound = new SimpleSoundInstance(song.value().soundEvent().value(), SoundSource.RECORDS, volume, 1f,
                    SoundInstance.createUnseededRandom(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            PLAYING.put(pos, sound);
            mc.getSoundManager().play(sound);
        });
    }

    public static void stop(BlockPos pos) {
        SoundInstance sound = PLAYING.remove(pos);
        if (sound != null) Minecraft.getInstance().getSoundManager().stop(sound);
    }

    /** When leaving the world or changing dimension. */
    public static void clear() {
        for (SoundInstance s : PLAYING.values()) Minecraft.getInstance().getSoundManager().stop(s);
        PLAYING.clear();
    }
}
