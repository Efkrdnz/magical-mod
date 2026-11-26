#version 150

// The air a blade has gone through. Sampler0 is the finished frame. The sheet the blade swept drags what is seen through it
// after the blade. The line its point drew is a slit, turned to the eye: the two sides of the picture slide past each other
// along it, its lips are lit and it closes. Nothing glows.
uniform sampler2D Sampler0;
uniform vec2 ScreenSize;

in vec2 local;
in float along;
in float line;

out vec4 fragColor;

vec3 behind(vec2 px, float split) {
    vec2 here = gl_FragCoord.xy;
    vec2 lo = vec2(0.5);
    vec2 hi = ScreenSize - 0.5;
    float r = texture(Sampler0, clamp(here + px * (1.0 - split), lo, hi) / ScreenSize).r;
    float g = texture(Sampler0, clamp(here + px, lo, hi) / ScreenSize).g;
    float b = texture(Sampler0, clamp(here + px * (1.0 + split), lo, hi) / ScreenSize).b;
    return vec3(r, g, b);
}

float hash(float n) {
    return fract(sin(n * 127.1) * 43758.5453);
}

// A short run of noise along the line, so that its lips are not ruled.
float ragged(float x) {
    float i = floor(x);
    float f = fract(x);
    return mix(hash(i), hash(i + 1.0), f * f * (3.0 - 2.0 * f));
}

vec2 unit(vec2 v) {
    float len = length(v);
    return len > 1.0e-7 ? v / len : vec2(0.0);
}

vec4 sheet(float left, float ends) {
    float up = local.y;
    // The way it went, on the screen: away from what is older.
    vec2 way = -unit(vec2(dFdx(local.x), dFdy(local.x)));
    float streak = 0.55 + 0.45 * hash(floor(up * 26.0));
    float body = smoothstep(0.02, 0.6, up) * smoothstep(1.0, 0.94, up);
    float drag = body * left * left * ends * streak;
    vec3 colour = behind(-way * ScreenSize.y * 0.08 * drag, 0.10 + 0.25 * drag);
    // Steel, seen for a moment in the streaks behind the blade.
    float steel = body * ends * smoothstep(0.72, 1.0, left) * smoothstep(0.7, 1.0, streak);
    colour = mix(colour, vec3(0.84, 0.87, 0.92), 0.45 * steel);
    return vec4(colour, smoothstep(0.0, 0.05, drag));
}

vec4 slit(float left, float ends) {
    float v = local.y * 2.0 - 1.0;
    float to = abs(v);
    vec2 across = unit(vec2(dFdx(local.y), dFdy(local.y)));
    vec2 way = unit(vec2(dFdx(along), dFdy(along)));
    float rough = ragged(along * 34.0) * 0.6 + ragged(along * 91.0 + 7.0) * 0.4;

    // It opens at once and closes slowly.
    float open = left * left * (3.0 - 2.0 * left);
    float wide = 0.20 * ends * open * (0.75 + 0.5 * rough);
    float aa = fwidth(v) + 1.0e-5;
    float gap = 1.0 - smoothstep(wide - aa, wide + aa, to);

    // The two sides slide past each other, and are drawn apart.
    float near = pow(clamp(1.0 - to, 0.0, 1.0), 1.5);
    float torn = near * ends * sqrt(left);
    vec2 px = way * sign(v) * ScreenSize.y * 0.055 * torn - across * sign(v) * ScreenSize.y * 0.02 * torn;
    // Through the gap the world is seen turned over.
    px = mix(px, -across * v * ScreenSize.y * 0.10, gap);
    vec3 colour = behind(px, 0.08 + 0.35 * torn);
    colour = mix(colour, colour * vec3(0.20, 0.22, 0.27), gap * 0.9);

    // At the blade itself the whole gap is one bright edge.
    float fresh = smoothstep(0.80, 1.0, left);
    float core = 1.0 - smoothstep(0.0, max(wide * 0.8, aa), to);
    colour = mix(colour, vec3(0.97, 0.98, 1.0), core * fresh);

    // Its lips: one lit, one in shade.
    float lip = max(wide * 0.42, 1.6 * aa);
    float upper = 1.0 - smoothstep(0.0, lip, abs(v - wide));
    float lower = 1.0 - smoothstep(0.0, lip, abs(v + wide));
    float seen = ends * smoothstep(0.0, 0.35, left);
    colour = mix(colour, vec3(0.96, 0.98, 1.0), 0.95 * upper * seen);
    colour = mix(colour, vec3(0.62, 0.68, 0.78), 0.75 * lower * seen);

    float cover = max(smoothstep(0.0, 0.05, torn), gap * ends);
    return vec4(colour, cover);
}

void main() {
    float left = 1.0 - local.x;
    if (left <= 0.0) {
        discard;
    }
    // The cut comes to a point at both its ends.
    float ends = smoothstep(0.0, 0.22, along) * smoothstep(1.0, 0.80, along);
    vec4 here = line > 0.5 ? slit(left, ends) : sheet(left, ends);
    here.a *= smoothstep(0.0, 0.10, left);
    if (here.a < 0.004) {
        discard;
    }
    fragColor = here;
}
