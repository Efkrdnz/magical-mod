#version 150

// Sound that can be seen. Sampler0 is the finished frame, which is bent where the air is; what shows on it are the
// figures sand makes on a plate that rings, finer the higher the note. SoundMode 0 is a shell running out, 1 the plate
// of a front, 2 the sound between two palms, 3 a needle, 4 the ring where two shells cross.
uniform sampler2D Sampler0;
uniform mat4 ModelViewMat;
uniform vec2 ScreenSize;
uniform int SoundMode;
// Seconds, wrapped on the CPU.
uniform float SoundTime;
// Radius (a needle: its length), how much of it there is, the note (0 to 24), and for a shell how far it has died away,
// a front its charge, a ball its strain, a needle and a ring their age in ticks.
uniform vec4 SoundA;
// A shell and a ball: the middle of it from the camera, and its seed. A front: which of its plates, and its age in ticks.
uniform vec4 SoundB;
uniform vec3 SoundTint;

in vec3 at;
in vec2 local;
in vec4 tint;

out vec4 fragColor;

const float PI = 3.14159265;

float hash(vec3 p) {
    return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453);
}

float noise(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float low = mix(mix(hash(i), hash(i + vec3(1.0, 0.0, 0.0)), f.x), mix(hash(i + vec3(0.0, 1.0, 0.0)), hash(i + vec3(1.0, 1.0, 0.0)), f.x), f.y);
    float high = mix(mix(hash(i + vec3(0.0, 0.0, 1.0)), hash(i + vec3(1.0, 0.0, 1.0)), f.x), mix(hash(i + vec3(0.0, 1.0, 1.0)), hash(i + vec3(1.0, 1.0, 1.0)), f.x), f.y);
    return mix(low, high, f.z);
}

// Sand lies where the plate stands still: along the zero of f, as wide as that, and nowhere when it is too fine to see.
float lies(float f, float wide) {
    float w = fwidth(f);
    return (1.0 - smoothstep(wide, wide + 1.5 * w + 1.0e-4, abs(f))) * (1.0 - smoothstep(0.5, 1.3, w));
}

vec3 behind(vec2 px, float split) {
    vec2 here = gl_FragCoord.xy;
    vec2 lo = vec2(0.5);
    vec2 hi = ScreenSize - 0.5;
    float r = texture(Sampler0, clamp(here + px * (1.0 - split), lo, hi) / ScreenSize).r;
    float g = texture(Sampler0, clamp(here + px, lo, hi) / ScreenSize).g;
    float b = texture(Sampler0, clamp(here + px * (1.0 + split), lo, hi) / ScreenSize).b;
    return vec3(r, g, b);
}

// So many pixels for a push of so many blocks, this far off.
vec2 pixels(vec2 blocks, float far) {
    vec2 px = blocks * ScreenSize.y / max(0.6, far);
    float most = ScreenSize.y * 0.09;
    float len = length(px);
    return len > most ? px * (most / len) : px;
}

// The figure on a ball: where a wave that fills it stands still.
float figure(vec3 n, float k, float turn) {
    vec3 p = n * k + vec3(turn, 1.7 * turn, 0.6 * turn);
    float one = dot(sin(p), cos(p.yzx));
    vec3 q = n.zxy * (k * 1.62) - vec3(0.4 * turn);
    return one + 0.55 * dot(sin(q), cos(q.yzx));
}

// The figure on a plate.
float chladni(vec2 p, float note) {
    float n = 1.0 + floor(note / 6.0);
    float m = n + 1.0 + mod(floor(note), 6.0);
    float square = cos(n * PI * p.x) * cos(m * PI * p.y) - cos(m * PI * p.x) * cos(n * PI * p.y);
    float round_ = cos((m + n) * PI * length(p)) + 0.6 * cos(m * atan(p.y, p.x) * 2.0);
    return square + 0.45 * round_;
}

