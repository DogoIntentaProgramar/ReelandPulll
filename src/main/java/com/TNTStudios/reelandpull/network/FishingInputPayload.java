package com.TNTStudios.reelandpull.network;

import com.TNTStudios.reelandpull.Reelandpull;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record FishingInputPayload(int bobberEntityId, int action) implements CustomPacketPayload {
    public static final int RELEASE = 0;
    public static final int HOLD = 1;
    public static final int CANCEL = 2;

    public static final Type<FishingInputPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Reelandpull.MODID, "fishing_input"));

    public static final StreamCodec<FriendlyByteBuf, FishingInputPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FishingInputPayload::bobberEntityId,
            ByteBufCodecs.VAR_INT, FishingInputPayload::action,
            FishingInputPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
