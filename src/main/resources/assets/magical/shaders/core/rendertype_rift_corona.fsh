#version 150

#moj_import <minecraft:fog.glsl>

// The corona round the Rift Shard: fins grown outward from whichever edges are its silhouette from
// this eye (RiftShardRenderer), so u is the angle round the outline as the eye sees it - unwrapped
// per fin, so only whole turns of it may appear below - and v runs 0 at the edge to 1 at the tip.
// A crisp outline on the edge, a second outline floating free beyond it, ripples in three colours
// running outward, and a ragged tip that wanders round the loop. Additive.

uniform float GameTime;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;

in vec2 texCoord0;
in vec4 vertexColor;
in float vertexDistance;

out vec4 fragColor;

const float TAU = 6.2831853;

float ripple(float v, float a, float t, float shift) {
    return pow(0.5 + 0.5 * sin((v * 3.5 - t * 0.06 + shift) * TAU + a * 2.0), 8.0);
}

void main() {
    float t = GameTime * 24000.0;
    float a = texCoord0.x;
    float v = texCoord0.y;
    float tip = 0.62 + 0.2 * sin(a * 7.0 + t * 0.11) + 0.14 * sin(a * 13.0 - t * 0.17);
    float body = smoothstep(tip, tip - 0.3, v);
    float line = exp(-v * 30.0);
    float echoAt = 0.5 + 0.08 * sin(t * 0.05 + a * 3.0);
    float echo = exp(-abs(v - echoAt) * 45.0) * 0.7;
    vec3 waves = vec3(ripple(v, a, t, 0.0), ripple(v, a, t, 0.05), ripple(v, a, t, 0.1));
    float fade = 1.0 - v;
    vec3 tint = vertexColor.rgb;
    vec3 color = tint * (line * 1.6 + echo) + vec3(line * line * 0.5) + waves * body * fade * 1.3 + tint * body * fade * 0.35;
    float amount = line + echo + body * fade * (0.45 + 0.9 * max(waves.r, max(waves.g, waves.b)));
    amount = clamp(amount, 0.0, 1.0) * vertexColor.a * linear_fog_fade(vertexDistance, FogStart, FogEnd);
    fragColor = vec4(color, amount) * ColorModulator;
}
