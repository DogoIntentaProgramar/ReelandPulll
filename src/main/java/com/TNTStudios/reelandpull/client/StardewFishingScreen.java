package com.TNTStudios.reelandpull.client;

import com.TNTStudios.reelandpull.Config;
import com.TNTStudios.reelandpull.minigame.FishingMinigameSession;
import com.TNTStudios.reelandpull.network.FishingMinigameResultPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

public class StardewFishingScreen extends Screen {

    private static final int TRACK_WIDTH = 22;
    private static final int TRACK_HEIGHT = 150;
    private static final int PROGRESS_BAR_WIDTH = 8;

    private final FishingMinigameSession session;
    private boolean holdingInput;
    private boolean finishedSent;

    public StardewFishingScreen(int bobberEntityId, float barSize, float fishDifficulty) {
        super(Component.literal("Fishing Minigame"));
        this.session = new FishingMinigameSession(
                bobberEntityId,
                barSize,
                fishDifficulty,
                Minecraft.getInstance().level != null
                        ? Minecraft.getInstance().level.getRandom()
                        : net.minecraft.util.RandomSource.create()
        );
    }

    @Override
    public void tick() {
        super.tick();
        if (finishedSent) {
            return;
        }

        boolean spaceDown = Minecraft.getInstance().getWindow() != null
                && InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), InputConstants.KEY_SPACE);

        session.tick(
                holdingInput || spaceDown,
                Config.BAR_GRAVITY.get(),
                Config.BAR_LIFT.get(),
                Config.FISH_MAX_SPEED.get(),
                Config.PROGRESS_GAIN_PER_TICK.get(),
                Config.PROGRESS_LOSS_PER_TICK.get(),
                this.minecraft != null && this.minecraft.level != null
                        ? this.minecraft.level.getRandom()
                        : net.minecraft.util.RandomSource.create()
        );

        if (session.isWon()) {
            sendResultAndClose(true);
        } else if (session.isTimedOut()) {
            sendResultAndClose(false);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int centerX = this.width / 2;
        int topY = (this.height - TRACK_HEIGHT) / 2;

        // Marco exterior y fondo del riel
        guiGraphics.fill(centerX - TRACK_WIDTH / 2 - 2, topY - 2,
                centerX + TRACK_WIDTH / 2 + 2, topY + TRACK_HEIGHT + 2, 0xFF2B1B0E);
        guiGraphics.fill(centerX - TRACK_WIDTH / 2, topY,
                centerX + TRACK_WIDTH / 2, topY + TRACK_HEIGHT, 0xFF1E4D6B);

        // Barra verde del jugador
        int barHeight = Math.max(10, Math.round(session.getBarSize() * TRACK_HEIGHT));
        int barCenterY = topY + Math.round(session.getBarPosition() * TRACK_HEIGHT);
        int barTop = Mth.clamp(barCenterY - barHeight / 2, topY, topY + TRACK_HEIGHT - barHeight);
        guiGraphics.fill(centerX - TRACK_WIDTH / 2 + 2, barTop,
                centerX + TRACK_WIDTH / 2 - 2, barTop + barHeight, 0xFF6BE048);

        // Indicador del pez
        int fishY = topY + Math.round(session.getFishPosition() * TRACK_HEIGHT);
        guiGraphics.fill(centerX - 6, fishY - 4, centerX + 6, fishY + 4, 0xFFFFB347);
        guiGraphics.fill(centerX - 4, fishY - 2, centerX + 4, fishY + 2, 0xFFFF5E3A);

        // Medidor lateral de progreso de captura
        int progX = centerX + TRACK_WIDTH / 2 + 8;
        guiGraphics.fill(progX - 1, topY - 1, progX + PROGRESS_BAR_WIDTH + 1, topY + TRACK_HEIGHT + 1, 0xFF2B1B0E);
        guiGraphics.fill(progX, topY, progX + PROGRESS_BAR_WIDTH, topY + TRACK_HEIGHT, 0xFF2A2A2A);

        int filledHeight = Math.round(session.getProgress() * TRACK_HEIGHT);
        int filledTop = topY + TRACK_HEIGHT - filledHeight;
        int progColor = session.getProgress() > 0.65f ? 0xFF4CE068 : (session.getProgress() > 0.30f ? 0xFFE6D645 : 0xFFE04848);
        guiGraphics.fill(progX, filledTop, progX + PROGRESS_BAR_WIDTH, topY + TRACK_HEIGHT, progColor);

        guiGraphics.drawCenteredString(this.font, "Clic / Espacio para subir", centerX, topY - 16, 0xFFFFFF);

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            holdingInput = true;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            holdingInput = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        if (!finishedSent) {
            sendResultAndClose(false);
            return;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void sendResultAndClose(boolean success) {
        if (finishedSent) {
            return;
        }
        finishedSent = true;
        PacketDistributor.sendToServer(new FishingMinigameResultPayload(session.getBobberId(), success));
        super.onClose();
    }
}