#version 150

#moj_import <minecraft:fog.glsl>

// The Rift Shard's inside. Like the Nebula Veil it is read off the screen, not the crystal, so it
// stays still while the crystal turns and the viewer walks: a kaleidoscope of prismatic lattice
// and rings folded six ways. Each facet sees it bent by its own offset and zoom, as though the
// crystal were refracting one field through every face at once, which is what makes it read as
// cut glass with something behind it rather than a painted gem. The facet edges and the grazing
// faces burn white.

uniform float GameTime;
uniform vec2 ScreenSize;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in vec3 rayPos;
in vec2 corner;
in float vertexDistance;
flat in vec3 facetNormal;
flat in float splinter;

out vec4 fragColor;

const float TAU = 6.2831853;

vec3 spectrum(float t) {
    return 0.5 + 0.5 * cos(TAU * (t + vec3(0.0, 0.33, 0.67)));
}

float hash(vec3 n) {
    return fract(sin(dot(n, vec3(12.9898, 78.233, 37.719))) * 43758.5453);
}

vec3 field(vec2 p, float t, float seed) {
    float r = length(p);
    float sector = TAU / 6.0;
    float a = mod(atan(p.y, p.x) + t * 0.004 + seed * TAU, sector);
    a = abs(a - sector * 0.5);
    vec2 q = vec2(cos(a), sin(a)) * r;
    float lattice = 0.0;
    for (int i = 0; i < 3; i++) {
        float k = 9.0 + float(i) * 7.0;
        float l = abs(sin(q.x * k + t * 0.02 * (float(i) + 1.0)) * sin(q.y * k * 0.7 - t * 0.013));
        lattice += smoothstep(0.08, 0.0, l) * (0.6 - 0.15 * float(i));
    }
    // Thin rings where the fraction turns over, and nothing between them.
    float ring = smoothstep(0.44, 0.5, abs(fract(r * 5.0 - t * 0.006 + seed) - 0.5));
    vec3 deep = mix(vec3(0.015, 0.0, 0.05), vec3(0.09, 0.02, 0.2), smoothstep(0.9, 0.0, r));
    return deep + spectrum(r * 1.6 - t * 0.003 + seed) * (lattice * 0.9 + ring * 0.5);
}

void main() {
    float t = GameTime * 24000.0;
    vec3 n = normalize(facetNormal);
    float seed = hash(floor(n * 8.0 + 0.5)) + splinter * 0.37;
    vec2 screen = (gl_FragCoord.xy - 0.5 * ScreenSize) / ScreenSize.y;
    vec2 bend = vec2(n.x + n.z * 0.6, n.y - n.z * 0.3) * 0.22;
    float zoom = 1.6 + fract(seed) * 0.8 + splinter * 1.5;
    vec3 color = field((screen + bend) * zoom, t, seed);
    // A little dispersion: red bent further than blue.
    color.r = mix(color.r, field((screen + bend * 1.1) * zoom, t, seed).r, 0.5);
    color.b = mix(color.b, field((screen + bend * 0.9) * zoom, t, seed).b, 0.5);

    vec3 view = normalize(-rayPos);
    float grazing = pow(1.0 - abs(dot(view, n)), 3.0);
    float edge = min(min(corner.x, corner.y), 1.0 - corner.x - corner.y);
    float rim = exp(-edge * 40.0);
    color += vec3(0.75, 0.86, 1.0) * rim * 0.9 + spectrum(seed + t * 0.002) * grazing * 0.5;
    color = 1.0 - exp(-color * 1.4);
    fragColor = linear_fog(vec4(color, 1.0) * ColorModulator, vertexDistance, FogStart, FogEnd, FogColor);
}
