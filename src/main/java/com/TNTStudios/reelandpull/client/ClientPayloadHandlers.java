package com.TNTStudios.reelandpull.client;

import com.TNTStudios.reelandpull.network.OpenFishingMinigamePayload;
import net.minecraft.client.Minecraft;

public class ClientPayloadHandlers {

    public static void handleOpenMinigame(OpenFishingMinigamePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        mc.setScreen(new StardewFishingScreen(
                payload.bobberEntityId(),
                payload.barSize(),
                payload.fishDifficulty()
        ));
    }
}