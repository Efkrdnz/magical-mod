#version 150

// The world seen from the Rift: the same world, from a little to one side of it. Colour drains toward a cold
// violet and teal, the picture breathes and drifts as if under water, the three colours part toward the edges
// of the eye, and the rim of the view is dark ink with a slow tide of light running round it.
uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
// Seconds, wrapped on the CPU.
uniform float RiftTime;
// 0 the world as it is, 1 wholly the Rift: it fades in as the wielder steps through and out as they leave.
uniform float RiftAmount;

in vec2 screen;

out vec4 fragColor;

const vec3 DEEP = vec3(0.10, 0.06, 0.20);
const vec3 COLD = vec3(0.55, 0.78, 1.05);
const vec3 WARM = vec3(0.92, 0.62, 1.10);

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

void main() {
    float a = clamp(RiftAmount, 0.0, 1.0);
    vec2 uv = screen;
    vec2 centred = uv - 0.5;
    float aspect = ScreenSize.x / max(1.0, ScreenSize.y);
    float edge = length(centred * vec2(aspect, 1.0));

    // The picture breathes: a slow warp, stronger toward the rim.
    vec2 warp = vec2(noise(uv * 3.0 + vec2(RiftTime * 0.11, 0.0)), noise(uv * 3.0 + vec2(0.0, RiftTime * 0.09) + 7.3)) - 0.5;
    uv += warp * (0.004 + 0.012 * edge) * a;

    // The three colours part toward the rim.
    vec2 spread = centred * (0.006 + 0.02 * edge * edge) * a;
    vec3 colour;
    colour.r = texture(Sampler0, uv + spread).r;
    colour.g = texture(Sampler0, uv).g;
    colour.b = texture(Sampler0, uv - spread).b;

    // Colour drains to a cold two-tone by brightness.
    float light = dot(colour, vec3(0.299, 0.587, 0.114));
    vec3 graded = mix(DEEP, mix(COLD, WARM, smoothstep(0.35, 0.95, light)), smoothstep(0.0, 1.0, light)) * (0.35 + 0.95 * light);
    vec3 rift = mix(colour, graded, 0.78);

    // A faint static of motes drifting upward, as if through water.
    vec2 cell = floor(vec2(uv.x * ScreenSize.x / 6.0, (uv.y - RiftTime * 0.015) * ScreenSize.y / 6.0));
    float mote = step(0.996, hash(cell + floor(RiftTime * 0.5)));
    rift += vec3(0.65, 0.55, 1.0) * mote * 0.35;

    // The rim of the view is ink, with a tide of light running round it.
    float vignette = smoothstep(0.42, 0.95, edge);
    float angle = atan(centred.y, centred.x * aspect);
    float tide = 0.5 + 0.5 * sin(angle * 3.0 + RiftTime * 0.8 + noise(vec2(angle * 2.0, RiftTime * 0.2)) * 3.0);
    rift = mix(rift, DEEP * 0.6, vignette * 0.85);
    rift += WARM * vignette * tide * 0.18;

    fragColor = vec4(mix(colour, rift, a), 1.0);
}