vec4 shell() {
    float fade = SoundA.y;
    float note = SoundA.z;
    float gone = SoundA.w;
    vec3 n = normalize(at - SoundB.xyz);
    float far = length(at);
    vec3 view = at / max(far, 1.0e-4);
    float rim = 1.0 - abs(dot(n, view));
    vec3 seen = mat3(ModelViewMat) * n;
    float k = (4.4 + 0.36 * note) * sqrt(max(1.0, SoundA.x / 4.0));
    float f = figure(n, k, SoundB.w + 0.25 * gone);
    float fine = figure(n.yzx, 2.1 * k, 1.3 * SoundB.w);
    float sand = lies(f, 0.085 + 0.05 * gone) + 0.28 * lies(fine, 0.10) * (1.0 - gone);
    float grain = 0.45 + 0.75 * hash(floor(n * (70.0 + 4.0 * note)));
    sand *= mix(1.0, grain, 0.85) * step(gone * 0.9, hash(floor(n * 60.0) + 3.0));
    float ripple = sin(rim * 9.0 - SoundTime * 40.0) * (1.0 - gone);
    float bend = (0.10 + 0.42 * rim * rim) * (1.0 - 0.8 * gone) + 0.05 * ripple * rim;
    vec3 col = behind(pixels(seen.xy * bend, far), 0.28 + 0.3 * rim);
    float edge = pow(rim, 3.5) * (1.0 - gone);
    float near = smoothstep(0.35, 1.1, far);
    col += SoundTint * (sand * 1.05 + edge * 0.75) * near;
    col = mix(col, col * (0.82 + 0.3 * SoundTint), 0.35 * (1.0 - gone));
    return vec4(col, fade * near);
}

vec4 plate() {
    float radius = max(SoundA.x, 0.05);
    float fade = SoundA.y;
    float note = SoundA.z;
    float charge = SoundA.w;
    float behindIt = SoundB.x;
    float age = SoundB.y;
    vec2 p = local / radius;
    float r = length(p);
    float ragged = noise(vec3(p * (3.0 + 5.0 * charge), age * 0.35 + behindIt * 7.0));
    float edge = smoothstep(0.62, 0.97, r) * (1.0 - smoothstep(0.96, 1.0, r + 0.10 * (ragged - 0.5)));
    float f = chladni(p * 0.92, note + 2.0 * behindIt);
    float sand = lies(f, 0.10 + 0.05 * charge);
    sand *= 0.4 + 0.8 * hash(floor(vec3(p * 130.0, behindIt)));
    float crest = sin(r * (16.0 + 10.0 * charge) - age * 1.6);
    vec2 out_ = r < 1.0e-3 ? vec2(0.0) : p / r;
    // On the screen, outward is along the way the place on the plate grows.
    vec2 gx = vec2(dFdx(r), dFdy(r));
    vec2 way = length(gx) < 1.0e-6 ? vec2(0.0) : normalize(gx);
    float far = length(at);
    float bend = (0.35 * edge + 0.06 * crest * (1.0 - edge)) * (0.5 + radius * 0.16) * (0.6 + charge);
    vec3 col = behind(pixels(way * bend, far), 0.35);
    float there = (0.30 + 0.70 * smoothstep(0.10, 0.85, r)) * (1.0 - 0.28 * behindIt);
    float light = sand * (0.62 + 0.25 * charge + 0.35 * edge) * there + edge * (0.55 + 0.12 * charge) * (0.6 + 0.6 * ragged) + 0.05 * max(crest, 0.0) * r;
    col += SoundTint * light * 0.85;
    // Vapour in the lee of it.
    col = mix(col, vec3(0.93, 0.95, 0.98), clamp(edge * ragged * (0.05 + 0.40 * charge), 0.0, 0.6) * step(0.5, behindIt + 0.5));
    return vec4(col, fade * clamp(there + edge, 0.0, 1.0) * smoothstep(1.02, 0.97, r) * smoothstep(0.5, 1.6, far));
}

