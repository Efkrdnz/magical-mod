#version 150

#moj_import <minecraft:fog.glsl>

// The Nebula Veil: every face is a window onto a deep blue nebula, read in layers near to far -
// star specks, gas cloud, more stars, more cloud, the deep field, and a glow at infinity. Like
// the End portal, the layers are read off the screen and not the world: the nebula stays where
// it is on the screen while the block slides over it, however the viewer turns or walks, and a
// whole wall of veil shows one sky. Depth comes from each layer being drawn smaller and drifting
// slower the deeper it lies. A heartbeat rushes out of the depth toward the viewer every BEAT
// ticks, and the nearness of the player swells the veil and rings it (VeilFocus).

uniform vec2 ScreenSize;   // set by vanilla on every draw
uniform vec4 VeilFocus;    // the eyes of the player relative to the camera; w is 1 when there is one
uniform float VeilTime;    // ticks, wrapped on TIME_WRAP
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in vec3 rayPos;
in vec2 faceUv;
in float vertexDistance;
flat in vec3 faceNormal;
flat in int edgeMask;

out vec4 fragColor;

// Every noise lattice below wraps on PERIOD layer units (VeilFaces).
const float PERIOD = 2048.0;
// The clock wraps here; clouds drift exactly one PERIOD per wrap, so neither wrap shows.
const float TIME_WRAP = 192000.0;
const float DRIFT = PERIOD / TIME_WRAP;
// The heartbeat, in ticks: a lub and a dub, each a wave of light out of the depth.
const float BEAT = 80.0;
const float TAU = 6.28318530718;

const vec3 NAVY = vec3(0.008, 0.024, 0.100);
const vec3 INDIGO = vec3(0.043, 0.120, 0.360);
const vec3 AZURE = vec3(0.118, 0.420, 1.000);
const vec3 CYAN = vec3(0.247, 0.827, 1.000);
const vec3 FROST = vec3(0.780, 0.950, 1.000);
const vec3 VIOLET = vec3(0.360, 0.230, 0.840);

float hash31(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

// Value noise whose lattice wraps on `period` cells.
float noise3(vec3 p, float period) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    vec3 u = f * f * (3.0 - 2.0 * f);
    float a = hash31(mod(i, period));
    float b = hash31(mod(i + vec3(1.0, 0.0, 0.0), period));
    float c = hash31(mod(i + vec3(0.0, 1.0, 0.0), period));
    float d = hash31(mod(i + vec3(1.0, 1.0, 0.0), period));
    float e = hash31(mod(i + vec3(0.0, 0.0, 1.0), period));
    float g = hash31(mod(i + vec3(1.0, 0.0, 1.0), period));
    float h = hash31(mod(i + vec3(0.0, 1.0, 1.0), period));
    float k = hash31(mod(i + vec3(1.0, 1.0, 1.0), period));
    return mix(mix(mix(a, b, u.x), mix(c, d, u.x), u.y), mix(mix(e, g, u.x), mix(h, k, u.x), u.y), u.z);
}

float fbm3(vec3 p, float period) {
    float value = 0.0;
    float amp = 0.5;
    for (int i = 0; i < 3; i++) {
        value += noise3(p, period) * amp;
        p *= 2.0;
        period *= 2.0;
        amp *= 0.5;
    }
    return value;
}

