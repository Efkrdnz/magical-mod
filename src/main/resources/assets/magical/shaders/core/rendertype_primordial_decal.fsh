#version 150

#moj_import <magical:primordial.glsl>

// Paints the terrain behind each pixel (Sampler0: its depth, copied before entities draw) and
// writes that depth back, so a body standing on the mark hides it. Blended premultiplied: alpha
// darkens what is under it, rgb adds light.
//
// Kinds: 0 SHADOW (a disc of ink with crawling edges; param = darkness), 1 WOUND (the void worn by
// the surfaces of a spherical wound and its shaft; radius = the sphere, param = how bright), 2 RING
// (a bright ring running out over the ground; param = life), 3 MARK (an ink ring of turning dashes
// under a marked body's feet; param = strength), 4 HEAT (Dawn's burn over the ground; radius = the
// reach, param = how far out the front is, as a share of it), 5 SUNLIGHT (Dawn's light on the ground,
// drawn with a multiplying blend by PrimordialRenderTypes.sunlight()), 6 and 7 MOLTEN (Sunder's chasm
// walls, a straight cut and a ring), 8 CRACKS (Genesis's omen: green-lit cracks running out over the
// ground; radius = the reach, param = how far out they have run as a share of it, tint.r how far they
// have split open, tint.a the strength), 9 CONTOUR (Genesis's regrowth: a line of light at the height
// of the decal's centre, wherever the land crosses it; radius = the reach, param = its life).

uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
uniform float GameTime;

flat in vec3 centre;
flat in float kind;
flat in float radius;
flat in float param;
flat in vec4 tint;
flat in mat4 invProj;
flat in mat4 invView;

out vec4 fragColor;

