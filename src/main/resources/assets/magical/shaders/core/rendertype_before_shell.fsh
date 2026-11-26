#version 150

#moj_import <magical:primordial.glsl>

// Before: its dome and the fronts that run under it, blended over the world (straight alpha).
//
// Kinds: 0 SHELL (the dome: coord = azimuth and latitude in radians, flags = its radius in blocks;
// nearly invisible - a faint grey film, thicker toward the silhouette from outside, over which
// half-erased glyphs scroll slowly upward, and a seam of light where it meets the ground),
// 1 FRONT (a band standing on a circle: coord = along in blocks, edge = height share; it is all but
// invisible itself and lights only the line where it cuts the ground, the terrain depth copy telling
// where that is - the thin ring of light the transmutation runs on).
// tint.rgb is ash white, alpha the strength.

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

/** How close this pixel is to where the surface it is on meets the terrain: 1 on the line. */
float groundLine(float width) {
    float behind = terrainDistance() - length(ray);
    return exp(-behind * behind / (width * width));
}

/**
 * One cell of the unreadable script: up to four strokes between points of a three by three lattice,
 * the vocabulary the sigils are drawn in, and a noise field that rubs out part of every glyph.
 */
float glyph(vec2 p) {
    vec2 cell = floor(p);
    vec2 f = fract(p);
    if (pHash12(cell + 91.7) > 0.62) {
        return 0.0;
    }
    float ink = 0.0;
    for (int i = 0; i < 4; i++) {
        float k = float(i) * 13.17;
        if (pHash12(cell + k) > 0.7) {
            continue;
        }
        vec2 a = floor(vec2(pHash12(cell + k + 3.1), pHash12(cell + k + 5.7)) * 3.0);
        vec2 b = floor(vec2(pHash12(cell + k + 7.3), pHash12(cell + k + 9.9)) * 3.0);
        if (a == b) {
            b = vec2(2.0) - a;
        }
        a = 0.2 + a * 0.3;
        b = 0.2 + b * 0.3;
        vec2 pa = f - a;
        vec2 ba = b - a;
        float s = clamp(dot(pa, ba) / max(dot(ba, ba), 1.0e-4), 0.0, 1.0);
        float d = length(pa - ba * s);
        ink = max(ink, 1.0 - smoothstep(0.03, 0.065, d));
    }
    float rub = pNoise2(p * 1.3 + vec2(7.0, 3.0));
    return ink * smoothstep(0.38, 0.62, rub);
}

void shell(float t) {
    float radius = max(flags, 1.0);
    float az = coord.x;
    float lat = coord.y;
    vec3 n = vec3(cos(lat) * cos(az), sin(lat), cos(lat) * sin(az));
    float facing = abs(dot(normalize(ray), n));
    float rim = pow(1.0 - facing, 3.0);
    // The film: barely there face-on, a pale veil along the silhouette.
    float film = 0.028 + 0.11 * rim;
    // The script, a glyph to about four blocks, scrolling slowly up the dome.
    vec2 p = vec2(az * radius, lat * radius) / 4.0 + vec2(0.0, t * 0.004);
    float spread = length(fwidth(p));
    float script = glyph(p) * (1.0 - smoothstep(0.25, 0.8, spread)) * 0.2;
    // Where the dome meets the ground, the edge where colour stops is lit.
    float seam = groundLine(0.6) * 0.45;
    float a = (film + script + seam) * tint.a;
    vec3 col = mix(tint.rgb, vec3(1.0), clamp(seam * 1.5 + script, 0.0, 1.0));
    fragColor = vec4(col, clamp(a, 0.0, 1.0));
}

void front(float t) {
    float line = groundLine(0.45);
    float flicker = 0.75 + 0.25 * pNoise2(vec2(coord.x * 0.35, t * 0.25));
    // A breath of light over the line, falling away up the band; the band itself is otherwise clear.
    float veil = 0.05 * (1.0 - smoothstep(0.0, 1.0, edge)) * (1.0 - smoothstep(0.0, 0.9, abs(edge - 0.3) * 3.0));
    float a = (line * flicker + veil) * tint.a;
    vec3 col = mix(tint.rgb, vec3(1.0), line);
    fragColor = vec4(col, clamp(a, 0.0, 1.0));
}

void main() {
    float t = GameTime * 24000.0;
    if (kind < 0.5) {
        shell(t);
    } else {
        front(t);
    }
    if (fragColor.a < 0.002) {
        discard;
    }
}
