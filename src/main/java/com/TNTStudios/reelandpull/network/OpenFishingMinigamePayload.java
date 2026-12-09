package com.TNTStudios.reelandpull.network;

import com.TNTStudios.reelandpull.Reelandpull;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenFishingMinigamePayload(int bobberEntityId) implements CustomPacketPayload {
    public static final Type<OpenFishingMinigamePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Reelandpull.MODID, "open_fishing_minigame"));

    public static final StreamCodec<ByteBuf, OpenFishingMinigamePayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(OpenFishingMinigamePayload::new, OpenFishingMinigamePayload::bobberEntityId);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
