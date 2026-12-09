package com.TNTStudios.reelandpull.network;

import com.TNTStudios.reelandpull.Reelandpull;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record FishingStatePayload(int bobberEntityId, float barPosition, float fishPosition,
                                  float progress, int ticksRemaining, int outcome) implements CustomPacketPayload {
    // A positive outcome is the number of items delivered.
    public static final int PLAYING = 0;
    public static final int TIMEOUT = -1;
    public static final int LINE_LOST = -2;
    public static final int UPDATE_INTERVAL = 2;

    public static final Type<FishingStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Reelandpull.MODID, "fishing_state"));

    public static final StreamCodec<FriendlyByteBuf, FishingStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FishingStatePayload::bobberEntityId,
            ByteBufCodecs.FLOAT, FishingStatePayload::barPosition,
            ByteBufCodecs.FLOAT, FishingStatePayload::fishPosition,
            ByteBufCodecs.FLOAT, FishingStatePayload::progress,
            ByteBufCodecs.VAR_INT, FishingStatePayload::ticksRemaining,
            ByteBufCodecs.VAR_INT, FishingStatePayload::outcome,
            FishingStatePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
