#version 150

// The air of a magical explosion, bent. Sampler0 is the finished frame (RendScene.frame()), and every
// mode moves where it is read from: the picture behind the shock is refracted, not painted.
// BlastMode 0: the shock shell, a ring on a billboard (BlastA = ring, thickness, push in blocks,
// distance to the camera). 1: an implosion's lens, the picture drawn in toward the middle and, for a
// dark blast, swallowed there (BlastA = -, -, pull, distance; BlastB.w how dark). 2: heat haze over the
// fireball (BlastA = -, -, push, distance). 3: the shock passing over the camera, the whole screen
// rippling once (BlastA = phase 0..1, -, push in pixels a screen height, -). BlastB.rgb tints the
// front where it is thickest, BlastB.w how much.
uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
uniform int BlastMode;
uniform float BlastTime;
uniform vec4 BlastA;
uniform vec4 BlastB;

in vec2 local;
in vec4 tint;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

vec3 behind(vec2 px, float split) {
    vec2 here = gl_FragCoord.xy;
    vec2 lo = vec2(0.5);
    vec2 hi = ScreenSize - 0.5;
    float r = texture(Sampler0, clamp(here + px * (1.0 + split), lo, hi) / ScreenSize).r;
    float g = texture(Sampler0, clamp(here + px, lo, hi) / ScreenSize).g;
    float b = texture(Sampler0, clamp(here + px * (1.0 - split), lo, hi) / ScreenSize).b;
    return vec3(r, g, b);
}

// So many pixels for a push of so many blocks, this far off; never more than a tenth of the screen.
vec2 pixels(vec2 blocks, float far) {
    vec2 px = blocks * ScreenSize.y / max(0.8, far);
    float most = ScreenSize.y * 0.1;
    float len = length(px);
    return len > most ? px * (most / len) : px;
}

void main() {
    float r = length(local);
    vec2 dir = r > 1.0e-4 ? local / r : vec2(0.0);
    vec2 px = vec2(0.0);
    float split = 0.0;
    float glow = 0.0;
    float dark = 0.0;
    if (BlastMode == 0) {
        float ring = BlastA.x;
        float thick = max(0.01, BlastA.y);
        float x = (r - ring) / thick;
        float band = exp(-x * x);
        // The derivative of the band: the picture is pushed out ahead of the front and drawn in behind it.
        float lensing = -2.0 * x * band;
        px = pixels(dir * lensing * BlastA.z, BlastA.w);
        split = 0.15 * band;
        glow = band * band;
        if (r > 1.0) {
            discard;
        }
    } else if (BlastMode == 1) {
        if (r > 1.0) {
            discard;
        }
        float k = (1.0 - r);
        float pull = BlastA.z * k * k * (0.4 + 0.6 * r) * 3.0;
        px = pixels(dir * pull, BlastA.w);
        split = 0.25 * k;
        dark = BlastB.w * smoothstep(0.55, 0.0, r);
        glow = exp(-abs(r - 0.55) * 18.0) * 0.6;
    } else if (BlastMode == 2) {
        if (r > 1.0) {
            discard;
        }
        float mask = smoothstep(1.0, 0.3, r);
        vec2 n = vec2(noise(local * 5.0 + vec2(0.0, -BlastTime * 3.0)), noise(local * 5.0 + vec2(7.3, -BlastTime * 3.4))) - 0.5;
        px = pixels(n * BlastA.z * mask, BlastA.w);
    } else {
        // The whole screen, once, as the front goes by.
        vec2 uv = gl_FragCoord.xy / ScreenSize - 0.5;
        float rr = length(uv);
        float wave = sin(rr * 26.0 - BlastA.x * 18.0) * exp(-rr * 1.5);
        vec2 d = rr > 1.0e-4 ? uv / rr : vec2(0.0);
        px = d * wave * BlastA.z * ScreenSize.y;
        split = 0.2;
    }
    vec3 color = behind(px, split);
    color = mix(color, BlastB.rgb, clamp(glow * BlastB.w, 0.0, 0.6));
    color *= 1.0 - clamp(dark, 0.0, 0.95);
    fragColor = vec4(color, 1.0);
}
