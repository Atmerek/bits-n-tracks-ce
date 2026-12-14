package dev.qwxon.bitsntracks.interaction;

import dev.qwxon.bitsntracks.BitsNTracks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BntControllerSliderPayload(BlockPos pos, int channel, int setting) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BntControllerSliderPayload> TYPE =
        new CustomPacketPayload.Type<>(BitsNTracks.asResource("controller_slider"));

    public static final StreamCodec<FriendlyByteBuf, BntControllerSliderPayload> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, BntControllerSliderPayload::pos,
        ByteBufCodecs.VAR_INT, BntControllerSliderPayload::channel,
        ByteBufCodecs.VAR_INT, BntControllerSliderPayload::setting,
        BntControllerSliderPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
