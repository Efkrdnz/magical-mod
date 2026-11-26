#version 150

#moj_import <magical:primordial.glsl>

// Dawn's sun on a billboard turned to the eye. texCoord0 is in sun radii (the disc is r < 1, the
// corona runs out to the billboard's edge). Blended premultiplied: the plain sun is light all the way
// through and covers what is behind its disc; the Black Sun's disc is a true black that takes the sky,
// ringed by a hairline of white and a pale corona, the way an eclipse is.
//
// vertexColor: r = black (0 or 1), g = visibility, b = how low it stands (1 on the horizon, redder).

uniform float GameTime;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

const vec3 CORE = vec3(1.0, 0.93, 0.74);
const vec3 LIMB = vec3(1.0, 0.52, 0.12);
const vec3 GOLD = vec3(1.0, 0.74, 0.32);
const vec3 FLAME = vec3(1.0, 0.36, 0.10);
const vec3 SILVER = vec3(0.88, 0.92, 1.0);
const vec3 CRIMSON = vec3(0.95, 0.06, 0.12);

void main() {
    vec2 q = texCoord0;
    float r = length(q);
    float t = GameTime * 24000.0;
    float black = vertexColor.r;
    float vis = vertexColor.g;
    float low = vertexColor.b;
    vec2 dir = q / max(r, 1.0e-4);

    vec3 light = vec3(0.0);
    float cover = 0.0;

    // The corona: streamers that turn slowly, fine radial rays, a tight inner glow.
    float out1 = max(r - 1.0, 0.0);
    float streamers = pFbm3(vec3(dir * 2.1, t * 0.0009));
    float rays = pNoise3(vec3(dir * 26.0, t * 0.002));
    float corona = exp(-out1 * 1.7) * (0.25 + 1.1 * pow(streamers, 2.6)) + exp(-out1 * 7.0) * 0.7;
    corona += exp(-out1 * 2.4) * pow(rays, 6.0) * 0.9;
    corona *= 1.0 - smoothstep(3.0, 4.4, r);
    vec3 coronaColour = mix(GOLD, mix(FLAME, LIMB, 0.5), low * 0.6);
    coronaColour = mix(coronaColour, SILVER, black);
    float coronaGain = mix(0.85, 1.35, black);
    if (r > 0.98) {
        light += coronaColour * corona * coronaGain;
    }

    // Prominences: tongues of flame standing off the limb.
    if (r > 0.97 && r < 1.45) {
        float tongue = pFbm3(vec3(dir * 4.2, out1 * 5.0 - t * 0.012));
        float stand = smoothstep(0.6, 0.74, tongue) * (1.0 - smoothstep(1.02, 1.4, r));
        light += mix(FLAME, CRIMSON, black) * stand * (1.6 + black);
    }

    // The chromosphere: a thin bright ring right at the limb.
    float chromo = exp(-pow((r - 1.0) / 0.014, 2.0));
    light += mix(mix(FLAME, vec3(1.0, 0.75, 0.5), 0.5), vec3(1.0), black) * chromo * (1.2 + 1.6 * black);

    if (r < 1.0) {
        float edge = smoothstep(1.0, 0.985, r);
        if (black > 0.5) {
            // The disc takes everything; a thin bead of light where the rim catches.
            float bead = exp(-pow((r - 0.99) / 0.008, 2.0)) * (0.6 + 0.4 * pNoise2(vec2(atan(q.y, q.x) * 9.0, t * 0.05)));
            light = light * (1.0 - edge) + vec3(1.0) * bead;
            cover = edge;
        } else {
            float mu = sqrt(max(0.0, 1.0 - r * r));
            vec3 sphere = vec3(q, mu);
            // A slow turn, so the surface moves under the eye.
            float spin = t * 0.0015;
            vec3 surf = vec3(sphere.x * cos(spin) + sphere.z * sin(spin), sphere.y, -sphere.x * sin(spin) + sphere.z * cos(spin));
            vec2 cell = pCell3(surf * 13.0 + vec3(0.0, 0.0, t * 0.01));
            float granule = smoothstep(0.0, 0.35, cell.y - cell.x);
            float spotField = pFbm3(surf * 2.3 + vec3(5.1, 1.3, t * 0.0004));
            float penumbra = smoothstep(0.66, 0.72, spotField);
            float umbra = smoothstep(0.73, 0.78, spotField);
            float faculae = smoothstep(0.55, 0.62, pFbm3(surf * 4.0 + 9.0)) * (1.0 - mu);
            float limbDark = 0.32 + 0.68 * pow(mu, 0.55);
            vec3 colour = mix(LIMB, CORE, pow(mu, 0.7));
            colour = mix(colour, FLAME, low * 0.45);
            float lum = limbDark * (0.82 + 0.28 * granule) + faculae * 0.25;
            lum *= 1.0 - 0.45 * penumbra - 0.45 * umbra;
            vec3 disc = colour * lum * 1.2;
            light = light * (1.0 - edge) + disc * edge;
            cover = edge;
        }
    }

    // A soft bloom far out, so the sun lights the air it hangs in.
    float bloom = exp(-out1 * 0.9) * (1.0 - smoothstep(3.2, 4.4, r));
    light += mix(GOLD, SILVER, black) * bloom * mix(0.12, 0.05, black);

    fragColor = vec4(light * vis, clamp(cover, 0.0, 1.0) * vis);
}
