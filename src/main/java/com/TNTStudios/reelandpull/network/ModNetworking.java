package com.TNTStudios.reelandpull.network;

import com.TNTStudios.reelandpull.Reelandpull;
import com.TNTStudios.reelandpull.client.ClientPayloadHandlers;
import com.TNTStudios.reelandpull.server.FishingServerEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModNetworking {

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(Reelandpull.MODID).versioned("2");

        registrar.playToClient(
                OpenFishingMinigamePayload.TYPE,
                OpenFishingMinigamePayload.STREAM_CODEC,
                (payload, context) -> {
                    if (FMLEnvironment.dist == Dist.CLIENT) {
                        ClientPayloadHandlers.handleOpenMinigame(payload);
                    }
                }
        );

        registrar.playToClient(
                FishingStatePayload.TYPE,
                FishingStatePayload.STREAM_CODEC,
                (payload, context) -> {
                    if (FMLEnvironment.dist == Dist.CLIENT) {
                        ClientPayloadHandlers.handleFishingState(payload);
                    }
                }
        );

        registrar.playToServer(
                FishingInputPayload.TYPE,
                FishingInputPayload.STREAM_CODEC,
                (payload, context) -> FishingServerEvents.handleFishingInput(context.player(), payload)
        );
    }
}
