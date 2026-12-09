#version 150

uniform float Elapsed;
uniform float Strength;

in vec2 waterUv;
out vec4 fragColor;

void main() {
    vec2 uv = (floor(waterUv * vec2(64.0, 124.0)) + 0.5) / vec2(64.0, 124.0);
    float wave = sin(uv.y * 64.0 + sin(uv.x * 12.0 + Elapsed) * 1.7 - Elapsed * 2.1);
    float crossing = sin(uv.y * 45.0 - uv.x * 19.0 + Elapsed * 1.2);
    float caustic = smoothstep(0.6, 1.0, wave) * smoothstep(0.0, 0.9, crossing);
    float edges = smoothstep(0.0, 0.18, uv.x) * smoothstep(0.0, 0.18, 1.0 - uv.x);
    float depth = smoothstep(0.0, 0.15, uv.y) * (1.0 - smoothstep(0.15, 1.0, uv.y));
    fragColor = vec4(0.21, 0.89, 0.86, caustic * edges * depth * Strength * 0.29);
}
