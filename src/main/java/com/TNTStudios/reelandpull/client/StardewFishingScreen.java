package com.TNTStudios.reelandpull.client;

import com.TNTStudios.reelandpull.Reelandpull;
import com.TNTStudios.reelandpull.minigame.FishingMinigameSession;
import com.TNTStudios.reelandpull.network.FishingInputPayload;
import com.TNTStudios.reelandpull.network.FishingStatePayload;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

public class StardewFishingScreen extends Screen {
    private static final ResourceLocation PANEL = texture("tide_panel");
    private static final ResourceLocation SPRITES = texture("tide_sprites");

    private static final int WIDTH = 242;
    private static final int HEIGHT = 194;
    private static final int TRACK_X = 24;
    private static final int TRACK_Y = 36;
    private static final int TRACK_WIDTH = 64;
    private static final int TRACK_HEIGHT = 124;
    private static final int TRACK_CENTER = TRACK_X + TRACK_WIDTH / 2;
    private static final int INK = 0xFFE2F9FA;
    private static final int MUTED = 0xFFA8C6DA;
    private static final int MINT = 0xFF73F3DC;
    private static final int GOLD = 0xFFFFD991;
    private static final int CORAL = 0xFFFFABA0;
    private static final int EFFECT_TICKS = 22;
    private static final int PLAYING = FishingStatePayload.PLAYING;

    // Ticks que la pantalla permanece visible tras ganar. 4 ticks (~0.2 s) => cierre casi instantáneo.
    private static final int WIN_RESULT_TICKS = 4;
    // Ticks tras perder (para que el jugador lea el motivo).
    private static final int LOSS_RESULT_TICKS = 34;

    private static final Component TITLE = text("fishing");
    private static final Component LIFT = text("lift");
    private static final Component ESCAPE = text("escape");
    private static final Component KEEP_FISH = text("keep_fish");
    private static final Component TRACKING = text("tracking");
    private static final Component CAUGHT = text("caught");
    private static final Component TIMEOUT = text("timeout");
    private static final Component LINE_LOST = text("line_lost");
    private static final Component SPLASH = text("splash");
    private static final Component TUG = text("tug");
    private static final Component REEL = text("reel");
    private static final Component SLIP = text("slip");

    private final int bobberId;
    private FishingStatePayload state;
    private float previousBar = FishingMinigameSession.START_BAR_POSITION;
    private float previousFish = FishingMinigameSession.START_FISH_POSITION;
    private float previousProgress = FishingMinigameSession.START_PROGRESS;
    private int snapshotAge = FishingStatePayload.UPDATE_INTERVAL;
    private int animationTick;
    private int effectAge;
    private int resultTicks;
    private boolean holdingInput;
    private boolean sentHold;
    private boolean tracking;
    private boolean removed;
    private boolean announced;
    private Component effect = SPLASH;
    private Component resultDetail = Component.empty();

    public StardewFishingScreen(int bobberId) {
        super(TITLE);
        this.bobberId = bobberId;
        this.state = new FishingStatePayload(bobberId, previousBar, previousFish, previousProgress,
                FishingMinigameSession.DEFAULT_DURATION_TICKS, PLAYING);
    }

    public void applyState(FishingStatePayload next) {
        if (next.bobberEntityId() != bobberId || !isPlaying()) {
            return;
        }

        float blend = snapshotBlend(0);
        previousBar = Mth.lerp(blend, previousBar, state.barPosition());
        previousFish = Mth.lerp(blend, previousFish, state.fishPosition());
        previousProgress = Mth.lerp(blend, previousProgress, state.progress());
        state = next;
        snapshotAge = 0;

        if (!isPlaying()) {
            // Cierre casi instantáneo al ganar: solo 4 ticks de feedback.
            resultTicks = next.outcome() > 0 ? WIN_RESULT_TICKS : LOSS_RESULT_TICKS;
            effect = next.outcome() > 0 ? REEL : SLIP;
            effectAge = 0;
            if (next.outcome() > 0) {
                resultDetail = next.outcome() == 1 ? text("caught_one")
                        : Component.translatable("screen.reelandpull.caught_count", next.outcome());
            }
            return;
        }

        boolean nowTracking = FishingMinigameSession.isTracking(next.barPosition(), next.fishPosition());
        if (nowTracking && !tracking && effectAge >= EFFECT_TICKS + 7) {
            effect = TUG;
            effectAge = 0;
        }
        tracking = nowTracking;
    }

