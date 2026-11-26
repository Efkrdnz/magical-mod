#version 150

#moj_import <magical:primordial.glsl>

// The Deep: its water and what is seen in it, blended over the world (straight alpha).
//
// Kinds: 0 SURFACE (the sea's top, or a channel's: depth-shaded from the terrain depth copy, waves
// of ripples, a foam rim at edge = 1 and on crests, glints and screen-locked caustics; from below,
// a dark ceiling with Snell's window of bright sky over the eye; flag 2 makes it Still Water's
// mirror), 1 CURTAIN (the side of the sea at its rim: coord = along, height share), 2 WAVE (the
// Brine Wall's body: coord = along, height as a share of the crest's; crest = foam),
// 3 SERPENT (a dark ribbon: coord = along 0..1, across -1..1), 4 BONE (one tooth: coord = across
// -1..1, height 0..1), 5 INK (a bloom of dark water: coord -1..1).
// tint.rgb is the sky's colour for kinds 0..2, so the water is lit as the world is; alpha the strength.

uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
uniform float GameTime;

in vec3 ray;
in vec2 coord;
in vec4 tint;
flat in float kind;
in float edge;
in float crest;
flat in float flags;
flat in mat4 invProj;
flat in mat4 invView;

out vec4 fragColor;

const vec3 SHALLOW = vec3(0.34, 0.70, 0.76);
const vec3 TEAL = vec3(0.737, 0.847, 0.910);
const vec3 ABYSS = vec3(0.043, 0.165, 0.208);
const vec3 FOAM = vec3(0.92, 0.97, 1.0);

/** How far the terrain behind this pixel is from the eye. */
float terrainDistance() {
    vec2 uv = gl_FragCoord.xy / ScreenSize;
    float depth = texture(Sampler0, uv).r;
    if (depth >= 1.0) {
        return 1.0e4;
    }
    vec4 view = invProj * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    view /= view.w;
    return length(view.xyz);
}

/** A ripple normal: a slow swell and a quick chop, finite differences of noise. */
vec3 ripple(vec2 p, float t, float strength) {
    float e = 0.35;
    vec2 a = vec2(t * 0.010, t * 0.006);
    vec2 b = vec2(-t * 0.030, t * 0.020);
    float h = pFbm2(p * 0.18 + a);
    float hx = pFbm2((p + vec2(e, 0.0)) * 0.18 + a);
    float hz = pFbm2((p + vec2(0.0, e)) * 0.18 + a);
    float c = pNoise2(p * 0.9 + b);
    float cx = pNoise2((p + vec2(e, 0.0)) * 0.9 + b);
    float cz = pNoise2((p + vec2(0.0, e)) * 0.9 + b);
    vec2 g = vec2(hx - h, hz - h) * 2.2 + vec2(cx - c, cz - c) * 0.6;
    return normalize(vec3(-g.x * strength, 1.0, -g.y * strength));
}

/** How much of the world's light there is, from the sky's colour: 1 at noon, low at midnight. */
float daylight() {
    return mix(0.16, 1.0, smoothstep(0.06, 0.5, dot(tint.rgb, vec3(0.3, 0.5, 0.2))));
}

void surface(float t) {
    vec3 d = normalize(ray);
    bool mirror = mod(flags, 4.0) >= 2.0;
    bool depthOk = mod(flags, 2.0) >= 1.0;
    float day = daylight();
    // Blocks a pixel covers: far water is smoothed rather than left to alias into speckle.
    float spread = length(fwidth(coord));
    float near = 1.0 - smoothstep(0.15, 0.9, spread);
    vec3 n = ripple(coord, t, (mirror ? 0.06 : 1.0) * mix(0.25, 1.0, near));
    vec2 s = (gl_FragCoord.xy - 0.5 * ScreenSize) / ScreenSize.y;

    if (ray.y > 0.0) {
        // From below: a dark ceiling, and over the eye the window the whole sky is squeezed into.
        float up = d.y + (n.x + n.z) * 0.05;
        float window = smoothstep(0.62, 0.70, up);
        float caustic = pCaustic(coord * 0.06, t);
        vec3 inside = mix(TEAL, tint.rgb * 1.3 + 0.1, 0.55) * day + caustic * 0.25 * day;
        vec3 colour = mix(ABYSS * (0.6 + 0.8 * day), inside, window);
        colour += vec3(0.8, 0.95, 1.0) * exp(-pow((up - 0.66) / 0.025, 2.0)) * 0.5 * day;
        fragColor = vec4(colour, (0.8 + 0.15 * window) * tint.a);
        return;
    }

    float thick = depthOk ? clamp(terrainDistance() - length(ray), 0.0, 80.0) : 14.0;
    float k = 1.0 - exp(-thick * 0.085);
    if (mod(flags, 8.0) >= 4.0) {
        // Undertow's channels: an abyss, however little ground is under them.
        k = max(k, 0.9);
    }
    vec3 water = mix(SHALLOW, ABYSS, k);
    float facing = clamp(dot(-d, n), 0.0, 1.0);
    float fresnel = 0.02 + 0.98 * pow(1.0 - facing, 5.0);
    vec3 r = reflect(d, n);
    vec3 sky = mix(tint.rgb * 0.7 + 0.04, tint.rgb, clamp(r.y * 2.0, 0.0, 1.0));
    vec3 colour;
    float alpha;
    if (mirror) {
        // Still Water: a mirror of the sky, held to the screen, with the night's stars in it.
        float night = 1.0 - smoothstep(0.2, 0.6, day);
        vec3 mirrored = sky + vec3(0.85, 0.9, 1.0) * pStars(s * vec2(1.0, -1.0), 70.0, 7.0, 0.1, t) * night;
        colour = mix(water * day * 0.5, mirrored, 0.6 + 0.4 * fresnel);
        alpha = 0.92;
    } else {
        float caustic = pCaustic(s * 2.6 + coord * 0.015, t) * (1.0 - k) * near;
        float sparkle = pNoise2(coord * 0.9 + t * 0.04) * pNoise2(coord * 1.4 - t * 0.03);
        float glint = smoothstep(0.5, 0.72, sparkle) * near * (0.3 + fresnel);
        colour = mix(water * day, sky, fresnel) + TEAL * caustic * 0.25 * day + FOAM * glint * 0.5 * day;
        alpha = mix(0.52, 0.93, k) + fresnel * 0.25;
    }
    float grain = pNoise2(coord * 0.6 + t * 0.02);
    float foam = smoothstep(0.92, 0.99, edge + (grain - 0.5) * 0.06) + crest * smoothstep(0.45, 0.8, grain);
    foam = clamp(foam, 0.0, 1.0);
    colour = mix(colour, FOAM * (0.25 + 0.75 * day), foam * 0.85);
    fragColor = vec4(colour, clamp(max(alpha, foam * 0.95), 0.0, 1.0) * tint.a);
}

