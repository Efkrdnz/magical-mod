#version 150

uniform vec4 ColorModulator;
uniform float LacunaTime;

in vec3 viewRay;
in vec3 shellNormal;
in vec4 vertexColor;
in vec2 ringUv;

out vec4 fragColor;

// Mirrored in LacunaWall: the sky turns once round its pole over SKY_PERIOD ticks, which the clock's
// wrap divides, so it never jumps.
const float SKY_PERIOD = 24000.0;
const float TWO_PI = 6.2831853;

const vec3 ZENITH = vec3(6.0, 4.0, 20.0) / 255.0;
const vec3 HORIZON = vec3(74.0, 46.0, 128.0) / 255.0;
const vec3 BELOW = vec3(12.0, 8.0, 28.0) / 255.0;
const vec3 NEBULA_A = vec3(120.0, 60.0, 200.0) / 255.0;
const vec3 NEBULA_B = vec3(40.0, 150.0, 190.0) / 255.0;
const vec3 RIM = vec3(170.0, 140.0, 255.0) / 255.0;

float hash(vec3 p) {
    return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453);
}

float noise(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float n000 = hash(i);
    float n100 = hash(i + vec3(1.0, 0.0, 0.0));
    float n010 = hash(i + vec3(0.0, 1.0, 0.0));
    float n110 = hash(i + vec3(1.0, 1.0, 0.0));
    float n001 = hash(i + vec3(0.0, 0.0, 1.0));
    float n101 = hash(i + vec3(1.0, 0.0, 1.0));
    float n011 = hash(i + vec3(0.0, 1.0, 1.0));
    float n111 = hash(i + vec3(1.0, 1.0, 1.0));
    return mix(mix(mix(n000, n100, f.x), mix(n010, n110, f.x), f.y),
            mix(mix(n001, n101, f.x), mix(n011, n111, f.x), f.y), f.z);
}

float fbm(vec3 p) {
    float sum = 0.0;
    float amp = 0.5;
    for (int i = 0; i < 5; i++) {
        sum += noise(p) * amp;
        p = p * 2.03 + vec3(1.7, 9.2, 4.1);
        amp *= 0.5;
    }
    return sum;
}

// A star field on the sphere of directions: one star at most to a cell, sized by the derivative of
// the continuous direction so the cells' own walls are never drawn.
float stars(vec3 dir, float density, float chance) {
    vec3 p = dir * density;
    vec3 cell = floor(p);
    float h = hash(cell);
    if (h > chance) {
        return 0.0;
    }
    vec3 centre = cell + 0.25 + 0.5 * vec3(hash(cell + 17.0), hash(cell + 31.0), hash(cell + 53.0));
    float pixel = max(length(fwidth(p)), 1.0e-4);
    float d = length(p - normalize(centre) * density) / pixel;
    float size = 1.2 + 1.6 * h / chance;
    float twinkle = 0.75 + 0.25 * sin(LacunaTime * 0.05 + h * 97.0);
    return (1.0 - smoothstep(size * 0.5 - 0.6, size * 0.5 + 0.6, d)) * twinkle;
}

vec3 sky(vec3 dir, bool withStars) {
    // The sky turns slowly about its pole.
    float turn = TWO_PI * fract(LacunaTime / SKY_PERIOD);
    float c = cos(turn);
    float s = sin(turn);
    vec3 d = vec3(dir.x * c - dir.z * s, dir.y, dir.x * s + dir.z * c);

    float up = d.y;
    vec3 colour = up >= 0.0 ? mix(HORIZON, ZENITH, pow(clamp(up, 0.0, 1.0), 0.45)) : mix(HORIZON, BELOW, clamp(-up * 6.0, 0.0, 1.0));
    float clouds = fbm(d * 2.2);
    float wisps = fbm(d * 5.0 + vec3(clouds * 2.0));
    float nebula = smoothstep(0.42, 0.78, clouds) * (0.55 + 0.45 * wisps);
    colour += mix(NEBULA_A, NEBULA_B, smoothstep(0.3, 0.7, wisps)) * nebula * 0.55;
    // A band of light right round the horizon: the edge of a world that goes on.
    colour += HORIZON * 0.6 * exp(-abs(up) * 18.0);
    if (withStars) {
        float field = stars(d, 70.0, 0.18) + stars(d, 160.0, 0.10) * 0.6;
        colour += vec3(0.92, 0.9, 1.0) * field * smoothstep(-0.05, 0.12, up);
    }
    return colour;
}

const vec3 CRACK_LIGHT = vec3(1.0, 0.96, 1.0);
const vec3 EMBER = vec3(255.0, 170.0, 70.0) / 255.0;
const vec3 VOID_VIOLET = vec3(110.0, 40.0, 190.0) / 255.0;

