package com.TNTStudios.reelandpull;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue BAR_GRAVITY = BUILDER
            .comment("Gravedad aplicada a la barra verde cuando no se mantiene clic/espacio")
            .defineInRange("barGravity", 0.028, 0.005, 0.25);

    public static final ModConfigSpec.DoubleValue BAR_LIFT = BUILDER
            .comment("Impulso ascendente por tick al mantener presionado (con ramp-up)")
            .defineInRange("barLift", 0.015, 0.003, 0.35);

    public static final ModConfigSpec.DoubleValue BAR_DAMPING = BUILDER
            .comment("Factor de amortiguación de la velocidad (menor = más control, evita acumulación)")
            .defineInRange("barDamping", 0.78, 0.5, 0.98);

    public static final ModConfigSpec.DoubleValue BAR_MAX_VELOCITY = BUILDER
            .comment("Velocidad vertical máxima absoluta de la barra por tick")
            .defineInRange("barMaxVelocity", 0.10, 0.02, 0.5);

    public static final ModConfigSpec.DoubleValue FISH_MAX_SPEED = BUILDER
            .comment("Velocidad máxima vertical del pez dentro del riel (en fracción por tick)")
            .defineInRange("fishMaxSpeed", 0.022, 0.002, 0.1);

    public static final ModConfigSpec.DoubleValue PROGRESS_GAIN_PER_TICK = BUILDER
            .comment("Progreso ganado por tick cuando el pez está dentro de la barra")
            .defineInRange("progressGainPerTick", 0.0085, 0.001, 0.05);

    public static final ModConfigSpec.DoubleValue PROGRESS_LOSS_PER_TICK = BUILDER
            .comment("Progreso perdido por tick cuando el pez está fuera de la barra")
            .defineInRange("progressLossPerTick", 0.0045, 0.0, 0.05);

    static final ModConfigSpec SPEC = BUILDER.build();
}