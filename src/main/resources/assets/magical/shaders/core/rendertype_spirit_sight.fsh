#version 150

uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
uniform float SightTime;
// How much of it there is, the flash of leaving or coming home, the pull before leaving, and how near the cord is to its end.
uniform vec4 Sight;

in vec2 at;

out vec4 fragColor;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}

float clouds(vec2 p) {
    return noise(p) * 0.55 + noise(p * 2.1 + 9.0) * 0.28 + noise(p * 4.3 + 3.0) * 0.17;
}

void main() {
    vec2 off = at - 0.5;
    off.x *= ScreenSize.x / ScreenSize.y;
    float far = length(off);
    float edge = smoothstep(0.22, 0.95, far);
    vec2 way = far < 0.0001 ? vec2(0.0) : off / far;
    // Mist that runs outward along the edges of sight, wound round it so it has no seam.
    float mist = clouds(way * 2.6 + vec2(far * 4.0 - SightTime * 0.55, SightTime * 0.11));
    float strength = Sight.x;
    float beat = pow(0.5 + 0.5 * sin(SightTime * (5.0 + 7.0 * Sight.w)), 6.0) * Sight.w;
    vec2 waver = way * (mist - 0.5) * 0.030 * edge * strength + way * (Sight.z * 0.10 * far - Sight.y * 0.12 * far + beat * 0.012);
    float split = (0.004 * edge + 0.02 * Sight.y * far + 0.006 * Sight.z) * strength;
    vec3 seen = vec3(texture(Sampler0, at - waver + way * split).r,
                     texture(Sampler0, at - waver).g,
                     texture(Sampler0, at - waver - way * split).b);
    if (Sight.z > 0.0 || Sight.y > 0.0) {
        // Smeared toward the middle as the soul is hauled out.
        vec3 sum = seen;
        for (int i = 1; i <= 8; i++) {
            sum += texture(Sampler0, at - waver - off * (Sight.z + Sight.y * 1.5) * 0.025 * float(i)).rgb;
        }
        seen = mix(seen, sum / 9.0, clamp(Sight.z + Sight.y, 0.0, 1.0));
    }
    float light = dot(seen, vec3(0.30, 0.55, 0.15));
    // Cold, with the darks lifted to a deep teal and whatever shines left shining.
    vec3 cold = mix(vec3(0.015, 0.075, 0.11), vec3(0.60, 0.95, 0.96), pow(light, 0.82));
    vec3 graded = mix(cold, seen, 0.24);
    graded += vec3(0.75, 1.0, 0.95) * pow(light, 6.0) * 0.25;
    float veil = edge * (0.35 + 0.65 * mist);
    graded = mix(graded, vec3(0.02, 0.10, 0.14), veil * 0.82);
    float wisp = smoothstep(0.55, 0.80, mist) * edge;
    graded += vec3(0.35, 0.85, 0.85) * wisp * 0.30;
    graded = mix(graded, vec3(0.65, 0.10, 0.12), (0.35 + 0.65 * beat) * Sight.w * edge * 0.75);
    vec3 colour = mix(seen, graded, strength);
    colour += vec3(0.75, 1.0, 0.97) * Sight.y * Sight.y * (0.55 + 0.6 * (1.0 - edge));
    fragColor = vec4(colour, 1.0);
}
