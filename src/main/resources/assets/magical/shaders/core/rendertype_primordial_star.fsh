#version 150

#moj_import <magical:primordial.glsl>

// Doom's star: a black hole drawn on a billboard turned to the eye, with world up kept as the
// billboard's up, so the accretion disc (horizontal in the world) reads as an ellipse flattened by
// how edge-on it is seen. The far half of the disc is hidden by the shadow and bent over the top of
// it as a lensed arc; the near half crosses in front. Blended premultiplied: the shadow is a true
// black that takes what is behind it, the disc and the photon ring add light.
//
// texCoord0 is in units of the shadow's radius. vertexColor: r = 0.5 + 0.5 * sin(elevation of the
// eye above the disc's plane), g = visibility, b = heat (0 far up, 1 landing).

uniform float GameTime;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

const float INNER = 1.75;
const float OUTER = 5.4;
const vec3 HOT = vec3(1.0, 0.95, 1.0);
const vec3 WARM = vec3(0.86, 0.64, 1.0);
const vec3 DEEP = vec3(0.40, 0.10, 0.62);
const vec3 EMBER = vec3(0.78, 0.18, 0.46);

// Light from the disc at rd (shadow radii) and angle phi in its own plane; density is how much of
// what is behind the gas it hides.
vec3 disc(float rd, float phi, float t, float heat, out float density) {
    float band = smoothstep(INNER - 0.05, INNER + 0.35, rd) * (1.0 - smoothstep(OUTER - 2.2, OUTER, rd));
    if (band <= 0.0) {
        density = 0.0;
        return vec3(0.0);
    }
    // Keplerian: the inside turns faster than the outside, so the lanes shear into spirals.
    float omega = 0.05 / pow(rd, 1.5);
    float a = phi - t * omega;
    vec2 ring = vec2(cos(a), sin(a));
    float lanes = pFbm3(vec3(ring * 1.6, rd * 1.9));
    float streak = pNoise3(vec3(ring * 5.0, rd * 7.5));
    float gas = clamp(1.1 * lanes + 0.35 * streak - 0.05, 0.0, 1.0);
    float k = clamp((rd - INNER) / (OUTER - INNER), 0.0, 1.0);
    vec3 colour = mix(HOT, WARM, smoothstep(0.0, 0.35, k));
    colour = mix(colour, DEEP, smoothstep(0.3, 0.85, k));
    // Doppler: the side turning toward the eye is brighter and paler, the other dimmer and redder.
    float approach = cos(phi);
    float beam = pow(1.0 + 0.5 * approach, 2.4);
    colour = mix(colour, approach > 0.0 ? HOT : EMBER, abs(approach) * 0.35);
    float lum = band * gas * beam * (1.3 - k) * (1.05 + 0.65 * heat);
    density = band * clamp(gas * 0.7, 0.0, 0.85);
    return colour * lum;
}

void main() {
    vec2 q = texCoord0;
    float r = length(q);
    float t = GameTime * 24000.0;
    float sinE = vertexColor.r * 2.0 - 1.0;
    float vis = vertexColor.g;
    float heat = vertexColor.b;
    float side = sinE >= 0.0 ? 1.0 : -1.0;
    float e = side * max(abs(sinE), 0.045);

    vec3 light = vec3(0.0);
    float cover = 0.0;

    // A wide faint bloom round everything, swelling as it lands.
    float bloom = exp(-max(r - 1.0, 0.0) * 0.9) * (0.10 + 0.25 * heat);
    light += WARM * bloom * 0.35;

    // The far half of the disc, bent over the top of the shadow (under it, seen from below).
    float ang = atan(q.y, q.x);
    float lensBand = smoothstep(1.02, 1.12, r) * (1.0 - smoothstep(2.1, 3.0, r));
    if (lensBand > 0.0) {
        float rl = INNER + (r - 1.06) * 2.6;
        float over = smoothstep(-0.25, 0.7, sin(ang) * side);
        float under = smoothstep(-0.25, 0.7, -sin(ang) * side) * 0.35;
        float faceOn = 1.0 - 0.75 * abs(e);
        float lensDensity;
        vec3 far = disc(rl, -ang * side, t, heat, lensDensity);
        float w = lensBand * (over + under) * faceOn;
        light += far * w;
        cover = max(cover, lensDensity * w * 0.6);
    }

    // The disc itself: a plane through the hole, flattened by how edge-on it is seen.
    float z = -q.y / e;
    float rd = length(vec2(q.x, z));
    float phi = atan(z, q.x);
    float density;
    vec3 direct = disc(rd, phi, t, heat, density);
    direct *= mix(1.6, 1.0, clamp(abs(e) * 40.0, 0.0, 1.0));
    bool near = z > 0.0;

    float shadow = 1.0 - smoothstep(0.97, 1.0, r);
    if (!near) {
        light += direct * (1.0 - shadow);
        cover = max(cover, density * (1.0 - shadow));
    }

    // The shadow takes everything behind it.
    light *= 1.0 - shadow;
    cover = max(cover, shadow);

    // The photon ring: a hairline of the brightest light in the cast, hugging the black.
    float ring = exp(-pow((r - 1.03) / 0.022, 2.0));
    float ringBeam = 0.75 + 0.45 * cos(ang) * side;
    float flicker = 0.85 + 0.15 * pNoise2(vec2(ang * 6.0, t * 0.05));
    light += HOT * ring * ringBeam * flicker * (1.5 + 0.6 * heat);
    cover = max(cover, ring * 0.6);

    if (near) {
        light += direct;
        cover = max(cover, density);
    }

    float edge = 1.0 - smoothstep(4.4, 6.0, r);
    fragColor = vec4(light * vis * edge, clamp(cover, 0.0, 1.0) * vis * edge);
}
