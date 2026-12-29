package com.tac5studios.codexfireworks.network;

import com.tac5studios.codexfireworks.CodexFireworks;
import com.tac5studios.codexfireworks.show.Cue;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.NotNull;

/**
 * Server -> player: start a song at a Show Controller, or end the one that's playing there.
 *
 * @param music  a jukebox song id, or "stop"
 * @param volume above 1 only makes it carry further
 */
public record ShowMusicPayload(BlockPos pos, String music, float volume) implements CustomPacketPayload {

    public static final Type<ShowMusicPayload> TYPE = new Type<>(CodexFireworks.id("show_music"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShowMusicPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ShowMusicPayload::pos,
            ByteBufCodecs.stringUtf8(Cue.MAX_SONG), ShowMusicPayload::music,
            ByteBufCodecs.FLOAT, ShowMusicPayload::volume,
            ShowMusicPayload::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
