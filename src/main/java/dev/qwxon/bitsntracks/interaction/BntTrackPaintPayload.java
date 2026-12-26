package dev.qwxon.bitsntracks.interaction;

import dev.qwxon.bitsntracks.BitsNTracks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BntTrackPaintPayload(BlockPos controllerPos) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BntTrackPaintPayload> TYPE =
        new CustomPacketPayload.Type<>(BitsNTracks.asResource("track_paint"));

    public static final StreamCodec<FriendlyByteBuf, BntTrackPaintPayload> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, BntTrackPaintPayload::controllerPos,
        BntTrackPaintPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
