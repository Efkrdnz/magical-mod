#version 150

// Additive light for the Primordials' small pieces. The kind is the whole part of u over 4 (each
// kind's u runs kind*4 - 1 .. kind*4 + 1); v runs -1..1 across a billboard and 0..1 along a beam.
// Kinds: 0 FLASH, 1 BEAM, 2 SPARK, 3 SHAFT, 4 SEAM (a standing plane, v from its foot up), 5 AURORA
// (a standing curtain, u along it and v from its foot up).
// vertexColor is the tint, its alpha the strength.

uniform float GameTime;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    float kind = floor((texCoord0.x + 1.0) / 4.0);
    vec2 p = vec2(texCoord0.x - kind * 4.0, texCoord0.y);
    float shape;
    if (kind < 0.5) {
        // FLASH: a soft disc with a white-hot heart.
        float d = length(p);
        shape = exp(-d * d * 3.0) + exp(-d * d * 30.0) * 1.5;
        shape *= 1.0 - smoothstep(0.85, 1.0, d);
    } else if (kind < 1.5) {
        // BEAM: a ribbon, bright down its spine, fading toward its far end.
        shape = exp(-p.x * p.x * 9.0) * (0.35 + 0.65 * (1.0 - p.y)) + exp(-p.x * p.x * 90.0) * 0.8;
    } else if (kind < 2.5) {
        // SPARK: a point with a four-pointed glint.
        vec2 a = abs(p);
        float d = length(p);
        shape = exp(-d * d * 14.0) + (exp(-a.x * 30.0) * exp(-a.y * 3.0) + exp(-a.y * 30.0) * exp(-a.x * 3.0)) * 0.5;
        shape *= 1.0 - smoothstep(0.9, 1.0, d);
    } else if (kind < 3.5) {
        // SHAFT: a broad soft shaft of light with no spine, thin at its source, fuller where it lands.
        shape = exp(-p.x * p.x * 3.5) * (0.25 + 0.75 * p.y) * smoothstep(0.0, 0.08, p.y);
    } else if (kind > 4.5) {
        // AURORA: a curtain of light, sharp-footed and fraying upward, in rays that drift along it;
        // moss green at its foot and gold above, the colour of the first life.
        float t = GameTime * 24000.0;
        float rays = 0.55 + 0.45 * sin(p.x * 37.0 + sin(p.x * 11.0 - t * 0.03) * 3.0 + t * 0.05);
        float fine = 0.6 + 0.4 * sin(p.x * 131.0 - t * 0.11);
        float foot = smoothstep(0.0, 0.06, p.y) * exp(-p.y * 2.2);
        float body = foot * rays * fine;
        float ends = 1.0 - smoothstep(0.9, 1.0, abs(p.x));
        vec3 colour = mix(vec3(0.4, 1.0, 0.55), vec3(1.0, 0.85, 0.45), clamp(p.y * 1.6, 0.0, 1.0));
        fragColor = vec4(colour * body * ends * 1.3, vertexColor.a);
        return;
    } else {
        // SEAM: a standing sheet of heat (u along it, v from its foot up): a blinding white edge at its
        // foot, and above it tongues of orange flame that lick up unevenly and flicker, soft at the ends.
        float t = GameTime * 24000.0;
        float ends = 1.0 - smoothstep(0.85, 1.0, abs(p.x));
        float edge = exp(-p.y * 22.0) * 2.4;
        float lick = 0.5 + 0.5 * sin(p.x * 83.0 + sin(p.x * 23.0 + t * 0.21) * 2.0 - t * 0.33);
        float reach = 0.25 + 0.75 * lick * lick;
        float tongue = smoothstep(reach, reach * 0.3, p.y) * (0.55 + 0.45 * sin(p.x * 211.0 + t * 1.3));
        float body = tongue * 0.75 * (1.0 - p.y);
        shape = ends * (edge + body);
        vec3 flame = mix(vec3(1.0, 0.42, 0.1), vec3(1.0, 0.86, 0.6), clamp(edge, 0.0, 1.0));
        fragColor = vec4(mix(flame, vec3(1.0), clamp(shape - 1.2, 0.0, 1.0) * 0.7) * shape, vertexColor.a);
        return;
    }
    vec3 heart = mix(vertexColor.rgb, vec3(1.0), clamp(shape - 1.0, 0.0, 1.0) * 0.6);
    fragColor = vec4(heart * shape, vertexColor.a);
}
