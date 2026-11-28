// Shared by the magical explosion's shaders (MagicExplosionRenderer). Every quad names what it is
// in its UV: the kind is floor(u / 2), the rest of u the quad's own 0..1 across; the whole part of
// v / 2 packs a seed (0..15) and a parameter (0..127) as seed + 16 * parameter, the rest of v the
// quad's own 0..1 up.

struct BlastQuad {
    float kind;
    float seed;
    float param;
    vec2 q;
};

BlastQuad blastDecode(vec2 uv) {
    BlastQuad b;
    b.kind = floor(uv.x * 0.5);
    float whole = floor(uv.y * 0.5);
    b.seed = mod(whole, 16.0);
    b.param = floor(whole / 16.0 + 0.001) / 127.0;
    b.q = vec2(uv.x - 2.0 * b.kind, uv.y - 2.0 * whole);
    return b;
}

float blastHash(vec3 p) {
    p = fract(p * 0.3183099 + vec3(0.71, 0.113, 0.419));
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float blastNoise(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(blastHash(i + vec3(0, 0, 0)), blastHash(i + vec3(1, 0, 0)), f.x),
                   mix(blastHash(i + vec3(0, 1, 0)), blastHash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(blastHash(i + vec3(0, 0, 1)), blastHash(i + vec3(1, 0, 1)), f.x),
                   mix(blastHash(i + vec3(0, 1, 1)), blastHash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

// Four octaves, each turned off the last, 0..1.
float blastFbm(vec3 p) {
    float sum = 0.0;
    float amp = 0.5;
    for (int i = 0; i < 4; i++) {
        sum += amp * blastNoise(p);
        p = p * 2.03 + vec3(1.7, 9.2, 4.1);
        amp *= 0.5;
    }
    return sum / 0.9375;
}

// Cloud of billowing cells: fbm warped by itself, which is what turns blobs into boiling. Two fbm
// calls, not three: the warp is one fbm turned into a direction, which looks the same and costs a
// third less on the big billboards a nuke fills the screen with.
float blastBillow(vec3 p) {
    float w = blastFbm(p + vec3(0.0, 3.1, 0.0));
    vec3 warp = vec3(cos(w * 6.2831), sin(w * 6.2831), 0.0) * w;
    return blastFbm(p + 1.6 * warp);
}