vec4 ball() {
    float charge = SoundA.y;
    float strain = SoundA.w;
    vec3 n = normalize(at - SoundB.xyz);
    float far = length(at);
    vec3 view = at / max(far, 1.0e-4);
    float face = abs(dot(n, view));
    float rim = 1.0 - face;
    vec3 seen = mat3(ModelViewMat) * n;
    float turn = SoundTime * (2.0 + 9.0 * charge);
    float f = figure(n, 3.0 + 5.0 * charge, turn * 0.25);
    float sand = lies(f, 0.16) * (0.5 + 0.7 * hash(floor(n * 60.0)));
    float shiver = sin(SoundTime * 90.0 + n.y * 24.0) * (0.05 + 0.12 * strain);
    vec3 col = behind(pixels(seen.xy * (-0.16 - 0.5 * charge * face + shiver) * SoundA.x * 2.2, far), 0.6);
    vec3 hot = mix(SoundTint, vec3(1.0, 0.45, 0.20), strain);
    float glow = pow(rim, 2.2) * (0.35 + 1.1 * charge) + sand * (0.5 + 1.3 * charge);
    float core = pow(face, 9.0) * charge * (0.5 + 0.8 * strain);
    col += hot * glow + vec3(1.0, 0.97, 0.9) * core;
    return vec4(col, smoothstep(0.0, 0.06, SoundA.y + 0.02));
}

vec4 needle() {
    float fade = SoundA.y;
    float note = SoundA.z;
    float age = SoundA.w;
    float along = local.x;
    float across = local.y;
    float k = 0.8 + 0.16 * note;
    float stands = abs(sin(along * k + 0.6));
    float wide = (0.10 + 0.75 * stands * (0.35 + 0.65 * fade));
    float body = 1.0 - smoothstep(wide * 0.6, wide, abs(across));
    float string = 1.0 - smoothstep(0.02, 0.05 + fwidth(across) * 1.5, abs(abs(across) - wide * 0.75));
    float core = 1.0 - smoothstep(0.03, 0.06 + fwidth(across) * 1.5, abs(across));
    float start = smoothstep(0.0, 0.8, along);
    vec2 gx = vec2(dFdx(across), dFdy(across));
    vec2 way = length(gx) < 1.0e-6 ? vec2(0.0) : normalize(gx);
    vec3 col = behind(pixels(way * across * 0.12 * body, length(at)), 0.5);
    col += SoundTint * (core * (1.1 - 0.06 * age) + string * 0.65 * stands + body * 0.10);
    return vec4(col, fade * clamp(body + string + core, 0.0, 1.0) * start);
}

vec4 ring() {
    float fade = SoundA.y;
    float note = SoundA.z;
    float across = local.y;
    float beads = 8.0 + floor(note * 0.6);
    float swell = pow(abs(sin(local.x * PI * beads)), 2.0);
    float wide = 0.16 + 0.42 * swell;
    float body = 1.0 - smoothstep(wide * 0.3, wide, abs(across));
    float core = 1.0 - smoothstep(0.04, 0.09 + fwidth(across) * 1.5, abs(across));
    float spark = step(0.82, hash(floor(vec3(local.x * 180.0, across * 6.0, SoundTime * 20.0)))) * (1.0 - smoothstep(0.2, 1.0, abs(across)));
    vec2 gx = vec2(dFdx(across), dFdy(across));
    vec2 way = length(gx) < 1.0e-6 ? vec2(0.0) : normalize(gx);
    vec3 col = behind(pixels(way * across * 0.4 * body, length(at)), 0.6);
    col += SoundTint * (body * 0.55 + spark * 0.5) + vec3(1.0, 0.96, 0.86) * core * 0.9;
    return vec4(col, fade * clamp(body + core + spark, 0.0, 1.0));
}

void main() {
    vec4 c = SoundMode == 0 ? shell() : SoundMode == 1 ? plate() : SoundMode == 2 ? ball() : SoundMode == 3 ? needle() : ring();
    if (c.a < 0.004) {
        discard;
    }
    fragColor = vec4(c.rgb, c.a * tint.a);
}
