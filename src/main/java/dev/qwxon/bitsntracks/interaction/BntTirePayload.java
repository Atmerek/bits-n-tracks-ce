package dev.qwxon.bitsntracks.interaction;

import dev.qwxon.bitsntracks.BitsNTracks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BntTirePayload(BlockPos pos, boolean offhand) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BntTirePayload> TYPE =
        new CustomPacketPayload.Type<>(BitsNTracks.asResource("tire"));

    public static final StreamCodec<FriendlyByteBuf, BntTirePayload> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, BntTirePayload::pos,
        ByteBufCodecs.BOOL, BntTirePayload::offhand,
        BntTirePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
