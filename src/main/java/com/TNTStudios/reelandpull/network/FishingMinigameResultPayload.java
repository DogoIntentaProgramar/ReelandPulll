package com.TNTStudios.reelandpull.network;

import com.TNTStudios.reelandpull.Reelandpull;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record FishingMinigameResultPayload(int bobberEntityId, boolean success)
        implements CustomPacketPayload {

    public static final Type<FishingMinigameResultPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Reelandpull.MODID, "fishing_minigame_result"));

    public static final StreamCodec<FriendlyByteBuf, FishingMinigameResultPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, FishingMinigameResultPayload::bobberEntityId,
                    ByteBufCodecs.BOOL, FishingMinigameResultPayload::success,
                    FishingMinigameResultPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}