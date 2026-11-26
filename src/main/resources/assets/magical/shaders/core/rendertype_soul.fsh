#version 150

#moj_import <minecraft:fog.glsl>

uniform sampler2D Sampler0;
uniform float FogStart;
uniform float FogEnd;

in vec3 ray;
in vec3 facing;
in vec2 skin;
in vec3 place;
in float age;
in vec4 told;
in float vertexDistance;
flat in int isCord;

out vec4 fragColor;

const vec3 DEEP = vec3(0.02, 0.20, 0.30);
const vec3 BODY = vec3(0.16, 0.66, 0.72);
const vec3 PALE = vec3(0.80, 1.00, 0.95);
const vec3 HURT_DEEP = vec3(0.30, 0.02, 0.10);
const vec3 HURT = vec3(1.00, 0.36, 0.30);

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

vec4 cord() {
    float strain = told.r;
    float along = place.x;
    float across = place.z;
    float ends = smoothstep(0.0, 0.35, along) * smoothstep(0.0, 0.35, place.y - along);
    float wind = along * (2.6 - 1.2 * strain) - age * 0.22;
    float strand = 0.0;
    for (int i = 0; i < 3; i++) {
        float lies = sin(wind + float(i) * 2.0944) * (0.5 - 0.34 * strain);
        float off = across - lies;
        // The strands part where it is about to go.
        float holds = 1.0 - strain * strain * smoothstep(0.35, 0.75, noise(vec3(along * 2.3, float(i) * 7.0, age * 0.15)));
        strand = max(strand, exp(-off * off * 70.0) * holds);
    }
    float glow = exp(-across * across * 5.0);
    float beat = pow(0.5 + 0.5 * sin(along * 1.5 - age * (0.35 + 0.5 * strain)), 10.0);
    vec3 thread = mix(PALE, vec3(1.0, 0.86, 0.80), strain);
    vec3 haze = mix(BODY, HURT, strain);
    vec3 colour = haze * glow + thread * strand + thread * beat * glow * 0.7;
    float alpha = glow * (0.30 + 0.25 * strain + 0.45 * beat) + strand * 0.95;
    alpha *= told.a * ends;
    return vec4(colour / max(0.55, glow * 0.9 + strand * 0.6), clamp(alpha, 0.0, 1.0));
}

vec4 body() {
    vec4 was = texture(Sampler0, skin);
    if (was.a < 0.1) {
        discard;
    }
    float strain = told.r;
    float height = told.g;
    float struck = told.b;
    float light = dot(was.rgb, vec3(0.30, 0.55, 0.15));
    float rim = pow(1.0 - abs(dot(normalize(facing), normalize(ray))), 1.7);
    vec3 at = vec3(place.x * 2.4, place.y * 1.9 - age * 0.075, place.z * 2.4);
    float flow = clouds(at);
    float vein = pow(1.0 - abs(2.0 * clouds(at * 0.8 + vec3(3.7, age * 0.02, 1.3)) - 1.0), 7.0);
    // From the knees down it is only wisps.
    float kept = smoothstep(0.0, 0.22, height * 1.75 + (flow - 0.5) * 1.1 - 0.06);
    if (kept < 0.02) {
        discard;
    }
    float burning = kept * (1.0 - kept) * 4.0;
    float worry = clamp(strain * (0.65 + 0.5 * sin(age * 0.9)) , 0.0, 1.0);
    vec3 deep = mix(DEEP, HURT_DEEP, worry);
    vec3 mid = mix(BODY, HURT, worry * 0.8);
    vec3 colour = mix(deep, mid, clamp(light * 1.25 * (0.6 + 0.6 * flow), 0.0, 1.0));
    colour += PALE * rim * 0.75;
    colour += mix(PALE, HURT, worry) * vein * 0.55;
    colour += mid * burning * 0.8;
    colour = mix(colour, vec3(1.0), struck * 0.85);
    float alpha = 0.26 + 0.34 * light + 0.55 * rim + 0.35 * vein + 0.35 * burning + 0.4 * struck;
    return vec4(colour, clamp(alpha, 0.0, 0.96) * kept * told.a);
}

void main() {
    vec4 colour = isCord == 1 ? cord() : body();
    colour.a *= linear_fog_fade(vertexDistance, FogStart, FogEnd);
    if (colour.a < 0.01) {
        discard;
    }
    fragColor = colour;
}
