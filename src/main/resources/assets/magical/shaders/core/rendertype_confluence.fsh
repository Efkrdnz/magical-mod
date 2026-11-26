#version 150

#moj_import <minecraft:fog.glsl>

// The Confluence's one fragment shader. Every quad says what it is by where its UV starts
// (ConfluenceRenderer): the kind is floor(u / 2) and a per-object seed floor(v / 2), the rest of
// each is the quad's own 0..1. Kinds: 0 an orb, 1 the heart (both spheres faked on a billboard),
// 2 a trail (u head to tail), 3 an emission shell (a ring at the edge of its quad), 4 a merge
// flash, 5 a jet (u from the heart outward). Additive: colour is light, alpha how much of it.

uniform float GameTime;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;

in vec2 texCoord0;
in vec4 vertexColor;
in float vertexDistance;

out vec4 fragColor;

const float ORB_SPHERE = 1.0 / 2.4;
const float CORE_SPHERE = 1.0 / 2.2;
const float SHELL_RING = 1.0 / 1.08;

void main() {
    float t = GameTime * 24000.0;
    float kind = floor(texCoord0.x * 0.5);
    float seed = floor(texCoord0.y * 0.5);
    vec2 q = vec2(texCoord0.x - 2.0 * kind, texCoord0.y - 2.0 * seed);
    vec2 p = q * 2.0 - 1.0;
    float r = length(p);
    vec3 tint = vertexColor.rgb;
    vec3 color;
    float amount;
    if (kind < 0.5) {
        // An orb: plasma swirling over a lit sphere, a white-hot heart, a glow round it.
        float s = ORB_SPHERE;
        if (r < s) {
            vec2 sp = p / s;
            float z = sqrt(max(0.0, 1.0 - dot(sp, sp)));
            float swirl = 0.5 + 0.5 * sin(atan(sp.y, sp.x) * 3.0 + (1.0 - z) * 9.0 - t * 0.25 + seed * 1.7);
            float rim = pow(1.0 - z, 3.0);
            color = tint * (0.5 + 0.6 * swirl) * (0.6 + 0.4 * z) + tint * rim * 1.3 + vec3(pow(z, 6.0));
            amount = 0.95;
        } else {
            float glow = exp(-(r - s) * 9.0) * 0.6;
            color = tint;
            amount = glow;
        }
    } else if (kind < 1.5) {
        // The heart: a dark well of rotating filaments behind a bright rim, white at its centre,
        // with rays round it.
        float s = CORE_SPHERE;
        float a = atan(p.y, p.x);
        if (r < s) {
            vec2 sp = p / s;
            float z = sqrt(max(0.0, 1.0 - dot(sp, sp)));
            float filaments = pow(0.5 + 0.5 * sin(a * 5.0 + z * 14.0 - t * 0.12), 4.0)
                            + pow(0.5 + 0.5 * sin(-a * 3.0 + z * 9.0 + t * 0.09), 6.0);
            float rim = pow(1.0 - z, 2.5);
            color = vec3(0.12, 0.03, 0.2) + tint * filaments * 0.55 * z + vec3(1.0, 0.45, 0.85) * rim * 1.4 + vec3(pow(z, 10.0) * 1.2);
            amount = 0.97;
        } else {
            float rays = pow(0.5 + 0.5 * sin(a * 12.0 + t * 0.05), 6.0) * exp(-(r - s) * 5.0);
            float glow = exp(-(r - s) * 7.0) * 0.7;
            color = mix(vec3(1.0, 0.45, 0.85), tint, 0.5);
            amount = glow + rays * 0.5;
        }
    } else if (kind < 2.5) {
        // A trail: a soft streak, brightest at its head, gone at its tail.
        float across = q.y * 2.0 - 1.0;
        float core = exp(-across * across * 6.0) * pow(1.0 - q.x, 1.5);
        color = tint + vec3(core * 0.3);
        amount = core;
    } else if (kind < 3.5) {
        // An emission shell: a thin ring, red running a little ahead of blue.
        float ring = SHELL_RING;
        vec3 band = vec3(exp(-abs(r - ring - 0.01) * 60.0), exp(-abs(r - ring) * 60.0), exp(-abs(r - ring + 0.01) * 60.0));
        float halo = exp(-abs(r - ring) * 12.0) * 0.3;
        float fill = smoothstep(ring, 0.0, r) * 0.05;
        color = tint * (halo + fill) + band;
        amount = max(band.r, max(band.g, band.b)) + halo + fill;
    } else if (kind < 4.5) {
        // A merge flash: a round glow crossed by two spikes.
        float glow = exp(-r * 6.0);
        float spikes = exp(-abs(p.x) * 40.0) * exp(-abs(p.y) * 3.0) + exp(-abs(p.y) * 40.0) * exp(-abs(p.x) * 3.0);
        color = tint * glow + vec3(spikes + glow * glow);
        amount = glow + spikes;
    } else {
        // A jet: a white thread in a coloured sheath, flickering as it runs out.
        float across = q.y * 2.0 - 1.0;
        float thread = exp(-across * across * 18.0);
        float sheath = exp(-across * across * 4.0) * 0.5;
        float flicker = 0.7 + 0.3 * sin(q.x * 30.0 - t * 0.9);
        float fade = pow(1.0 - q.x, 0.7);
        color = tint * sheath + vec3(thread);
        amount = (thread + sheath) * fade * flicker;
    }
    amount = clamp(amount, 0.0, 1.0) * vertexColor.a * linear_fog_fade(vertexDistance, FogStart, FogEnd);
    fragColor = vec4(color, amount) * ColorModulator;
}
