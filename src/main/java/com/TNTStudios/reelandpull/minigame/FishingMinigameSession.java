package com.TNTStudios.reelandpull.minigame;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class FishingMinigameSession {
    public static final int DEFAULT_DURATION_TICKS = 400;
    public static final float BAR_SIZE = 0.24f;
    public static final float START_BAR_POSITION = 0.75f;
    public static final float START_FISH_POSITION = 0.5f;
    public static final float START_PROGRESS = 0.25f;

    private static final int HOLD_RAMP_TICKS = 4;
    private final float fishDifficulty;

    private float barPosition = START_BAR_POSITION;
    private float fishPosition = START_FISH_POSITION;
    private float fishTarget = START_FISH_POSITION;
    private float progress = START_PROGRESS;
    private float barVelocity;
    private float fishVelocity;
    private int ticksElapsed;
    private int fishAiCooldown;
    private int holdTicks;

    public FishingMinigameSession(float fishDifficulty, RandomSource random) {
        this.fishDifficulty = Mth.clamp(fishDifficulty, 0.4f, 2.5f);
        this.fishAiCooldown = random.nextInt(15) + 10;
    }

    public void tick(boolean holdingInput,
                     double gravity, double lift, double damping, double maxVelocity,
                     double fishMaxSpeed, double gainPerTick, double lossPerTick,
                     RandomSource random) {
        ticksElapsed++;

        if (holdingInput) {
            holdTicks = Math.min(holdTicks + 1, HOLD_RAMP_TICKS);
            barVelocity -= (float) lift * holdTicks / HOLD_RAMP_TICKS;
        } else {
            holdTicks = 0;
            barVelocity += (float) gravity;
        }
        barVelocity *= (float) damping;
        barVelocity = Mth.clamp(barVelocity, (float) -maxVelocity, (float) maxVelocity);
        barPosition += barVelocity;

        float halfBar = BAR_SIZE * 0.5f;
        if (barPosition < halfBar || barPosition > 1.0f - halfBar) {
            barPosition = Mth.clamp(barPosition, halfBar, 1.0f - halfBar);
            barVelocity = 0.0f;
        }

        if (--fishAiCooldown <= 0) {
            fishTarget = Mth.clamp(random.nextFloat(), 0.08f, 0.92f);
            fishAiCooldown = (int) ((random.nextInt(30) + 20) / fishDifficulty);
        }

        double maxStep = fishMaxSpeed * fishDifficulty;
        double desiredVelocity = Mth.clamp((fishTarget - fishPosition) * 0.10, -maxStep, maxStep);
        fishVelocity = (float) Mth.lerp(0.15, fishVelocity, desiredVelocity);
        fishPosition = Mth.clamp(fishPosition + fishVelocity, 0.04f, 0.96f);

        progress += isTracking(barPosition, fishPosition) ? (float) gainPerTick : -(float) lossPerTick;
        progress = Mth.clamp(progress, 0.0f, 1.0f);
    }

    public static boolean isTracking(float barPosition, float fishPosition) {
        return Math.abs(fishPosition - barPosition) <= BAR_SIZE * 0.5f + 0.02f;
    }

    public boolean isWon()           { return progress >= 1.0f; }
    public boolean isTimedOut()      { return ticksElapsed >= DEFAULT_DURATION_TICKS; }
    public float getProgress()       { return progress; }
    public float getBarPosition()    { return barPosition; }
    public float getFishPosition()   { return fishPosition; }
    public int getTicksElapsed()     { return ticksElapsed; }
    public int getTicksRemaining()   { return Math.max(0, DEFAULT_DURATION_TICKS - ticksElapsed); }
}
