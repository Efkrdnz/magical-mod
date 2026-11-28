#version 150

#moj_import <minecraft:fog.glsl>
#moj_import <magical:blast.glsl>

// The matter a magical explosion leaves hanging: alpha-blended, so it can be dark - the one part of
// a blast that is not light. Kinds (MagicExplosionRenderer): 0 a puff of cloud, 1 a dome (spray,
// mist or a shadow sphere), 2 the dust skirt on the ground, 3 a stem. The parameter is how much the
// fire still under-lights it, 0..1.

uniform float GameTime;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in vec2 texCoord0;
in vec4 vertexColor;
in float vertexDistance;

out vec4 fragColor;

const float PUFF = 1.0 / 1.15;

void main() {
    BlastQuad b = blastDecode(texCoord0);
    float t = GameTime * 24000.0;
    vec2 p = b.q * 2.0 - 1.0;
    float r = length(p);
    if (vertexColor.a < 0.004) {
        discard;
    }
    vec3 tint = vertexColor.rgb;
    float lit = b.param;
    vec3 color = tint;
    float alpha = 0.0;

    if (b.kind < 0.5) {
        // A puff: billowing, lit from above and, while the fire lasts, warmed from below.
        vec2 sp = p / PUFF;
        float d = length(sp);
        // Past this no boiling of the edge (at most 0.375 in) leaves any density: skip the noise.
        if (d > 1.36) {
            discard;
        }
        float z = sqrt(max(0.0, 1.0 - min(1.0, d * d)));
        float n = blastBillow(vec3(sp * 1.3, z) + vec3(b.seed * 3.7, b.seed * 1.9, 0.0) + vec3(0.0, -t * 0.012, t * 0.006));
        float edge = d + (n - 0.5) * 0.75;
        float density = 1.0 - smoothstep(0.5, 0.98, edge);
        float light = 0.5 + 0.45 * b.q.y + 0.35 * n;
        color = tint * light + vec3(1.0, 0.55, 0.2) * lit * (1.0 - b.q.y) * 0.45;
        alpha = density * (0.55 + 0.45 * n);
    } else if (b.kind < 1.5) {
        // A dome: thin in the middle, thick at the limb, the way a shell of spray reads.
        vec2 sp = p / PUFF;
        float d = length(sp);
        if (d > 1.08) {
            discard;
        }
        float z = sqrt(max(0.0, 1.0 - min(1.0, d * d)));
        float n = blastFbm(vec3(sp * 3.0, z * 2.0) + vec3(b.seed, 0.0, t * 0.01));
        float limb = 0.22 + 0.78 * pow(1.0 - z, 2.0);
        float mask = 1.0 - smoothstep(0.92, 1.02, d + (n - 0.5) * 0.12);
        color = tint * (0.75 + 0.35 * b.q.y + 0.2 * n);
        alpha = mask * limb * (0.65 + 0.35 * n);
    } else if (b.kind < 2.5) {
        // The dust skirt: a rolling ring of dust thrown out along the ground.
        if (r < 0.35 || r > 1.0) {
            discard;
        }
        float a = atan(p.y, p.x);
        float n = blastBillow(vec3(cos(a) * 2.2 + b.seed, sin(a) * 2.2, r * 3.0 - t * 0.02));
        float ring = smoothstep(0.35, 0.82, r) * (1.0 - smoothstep(0.84, 1.0, r));
        color = tint * (0.65 + 0.45 * n);
        alpha = ring * (0.35 + 0.65 * n);
    } else if (b.kind > 4.5) {
        // A black hole: nothing comes out of it, so it is simply black, with an edge a pixel or two soft.
        float edge = fwidth(r) * 1.5;
        color = vec3(0.0);
        alpha = 1.0 - smoothstep(0.86 - edge, 0.86 + edge, r);
    } else if (b.kind > 3.5) {
        // A wall of water: churning, white where it breaks at its crest, thin at its foot.
        float n = blastBillow(vec3(b.q.x * 6.0 + b.seed, b.q.y * 2.5 - t * 0.05, b.seed * 0.3));
        float crest = smoothstep(0.55, 0.95, b.q.y + (n - 0.5) * 0.35);
        float body = smoothstep(0.0, 0.25, b.q.y) * (1.0 - smoothstep(0.92, 1.0, b.q.y + (n - 0.5) * 0.3));
        color = mix(tint * (0.7 + 0.4 * n), vec3(0.95, 0.98, 1.0), crest);
        alpha = body * (0.45 + 0.4 * n + 0.3 * crest);
    } else {
        // A stem: a rising column of cloud, thickest at its middle.
        float across = b.q.y * 2.0 - 1.0;
        float n = blastBillow(vec3(across * 1.6 + b.seed, b.q.x * 5.0 - t * 0.03, b.seed * 0.7));
        float density = exp(-across * across * 3.0) * (0.45 + 0.75 * n) * smoothstep(0.0, 0.08, b.q.x) * (1.0 - smoothstep(0.85, 1.0, b.q.x));
        color = tint * (0.6 + 0.4 * n) + vec3(1.0, 0.55, 0.2) * lit * (1.0 - b.q.x) * 0.35;
        alpha = density;
    }
    alpha = clamp(alpha, 0.0, 1.0) * vertexColor.a;
    vec4 fogged = linear_fog(vec4(color, alpha), vertexDistance, FogStart, FogEnd, FogColor);
    fragColor = fogged * ColorModulator;
}
