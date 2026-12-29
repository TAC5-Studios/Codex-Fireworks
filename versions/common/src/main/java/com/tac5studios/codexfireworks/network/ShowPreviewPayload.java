package com.tac5studios.codexfireworks.network;

import com.tac5studios.codexfireworks.CodexFireworks;
import com.tac5studios.codexfireworks.show.Cue;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Server -> player: play a preview of a show on this player's screen.
 *
 * @param pos     the Show Controller (songs play from here)
 * @param pads    the linked launchers with their settings
 * @param rockets every different rocket in the show, once
 * @param shots   sorted by time for each launcher
 * @param songs   the music cues, sorted by time
 * @param volume  how far the songs carry
 */
public record ShowPreviewPayload(BlockPos pos, List<Pad> pads, List<ItemStack> rockets, List<Shot> shots, List<Song> songs, float volume)
        implements CustomPacketPayload {

    public record Pad(BlockPos pos, int yaw, int angle, int spread) {
        static final StreamCodec<ByteBuf, Pad> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Pad::pos,
                ByteBufCodecs.VAR_INT, Pad::yaw,
                ByteBufCodecs.VAR_INT, Pad::angle,
                ByteBufCodecs.VAR_INT, Pad::spread,
                Pad::new);
    }

    /** At this tick, this pad fires this rocket (both are places in the lists above). */
    public record Shot(int time, int pad, int rocket) {
        static final StreamCodec<ByteBuf, Shot> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Shot::time,
                ByteBufCodecs.VAR_INT, Shot::pad,
                ByteBufCodecs.VAR_INT, Shot::rocket,
                Shot::new);
    }

    public record Song(int time, String music) {
        static final StreamCodec<ByteBuf, Song> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Song::time,
                ByteBufCodecs.stringUtf8(Cue.MAX_SONG), Song::music,
                Song::new);
    }

    public static final Type<ShowPreviewPayload> TYPE = new Type<>(CodexFireworks.id("show_preview"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShowPreviewPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ShowPreviewPayload::pos,
            Pad.CODEC.apply(ByteBufCodecs.list()), ShowPreviewPayload::pads,
            ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()), ShowPreviewPayload::rockets,
            Shot.CODEC.apply(ByteBufCodecs.list()), ShowPreviewPayload::shots,
            Song.CODEC.apply(ByteBufCodecs.list()), ShowPreviewPayload::songs,
            ByteBufCodecs.FLOAT, ShowPreviewPayload::volume,
            ShowPreviewPayload::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
