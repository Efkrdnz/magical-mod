#version 150

// A string. Sampler0 is the finished frame. Loose it is twisted thread, pale and matt; tight it is a wire: drawn thin,
// lit along its upper side with a glint that runs, and what is seen beside it is bent toward it. Where something has gone
// through it, it is white.
uniform sampler2D Sampler0;
uniform vec2 ScreenSize;

in vec2 local;
in vec4 told;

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

vec2 unit(vec2 v) {
    float len = length(v);
    return len > 1.0e-7 ? v / len : vec2(0.0);
}

void main() {
    float v = local.y;
    float to = abs(v);
    float tight = told.r;
    float lit = told.g;
    float aa = fwidth(v) + 1.0e-5;

    // What is beside it, drawn in.
    vec2 across = unit(vec2(dFdx(v), dFdy(v)));
    float near = clamp(1.0 - to / 9.0, 0.0, 1.0);
    float bent = tight * near * near;
    vec2 px = across * sign(v) * ScreenSize.y * 0.010 * bent;
    vec3 colour = behind(px, 0.5);
    // And a thin shade off it on either side, so that it can be seen against anything.
    float shade = (1.0 - smoothstep(1.0, 2.6, to)) * (0.34 + 0.22 * tight);
    colour *= 1.0 - shade;

    // The thread, round, and twisted where there is room to see it.
    float body = 1.0 - smoothstep(1.0 - aa, 1.0 + aa, to);
    float round = sqrt(max(0.0, 1.0 - min(1.0, v * v)));
    float twist = local.x * 26.0 + v * 1.5;
    float fibre = 0.5 + 0.5 * sin(twist * 6.2831853);
    float seen = 1.0 - smoothstep(0.15, 0.6, fwidth(twist));
    vec3 thread = vec3(0.93, 0.87, 0.74) * (0.55 + 0.45 * round) * (1.0 - 0.30 * seen * fibre);

    // The wire.
    float glint = pow(0.5 + 0.5 * cos(local.x * 1.35), 30.0);
    vec3 wire = mix(vec3(0.50, 0.52, 0.56), vec3(0.97, 0.97, 1.0), 0.35 + 0.65 * round);
    wire += vec3(0.25, 0.22, 0.14) * glint;
    vec3 own = mix(thread, wire, tight);
    own = mix(own, vec3(1.0, 0.98, 0.92), lit);
    colour = mix(colour, own, body);

    // Lit, it has a little light about it as well.
    float halo = lit * exp(-to * 0.55);
    colour = mix(colour, vec3(1.0, 0.93, 0.80), halo * 0.75);

    float cover = max(max(body, shade * 1.6), max(halo, smoothstep(0.0, 0.06, bent)));
    float alpha = clamp(cover, 0.0, 1.0) * told.a;
    if (alpha < 0.004) {
        discard;
    }
    fragColor = vec4(colour, alpha);
}
