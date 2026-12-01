#version 150

uniform sampler2D Sampler0;

// The soul vertex shader's outputs, read here for Soul Sight: the colour's red is the soul's weight
// (0 a feather, 1 the damned), its alpha how open the sight is. No fog: a soul is seen at any range.
in vec3 ray;
in vec3 facing;
in vec2 skin;
in vec3 place;
in float age;
in vec4 told;
in float vertexDistance;
flat in int isCord;

out vec4 fragColor;

const vec3 FEATHER = vec3(0.86, 1.00, 1.00);
const vec3 LIGHT = vec3(0.24, 0.84, 0.96);
const vec3 HEAVY = vec3(1.00, 0.72, 0.22);
const vec3 DAMNED = vec3(1.00, 0.14, 0.10);

float hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

float noise(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

float clouds(vec3 p) {
    return noise(p) * 0.55 + noise(p * 2.07 + 11.0) * 0.29 + noise(p * 4.3 + 5.0) * 0.16;
}

vec3 weighed(float w) {
    if (w < 0.25) {
        return mix(FEATHER, LIGHT, w / 0.25);
    }
    if (w < 0.6) {
        return mix(LIGHT, HEAVY, (w - 0.25) / 0.35);
    }
    return mix(HEAVY, DAMNED, (w - 0.6) / 0.4);
}

void main() {
    if (isCord == 1) {
        discard;
    }
    vec4 was = texture(Sampler0, skin);
    if (was.a < 0.1) {
        discard;
    }
    float weight = told.r;
    float height = told.g;
    float light = dot(was.rgb, vec3(0.30, 0.55, 0.15));
    float rim = pow(1.0 - abs(dot(normalize(facing), normalize(ray))), 1.5);
    vec3 at = vec3(place.x * 2.4, place.y * 1.9 - age * 0.075, place.z * 2.4);
    float flow = clouds(at);
    float vein = pow(1.0 - abs(2.0 * clouds(at * 0.8 + vec3(3.7, age * 0.02, 1.3)) - 1.0), 7.0);
    float kept = smoothstep(0.0, 0.22, height * 1.75 + (flow - 0.5) * 1.1 - 0.06);
    if (kept < 0.02) {
        discard;
    }
    // The damned throb.
    float throb = smoothstep(0.75, 1.0, weight) * (0.5 + 0.5 * sin(age * 0.45));
    vec3 hue = weighed(clamp(weight, 0.0, 1.0));
    vec3 colour = hue * (0.30 + 0.55 * light * (0.6 + 0.6 * flow));
    colour += mix(vec3(1.0), hue, 0.45) * rim * 0.9;
    colour += hue * vein * 0.6;
    colour += hue * throb * 0.35;
    float alpha = 0.30 + 0.30 * light + 0.6 * rim + 0.3 * vein + 0.2 * throb;
    float shown = clamp(alpha, 0.0, 0.95) * kept * told.a;
    if (shown < 0.01) {
        discard;
    }
    fragColor = vec4(colour, shown);
}
