// Shared by the Primordial shaders: hashing, value noise, a screen-locked starfield and the void.
// Times are ticks (GameTime * 24000.0, wrapped by the caller where it matters).

const float P_TAU = 6.28318530718;

float pHash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float pHash13(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

float pNoise2(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    float a = pHash12(i);
    float b = pHash12(i + vec2(1.0, 0.0));
    float c = pHash12(i + vec2(0.0, 1.0));
    float d = pHash12(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float pNoise3(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    vec3 u = f * f * (3.0 - 2.0 * f);
    float a = pHash13(i);
    float b = pHash13(i + vec3(1.0, 0.0, 0.0));
    float c = pHash13(i + vec3(0.0, 1.0, 0.0));
    float d = pHash13(i + vec3(1.0, 1.0, 0.0));
    float e = pHash13(i + vec3(0.0, 0.0, 1.0));
    float g = pHash13(i + vec3(1.0, 0.0, 1.0));
    float h = pHash13(i + vec3(0.0, 1.0, 1.0));
    float k = pHash13(i + vec3(1.0, 1.0, 1.0));
    return mix(mix(mix(a, b, u.x), mix(c, d, u.x), u.y), mix(mix(e, g, u.x), mix(h, k, u.x), u.y), u.z);
}

float pFbm2(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += pNoise2(p) * a;
        p = p * 2.03 + vec2(17.1, 9.2);
        a *= 0.5;
    }
    return v;
}

float pFbm3(vec3 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 3; i++) {
        v += pNoise3(p) * a;
        p = p * 2.07 + vec3(11.3, 5.7, 3.1);
        a *= 0.5;
    }
    return v;
}

// One layer of stars over screen coordinates `s` (screen heights from the middle), `scale` cells a
// screen height. Never thinner than a pixel, so they do not crawl.
float pStars(vec2 s, float scale, float salt, float density, float t) {
    vec2 g = s * scale;
    vec2 cell = floor(g);
    vec2 f = fract(g);
    float pick = pHash12(cell + salt);
    if (pick < 1.0 - density) {
        return 0.0;
    }
    vec2 centre = 0.2 + 0.6 * vec2(pHash12(cell + salt + 17.0), pHash12(cell + salt + 41.0));
    vec2 d = abs(f - centre);
    float radius = max(0.05, length(fwidth(g)) * 0.9);
    float core = smoothstep(radius, 0.0, length(d));
    float glint = exp(-d.x * 50.0) * exp(-d.y * 8.0) + exp(-d.y * 50.0) * exp(-d.x * 8.0);
    float twinkle = 0.6 + 0.4 * sin(t * (0.04 + 0.07 * pHash12(cell + salt + 5.0)) + pick * P_TAU);
    return (core + glint * 0.3 * step(0.7, pHash12(cell + salt + 23.0))) * twinkle;
}

// The deep void seen through a wound in the world: read off the screen like the Nebula Veil, so it
// holds still while the hole slides across it. Black, violet gas, three depths of stars.
vec3 pVoid(vec2 s, float t, vec3 tint) {
    vec2 drift = vec2(t * 0.00012, -t * 0.00007);
    float gas = pFbm2(s * 2.2 + drift * 40.0 + vec2(pFbm2(s * 1.3 - drift * 20.0) * 1.6));
    float glow = smoothstep(0.45, 0.85, gas);
    vec3 colour = vec3(0.004, 0.0, 0.012) + tint * glow * glow * 0.18 + vec3(0.05, 0.0, 0.09) * smoothstep(0.3, 0.7, gas) * 0.5;
    colour += vec3(0.85, 0.80, 1.0) * pStars(s, 48.0, 3.0, 0.08, t);
    colour += vec3(0.75, 0.70, 0.95) * pStars(s + drift, 110.0, 11.0, 0.11, t) * 0.7;
    colour += tint * pStars(s - drift * 2.0, 260.0, 29.0, 0.14, t) * 0.5;
    return colour;
}

// Cellular noise: the distance to the nearest of one jittered point per cell, and to the second
// nearest, in x and y. Granulation is the gap between them.
vec2 pCell3(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    float d1 = 8.0;
    float d2 = 8.0;
    for (int x = -1; x <= 1; x++) {
        for (int y = -1; y <= 1; y++) {
            for (int z = -1; z <= 1; z++) {
                vec3 o = vec3(float(x), float(y), float(z));
                vec3 c = i + o;
                vec3 j = vec3(pHash13(c), pHash13(c + 19.7), pHash13(c + 41.3));
                float d = length(o + j - f);
                if (d < d1) {
                    d2 = d1;
                    d1 = d;
                } else if (d < d2) {
                    d2 = d;
                }
            }
        }
    }
    return vec2(d1, d2);
}

// Cellular noise in the plane: the distance to the nearest jittered point and to the second nearest.
// Their gap is small along the edges between cells, which is where a crack runs.
vec2 pCell2(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    float d1 = 8.0;
    float d2 = 8.0;
    for (int x = -1; x <= 1; x++) {
        for (int y = -1; y <= 1; y++) {
            vec2 o = vec2(float(x), float(y));
            vec2 c = i + o;
            vec2 j = vec2(pHash12(c), pHash12(c + 19.7));
            float d = length(o + j - f);
            if (d < d1) {
                d2 = d1;
                d1 = d;
            } else if (d < d2) {
                d2 = d;
            }
        }
    }
    return vec2(d1, d2);
}

// Light caught through rippling water: the bright net a pool throws on its floor. Tileable,
// smooth in time; p in roughly unit cells, t in ticks. 0..1, mostly dark with thin bright lines.
float pCaustic(vec2 p, float t) {
    vec2 q = mod(p * P_TAU, P_TAU) - 250.0;
    vec2 i = q;
    float c = 1.0;
    float intensity = 0.005;
    for (int n = 0; n < 4; n++) {
        float s = t * 0.025 * (1.0 - 3.5 / float(n + 1));
        i = q + vec2(cos(s - i.x) + sin(s + i.y), sin(s - i.y) + cos(s + i.x));
        c += 1.0 / length(vec2(q.x / (sin(i.x + s) / intensity), q.y / (cos(i.y + s) / intensity)));
    }
    c /= 4.0;
    c = 1.17 - pow(c, 1.4);
    return clamp(pow(abs(c), 8.0), 0.0, 1.0);
}
