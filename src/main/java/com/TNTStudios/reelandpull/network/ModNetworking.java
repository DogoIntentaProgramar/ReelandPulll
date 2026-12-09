package com.TNTStudios.reelandpull.network;

import com.TNTStudios.reelandpull.Reelandpull;
import com.TNTStudios.reelandpull.client.ClientPayloadHandlers;
import com.TNTStudios.reelandpull.server.FishingServerEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModNetworking {

    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(Reelandpull.MODID).versioned("1.0.0");

        registrar.playToClient(
                OpenFishingMinigamePayload.TYPE,
                OpenFishingMinigamePayload.STREAM_CODEC,
                (payload, context) -> {
                    if (FMLEnvironment.dist == Dist.CLIENT) {
                        context.enqueueWork(() -> ClientPayloadHandlers.handleOpenMinigame(payload));
                    }
                }
        );

        registrar.playToServer(
                FishingMinigameResultPayload.TYPE,
                FishingMinigameResultPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        FishingServerEvents.handleMinigameResult(context.player(), payload))
        );
    }
}