// One layer of gas: domain-warped cloud, mostly dark gaps, with a hot core in each cloud and a
// faint lit band just inside its edge. A band at the middle density everywhere draws a web of
// lines over the whole face, which reads as caustics on ice and not as gas.
// `scale` is cells per block and must make PERIOD * scale * 0.5 a whole number.
vec4 cloud(vec3 p, float scale, vec3 drift, vec3 tint) {
    float period = PERIOD * scale;
    vec3 q = p * scale + drift * (VeilTime * DRIFT * scale);
    vec3 warp = vec3(
            noise3(q * 0.5, period * 0.5),
            noise3(q * 0.5 + vec3(31.0, 0.0, 0.0), period * 0.5),
            noise3(q * 0.5 + vec3(0.0, 0.0, 57.0), period * 0.5));
    float density = fbm3(q + (warp - 0.5) * 2.6, period);
    float body = smoothstep(0.48, 0.80, density);
    float core = smoothstep(0.66, 0.92, density);
    float edge = smoothstep(0.45, 0.52, density) * (1.0 - smoothstep(0.55, 0.64, density));
    vec3 emission = tint * (body * 0.42 + edge * 0.16) + mix(tint, FROST, 0.35) * core * 1.1;
    return vec4(emission, body * 0.55);
}

// One layer of stars across the screen, each a soft point with a faint cross glint.
float stars(vec3 p, float scale, float salt, float density, float size) {
    float period = PERIOD * scale;
    vec2 t = p.xy * scale;
    vec2 cell = floor(t);
    vec2 f = fract(t);
    vec3 key = vec3(mod(cell, period), salt);
    if (hash31(key) < 1.0 - density) {
        return 0.0;
    }
    vec2 centre = 0.25 + 0.5 * vec2(hash31(key + 17.0), hash31(key + 41.0));
    vec2 d = abs(f - centre);
    // Never thinner than a pixel, or the far stars crawl as the view moves.
    float radius = max(size, length(fwidth(t)) * 0.9);
    float core = smoothstep(radius, 0.0, length(d));
    float glint = exp(-d.x * 60.0) * exp(-d.y * 9.0) + exp(-d.y * 60.0) * exp(-d.x * 9.0);
    float twinkle = 0.65 + 0.35 * sin(VeilTime * (0.05 + 0.08 * hash31(key + 5.0)) + hash31(key + 9.0) * TAU);
    return (core + glint * 0.25 * step(0.6, hash31(key + 23.0))) * twinkle;
}

// How hard a heartbeat wave lights a layer at normalised depth `depth` (0 the face, 1 the deep).
// The front leaves the deep at `start` of the beat and reaches the face SWEEP of a beat later.
float wave(float depth, float phase, float start) {
    const float SWEEP = 0.38;
    float run = (phase - start) / SWEEP;
    if (run < 0.0 || run > 1.25) {
        return 0.0;
    }
    float front = 1.0 - run;
    return exp(-pow((depth - front) * 4.5, 2.0)) * (1.0 - smoothstep(0.9, 1.25, run));
}

