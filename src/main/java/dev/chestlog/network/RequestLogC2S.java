package dev.chestlog.network;

import dev.chestlog.ChestLogMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client -> Server: "Gib mir das Protokoll der Truhe, die ich gerade offen habe." */
public record RequestLogC2S() implements CustomPacketPayload {
    public static final Type<RequestLogC2S> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(ChestLogMod.MOD_ID, "request_log"));
    public static final StreamCodec<FriendlyByteBuf, RequestLogC2S> STREAM_CODEC =
            StreamCodec.of((buf, msg) -> {}, buf -> new RequestLogC2S());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
