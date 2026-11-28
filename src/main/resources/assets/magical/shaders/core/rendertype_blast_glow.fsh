#version 150

#moj_import <minecraft:fog.glsl>
#moj_import <magical:blast.glsl>

// The light of a magical explosion: additive, so colour is light and alpha how much of it.
// Kinds (MagicExplosionRenderer): 0 the flash, 1 a fireball lobe's body, 2 its white heart,
// 3 the halo round it, 4 the shock front, 5 the ring on the ground, 6 a ray, 7 a ring of glyphs,
// 8 a pillar, 9 a black hole's accretion disk (its parameter above a half: draw only the near half,
// which goes over the hole; v runs away from the eye). The parameter is the heat (1 white-hot, 0 cooled) for 1-3, unused elsewhere.

uniform float GameTime;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;

in vec2 texCoord0;
in vec4 vertexColor;
in float vertexDistance;

out vec4 fragColor;

// A lobe's sphere fills this share of its quad; the rest is room for the edge to boil.
const float SPHERE = 1.0 / 1.3;
const float SHOCK_RING = 1.0 / 1.08;
const float PI = 3.14159265;

void main() {
    BlastQuad b = blastDecode(texCoord0);
    float t = GameTime * 24000.0;
    vec2 p = b.q * 2.0 - 1.0;
    float r = length(p);
    if (vertexColor.a < 0.004) {
        discard;
    }
    vec3 tint = vertexColor.rgb;
    float heat = b.param;
    vec3 color = vec3(0.0);
    float amount = 0.0;

    if (b.kind < 0.5) {
        // The flash: a hot round glow with six thin spikes.
        float a = atan(p.y, p.x) + b.seed;
        float glow = exp(-r * 4.5);
        float spikes = pow(max(0.0, cos(a * 3.0)), 60.0) * exp(-r * 2.2);
        color = tint * glow * 1.4 + vec3(spikes + glow * glow * 1.5);
        amount = glow + spikes;
    } else if (b.kind < 3.5) {
        vec2 sp = p / SPHERE;
        float d = length(sp);
        // Where each layer can still show, the noise moving its edge in by at most 0.3: past it, or
        // for a heart gone cold, nothing is drawn and the noise is never paid for.
        float farthest = b.kind < 1.5 ? 1.32 : (b.kind < 2.5 ? 1.15 : 1.35);
        if (d >= farthest || (b.kind > 1.5 && b.kind < 2.5 && heat * heat * vertexColor.a < 0.004)) {
            discard;
        }
        {
            float z = sqrt(max(0.0, 1.0 - min(1.0, d * d)));
            vec3 at = vec3(sp * 1.6, z * 1.3) + vec3(b.seed * 7.31, b.seed * 3.17, 0.0) + vec3(0.0, -t * 0.045, t * 0.02);
            // The body boils; the heart and the halo are soft glows over it, where one fbm reads the
            // same as the billow at half its price - three overlapping quads used to pay for three.
            float n = b.kind < 1.5 ? blastBillow(at) : blastFbm(at);
            float edge = d + (n - 0.5) * 0.6;
            if (b.kind < 1.5) {
                // The body: boiling cells, dark lanes between them, bright where the sphere faces us.
                float mask = 1.0 - smoothstep(0.74, 1.02, edge);
                float lanes = smoothstep(0.18, 0.58, n);
                float bright = (0.3 + 0.95 * n) * (0.5 + 0.5 * z) * lanes;
                color = tint * bright * (0.55 + 0.75 * heat) + vec3(pow(n * z, 4.0) * heat * 0.8);
                amount = mask * (0.45 + 0.55 * heat);
            } else if (b.kind < 2.5) {
                // The heart: white-hot where it is thickest, gone once it cools.
                float mask = 1.0 - smoothstep(0.35, 0.85, edge);
                float bright = pow(z, 1.5) * (0.55 + 0.7 * n);
                color = tint * 1.3 + vec3(0.35 * heat);
                amount = mask * bright * heat * heat;
            } else {
                // The halo: a soft glow just past the edge, ragged by the same boiling.
                float glow = exp(-max(0.0, edge - 0.7) * 5.0) * (1.0 - smoothstep(1.0, 1.35, d));
                color = tint;
                amount = glow * 0.55 * (0.4 + 0.6 * heat);
            }
        }
    } else if (b.kind < 4.5) {
        // The shock front: a thin ring in the attribute's colour with only a faint fringe, a faint fill behind it.
        float core = exp(-abs(r - SHOCK_RING) * 55.0);
        vec3 fringe = vec3(exp(-abs(r - SHOCK_RING - 0.005) * 70.0), core, exp(-abs(r - SHOCK_RING + 0.005) * 70.0));
        float fill = r < SHOCK_RING ? exp(-(SHOCK_RING - r) * 7.0) * 0.18 : 0.0;
        color = tint * fill + mix(tint * core, fringe, 0.3) + vec3(core * core * 0.35);
        amount = core * 0.8 + fill;
    } else if (b.kind < 5.5) {
        // The ground ring: a band of light running out along the floor, torn into streaks.
        if (r < 0.5 || r > 1.0) {
            discard;
        }
        float a = atan(p.y, p.x);
        float streak = blastNoise(vec3(a * 7.0 + b.seed, r * 2.5, b.seed * 1.3));
        float band = smoothstep(0.5, 0.9, r) * (1.0 - smoothstep(0.9, 1.0, r));
        color = tint * (0.6 + 0.8 * streak);
        amount = band * (0.25 + 0.75 * streak) * 0.7;
    } else if (b.kind < 6.5) {
        // A ray: a white thread in a coloured sheath, thinning toward its tip.
        float across = b.q.y * 2.0 - 1.0;
        float along = b.q.x;
        float thread = exp(-across * across * 26.0);
        float sheath = exp(-across * across * 5.0) * 0.45;
        float fade = pow(1.0 - along, 1.3) * smoothstep(0.0, 0.06, along);
        color = tint * sheath + vec3(thread);
        amount = (thread + sheath) * fade;
    } else if (b.kind < 7.5) {
        // A ring of glyphs: two rules and, between them, cells of runes written in a 3x3 grid each.
        float a = atan(p.y, p.x) / (2.0 * PI) + 0.5;
        float rules = exp(-abs(r - 0.79) * 160.0) + exp(-abs(r - 0.96) * 160.0);
        float cells = 40.0;
        float cell = floor(a * cells);
        vec2 local = vec2(fract(a * cells), (r - 0.81) / 0.13);
        float glyph = 0.0;
        if (local.y > 0.0 && local.y < 1.0) {
            vec2 g = floor(local * vec2(3.0, 3.0));
            float on = step(0.45, blastHash(vec3(cell, g.x + 3.0 * g.y, b.seed)));
            vec2 inside = fract(local * 3.0);
            float dot_ = 1.0 - smoothstep(0.25, 0.42, max(abs(inside.x - 0.5), abs(inside.y - 0.5)));
            glyph = on * dot_;
        }
        color = mix(tint, vec3(1.0), 0.25);
        amount = (rules + glyph * 0.9);
    } else if (b.kind > 8.5) {
        // An accretion disk: a hot ring of matter round the hole, streaming round it, brightest at its
        // inner edge, Doppler-bright on the side coming toward us.
        if (b.param > 0.5 && b.q.y > 0.5) {
            discard;
        }
        float inner = 0.34;
        if (r < inner - 0.02 || r > 1.0) {
            discard;
        }
        float a = atan(p.y, p.x);
        float band = smoothstep(inner - 0.02, inner + 0.04, r) * (1.0 - smoothstep(0.7, 1.0, r));
        float stream = blastNoise(vec3(a * 3.0 + 6.0 / max(r, 0.2) - t * 0.35, r * 9.0, b.seed));
        float streaks = 0.45 + 0.75 * stream;
        float hot = exp(-(r - inner) * 9.0);
        float doppler = 0.65 + 0.55 * cos(a);
        color = mix(tint, vec3(1.0, 0.92, 0.8), hot * 0.7) * (0.5 + hot) * doppler;
        amount = band * streaks * (0.6 + 0.8 * hot);
    } else {
        // A pillar: a column of light, a hot thread up its middle, shimmering as it rises.
        float across = b.q.y * 2.0 - 1.0;
        float along = b.q.x;
        float shimmer = 0.65 + 0.35 * blastNoise(vec3(along * 9.0 - t * 0.25, across * 2.0, b.seed));
        float column = exp(-across * across * 5.0) * shimmer;
        float thread = exp(-across * across * 60.0);
        float fade = pow(1.0 - along, 0.8) * smoothstep(0.0, 0.05, along);
        color = tint * column + vec3(thread);
        amount = (column * 0.7 + thread) * fade;
    }
    amount = clamp(amount, 0.0, 1.0) * vertexColor.a * linear_fog_fade(vertexDistance, FogStart, FogEnd);
    fragColor = vec4(color, amount) * ColorModulator;
}
