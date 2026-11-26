#version 150

// The broken air of Rend. Sampler0 is the finished frame: the world behind a crack, a torn edge or a
// flying shard is that frame again, sampled off to one side. RendMode 0 is a crack, 1 an opening, 2 the shards,
// 3 the wall of a domain that is being drawn in, from a ball whose UV is the angle round and the angle up.
uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
uniform int RendMode;
// Seconds, wrapped on the CPU.
uniform float RendTime;
// Crack: radius, how much of it there is (1 to 0), seed, ticks since a blow. Opening: width, height, seed, how much.
uniform vec4 RendA;
// Wall: radius, how much, seed, ticks since the last notch.
// Wall: in (-1) or out (1), how much denser than it was (0 to 1). Crack: brittle (0 to 1). Opening: being ripped (0 or 1), strain (0 to 1), ticks since it changed.
uniform vec4 RendB;
// Opening: the sky on the far side, and whether there is one. Wall: the axis the hands press along.
uniform vec4 RendC;
// The eye, in the face's own frame: right, up, and along the way through.
uniform vec3 RendEye;

in vec2 local;
in vec4 tint;

out vec4 fragColor;

const float TAU = 6.2831853;
const int RAYS = 13;

// ---- noise ----

float hash(float n) {
    return fract(sin(n * 127.1) * 43758.5453);
}

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

