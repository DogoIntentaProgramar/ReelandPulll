package com.TNTStudios.reelandpull.client;

import com.TNTStudios.reelandpull.network.FishingInputPayload;
import com.TNTStudios.reelandpull.network.FishingStatePayload;
import com.TNTStudios.reelandpull.network.OpenFishingMinigamePayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

public class ClientPayloadHandlers {

    public static void handleOpenMinigame(OpenFishingMinigamePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (mc.screen != null && !(mc.screen instanceof StardewFishingScreen)) {
            PacketDistributor.sendToServer(new FishingInputPayload(payload.bobberEntityId(), FishingInputPayload.CANCEL));
            return;
        }
        mc.setScreen(new StardewFishingScreen(payload.bobberEntityId()));
    }

    public static void handleFishingState(FishingStatePayload payload) {
        if (Minecraft.getInstance().screen instanceof StardewFishingScreen screen) {
            screen.applyState(payload);
        }
    }
}
