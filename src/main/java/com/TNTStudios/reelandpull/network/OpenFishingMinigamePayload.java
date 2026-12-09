package com.TNTStudios.reelandpull.network;

import com.TNTStudios.reelandpull.Reelandpull;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenFishingMinigamePayload(int bobberEntityId, float barSize, float fishDifficulty)
        implements CustomPacketPayload {

    public static final Type<OpenFishingMinigamePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Reelandpull.MODID, "open_fishing_minigame"));

    public static final StreamCodec<FriendlyByteBuf, OpenFishingMinigamePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, OpenFishingMinigamePayload::bobberEntityId,
                    ByteBufCodecs.FLOAT, OpenFishingMinigamePayload::barSize,
                    ByteBufCodecs.FLOAT, OpenFishingMinigamePayload::fishDifficulty,
                    OpenFishingMinigamePayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}