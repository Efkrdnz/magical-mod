#version 150

uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
uniform float SightTime;
// How open the sight is (0..1), and the pulse of opening it (1 at the press, to 0).
uniform vec2 Sight;

in vec2 at;

out vec4 fragColor;

const vec3 VOID = vec3(0.015, 0.035, 0.07);
const vec3 COLD = vec3(0.30, 0.55, 0.70);
const vec3 WISP = vec3(0.62, 0.95, 1.00);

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
    float much = Sight.x;
    float pulse = Sight.y;
    vec2 centred = at - 0.5;
    centred.x *= ScreenSize.x / max(1.0, ScreenSize.y);
    float far = length(centred);
    float t = SightTime;

    // The living world goes still and grey; a slow tide moves under it.
    vec2 drift = vec2(clouds(at * 3.0 + vec2(t * 0.05, 0.0)), clouds(at * 3.0 + vec2(5.0, -t * 0.04))) - 0.5;
    vec3 world = texture(Sampler0, at + drift * 0.004 * much).rgb;
    float light = dot(world, vec3(0.30, 0.55, 0.15));
    vec3 grey = mix(VOID, COLD, smoothstep(0.0, 0.9, light)) * (0.55 + 0.45 * light);
    vec3 colour = mix(world, grey, much * 0.88);

    // Wisps rise at the rim of the sight, thickest in the corners.
    vec2 rising = vec2(at.x * 6.0, at.y * 3.0 - t * 0.35);
    float wisps = pow(clouds(rising) * clouds(rising * 1.7 + 4.0) * 2.2, 3.0);
    float rim = smoothstep(0.35, 0.95, far);
    colour += WISP * wisps * rim * 0.55 * much;

    // A vignette of ink, breathing.
    float breath = 0.5 + 0.5 * sin(t * 1.1);
    float ink = smoothstep(0.45 + 0.04 * breath, 1.05, far);
    colour = mix(colour, VOID, ink * 0.75 * much);

    // The press: a ring runs out from the eye.
    float ring = exp(-pow((far - (1.0 - pulse) * 1.2) * 9.0, 2.0)) * pulse;
    colour += WISP * ring * 0.6;

    // Grain, so it is not a flat tint.
    colour += (hash(at * ScreenSize + t * 61.0) - 0.5) * 0.035 * much;
    fragColor = vec4(colour, 1.0);
}
