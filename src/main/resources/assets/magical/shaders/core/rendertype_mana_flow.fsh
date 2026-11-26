#version 150

#moj_import <minecraft:fog.glsl>

// Mana in a machine: one fragment shader for three kinds of quad, told apart by where their u starts
// (ManaFlowDraw). A cell's column (u 0..1 round it, v 0..1 up to where it is filled), a turret's muzzle
// orb (u 2..3, v 0..1 across a billboard) and the thread from the muzzle to what it has in its sights
// (u 4..5 across, v along it in blocks). Drawn additively: the colour is light, the alpha how much.

uniform float GameTime;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;

in vec2 texCoord0;
in vec4 vertexColor;
in float vertexDistance;

out vec4 fragColor;

void main() {
    float t = GameTime * 24000.0;
    vec2 uv = texCoord0;
    vec3 tint = vertexColor.rgb;
    vec3 colour;
    float amount;
    if (uv.x < 2.0) {
        // The column: a current winding up it, brightest in a meniscus where it is filled to.
        float around = uv.x * 6.2831853;
        float up = clamp(uv.y, 0.0, 1.0);
        float swirl = 0.5 + 0.5 * sin(around * 3.0 + up * 9.0 - t * 0.12);
        float rise = 0.5 + 0.5 * sin(up * 22.0 - t * 0.25 + around * 2.0);
        float body = 0.3 + 0.45 * swirl * rise;
        float meniscus = smoothstep(0.88, 1.0, up);
        colour = tint * (body + meniscus * 0.9) + vec3(meniscus * meniscus * 0.45);
        amount = body * 0.8 + meniscus;
    } else if (uv.x < 4.0) {
        // The orb: a sphere shaded in the quad, a white core, and a halo that flickers.
        vec2 s = (uv - vec2(2.5, 0.5)) * 2.0;
        float d = length(s);
        if (d > 1.0) {
            discard;
        }
        float shell = sqrt(max(0.0, 1.0 - d * d));
        float core = exp(-d * d * 9.0);
        float halo = exp(-d * 3.0) * 0.5;
        float flicker = 0.85 + 0.15 * sin(t * 0.9 + d * 10.0);
        colour = tint * (shell * 0.6 + halo) * flicker + vec3(core);
        amount = shell * 0.5 + halo + core;
    } else {
        // The thread: a hairline of dashes running out along it, toward what it is aimed at.
        float across = abs(uv.x - 4.5) * 2.0;
        float line = exp(-across * across * 10.0);
        float dash = step(0.45, fract(uv.y * 1.5 - t * 0.08));
        colour = tint * line * (0.4 + 0.6 * dash) + vec3(line * line * 0.3 * dash);
        amount = line * (0.3 + 0.7 * dash);
    }
    amount *= vertexColor.a * linear_fog_fade(vertexDistance, FogStart, FogEnd);
    fragColor = vec4(colour, clamp(amount, 0.0, 1.0)) * ColorModulator;
}