vec2 hash2(vec2 p) {
    return fract(sin(vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

float fbm(vec2 p) {
    float sum = 0.0;
    float amp = 0.55;
    for (int i = 0; i < 3; i++) {
        sum += noise(p) * amp;
        p = mat2(1.6, 1.2, -1.2, 1.6) * p + 3.7;
        amp *= 0.5;
    }
    return sum;
}

// ---- colour ----

// Purple, blue, green, pink and round again.
vec3 aurora(float t) {
    vec3 purple = vec3(0.52, 0.12, 1.0);
    vec3 blue = vec3(0.08, 0.36, 1.0);
    vec3 green = vec3(0.10, 1.0, 0.55);
    vec3 pink = vec3(1.0, 0.22, 0.72);
    float u = fract(t) * 4.0;
    float f = smoothstep(0.0, 1.0, fract(u));
    if (u < 1.0) {
        return mix(purple, blue, f);
    }
    if (u < 2.0) {
        return mix(blue, green, f);
    }
    return u < 3.0 ? mix(green, pink, f) : mix(pink, purple, f);
}

// ---- the world behind ----

// Pixels a step of one block on the face is, so a push is the same from near and far.
vec2 pixels(vec2 push) {
    vec2 dx = dFdx(local);
    vec2 dy = dFdy(local);
    float det = dx.x * dy.y - dx.y * dy.x;
    if (abs(det) < 1.0e-9) {
        return vec2(0.0);
    }
    vec2 px = vec2(push.x * dy.y - push.y * dy.x, push.y * dx.x - push.x * dx.y) / det;
    float most = ScreenSize.y * 0.14;
    float len = length(px);
    return len > most ? px * (most / len) : px;
}

vec3 behind(vec2 px, float split) {
    vec2 at = gl_FragCoord.xy;
    vec2 lo = vec2(0.5);
    vec2 hi = ScreenSize - 0.5;
    float r = texture(Sampler0, clamp(at + px * (1.0 - split), lo, hi) / ScreenSize).r;
    float g = texture(Sampler0, clamp(at + px, lo, hi) / ScreenSize).g;
    float b = texture(Sampler0, clamp(at + px * (1.0 + split), lo, hi) / ScreenSize).b;
    return vec3(r, g, b);
}

// ---- what is inside ----

float stars(vec2 q, float many) {
    vec2 cell = floor(q);
    vec2 in_ = fract(q) - 0.5;
    vec2 off = (hash2(cell + 17.0) - 0.5) * 0.7;
    float on = step(1.0 - many, hash(cell));
    float twinkle = 0.55 + 0.45 * sin(RendTime * (1.5 + 4.0 * hash(cell + 5.0)) + hash(cell) * TAU);
    return on * twinkle * smoothstep(0.13, 0.0, length(in_ - off));
}

// Silk of light, sheet behind sheet for as far as it goes, read along the ray of the eye.
vec3 interior(vec2 p) {
    vec3 ray = vec3(p, 0.0) - RendEye;
    vec2 slope = ray.xy / max(abs(ray.z), 0.22 * length(ray));
    float s = RendTime;
    vec3 sum = vec3(0.022, 0.004, 0.070) + RendC.rgb * RendC.a * 0.10;
    float depth = 0.25;
    float fade = 1.0;
    for (int i = 0; i < 4; i++) {
        float k = float(i);
        vec2 q = (p + slope * depth) * (1.15 / (0.8 + 0.30 * depth)) + k * vec2(5.3, 2.9);
        float turn = k * 1.1 + 0.4;
        q = mat2(cos(turn), sin(turn), -sin(turn), cos(turn)) * q;
        // Folded into itself a few times: long smooth waves that never repeat.
        for (int n = 1; n < 5; n++) {
            float m = float(n);
            q += 0.62 / m * cos(m * 1.25 * q.yx + vec2(0.55, -0.41) * s + m * vec2(1.7, 0.6) + k);
        }
        float swell = 0.5 + 0.5 * sin(q.x * 0.9 + q.y * 1.3 + s * 0.8 + k * 2.0);
        float crest = 1.0 - abs(sin(q.y * 0.95 + 0.7 * sin(q.x * 0.8 - s * 0.3) - s * 0.35));
        float thread = 1.0 - abs(sin(q.y * 2.6 + q.x * 0.6 + s * 0.7));
        vec3 hue = aurora(q.x * 0.085 + q.y * 0.12 + k * 0.23 + s * 0.045);
        vec3 other = aurora(q.x * 0.085 + q.y * 0.12 + k * 0.23 + s * 0.045 + 0.28);
        sum += (hue * swell * swell * 0.52 + other * pow(crest, 7.0) * 1.25 + hue * pow(thread, 16.0) * swell * 0.9) * fade;
        fade *= 0.66;
        depth = depth * 2.1 + 0.45;
    }
    float far = stars((p + slope * 5.0) * 1.3, 0.12) + 0.7 * stars((p + slope * 16.0) * 1.1 + 9.0, 0.2);
    sum += vec3(0.85, 0.92, 1.0) * far * 0.8;
    if (RendC.a > 0.0) {
        // Something of where it goes, at the very back.
        sum += RendC.rgb * (0.06 + 0.20 * fbm((p + slope * 9.0) * 0.22 + s * 0.03)) * RendC.a;
    }
    return 1.0 - exp(-sum * 1.35);
}

// ---- a crack ----

float line(float d, float w) {
    return smoothstep(w, w * 0.25, d);
}

float rayLength(float k, float seed, float brittle) {
    return mix(0.45, 0.62, brittle) + mix(0.5, 0.38, brittle) * hash(k * 3.1 + seed);
}

// Glass breaks in straight runs that change their mind.
float kink(float k, float r, float seed) {
    float g = r * 5.0 + hash(k * 4.3);
    float i = floor(g);
    return mix(hash(i + k * 13.0 + seed), hash(i + 1.0 + k * 13.0 + seed), fract(g)) - 0.5;
}

vec4 crack() {
    float seed = RendA.z;
    float open = RendA.y;
    float since = RendA.w;
    float brittle = RendB.x;
    vec2 p = local / RendA.x;
    float r = length(p);
    float a = atan(p.y, p.x);
    float flash = exp(-since * 0.32);

    // The two rays this place is between.
    float below = 99.0;
    float above = 99.0;
    float lowRay = 0.0;
    float highRay = 0.0;
    for (int i = 0; i < RAYS; i++) {
        float k = float(i);
        float ang = (k + 0.8 * hash(k * 1.7 + seed)) / float(RAYS) * TAU + kink(k, r, seed) * 0.36;
        float diff = mod(a - ang + TAU * 2.0, TAU);
        if (diff < below) {
            below = diff;
            lowRay = k;
        }
        if (TAU - diff < above) {
            above = TAU - diff;
            highRay = k;
        }
    }
    float f = below / max(1.0e-4, below + above);
    float lowLen = rayLength(lowRay, seed, brittle) * open;
    float highLen = rayLength(highRay, seed, brittle) * open;
    float reach = mix(lowLen, highLen, f);

    float px = length(vec2(dFdx(p.x), dFdy(p.x))) + length(vec2(dFdx(p.y), dFdy(p.y)));
    float thick = 0.0075 + 0.0045 * brittle;
    float taper = max(0.12, 1.0 - r / max(0.05, reach));
    float wide = max(thick * taper, px * 0.9);
    float lit = line(below * r, wide) * step(r, lowLen) + line(above * r, wide) * step(r, highLen);
    // A bevel beside every line: one lip of the glass takes the light, the other loses it.
    float bevel = smoothstep(wide * 3.0, wide, below * r) * step(r, lowLen) - smoothstep(wide * 3.0, wide, above * r) * step(r, highLen);

    float forkAt = 0.22 + 0.3 * hash(lowRay * 5.3 + seed);
    float fork = abs(below - (r - forkAt) * (0.6 + 0.8 * hash(lowRay * 2.9 + seed))) * r;
    lit += 0.8 * line(fork, wide * 0.8) * step(forkAt, r) * step(r, min(lowLen, forkAt + 0.34));

    float ring = 0.0;
    for (int j = 0; j < 5; j++) {
        float n = float(j);
        float base = (0.10 + 0.155 * n + 0.012 * n * n) * mix(0.9, 1.1, brittle);
        float ra = base * (1.0 + 0.5 * (hash(lowRay * 2.3 + n * 7.7 + seed) - 0.5));
        float rb = base * (1.0 + 0.5 * (hash(highRay * 2.3 + n * 7.7 + seed) - 0.5));
        float rr = 1.0 / mix(1.0 / ra, 1.0 / rb, f);
        float there = step(mix(0.34, 0.12, brittle), hash(vec2(lowRay + seed, n))) * step(rr, min(lowLen, highLen));
        lit += 0.75 * line(abs(r - rr), wide * 0.75) * there;
        ring += step(rr, r);
    }
    lit = min(lit, 1.6);

    // Each shard looks at the world a little off.
    vec2 id = vec2(lowRay + seed, ring);
    float hold = smoothstep(reach + 0.10, reach * 0.55, r) * open;
    vec2 tilt = hash2(id) - 0.5;
    vec2 push = tilt * (0.34 + 0.22 * brittle + 0.5 * flash) * hold * RendA.x * 0.55;
    // And the whole of it is drawn in toward the hole.
    push -= normalize(p + 1.0e-4) * 0.10 * exp(-r * 3.0) * hold * RendA.x;

    // The blow runs out through the air.
    float front = since * 0.16;
    float wake = exp(-pow((r - front) * 9.0, 2.0)) * exp(-since * 0.16) * step(since, 14.0);
    push += normalize(p + 1.0e-4) * wake * 0.30 * RendA.x;

    vec3 col = behind(pixels(push), 0.10 + 0.25 * flash + 0.06 * brittle);
    float gleam = pow(max(0.0, 1.0 - abs(dot(p, normalize(tilt + 1.0e-4)) * 2.4 + tilt.x * 2.0)), 6.0);
    col += (0.10 + 0.10 * brittle) * gleam * hold * vec3(0.8, 0.9, 1.0);
    col += bevel * 0.30 * hold;

    // Shards that have gone, and the hole.
    float gone = step(mix(0.95, 0.86, brittle), hash(id * 1.31 + 3.0)) * step(r, reach * 0.72) * step(0.5, ring);
    float hole = smoothstep(0.085, 0.06, r * (1.0 - 0.25 * noise(p * 22.0 + seed)) / max(0.15, open)) * step(0.05, open);
    float window = max(gone * hold, hole);
    if (window > 0.0) {
        vec3 in_ = interior(local);
        // A pane that is gone still has its thickness: the light comes in over the edge of it.
        float lip = smoothstep(0.10, 0.0, min(below, above) * r);
        col = mix(col, in_ + lip * 0.35 * aurora(a / TAU + RendTime * 0.1), window);
    }

    vec3 hue = aurora(a / TAU + r * 0.5 + seed * 0.1 + RendTime * 0.12);
    float beat = 0.75 + 0.25 * sin(RendTime * 9.0 - r * 10.0);
    float hot = lit * (0.62 + 0.25 * brittle * beat + 1.2 * flash) * open;
    float halo = (smoothstep(0.055, 0.0, below * r) * step(r, lowLen) + smoothstep(0.055, 0.0, above * r) * step(r, highLen)) * 0.5;
    col += hue * halo * (0.20 + 0.30 * brittle * beat + 0.6 * flash) * hold * smoothstep(0.02, 0.16, r);
    col = mix(col, mix(hue, vec3(1.0), 0.45 + 0.35 * flash), clamp(hot, 0.0, 1.0));
    col += vec3(0.75, 0.9, 1.0) * flash * exp(-r * 5.5) * 0.8;
    col += hue * wake * 0.5;

    float alpha = clamp(max(max(hold * 1.4, lit * open), max(window, wake)) + flash * exp(-r * 4.5), 0.0, 1.0);
    alpha *= smoothstep(1.62, 1.35, r);
    return vec4(col, alpha);
}

// ---- an opening ----

// How far the middle of it wanders at that height.
float wander(float y, float seed) {
    return (noise(vec2(y * 1.3, seed)) - 0.5) * 0.5 + (noise(vec2(y * 4.1, seed + 8.0)) - 0.5) * 0.2;
}

// A torn edge: straight runs of no two lengths alike.
float tooth(float x, float seed) {
    x += 0.35 * sin(x * 2.3 + seed);
    float i = floor(x);
    return mix(hash(i * 1.37 + seed), hash((i + 1.0) * 1.37 + seed), fract(x)) - 0.5;
}

float jag(float y, float seed, float wide) {
    return (tooth(y * 0.62 + 1.7, seed) * 1.25 + tooth(y * 1.75, seed + 4.0) * 0.62 + tooth(y * 5.1, seed + 9.0) * 0.20)
            * min(0.95, 0.12 + 0.17 * wide);
}

vec4 opening() {
    float seed = RendA.z;
    float wide = RendA.x;
    float high = RendA.y;
    float much = RendA.w;
    float ripping = RendB.x;
    float strain = RendB.y;
    float since = RendB.z;
    vec2 p = local;
    float v = (p.y + jag(p.x * 0.8 + 3.0, seed + 9.7, wide) * 0.8) / max(0.05, high * 0.5);
    float shut = exp(-wide * 1.4);
    float shake = strain * ripping * 0.035;
    p.x += shake * sin(p.y * 23.0 + RendTime * 61.0);
    float middle = wander(p.y, seed) * (0.25 + 0.5 * shut) * min(1.0, high * 0.5);
    float lens = pow(max(0.0, 1.0 - v * v), 0.95);
    float half_ = lens * wide * 0.5;
    float rough = smoothstep(0.0, 0.12, lens);
    float left = p.x - (middle - half_ - jag(p.y, seed + 1.3, wide) * rough);
    float right = (middle + half_ + jag(p.y, seed + 5.1, wide) * rough) - p.x;
    // Over nothing above its tips, and under nothing below.
    float tip = (1.0 - abs(v)) * high * 0.5;
    float d = min(min(left, right), tip + 0.02);
    float sideways = left < right ? -1.0 : 1.0;

    float flash = exp(-since * 0.30);
    float out_ = max(0.0, -d);
    float near = exp(-out_ * (1.5 + 1.2 * shut));
    float fit = smoothstep(1.34, 0.9, abs(v));

    // Round it the air is glass that has been pulled to breaking.
    vec2 grid = vec2(p.x, p.y) * 2.2 + seed;
    vec2 cell = floor(grid);
    vec2 at = fract(grid);
    float one = 9.0;
    float two = 9.0;
    vec2 who = vec2(0.0);
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 n = vec2(float(x), float(y));
            vec2 o = n + hash2(cell + n) - at;
            // Pulled out sideways, so the pieces are splinters that point away from it.
            o.y *= 1.9;
            float dist = length(o);
            if (dist < one) {
                two = one;
                one = dist;
                who = cell + n;
            } else if (dist < two) {
                two = dist;
            }
        }
    }
    float seam = two - one;
    float broken = near * fit * smoothstep(0.95, 0.25, out_);
    vec2 tilt = hash2(who + 2.0) - 0.5;
    vec2 push = vec2(sideways * 0.42 * near * near, 0.0) + tilt * 0.34 * broken;
    push.y += p.y * 0.05 * near;
    float front = since * 0.55;
    float span = length(vec2(max(0.0, out_), 0.0));
    float wake = exp(-pow((span - front) * 1.7, 2.0)) * exp(-since * 0.20) * step(since, 12.0) * fit;
    push.x += sideways * wake * 0.5;
    push *= much;

    vec3 col = behind(pixels(push), 0.14 + 0.22 * strain * ripping + 0.2 * flash);
    vec3 hue = aurora(p.y * 0.16 + sideways * 0.13 + seed * 0.2 + RendTime * 0.10);
    // Splinters: a lit lip and a dark one, and the light of the inside caught in them.
    col *= 1.0 - 0.28 * broken * step(0.5, hash(who));
    col += (0.16 + 0.35 * near) * broken * pow(max(0.0, tilt.x * sideways * 2.0), 1.5) * hue;
    col += smoothstep(0.10, 0.02, seam) * broken * (0.35 + 0.5 * strain * ripping) * mix(hue, vec3(1.0), 0.35);

    // The inside lights the air about it.
    col += hue * (0.32 * exp(-out_ * 3.2) + 0.10 * exp(-out_ * 1.1)) * fit * step(d, 0.0) * much;

    float alpha = clamp(near * 1.5 * fit, 0.0, 1.0) * much;

    if (d > 0.0) {
        vec3 in_ = interior(p - vec2(middle, 0.0));
        float w = min(1.0, wide * 0.5);
        float ripple = sin(length(vec2(p.x - middle, p.y * 0.7)) * 7.0 - RendTime * 6.0);
        in_ += hue * 0.10 * max(0.0, ripple) * exp(-d * 1.4);
        // It has an edge and the edge has a thickness.
        in_ += aurora(p.y * 0.3 + RendTime * 0.2 + sideways * 0.2) * exp(-d * 5.5) * (0.9 + 0.8 * flash) * mix(1.4, 1.0, w);

        // What still holds across it: it draws out, pales and goes.
        if (ripping > 0.5) {
            for (int i = 0; i < 9; i++) {
                float k = float(i);
                float y0 = (hash(k * 3.7 + seed) - 0.5) * high * 0.86;
                float snaps = 0.35 + 5.0 * hash(k * 9.1 + seed);
                float whole = smoothstep(snaps, snaps * 0.75, wide);
                float u = clamp(left / max(0.02, left + right), 0.0, 1.0);
                float sag = sin(u * 3.14159) * 0.10 * sin(RendTime * (9.0 + k) + k) * (0.4 + strain);
                float thin = (0.030 * (1.0 - 0.6 * wide / snaps)) * (0.5 + 0.9 * abs(u - 0.5) * 2.0);
                float on = smoothstep(thin, thin * 0.3, abs(p.y - y0 - sag - (hash(k + 2.0) - 0.5) * 0.5 * (u - 0.5)));
                in_ = mix(in_, mix(hue, vec3(1.0), 0.75), on * whole);
            }
        }
        col = mix(col, in_, much * smoothstep(0.0, 0.02, d));
        alpha = max(alpha, much);
    }

    // The torn rim, white where it is giving.
    float rim = smoothstep(0.055 + 0.03 * flash, 0.0, abs(d)) * rough;
    col = mix(col, mix(hue, vec3(1.0), 0.65 + 0.35 * max(flash, strain * ripping)), rim * much);
    alpha = max(alpha, rim * much);

    // And past its tips it is still only a crack.
    float over = abs(v) - 1.0;
    if (over > -0.12 && over < 0.42) {
        float run = abs(p.x - wander(p.y, seed) * (0.25 + 0.5 * shut) * min(1.0, high * 0.5) - (hash(floor(p.y * 9.0) + seed) - 0.5) * 0.10);
        float ends = line(run, 0.035 * (1.0 - over / 0.42) + 0.004) * step(over, 0.36 + 0.06 * sin(seed));
        col = mix(col, mix(hue, vec3(1.0), 0.6), ends * much * 0.9);
        alpha = max(alpha, ends * much);
    }
    col += vec3(0.8, 0.85, 1.0) * flash * near * 0.45 * fit;
    return vec4(col, alpha);
}

// ---- pieces of it ----

vec4 shard() {
    vec3 bary = vec3(local, 1.0 - local.x - local.y);
    float edge = min(bary.x, min(bary.y, bary.z));
    vec2 tilt = tint.rg * 2.0 - 1.0;
    vec3 col = behind(tilt * ScreenSize.y * 0.07, 0.25);
    float turn = tint.b;
    vec3 hue = aurora(turn * 2.0 + bary.x * 0.5 + RendTime * 0.1);
    float rim = smoothstep(0.10, 0.0, edge);
    float gleam = pow(max(0.0, 1.0 - abs(bary.x - bary.y + (turn - 0.5) * 2.0) * 2.2), 4.0);
    col += hue * (0.10 + 0.75 * rim) + vec3(0.9, 0.95, 1.0) * gleam * 0.55;
    col = mix(col, vec3(1.0), smoothstep(0.035, 0.0, edge) * 0.6);
    return vec4(col, tint.a);
}

// ---- a wall that is drawn in ----

vec3 hash3(vec3 p) {
    return fract(sin(vec3(dot(p, vec3(127.1, 311.7, 74.7)), dot(p, vec3(269.5, 183.3, 246.1)), dot(p, vec3(113.5, 271.9, 124.6)))) * 43758.5453);
}

vec4 wall() {
    float much = RendA.y;
    float since = RendA.w;
    float way = RendB.x;
    float dense = RendB.y;
    vec3 n = vec3(cos(local.y) * cos(local.x), sin(local.y), cos(local.y) * sin(local.x));

    // How far round from the palms, which press at the two ends of the axis.
    float off = acos(clamp(abs(dot(n, RendC.xyz)), 0.0, 1.0));
    float front = since * 0.17;
    float wake = exp(-pow((off - front) * 4.5, 2.0)) * exp(-since * 0.07);
    float dent = exp(-off * 3.4) * exp(-since * 0.16);
    float breath = exp(-since * 0.22);

    // Panes: the wall is glass, and glass does not shrink, it breaks finer.
    vec3 grid = n * (3.6 + 2.2 * dense) + RendA.z;
    vec3 cell = floor(grid);
    float one = 9.0;
    float two = 9.0;
    vec3 who = vec3(0.0);
    for (int z = -1; z <= 1; z++) {
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                vec3 at = cell + vec3(float(x), float(y), float(z));
                float dist = length(at + hash3(at) - grid);
                if (dist < one) {
                    two = one;
                    one = dist;
                    who = at;
                } else if (dist < two) {
                    two = dist;
                }
            }
        }
    }
    float seam = two - one;
    vec3 tilt = hash3(who + 4.0) - 0.5;
    float live = clamp(wake * 1.2 + dent * 1.3 + 0.35 * breath, 0.0, 1.0);

    // The picture is drawn in or let out with it, and every pane has it a little off.
    vec2 middle = ScreenSize * 0.5;
    vec2 px = (gl_FragCoord.xy - middle) * (way < 0.0 ? 0.10 : -0.08) * (breath + wake);
    px += tilt.xy * ScreenSize.y * (0.018 + 0.07 * live);
    vec3 col = behind(px, 0.05 + 0.15 * live);

    vec3 hue = aurora(off * 0.45 + tilt.z * 0.12 + RendTime * 0.10);
    float thin = fwidth(seam) * 1.2 + 0.012;
    float line_ = smoothstep(0.045 + thin, thin, seam);
    float glow = smoothstep(0.30, 0.0, seam);
    col *= 1.0 - 0.16 * live * step(0.5, hash(who.xy + who.z));
    col += hue * glow * (0.40 * wake + 0.30 * dent + 0.06 * breath);
    col = mix(col, mix(hue, vec3(1.0), 0.5), line_ * clamp(0.9 * wake + 0.8 * dent + 0.28 * breath, 0.0, 1.0));
    // The front itself, where the wall has just given.
    float crest = exp(-pow((off - front) * 16.0, 2.0)) * exp(-since * 0.10);
    col += mix(hue, vec3(1.0), 0.35) * crest * 0.55;
    // And where the hands are it is stars, for a moment.
    float gap = smoothstep(0.75, 1.0, dent) * step(0.35, hash(who.yz + who.x));
    col = mix(col, 1.0 - exp(-(hue * 0.9 + vec3(0.1))), gap * 0.6);

    float alpha = clamp(live * 1.5 + 0.35 * breath + crest, 0.0, 1.0) * much;
    return vec4(col, alpha);
}

void main() {
    vec4 color = RendMode == 0 ? crack() : RendMode == 1 ? opening() : RendMode == 2 ? shard() : wall();
    if (color.a < 0.004) {
        discard;
    }
    fragColor = vec4(clamp(color.rgb, 0.0, 1.0), color.a);
}