void main() {
    float t = GameTime * 24000.0;
    if (kind < 0.5) {
        surface(t);
        return;
    }
    float day = daylight();
    if (kind < 1.5) {
        // The sea's side: dark at its foot, clearing toward the top, sheets of water running down
        // and a band of spray where it breaks over the rim.
        float h = coord.y;
        float sheets = 0.6 + 0.4 * pNoise2(vec2(coord.x * 0.5, h * 6.0 + t * 0.08));
        vec3 colour = mix(ABYSS, SHALLOW, h * 0.7) * day * sheets;
        float spray = smoothstep(0.88, 1.0, h + (pNoise2(vec2(coord.x * 0.8, t * 0.05)) - 0.5) * 0.1);
        colour = mix(colour, FOAM * (0.3 + 0.7 * day), spray);
        fragColor = vec4(colour, (0.55 + 0.35 * h + spray * 0.3) * tint.a);
        return;
    }
    if (kind < 2.5) {
        // The Brine Wall: dark at its foot, glass-green toward its crest, streaks running up its face,
        // foam over the curl of its lip and where it breaks on the ground.
        float h = coord.y;
        float streak = 0.75 + 0.25 * pNoise2(vec2(coord.x * 0.35, h * 9.0 - t * 0.12));
        vec3 colour = mix(ABYSS * 1.3, mix(SHALLOW, vec3(0.5, 0.85, 0.78), 0.4), smoothstep(0.05, 0.9, h)) * streak * day;
        float grain = pFbm2(vec2(coord.x * 0.22, h * 5.0 + t * 0.02));
        float foam = crest * smoothstep(0.3, 0.6, grain) + (1.0 - smoothstep(0.0, 0.07, h)) * 0.7 * smoothstep(0.35, 0.7, grain);
        foam = clamp(foam, 0.0, 1.0);
        colour = mix(colour, FOAM * (0.3 + 0.7 * day), foam);
        fragColor = vec4(colour, clamp(0.58 + 0.3 * h + 0.3 * foam, 0.0, 1.0) * tint.a);
        return;
    }
    if (kind < 3.5) {
        // The serpent: never seen, only its shadow in the water.
        float across = 1.0 - coord.y * coord.y;
        float ends = smoothstep(0.0, 0.08, coord.x) * (1.0 - smoothstep(0.75, 1.0, coord.x));
        float scales = 0.85 + 0.15 * sin(coord.x * 180.0 + coord.y * 6.0);
        fragColor = vec4(vec3(0.004, 0.02, 0.026) * scales, across * ends * tint.a);
        return;
    }
    if (kind < 4.5) {
        // A tooth: pale bone, shaded round its body, darker and wet at its root.
        float girth = 1.0 - coord.x * coord.x;
        vec3 bone = mix(vec3(0.55, 0.53, 0.46), vec3(0.96, 0.94, 0.86), girth) * mix(0.55, 1.0, coord.y);
        fragColor = vec4(bone * mix(0.35, 1.0, day), tint.a);
        return;
    }
    // INK: a bloom of dark water.
    float r = length(coord);
    float cloud = pFbm2(coord * 2.5 + t * 0.03);
    float body = smoothstep(1.0, 0.3, r + (cloud - 0.5) * 0.5);
    fragColor = vec4(ABYSS * 0.3, body * 0.85 * tint.a);
}
