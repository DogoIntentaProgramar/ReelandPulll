package com.TNTStudios.reelandpull.minigame;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class FishingMinigameSession {
    public static final int DEFAULT_DURATION_TICKS = 400; // 20 segundos máximo

    // Cuántos ticks tarda la lift en alcanzar el 100% al mantener
    private static final int HOLD_RAMP_TICKS = 4;

    private final int bobberId;
    private final float barSize;
    private final float fishDifficulty;

    private float barPosition;
    private float barVelocity;
    private float fishPosition;
    private float fishTarget;
    private float fishVelocity;
    private float progress;
    private int ticksElapsed;
    private int fishAiCooldown;

    // Contador de ticks seguidos manteniendo (para ramp-up de la lift)
    private int holdTicks;

    // Posiciones anteriores para interpolación en render
    private float prevBarPosition;
    private float prevFishPosition;
    private float prevProgress;

    public FishingMinigameSession(int bobberId, float barSize, float fishDifficulty, RandomSource random) {
        this.bobberId = bobberId;
        this.barSize = Mth.clamp(barSize, 0.10f, 0.55f);
        this.fishDifficulty = Mth.clamp(fishDifficulty, 0.4f, 2.5f);

        this.barPosition = 0.75f;
        this.barVelocity = 0.0f;
        this.fishPosition = 0.5f;
        this.fishTarget = 0.5f;
        this.fishVelocity = 0.0f;
        this.progress = 0.25f;
        this.ticksElapsed = 0;
        this.fishAiCooldown = random.nextInt(15) + 10;
        this.holdTicks = 0;

        this.prevBarPosition = this.barPosition;
        this.prevFishPosition = this.fishPosition;
        this.prevProgress = this.progress;
    }

    public void tick(boolean holdingInput,
                     double gravity, double lift, double damping, double maxVelocity,
                     double fishMaxSpeed, double gainPerTick, double lossPerTick,
                     RandomSource random) {

        this.prevBarPosition = this.barPosition;
        this.prevFishPosition = this.fishPosition;
        this.prevProgress = this.progress;

        ticksElapsed++;

        // --- Física de la barra del jugador ---
        if (holdingInput) {
            holdTicks++;
            // Ramp-up: la lift crece con los ticks seguidos de input.
            // 1er tick = 25% → 2do = 50% → 3ro = 75% → 4to+ = 100%
            float ramp = Mth.clamp(holdTicks / (float) HOLD_RAMP_TICKS, 0.0f, 1.0f);
            barVelocity -= (float) lift * ramp;
        } else {
            holdTicks = 0;
            barVelocity += (float) gravity;
        }
        barVelocity *= (float) damping;
        barVelocity = Mth.clamp(barVelocity, (float) -maxVelocity, (float) maxVelocity);
        barPosition += barVelocity;

        float halfBar = barSize * 0.5f;
        if (barPosition - halfBar < 0.0f) {
            barPosition = halfBar;
            if (barVelocity < 0.0f) barVelocity = 0.0f;
        } else if (barPosition + halfBar > 1.0f) {
            barPosition = 1.0f - halfBar;
            if (barVelocity > 0.0f) barVelocity = 0.0f;
        }

        // --- IA del pez ---
        if (--fishAiCooldown <= 0) {
            fishTarget = Mth.clamp(random.nextFloat(), 0.08f, 0.92f);
            fishAiCooldown = (int) ((random.nextInt(30) + 20) / fishDifficulty);
        }

        double maxStep = fishMaxSpeed * fishDifficulty;
        double delta = fishTarget - fishPosition;
        double desiredVel = Mth.clamp(delta * 0.10, -maxStep, maxStep);
        fishVelocity = (float) Mth.lerp(0.15, fishVelocity, desiredVel);
        fishPosition = Mth.clamp(fishPosition + fishVelocity, 0.04f, 0.96f);

        // --- Colisión pez vs barra ---
        boolean caughtInBar = Math.abs(fishPosition - barPosition) <= (halfBar + 0.02f);
        if (caughtInBar) {
            progress += (float) gainPerTick;
        } else {
            progress -= (float) lossPerTick;
        }
        progress = Mth.clamp(progress, 0.0f, 1.0f);
    }

    public boolean isWon()      { return progress >= 1.0f; }
    public boolean isTimedOut() { return ticksElapsed >= DEFAULT_DURATION_TICKS; }

    public int getBobberId()         { return bobberId; }
    public float getBarSize()        { return barSize; }
    public float getFishDifficulty() { return fishDifficulty; }
    public float getProgress()       { return progress; }
    public float getBarPosition()    { return barPosition; }
    public float getFishPosition()   { return fishPosition; }

    // --- TEMPORIZADOR ---
    public int getTicksElapsed()     { return ticksElapsed; }
    public int getTicksRemaining()   { return Math.max(0, DEFAULT_DURATION_TICKS - ticksElapsed); }
    public float getSecondsRemaining() { return getTicksRemaining() / 20.0f; }
    public float getTimeRatio()      { return getTicksRemaining() / (float) DEFAULT_DURATION_TICKS; }

    public float getBarPositionInterpolated(float partialTick) {
        return Mth.lerp(partialTick, prevBarPosition, barPosition);
    }
    public float getFishPositionInterpolated(float partialTick) {
        return Mth.lerp(partialTick, prevFishPosition, fishPosition);
    }
    public float getProgressInterpolated(float partialTick) {
        return Mth.lerp(partialTick, prevProgress, progress);
    }
}