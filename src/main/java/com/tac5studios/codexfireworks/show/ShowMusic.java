package com.tac5studios.codexfireworks.show;

import com.tac5studios.codexfireworks.config.Feature;
import com.tac5studios.codexfireworks.config.Features;
import com.tac5studios.codexfireworks.config.Limits;
import com.tac5studios.codexfireworks.network.ShowMusicPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Music cues. A song plays from the Show Controller like a jukebox would, for every player in range,
 * and keeps going after the last cue until it ends or the show is stopped.
 */
public final class ShowMusic {

    /** Controllers with a song playing, and the game time it ends at. */
    private static final Map<GlobalPos, Long> PLAYING = new HashMap<>();

    private ShowMusic() {}

    /** The song with this id ("minecraft:cat"), when this server (or player) has it. */
    public static Optional<Holder.Reference<JukeboxSong>> find(HolderLookup.Provider registries, String id) {
        return registries.lookupOrThrow(Registries.JUKEBOX_SONG).listElements().filter(s -> id(s).equals(id)).findFirst();
    }

    public static String id(Holder.Reference<JukeboxSong> song) {
        return song.key().location().toString();
    }

    /** Ids of the songs on the music discs in this inventory. */
    public static Set<String> discs(HolderLookup.Provider registries, Inventory inventory) {
        Set<String> out = new LinkedHashSet<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            JukeboxSong.fromStack(registries, stack).flatMap(Holder::unwrapKey).ifPresent(k -> out.add(k.location().toString()));
        }
        return out;
    }

    /** Volume a song needs to be heard music_range blocks away (a sound of volume 1 carries 16 blocks). */
    public static float volume() {
        return Limits.MUSIC_RANGE.get() / 16f;
    }

    /** Start a song at this controller, or end the one that's playing. */
    static void play(ServerLevel level, BlockPos pos, String music) {
        GlobalPos key = GlobalPos.of(level.dimension(), pos);
        stop(key);
        if (music.equals(Cue.STOP_MUSIC) || !Features.on(Feature.SHOW_MUSIC)) return;
        find(level.registryAccess(), music).ifPresent(song -> {
            PLAYING.put(key, level.getGameTime() + (long) Math.ceil(song.value().lengthInSeconds() * 20));
            double reach = Limits.MUSIC_RANGE.get() + 64; // players a little further off hear it when they walk closer
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= reach * reach) {
                    PacketDistributor.sendToPlayer(p, new ShowMusicPayload(pos, music, volume()));
                }
            }
        });
    }

    /** Returns true when a song was playing. */
    static boolean stop(GlobalPos key) {
        Long end = PLAYING.remove(key);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        ServerLevel level = server == null ? null : server.getLevel(key.dimension());
        if (end == null || level == null || end <= level.getGameTime()) return false;
        for (ServerPlayer p : level.players()) PacketDistributor.sendToPlayer(p, new ShowMusicPayload(key.pos(), Cue.STOP_MUSIC, 0f));
        return true;
    }

    static boolean playing(ServerLevel level, GlobalPos key) {
        Long end = PLAYING.get(key);
        return end != null && end > level.getGameTime();
    }

    /** Once a second: forget songs that have ended, and end the ones whose controller is gone. */
    static void tick(MinecraftServer server) {
        if (PLAYING.isEmpty() || server.getTickCount() % 20 != 0) return;
        for (GlobalPos key : List.copyOf(PLAYING.keySet())) {
            ServerLevel level = server.getLevel(key.dimension());
            if (level == null || !playing(level, key)
                    || (level.isLoaded(key.pos()) && !(level.getBlockEntity(key.pos()) instanceof ShowControllerBlockEntity))) stop(key);
        }
    }

    static void clear() {
        PLAYING.clear();
    }
}