    @Override
    public void tick() {
        animationTick++;
        effectAge++;
        snapshotAge = Math.min(snapshotAge + 1, FishingStatePayload.UPDATE_INTERVAL);

        if (!isPlaying()) {
            if (!announced) {
                announced = true;
                minecraft.getNarrator().sayNow(status());
            }
            if (--resultTicks <= 0) {
                onClose();
            }
            return;
        }

        if (!minecraft.isWindowActive()) {
            holdingInput = false;
        }
        boolean hold = minecraft.isWindowActive() && (holdingInput
                || InputConstants.isKeyDown(minecraft.getWindow().getWindow(), InputConstants.KEY_SPACE));
        if (hold != sentHold) {
            sentHold = hold;
            sendInput(hold ? FishingInputPayload.HOLD : FishingInputPayload.RELEASE);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x76030C18);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        float scale = Math.min(1.0f, Math.min((width - 8) / (float) WIDTH, (height - 8) / (float) HEIGHT));
        float motion = minecraft.options.screenEffectScale().get().floatValue();
        graphics.pose().pushPose();
        graphics.pose().translate((width - WIDTH * scale) / 2, (height - HEIGHT * scale) / 2, 0);
        graphics.pose().scale(scale, scale, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(PANEL, 0, 0, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);

        FishingWaterShader.render(graphics, TRACK_X, TRACK_Y, TRACK_WIDTH, TRACK_HEIGHT,
                (animationTick + partialTick) / 20.0f, motion);

        RenderSystem.enableBlend();
        float blend = snapshotBlend(partialTick);
        renderTrack(graphics, blend, partialTick, motion);
        renderEffect(graphics, partialTick, motion);

        int seconds = (state.ticksRemaining() + 19) / 20;
        int timerColor = seconds <= 5 ? CORAL : (seconds <= 10 ? GOLD : MINT);
        if (!isPlaying()) {
            timerColor = MUTED;
        }
        int timerWidth = Math.round(57f * state.ticksRemaining() / FishingMinigameSession.DEFAULT_DURATION_TICKS);
        if (timerWidth > 0) {
            graphics.fill(170, 23, 170 + timerWidth, 25, timerColor);
        }

        float progress = Mth.lerp(blend, previousProgress, state.progress());
        int progressWidth = Math.round(progress * 112);
        if (progressWidth > 0) {
            sprite(graphics, 112, 140, 0, 60, progressWidth, 6);
        }
        RenderSystem.disableBlend();

        graphics.drawString(font, TITLE, 32, 13, INK, false);
        Component time = Component.translatable("screen.reelandpull.time", seconds);
        graphics.drawString(font, time, 226 - font.width(time), 12, timerColor, false);
        int statusColor = isPlaying() ? (tracking ? MINT : INK) : (state.outcome() > 0 ? GOLD : CORAL);
        drawFit(graphics, status(), 110, 109, 118, statusColor);
        if (state.outcome() > 0) {
            drawFit(graphics, resultDetail, 110, 122, 118, MUTED);
        }
        String percentage = Math.round(progress * 100) + "%";
        graphics.drawString(font, percentage, 225 - font.width(percentage), 150, MINT, false);
        drawFit(graphics, isPlaying() ? LIFT : ESCAPE, 29, 173, 195, MUTED);
        graphics.pose().popPose();
    }

    private void renderTrack(GuiGraphics graphics, float blend, float partialTick, float motion) {
        int netHeight = Math.round(FishingMinigameSession.BAR_SIZE * TRACK_HEIGHT);
        float bar = Mth.lerp(blend, previousBar, state.barPosition());
        int netY = Mth.clamp(Math.round(bar * TRACK_HEIGHT) - netHeight / 2, 0, TRACK_HEIGHT - netHeight);
        boolean netActive = tracking || state.outcome() > 0;
        sprite(graphics, TRACK_X + 2, TRACK_Y + netY, netActive ? 64 : 0, 24, 60, netHeight);

        float fish = Mth.lerp(blend, previousFish, state.fishPosition());
        int fishY = TRACK_Y + Mth.clamp(Math.round(fish * TRACK_HEIGHT), 10, TRACK_HEIGHT - 10);
        int swim = Math.round(Mth.sin((animationTick + partialTick) * 0.18f) * 7 * motion);
        sprite(graphics, TRACK_CENTER - 14 + swim, fishY - 9, 0, 0, 28, 18);
    }

    private void renderEffect(GuiGraphics graphics, float partialTick, float motion) {
        if (isPlaying() && effectAge >= EFFECT_TICKS) {
            return;
        }
        float rise = isPlaying() ? Mth.clamp((effectAge + partialTick) / EFFECT_TICKS, 0, 1) : 0;
        int y = 69 - Math.round(8 * rise * motion);
        int u = effect == REEL ? 84 : effect == SLIP ? 56 : 28;
        sprite(graphics, 155, y + 9, u, 0, 28, 18);
        graphics.drawCenteredString(font, effect, 169, y, effect == REEL ? GOLD : INK);
    }

    private void drawFit(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color) {
        float scale = Math.min(1, maxWidth / (float) Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isPlaying()) {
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
    public void removed() {
        if (!removed && isPlaying() && minecraft.getConnection() != null) {
            sendInput(FishingInputPayload.CANCEL);
        }
        removed = true;
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private boolean isPlaying() {
        return state.outcome() == PLAYING;
    }

    private Component status() {
        if (isPlaying()) {
            return tracking ? TRACKING : KEEP_FISH;
        }
        return switch (state.outcome()) {
            case FishingStatePayload.TIMEOUT -> TIMEOUT;
            case FishingStatePayload.LINE_LOST -> LINE_LOST;
            default -> CAUGHT;
        };
    }

    private float snapshotBlend(float partialTick) {
        return Mth.clamp((snapshotAge + partialTick) / FishingStatePayload.UPDATE_INTERVAL, 0, 1);
    }

    private void sendInput(int action) {
        PacketDistributor.sendToServer(new FishingInputPayload(bobberId, action));
    }

    private static Component text(String key) {
        return Component.translatable("screen.reelandpull." + key);
    }

    private static ResourceLocation texture(String path) {
        return ResourceLocation.fromNamespaceAndPath(Reelandpull.MODID, "textures/gui/" + path + ".png");
    }

    private static void sprite(GuiGraphics graphics, int x, int y, int u, int v, int width, int height) {
        graphics.blit(SPRITES, x, y, u, v, width, height, 128, 72);
    }
}