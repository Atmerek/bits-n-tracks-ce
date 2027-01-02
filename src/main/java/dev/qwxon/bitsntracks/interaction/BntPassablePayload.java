package dev.qwxon.bitsntracks.interaction;

import dev.qwxon.bitsntracks.BitsNTracks;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BntPassablePayload(Set<UUID> subLevels) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BntPassablePayload> TYPE =
        new CustomPacketPayload.Type<>(BitsNTracks.asResource("passable"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BntPassablePayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.collection(HashSet::new, UUIDUtil.STREAM_CODEC), payload -> new HashSet<>(payload.subLevels()),
        BntPassablePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
