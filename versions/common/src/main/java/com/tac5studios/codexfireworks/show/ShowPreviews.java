package com.tac5studios.codexfireworks.show;

import com.tac5studios.codexfireworks.config.Feature;
import com.tac5studios.codexfireworks.config.Features;
import com.tac5studios.codexfireworks.config.Limits;
import com.tac5studios.codexfireworks.launcher.LauncherBlockEntity;
import com.tac5studios.codexfireworks.network.ShowPreviewPayload;
import com.tac5studios.codexfireworks.shell.MysteryRocket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Works out what a show would fire and when, and sends it to one player, whose game plays it.
 * No rocket is used and nobody else sees it. Every slot counts as never running out, and an empty slot
 * uses the rocket it remembers, so a show can be tried before the launchers are stocked.
 */
public final class ShowPreviews {

    private static final int MAX_ROCKETS = 256, MAX_SHOTS = 8192;

    private ShowPreviews() {}

    /** Returns a messages.toml key when there's nothing to preview, or null. */
    public static String start(ServerPlayer player, ServerLevel level, ShowControllerBlockEntity be) {
        if (!Features.on(Feature.SHOW_PREVIEW)) return "show.preview_off";
        if (be.show().cues().isEmpty()) return "show.no_cues";

        List<ShowPreviewPayload.Pad> pads = new ArrayList<>();
        List<LauncherBlockEntity> launchers = new ArrayList<>();
        for (BlockPos p : be.launchers()) {
            LauncherBlockEntity l = level.isLoaded(p) && level.getBlockEntity(p) instanceof LauncherBlockEntity found ? found : null;
            launchers.add(l);
            pads.add(l == null ? new ShowPreviewPayload.Pad(p, 0, 0, 0) : new ShowPreviewPayload.Pad(p,
                    l.setting(LauncherBlockEntity.YAW), l.setting(LauncherBlockEntity.ANGLE), l.setting(LauncherBlockEntity.SPREAD)));
        }

        int[] next = new int[launchers.size()];
        int[] ready = new int[launchers.size()]; // the first tick each launcher can fire again
        for (int i = 0; i < next.length; i++) next[i] = launchers.get(i) == null ? 0 : launchers.get(i).nextSlot();

        List<ItemStack> rockets = new ArrayList<>();
        List<ShowPreviewPayload.Shot> shots = new ArrayList<>();
        List<ShowPreviewPayload.Song> songs = new ArrayList<>();
        for (Cue c : be.show().cues()) {
            if (c.isMusic()) {
                if (Features.on(Feature.SHOW_MUSIC)) songs.add(new ShowPreviewPayload.Song(c.time(), c.music()));
                continue;
            }
            int from = c.launcher() == 0 ? 0 : c.launcher() - 1, to = c.launcher() == 0 ? launchers.size() : c.launcher();
            for (int i = from; i < Math.min(to, launchers.size()); i++) {
                LauncherBlockEntity l = launchers.get(i);
                if (l == null || !Features.on(Feature.LAUNCHERS) || shots.size() >= MAX_SHOTS) continue;
                int slot = l.plannedSlot(c.slot() - 1, next[i]);
                if (slot < 0) continue;
                if (slot != c.slot() - 1) next[i] = (slot + 1) % LauncherBlockEntity.SLOTS;
                int rocket = index(rockets, MysteryRocket.preview(l.plannedRocket(slot), level.getRandom()));
                if (rocket < 0) continue;
                int at = Math.max(c.time(), ready[i]);
                ready[i] = at + Limits.MIN_INTERVAL.get();
                shots.add(new ShowPreviewPayload.Shot(at, i, rocket));
            }
        }
        if (shots.isEmpty() && songs.isEmpty()) return "show.nothing_to_preview";
        PacketDistributor.sendToPlayer(player, new ShowPreviewPayload(be.getBlockPos(), pads, rockets, shots, songs, ShowMusic.volume()));
        return null;
    }

    /** Each different rocket is sent once. */
    private static int index(List<ItemStack> rockets, ItemStack rocket) {
        for (int i = 0; i < rockets.size(); i++) if (ItemStack.isSameItemSameComponents(rockets.get(i), rocket)) return i;
        if (rockets.size() >= MAX_ROCKETS) return -1;
        rockets.add(rocket);
        return rockets.size() - 1;
    }
}