void main() {
    vec3 dir = normalize(rayPos);
    // Where this pixel is on the screen, in screen heights from the middle: the layers are read
    // here, which is what keeps the nebula still on the screen as the block moves across it.
    vec2 screen = (gl_FragCoord.xy - 0.5 * ScreenSize) / ScreenSize.y;
    // How square-on the face is seen: 1 face-on, toward 0 at a grazing angle.
    float facing = max(-dot(dir, faceNormal), 0.0);

    float phase = mod(VeilTime, BEAT) / BEAT;
    float breath = 0.92 + 0.08 * sin(phase * TAU);

    // The nearness of the player: a swell within nine blocks and rings within five.
    float near = VeilFocus.w > 0.5 ? length(rayPos - VeilFocus.xyz) : 1000.0;
    float swell = smoothstep(9.0, 1.5, near) * 0.5;

    // Layers, near to far: how deep each lies, then what is there. A screen height spans more of
    // a deeper layer, so its clouds and stars come out smaller, as they would further away.
    const int LAYERS = 7;
    float depths[LAYERS] = float[](0.35, 1.5, 2.5, 4.0, 10.0, 12.0, 40.0);

    vec3 color = vec3(0.0);
    float through = 1.0;
    for (int i = 0; i < LAYERS; i++) {
        float d = depths[i];
        vec3 p = vec3(screen * (6.0 + 1.4 * d), d * 7.31);
        float depth = log2(d + 1.0) / log2(41.0);
        float pulse = 1.0 + 0.9 * wave(depth, phase, 0.0) + 0.55 * wave(depth, phase, 0.17);
        // Nearer is colder and brighter: cyan at the face, azure in the middle, indigo deep.
        vec3 tint = mix(mix(CYAN, AZURE, smoothstep(0.0, 0.5, depth)), INDIGO * 1.6, smoothstep(0.5, 1.0, depth));
        tint = mix(tint, FROST, swell * (1.0 - depth) * 0.5);
        vec4 layer;
        if (i == 0) {
            layer = vec4(FROST * stars(p, 3.0, 1.0, 0.10, 0.05), 0.0);
        } else if (i == 1) {
            layer = cloud(p, 0.5, vec3(1.0, 0.0, 0.0), tint) * vec4(vec3(0.75), 0.7);
        } else if (i == 2) {
            layer = vec4(mix(FROST, CYAN, 0.4) * stars(p, 1.5, 2.0, 0.16, 0.06), 0.0);
        } else if (i == 3) {
            layer = cloud(p, 0.25, vec3(0.0, 0.0, -1.0), mix(tint, VIOLET, 0.18)) * vec4(vec3(0.8), 1.0);
        } else if (i == 4) {
            layer = vec4(mix(CYAN, AZURE, 0.5) * stars(p, 0.75, 3.0, 0.22, 0.07), 0.0);
        } else if (i == 5) {
            layer = cloud(p, 0.125, vec3(-1.0, 1.0, 0.0), mix(tint, VIOLET, 0.3));
        } else {
            layer = vec4(AZURE * 0.8 * stars(p, 0.25, 4.0, 0.30, 0.08), 0.0);
        }
        color += through * layer.rgb * pulse;
        through *= 1.0 - layer.a;
    }

    // Infinity: the slowest, broadest swell of colour behind everything.
    float deep = noise3(vec3(screen * 2.5, 3.0) + vec3(0.0, VeilTime * 0.0004, 0.0), PERIOD);
    vec3 field = mix(NAVY * 0.6, INDIGO * 0.8, smoothstep(0.3, 0.9, deep)) + VIOLET * pow(deep, 5.0) * 0.18;
    color += through * field * (1.0 + 0.5 * wave(1.0, phase, 0.0));
    color *= breath * (1.0 + 0.6 * swell);

    // Rings out from the player, on the face itself.
    float ring = pow(0.5 + 0.5 * sin(near * 7.0 - VeilTime * 0.45), 6.0) * smoothstep(5.0, 0.8, near);
    color += FROST * ring * 0.35;

    // At a grazing angle the face takes on a sheen, so the silhouette of the cube burns cold blue.
    color += AZURE * pow(1.0 - facing, 4.0) * 0.3;

    // The rim along every open edge, flaring as each heartbeat reaches the face.
    float edge = 10.0;
    if ((edgeMask & 1) != 0) edge = min(edge, faceUv.x);
    if ((edgeMask & 2) != 0) edge = min(edge, 1.0 - faceUv.x);
    if ((edgeMask & 4) != 0) edge = min(edge, faceUv.y);
    if ((edgeMask & 8) != 0) edge = min(edge, 1.0 - faceUv.y);
    float surface = 1.0 + 1.2 * (wave(0.0, phase, 0.0) + 0.6 * wave(0.0, phase, 0.17));
    float rim = (exp(-edge * 22.0) * 0.8 + exp(-edge * 6.0) * 0.12) * surface;
    color = mix(color, color * 0.6, exp(-edge * 6.0) * 0.5) + mix(CYAN, FROST, 0.5) * rim;

    // Roll the highlights off instead of clipping them, so hot spots stay blue and not white.
    color = 1.0 - exp(-color);

    fragColor = linear_fog(vec4(color, 1.0) * ColorModulator, vertexDistance, FogStart, FogEnd, FogColor);
}
