#version 150

// The finished frame, cut in two by the plane a blade of a hundred feet fell through, for whoever stands in that plane or
// near it. The halves slide past each other along the seam and are drawn apart; one lip is lit, the other in shade; between
// them there is nothing much. It shuts again. Nothing glows.
uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
// The plane: the way it faces, and the way the blade fell.
uniform vec3 CutSide;
uniform vec3 CutWay;
// The middle of the fan the blade swept, from the eye, in the plane: along and up; how far it reaches; how far aside the eye is.
uniform vec4 CutFan;
// In screen heights: how far the halves have slid and are drawn apart. Then how bright the seam is, and the charge.
uniform vec4 CutOpen;
// How much of it is seen from here, and the angle over which it has been cut.
uniform vec4 CutSeen;

in vec3 ray;

out vec4 fragColor;

vec2 inside(vec2 at) {
    vec2 in0 = abs(at);
    return ScreenSize - abs(ScreenSize - in0);
}

// So many pixels of it are parted into its colours, the way it has been moved.
vec3 frame(vec2 at, float split) {
    vec2 off = at - gl_FragCoord.xy;
    vec2 way = off / max(length(off), 1.0e-4) * split;
    vec2 lo = vec2(0.5);
    vec2 hi = ScreenSize - 0.5;
    float r = texture(Sampler0, clamp(inside(at - way), lo, hi) / ScreenSize).r;
    float g = texture(Sampler0, clamp(inside(at), lo, hi) / ScreenSize).g;
    float b = texture(Sampler0, clamp(inside(at + way), lo, hi) / ScreenSize).b;
    return vec3(r, g, b);
}

void main() {
    float tall = ScreenSize.y;
    float f = dot(ray, CutSide) / length(ray) + CutFan.w / 14.0;
    vec2 grad = vec2(dFdx(f), dFdy(f));
    float steep = max(length(grad), 1.0e-7);
    vec2 across = grad / steep;
    vec2 seam = vec2(-across.y, across.x);
    float px = f / steep;
    float side = px < 0.0 ? -1.0 : 1.0;
    float to = abs(px);

    // Is there any of the fan this way?
    vec2 plane = vec2(dot(ray, CutWay), ray.y);
    float far = max(length(plane), 1.0e-5);
    vec2 way = plane / far;
    float off = abs(CutFan.x * way.y - CutFan.y * way.x);
    bool isIn = length(CutFan.xy) < CutFan.z;
    float fan = isIn ? smoothstep(-0.45, 0.05, way.x) : smoothstep(CutFan.z, CutFan.z * 0.8, off) * step(0.0, dot(CutFan.xy, way));
    float up = atan(way.y, way.x);
    float cut = smoothstep(CutSeen.y - 0.02, CutSeen.y + 0.14, up);
    float hold = fan * cut * CutSeen.x;

    // Widest where the blade lies, and nothing overhead.
    float wide = smoothstep(1.75, 0.15, up) * mix(0.5, 1.0, smoothstep(-1.2, -0.15, up));
    float near = exp(-1.7 * to / tall);
    float slide = CutOpen.x * tall * hold * mix(0.3, 1.0, near) * mix(0.45, 1.0, wide);
    float gap = CutOpen.y * tall * hold * wide;

    float between = gap > 0.3 ? 1.0 - smoothstep(gap - 1.0, gap + 1.0, to) : 0.0;
    vec2 at = gl_FragCoord.xy - seam * side * slide - across * side * gap * exp(-5.0 * max(0.0, to - gap) / tall);
    vec3 colour = frame(at, 0.0022 * tall * near * near * hold);

    // The halves are not in one plane any more: the one lies over the other.
    float lies = clamp(CutOpen.x * 26.0, 0.0, 1.0) * hold;
    colour *= 1.0 + 0.07 * side * near * lies;
    float shade = side < 0.0 ? exp(-max(0.0, to - gap) / (0.022 * tall)) : 0.0;
    colour *= 1.0 - 0.6 * shade * lies;

    // Between them, the world turned over and nearly out.
    vec3 under = frame(gl_FragCoord.xy - across * px * 5.0 + seam * px * 1.5, 2.0) * vec3(0.11, 0.12, 0.16);
    under += vec3(0.05, 0.06, 0.08) * (1.0 - to / max(gap, 1.0));
    colour = mix(colour, under, between);

    // The lips.
    float lip = max(1.3, 0.0022 * tall * (0.6 + CutOpen.w));
    float edge = exp(-pow(abs(to - gap - 0.6) / lip, 2.0));
    vec3 lit = side > 0.0 ? vec3(0.97, 0.98, 1.0) : vec3(0.34, 0.38, 0.46);
    colour = mix(colour, lit, edge * lies * (side > 0.0 ? 0.95 : 0.8) * smoothstep(1.7, 1.0, up));

    // While the steel is in it, it is one bright line.
    float core = 1.0 - smoothstep(0.0, max(gap * 0.9, 1.8), to);
    colour = mix(colour, vec3(0.97, 0.98, 1.0), core * CutOpen.z * hold);

    float cover = smoothstep(0.0, 0.02, hold);
    if (cover < 0.004) {
        discard;
    }
    fragColor = vec4(colour, cover);
}
