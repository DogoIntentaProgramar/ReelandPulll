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

    private static final int TRACK_WIDTH = 26;
    private static final int TRACK_HEIGHT = 160;
    private static final int PROGRESS_BAR_WIDTH = 10;
    private static final int PROGRESS_BAR_GAP = 12;

    // Paleta
    private static final int C_OUTER_FRAME = 0xFF2B1B0E;
    private static final int C_INNER_FRAME = 0xFF6B4A2B;
    private static final int C_TRACK_TOP   = 0xFF1A527A;
    private static final int C_TRACK_BOT   = 0xFF0A2D45;
    private static final int C_BAR_BORDER  = 0xFF2E6B1F;
    private static final int C_BAR_HI      = 0xFF9BEF73;
    private static final int C_BAR_LO      = 0xFF3E9E28;
    private static final int C_FISH_BODY   = 0xFFFF8B3A;
    private static final int C_FISH_DARK   = 0xFFB23E15;
    private static final int C_FISH_BELLY  = 0xFFFFC38A;
    private static final int C_FISH_EYE    = 0xFFFFFFFF;
    private static final int C_FISH_PUPIL  = 0xFF1A1A1A;

    // Colores del temporizador
    private static final int C_TIMER_OK    = 0xFF7CFF9C;
    private static final int C_TIMER_WARN  = 0xFFE6D645;
    private static final int C_TIMER_DANGER= 0xFFFF5555;

    private final FishingMinigameSession session;
    private boolean holdingInput;
    private boolean finishedSent;

    public StardewFishingScreen(int bobberEntityId, float barSize, float fishDifficulty) {
        super(Component.literal("Minijuego de Pesca"));
        Minecraft mc = Minecraft.getInstance();
        this.session = new FishingMinigameSession(
                bobberEntityId,
                barSize,
                fishDifficulty,
                mc.level != null ? mc.level.getRandom() : net.minecraft.util.RandomSource.create()
        );
    }

    @Override
    public void tick() {
        super.tick();
        if (finishedSent) return;

        Minecraft mc = Minecraft.getInstance();
        boolean spaceDown = mc.getWindow() != null
                && InputConstants.isKeyDown(mc.getWindow().getWindow(), InputConstants.KEY_SPACE);

        session.tick(
                holdingInput || spaceDown,
                Config.BAR_GRAVITY.get(),
                Config.BAR_LIFT.get(),
                Config.BAR_DAMPING.get(),
                Config.BAR_MAX_VELOCITY.get(),
                Config.FISH_MAX_SPEED.get(),
                Config.PROGRESS_GAIN_PER_TICK.get(),
                Config.PROGRESS_LOSS_PER_TICK.get(),
                mc.level != null ? mc.level.getRandom() : net.minecraft.util.RandomSource.create()
        );

        if (session.isWon()) {
            sendResultAndClose(true);
        } else if (session.isTimedOut()) {
            sendResultAndClose(false);
        }
    }

    @Override
    public void renderBackground(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        gg.fill(0, 0, this.width, this.height, 0x99000000);
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.render(gg, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int topY = (this.height - TRACK_HEIGHT) / 2;
        int trackLeft  = centerX - TRACK_WIDTH / 2;
        int trackRight = centerX + TRACK_WIDTH / 2;

        // Interpolación para render suave
        float barPos   = session.getBarPositionInterpolated(partialTick);
        float fishPos  = session.getFishPositionInterpolated(partialTick);
        float progress = session.getProgressInterpolated(partialTick);

        // --- Sombra + marco exterior (madera) ---
        gg.fill(trackLeft - 6, topY - 6, trackRight + 6, topY + TRACK_HEIGHT + 6, 0x40000000);
        gg.fill(trackLeft - 3, topY - 3, trackRight + 3, topY + TRACK_HEIGHT + 3, C_OUTER_FRAME);
        gg.fill(trackLeft - 2, topY - 2, trackRight + 2, topY + TRACK_HEIGHT + 2, C_INNER_FRAME);

        // --- Fondo del riel con gradiente ---
        gg.fillGradient(trackLeft, topY, trackRight, topY + TRACK_HEIGHT, C_TRACK_TOP, C_TRACK_BOT);

        // Guías sutiles cada 25%
        for (int i = 1; i < 4; i++) {
            int my = topY + (TRACK_HEIGHT * i / 4);
            gg.fill(trackLeft + 2, my, trackRight - 2, my + 1, 0x25FFFFFF);
        }

        // --- Barra verde del jugador ---
        int barHeight  = Math.max(12, Math.round(session.getBarSize() * TRACK_HEIGHT));
        int barCenterY = topY + Math.round(barPos * TRACK_HEIGHT);
        int barTop     = Mth.clamp(barCenterY - barHeight / 2, topY, topY + TRACK_HEIGHT - barHeight);
        int barBottom  = barTop + barHeight;
        int barLeft    = trackLeft + 3;
        int barRight   = trackRight - 3;

        gg.fill(barLeft - 1, barTop - 1, barRight + 1, barBottom + 1, C_BAR_BORDER);
        gg.fillGradient(barLeft, barTop, barRight, barBottom, C_BAR_HI, C_BAR_LO);
        gg.fill(barLeft, barTop, barRight, barTop + 2, C_BAR_HI);

        // --- Pez ---
        int fishY = topY + Math.round(fishPos * TRACK_HEIGHT);

        gg.fill(centerX - 10, fishY - 7, centerX + 10, fishY + 7, 0x30FFD08A);
        gg.fill(centerX - 9, fishY - 2, centerX - 6, fishY + 2, C_FISH_DARK);
        gg.fill(centerX - 8, fishY - 1, centerX - 6, fishY + 1, C_FISH_BODY);
        gg.fill(centerX - 6, fishY - 4, centerX + 6, fishY + 4, C_FISH_DARK);
        gg.fill(centerX - 6, fishY - 3, centerX + 6, fishY + 3, C_FISH_BODY);
        gg.fill(centerX - 4, fishY + 1, centerX + 4, fishY + 3, C_FISH_BELLY);
        gg.fill(centerX - 1, fishY - 5, centerX + 2, fishY - 3, C_FISH_DARK);
        gg.fill(centerX + 2, fishY - 2, centerX + 4, fishY,     C_FISH_EYE);
        gg.fill(centerX + 3, fishY - 2, centerX + 4, fishY - 1, C_FISH_PUPIL);

        // --- Barra de progreso lateral ---
        int progX = trackRight + PROGRESS_BAR_GAP;
        gg.fill(progX - 2, topY - 3, progX + PROGRESS_BAR_WIDTH + 2, topY + TRACK_HEIGHT + 3, C_OUTER_FRAME);
        gg.fill(progX - 1, topY - 2, progX + PROGRESS_BAR_WIDTH + 1, topY + TRACK_HEIGHT + 2, C_INNER_FRAME);
        gg.fill(progX, topY, progX + PROGRESS_BAR_WIDTH, topY + TRACK_HEIGHT, 0xFF1A1A1A);

        int filledHeight = Math.round(progress * TRACK_HEIGHT);
        if (filledHeight > 0) {
            int filledTop = topY + TRACK_HEIGHT - filledHeight;
            int color;
            if (progress > 0.65f)      color = 0xFF4CE068;
            else if (progress > 0.30f) color = 0xFFE6D645;
            else                       color = 0xFFE04848;

            gg.fill(progX, filledTop, progX + PROGRESS_BAR_WIDTH, topY + TRACK_HEIGHT, color);
            gg.fill(progX, filledTop, progX + PROGRESS_BAR_WIDTH, filledTop + 1, 0x80FFFFFF);
        }

        String pct = Math.round(progress * 100) + "%";
        gg.drawString(this.font, pct, progX + PROGRESS_BAR_WIDTH + 3, topY + TRACK_HEIGHT - 8,
                0xFFFFFFFF, true);

        // ================= TEMPORIZADOR =================
        float secondsLeft = session.getSecondsRemaining();
        float timeRatio   = Mth.clamp(session.getTimeRatio(), 0.0f, 1.0f);

        // Color según el tiempo restante
        int timerColor;
        if (timeRatio > 0.5f)      timerColor = C_TIMER_OK;
        else if (timeRatio > 0.25f) timerColor = C_TIMER_WARN;
        else                        timerColor = C_TIMER_DANGER;

        // Texto: "⏱ 12.4s"
        String timerText = String.format("%.1fs", secondsLeft);
        int timerTextY = Math.max(4, topY - 34);
        gg.drawCenteredString(this.font, timerText, centerX, timerTextY, timerColor);

        // Barra horizontal fina debajo del texto
        int timerBarWidth  = TRACK_WIDTH + 18;
        int timerBarHeight = 3;
        int timerBarX = centerX - timerBarWidth / 2;
        int timerBarY = timerTextY + 10;

        // Fondo
        gg.fill(timerBarX - 1, timerBarY - 1,
                timerBarX + timerBarWidth + 1, timerBarY + timerBarHeight + 1,
                C_OUTER_FRAME);
        gg.fill(timerBarX, timerBarY,
                timerBarX + timerBarWidth, timerBarY + timerBarHeight,
                0xFF1A1A1A);

        // Relleno
        int timeFill = Math.round(timeRatio * timerBarWidth);
        if (timeFill > 0) {
            gg.fill(timerBarX, timerBarY,
                    timerBarX + timeFill, timerBarY + timerBarHeight,
                    timerColor);
        }

        // --- Textos ---
        gg.drawCenteredString(this.font, "¡Pesca!", centerX, topY - 22, 0xFFFFE28A);
        gg.drawCenteredString(this.font, "Clic / Espacio para subir",
                centerX, topY + TRACK_HEIGHT + 10, 0xFFDDDDDD);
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
        if (finishedSent) return;
        finishedSent = true;
        PacketDistributor.sendToServer(new FishingMinigameResultPayload(session.getBobberId(), success));
        super.onClose();
    }
}