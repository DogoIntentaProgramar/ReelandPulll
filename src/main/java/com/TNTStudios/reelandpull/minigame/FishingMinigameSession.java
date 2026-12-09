package com.TNTStudios.reelandpull.minigame;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class FishingMinigameSession {
    public static final int DEFAULT_DURATION_TICKS = 400; // 20 segundos máximo

    private final int bobberId;
    private final float barSize;       // Altura relativa de la barra (ej. 0.24 = 24% del riel)
    private final float fishDifficulty;

    private float barPosition;   // Centro de la barra [0.0, 1.0]
    private float barVelocity;
    private float fishPosition;  // Posición del pez [0.0, 1.0]
    private float fishTarget;
    private float fishVelocity;
    private float progress;      // [0.0, 1.0] -> 1.0 = ganado
    private int ticksElapsed;
    private int fishAiCooldown;

    public FishingMinigameSession(int bobberId, float barSize, float fishDifficulty, RandomSource random) {
        this.bobberId = bobberId;
        this.barSize = Mth.clamp(barSize, 0.10f, 0.55f);
        this.fishDifficulty = Mth.clamp(fishDifficulty, 0.4f, 2.5f);

        this.barPosition = 0.75f;
        this.barVelocity = 0.0f;
        this.fishPosition = 0.5f;
        this.fishTarget = 0.5f;
        this.fishVelocity = 0.0f;
        this.progress = 0.25f; // Progreso inicial estilo Stardew
        this.ticksElapsed = 0;
        this.fishAiCooldown = random.nextInt(15) + 10;
    }

    public void tick(boolean holdingInput, double gravity, double lift, double fishMaxSpeed,
                     double gainPerTick, double lossPerTick, RandomSource random) {
        ticksElapsed++;

        // Física de la barra del jugador
        if (holdingInput) {
            barVelocity -= lift;
        } else {
            barVelocity += gravity;
        }
        barVelocity *= 0.90f; // Amortiguación
        barPosition += barVelocity;

        float halfBar = barSize * 0.5f;
        if (barPosition - halfBar < 0.0f) {
            barPosition = halfBar;
            if (barVelocity < 0.0f) barVelocity = 0.0f;
        } else if (barPosition + halfBar > 1.0f) {
            barPosition = 1.0f - halfBar;
            if (barVelocity > 0.0f) barVelocity = 0.0f;
        }

        // IA del pez
        if (--fishAiCooldown <= 0) {
            fishTarget = Mth.clamp(random.nextFloat(), 0.08f, 0.92f);
            fishAiCooldown = (int) ((random.nextInt(25) + 15) / fishDifficulty);
        }

        double maxStep = fishMaxSpeed * fishDifficulty;
        double delta = fishTarget - fishPosition;
        double desiredVel = Mth.clamp(delta * 0.12, -maxStep, maxStep);
        fishVelocity = (float) Mth.lerp(0.25, fishVelocity, desiredVel);
        fishPosition = Mth.clamp(fishPosition + fishVelocity, 0.04f, 0.96f);

        // Comprobación de colisión pez vs barra
        boolean caughtInBar = Math.abs(fishPosition - barPosition) <= (halfBar + 0.02f);
        if (caughtInBar) {
            progress += gainPerTick;
        } else {
            progress -= lossPerTick;
        }
        progress = Mth.clamp(progress, 0.0f, 1.0f);
    }

    public boolean isWon() {
        return progress >= 1.0f;
    }

    public boolean isTimedOut() {
        return ticksElapsed >= DEFAULT_DURATION_TICKS;
    }

    public int getBobberId() {
        return bobberId;
    }

    public float getBarSize() {
        return barSize;
    }

    public float getFishDifficulty() {
        return fishDifficulty;
    }

    public float getBarPosition() {
        return barPosition;
    }

    public float getFishPosition() {
        return fishPosition;
    }

    public float getProgress() {
        return progress;
    }
}