void main() {
    vec2 uv = gl_FragCoord.xy / ScreenSize;
    float depth = texture(Sampler0, uv).r;
    if (depth >= 1.0) {
        discard;
    }
    vec4 view = invProj * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    view /= view.w;
    vec3 world = (invView * vec4(view.xyz, 1.0)).xyz;
    vec3 p = world - centre;
    float h = length(p.xz);
    float t = GameTime * 24000.0;
    vec3 light = vec3(0.0);
    float ink = 0.0;

    if (kind < 0.5) {
        float d = h / radius;
        float crawl = pFbm2(p.xz * 0.09 + vec2(t * 0.004, -t * 0.003));
        float reach = 0.82 + 0.22 * crawl;
        float body = 1.0 - smoothstep(reach - 0.18, reach, d);
        ink = body * param * (0.62 + 0.3 * (1.0 - d));
        float rim = exp(-pow((d - reach) / 0.025, 2.0)) * param * param;
        light = tint.rgb * rim * 0.9;
    } else if (kind < 1.5) {
        float dist = length(p);
        float shell = smoothstep(radius + 1.9, radius + 0.7, dist) * smoothstep(radius - 1.6, radius - 0.5, dist);
        float shaftR = max(1.5, radius * 0.18);
        float shaft = step(p.y, -radius * 0.6) * smoothstep(shaftR + 1.9, shaftR + 0.7, h) * smoothstep(shaftR - 1.4, shaftR - 0.4, h);
        float lining = max(shell, shaft) * param;
        if (lining <= 0.0) {
            discard;
        }
        vec2 s = (gl_FragCoord.xy - 0.5 * ScreenSize) / ScreenSize.y;
        vec3 deep = pVoid(s, t, tint.rgb);
        // The lip where the wound meets the untouched ground burns hottest.
        float lip = exp(-pow(p.y / 1.4, 2.0)) * smoothstep(radius - 3.0, radius + 0.5, h) * shell;
        float veins = smoothstep(0.55, 0.8, pFbm3(p * 0.25 + vec3(0.0, t * 0.01, 0.0)));
        light = (deep + tint.rgb * (lip * 1.6 + veins * 0.35)) * lining;
        ink = lining * 0.96;
    } else if (kind < 2.5) {
        if (abs(p.y) > 8.0) {
            discard;
        }
        float width = 1.0 + radius * 0.035;
        float ring = exp(-pow((h - radius) / width, 2.0));
        float wake = smoothstep(radius - width * 7.0, radius - width, h) * (1.0 - smoothstep(radius - width, radius, h));
        float grit = 0.6 + 0.5 * pNoise2(vec2(atan(p.z, p.x) * 20.0, h * 0.4));
        light = tint.rgb * ring * param * grit * 1.4;
        ink = wake * param * 0.35;
    } else if (kind < 3.5) {
        if (abs(p.y) > 2.0) {
            discard;
        }
        float a = atan(p.z, p.x);
        float dash = smoothstep(0.35, 0.5, fract(a / P_TAU * 10.0 + t * 0.01)) * smoothstep(0.95, 0.8, fract(a / P_TAU * 10.0 + t * 0.01));
        float band = exp(-pow((h - radius) / 0.07, 2.0));
        float inner = exp(-pow((h - radius * 0.72) / 0.05, 2.0));
        ink = (band * (0.5 + 0.5 * dash) + inner * 0.5) * param;
        light = tint.rgb * band * dash * param * 0.8;
    } else if (kind > 8.5) {
        // CONTOUR: the land is lit where it crosses one height, so on a mountain the line runs round
        // its slopes like a contour on a map; above it, the ground just passed glows faintly green.
        float d = h / radius;
        if (d > 1.0 || p.y > 6.0 || p.y < -1.5) {
            discard;
        }
        float line = exp(-p.y * p.y * 1.6);
        float wake = smoothstep(6.0, 0.0, p.y) * step(0.0, p.y);
        float grain = 0.7 + 0.3 * pNoise2(p.xz * 0.6 + vec2(t * 0.05, 0.0));
        float edge = 1.0 - smoothstep(0.88, 1.0, d);
        vec3 gold = vec3(1.0, 0.9, 0.55);
        vec3 moss = vec3(0.55, 1.0, 0.45);
        light = (gold * line * 1.5 * grain + moss * wake * 0.22) * param * edge;
        ink = 0.0;
    } else if (kind > 7.5) {
        // CRACKS: the edges between ragged cells, broken up so they read as cracks rather than a net,
        // running out from the middle with a soft green glow and, as they split, a dark seam down them.
        float d = h / radius;
        float jag = (pFbm2(p.xz * 0.05) - 0.5) * 0.12;
        float front = param + jag;
        if (d > front + 0.02 || abs(p.y) > 10.0) {
            discard;
        }
        vec2 warp = p.xz * 0.11 + vec2(pFbm2(p.xz * 0.04), pFbm2(p.xz * 0.04 + 7.3)) * 1.6;
        vec2 cell = pCell2(warp);
        float edge = cell.y - cell.x;
        vec2 fineCell = pCell2(warp * 2.3 + 11.0);
        float fineEdge = fineCell.y - fineCell.x;
        float broken = smoothstep(0.35, 0.6, pFbm2(p.xz * 0.09 + 3.1));
        float brokenFine = smoothstep(0.55, 0.75, pFbm2(p.xz * 0.15 + 8.7));
        float crack = smoothstep(0.045, 0.0, edge) * broken + smoothstep(0.03, 0.0, fineEdge) * brokenFine * 0.5;
        float core = smoothstep(0.02 * (0.3 + tint.r), 0.0, edge) * broken;
        float lead = exp(-pow((d - front) / 0.02, 2.0));
        float pulse = 0.75 + 0.25 * sin(t * 0.12 - h * 0.15);
        vec3 moss = vec3(0.45, 1.0, 0.5);
        light = moss * (crack * (0.4 + 0.5 * tint.r) * pulse + lead * crack * 1.2);
        ink = core * tint.r * 0.85;
    } else if (kind > 5.5) {
        // MOLTEN (6 a straight cut, 7 a ring): the walls of Sunder's chasm, white-hot where the seam has
        // passed and cooling through orange to dark. tint.r and tint.b carry the cut's direction, tint.g
        // how far the split has run (0..1), tint.a the strength; param is how far it has cooled; radius
        // is the cut's half-length, or the ring's radius.
        vec2 u = vec2(tint.r * 2.0 - 1.0, tint.b * 2.0 - 1.0);
        vec2 f = vec2(-u.y, u.x);
        float sl = dot(p.xz, u);
        float al = dot(p.xz, f);
        float across;
        float along;
        if (kind < 6.5) {
            across = abs(al);
            along = abs(sl) / radius;
        } else {
            across = abs(length(p.xz) - radius);
            along = abs(atan(sl, -al)) / 3.14159265;
        }
        if (along > tint.g || p.y > 1.2 || p.y < -44.0) {
            discard;
        }
        float wall = smoothstep(2.1, 2.8, across) * (1.0 - smoothstep(3.4, 4.3, across));
        if (wall <= 0.0) {
            discard;
        }
        float heat = 1.0 - clamp(param, 0.0, 1.0);
        float veins = smoothstep(0.5, 0.78, pFbm2(vec2(sl * 0.3 + al * 0.3, p.y * 0.32)));
        float lip = exp(-p.y * p.y * 0.08);
        vec3 white = vec3(1.0, 0.94, 0.82);
        vec3 orange = vec3(1.0, 0.42, 0.07);
        vec3 ember = vec3(0.35, 0.04, 0.0);
        vec3 colour = heat > 0.6 ? mix(orange, white, (heat - 0.6) / 0.4) : mix(ember, orange, heat / 0.6);
        float glow = wall * (0.25 + 0.75 * veins) * (0.6 + 0.6 * lip) * smoothstep(0.0, 0.25, heat);
        light = colour * glow * 1.6;
        ink = wall * (1.0 - heat) * 0.25;
        gl_FragDepth = depth;
        fragColor = vec4(light * tint.a, clamp(ink, 0.0, 1.0) * tint.a);
        return;
    } else if (kind < 4.5) {
        // HEAT: radius is the whole reach, param the share of it the burn front has run out to,
        // tint.a how strong the light is. A ragged white-gold front, embers in the cracks behind it
        // that cool as it moves on, and a warm wash over everything the sun stands over.
        float d = h / radius;
        if (d > 1.06) {
            discard;
        }
        float jag = (pFbm2(p.xz * 0.07 + vec2(t * 0.003, 0.0)) - 0.5) * 0.09;
        float edge = d - (param + jag);
        float front = exp(-pow(edge / 0.012, 2.0)) * step(0.001, param) * (1.0 - smoothstep(0.98, 1.04, param));
        float behind = 1.0 - smoothstep(-0.01, 0.01, edge);
        float cool = clamp(-edge / 0.45, 0.0, 1.0);
        float cracks = smoothstep(0.6, 0.78, pFbm2(p.xz * 0.32 + vec2(0.0, t * 0.002)));
        float flicker = 0.75 + 0.25 * pNoise2(p.xz * 0.5 + vec2(t * 0.08));
        float rim = 1.0 - smoothstep(0.96, 1.06, d);
        vec3 hot = vec3(1.0, 0.62, 0.22);
        vec3 ember = vec3(1.0, 0.34, 0.06);
        light = hot * front * 0.85 * flicker
                + ember * cracks * behind * (1.0 - 0.75 * cool) * flicker * 0.7
                + tint.rgb * 0.07 * rim;
        ink = behind * 0.22 * (0.5 + 0.5 * cool) * rim;
    } else {
        // SUNLIGHT: drawn with a multiplying blend (dst * (1 + src)), so it brightens the ground
        // in its own colour and keeps its texture and its light - a cellar stays darker than a field.
        // tint.rgb carries where the sun stands relative to the centre; tint.a is how strong it is.
        float d = h / radius;
        if (d > 1.15) {
            discard;
        }
        vec3 sunAt = vec3((tint.r - 0.5) * 2.0 * radius, tint.g * 130.0, (tint.b - 0.5) * 2.0 * radius);
        vec3 toSun = normalize(sunAt - p);
        vec3 n = normalize(cross(dFdx(world), dFdy(world)));
        // The world here is camera-relative, so the eye is the origin: a face always faces it.
        if (dot(n, -world) < 0.0) {
            n = -n;
        }
        float facing = max(dot(n, toSun), 0.0);
        float low = clamp(1.0 - sunAt.y / 45.0, 0.0, 1.0);
        vec3 colour = mix(vec3(1.0, 0.78, 0.5), vec3(1.0, 0.45, 0.18), low);
        float reach = 1.0 - smoothstep(0.85, 1.15, d);
        float lit = (0.35 + 2.6 * facing) * reach * tint.a;
        gl_FragDepth = depth;
        fragColor = vec4(colour * lit, 1.0);
        return;
    }
    gl_FragDepth = depth;
    fragColor = vec4(light * tint.a, clamp(ink, 0.0, 1.0) * tint.a);
}