// Cracks: the edges between the cells of a Voronoi pattern on a direction. Each cell's edge shows
// once the crack passes that cell's own threshold, so they run out across the surface as it rises.
float cracks(vec3 p, float amount) {
    if (amount <= 0.0) {
        return 0.0;
    }
    vec3 cell = floor(p);
    float f1 = 8.0;
    float f2 = 8.0;
    vec3 near = cell;
    for (int x = -1; x <= 1; x++) {
        for (int y = -1; y <= 1; y++) {
            for (int z = -1; z <= 1; z++) {
                vec3 c = cell + vec3(x, y, z);
                vec3 site = c + vec3(hash(c), hash(c + 7.0), hash(c + 13.0));
                float d = length(p - site);
                if (d < f1) {
                    f2 = f1;
                    f1 = d;
                    near = c;
                } else if (d < f2) {
                    f2 = d;
                }
            }
        }
    }
    float edge = f2 - f1;
    float width = max(fwidth(edge), 1.0e-4) * 1.5;
    float line = 1.0 - smoothstep(0.0, width, edge);
    float shown = smoothstep(0.0, 0.25, amount * 1.3 - hash(near + 41.0));
    return line * shown;
}

// The Lacuna's own body: another space seen through a hole - black, ember stars, a slow smoulder -
// with a burning rim where the skin turns from the eye.
vec3 body(vec3 dir, vec3 n) {
    float turn = LacunaTime * 0.002;
    vec3 d = vec3(dir.x * cos(turn) - dir.z * sin(turn), dir.y, dir.x * sin(turn) + dir.z * cos(turn));
    float smoulder = fbm(d * 3.0 + vec3(0.0, LacunaTime * 0.004, 0.0));
    vec3 colour = vec3(0.01, 0.0, 0.03) + VOID_VIOLET * smoothstep(0.5, 0.85, smoulder) * 0.35;
    colour += EMBER * (stars(d, 60.0, 0.3) + stars(d, 130.0, 0.15) * 0.6);
    float facing = abs(dot(n, -dir));
    colour += EMBER * pow(1.0 - facing, 2.5) * 1.4;
    colour += vec3(1.0, 0.9, 0.8) * pow(1.0 - facing, 9.0);
    return colour;
}

void main() {
    vec3 dir = normalize(viewRay);
    float mode = vertexColor.b;
    float crack = vertexColor.g;
    if (mode > 0.75) {
        vec3 n = normalize(shellNormal);
        vec3 colour = body(dir, n) + vec3(0.6, 0.1, 0.1) * vertexColor.r * 2.0;
        colour = mix(colour, EMBER * 1.5, cracks(n * 3.0, crack));
        fragColor = vec4(colour, 1.0) * ColorModulator;
        return;
    }
    if (mode > 0.1 && mode < 0.4) {
        // The cloud the arena is made in: mist drifting over a shell, thicker in its folds.
        vec3 n = normalize(shellNormal);
        float density = fbm(n * 2.6 + vec3(LacunaTime * 0.01, LacunaTime * 0.004, 0.0));
        float wisp = fbm(n * 7.0 - vec3(0.0, LacunaTime * 0.015, 0.0));
        float d = clamp(density * 0.8 + wisp * 0.4, 0.0, 1.0);
        vec3 colour = mix(vec3(0.36, 0.33, 0.46), vec3(0.88, 0.86, 0.95), d);
        float alpha = clamp(0.45 + 0.65 * d, 0.0, 1.0) * vertexColor.a;
        fragColor = vec4(colour * alpha, alpha) * ColorModulator;
        return;
    }
    if (mode >= 0.4) {
        // A ring round the body: u runs round it, v across it.
        float across = ringUv.y;
        float band = smoothstep(0.0, 0.3, across) * (1.0 - smoothstep(0.7, 1.0, across));
        float flow = 0.55 + 0.45 * sin(ringUv.x * TWO_PI * 6.0 + LacunaTime * 0.08);
        float alpha = clamp(band * flow * 0.8, 0.0, 0.9) * vertexColor.a;
        vec3 colour = mix(EMBER, RIM, across);
        fragColor = vec4(colour * alpha, alpha) * ColorModulator;
        return;
    }
    bool inside = vertexColor.r > 0.5;
    if (inside) {
        // From inside the wall is the sky of another world, opaque: nothing of the world outside,
        // which would be eight times too big, is seen through it.
        vec3 colour = sky(dir, true);
        colour = mix(colour, CRACK_LIGHT, cracks(dir * 4.0, crack));
        fragColor = vec4(colour, 1.0) * ColorModulator;
        return;
    }
    // From outside it is glass round a world in miniature: clear across the middle, a rim of light at
    // the silhouette, and that world's sky caught faintly in it - its clouds, not its stars, which at
    // that size are a shimmer of static on the glass.
    float facing = abs(dot(normalize(shellNormal), -dir));
    float rim = pow(1.0 - facing, 3.0);
    float alpha = clamp(0.06 + 0.7 * rim, 0.0, 0.85) * vertexColor.a;
    vec3 colour = mix(sky(reflect(dir, normalize(shellNormal)), false), RIM, rim * 0.6);
    float broken = cracks(normalize(shellNormal) * 4.0, crack);
    alpha = max(alpha, broken * vertexColor.a);
    colour = mix(colour, CRACK_LIGHT, broken);
    fragColor = vec4(colour * alpha, alpha) * ColorModulator;
}
