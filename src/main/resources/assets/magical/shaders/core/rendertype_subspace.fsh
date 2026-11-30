#version 150

#moj_import <magical:magic_common.glsl>
#moj_import <magical:magic_frag.glsl>

uniform vec4 ColorModulator;
uniform sampler2D Sampler0;
uniform float SubspaceTime;

in vec2 texCoord0;
in vec4 vertexColor;
in vec3 shellNormal;
in vec3 viewDir;
flat in ivec4 magicA;
flat in vec2 magicB;

out vec4 fragColor;

// What this fragment belongs to. Mirrored in SubspaceKind, pinned by SubspaceShaderAssetsTest.
const int KIND_MEMBRANE = 0;
const int KIND_RIPPLE = 1;

// The optics, mirrored in SubspaceOptics where a test can reach them; a test reads both files.
const float A_PANE = 0.03;
const float SEAL_LIFT = 0.03;
const float A_LIMB = 0.62;
const float A_LIMB_SEALED = 0.84;
const float K_LIMB = 3.0;
const float K_SEALED = 2.4;
const float A_SHADOW = 0.62;
const float A_HIGHLIGHT = 0.52;
const float ARRIS_PIXELS = 1.2;
const float MIN_LIP_PIXELS = 1.5;
const float PX_RIPPLE = 6.0;
const float MERIDIANS = 24.0;
const float PARALLELS = 24.0;
const float MAJOR_EVERY = 4.0;
const float PX_LINE = 1.6;
const float PX_MAJOR = 2.6;
const float PX_OUTLINE = 2.2;
const float A_LINE = 0.5;
const float A_MAJOR = 0.72;
const float A_OUTLINE = 0.3;
const float LINE_GLOW = 0.55;
const float POLE_FADE_COS = 0.24;
const float WARP_TINT_AT = 0.18;
const float APERTURE_SIN = 0.9781476007338057;
const float GLOW_CEILING = 0.3;
const float GLOW_KNEE = 3.0;
const float GLOW_TINT = 0.45;
const float MIN_GRAD = 0.0001;
const float A_SKIRT = 0.28;
const float SKIRT_FALLOFF = 5.0;
const float SKIRT_GLOW = 0.5;

// The clock, mirrored in SubspaceGrid: everything that moves is a whole number of cycles over
// the wrap, so the clock can wrap without the grid jumping.
const float FLOW_PERIOD = 1200.0;
const float PULSE_PERIOD = 240.0;
const float JITTER_PERIOD = 400.0;
const float JITTER_FRAMES = 32.0;
const float FOOT_DEEPEST = 0.13;
const float FOOT_STEPS = 15.0;

const vec3 BODY = vec3(18.0, 26.0, 38.0) / 255.0;
const vec3 GLAZE = vec3(220.0, 235.0, 255.0) / 255.0;
const vec3 BURNISH = vec3(87.0, 188.0, 255.0) / 255.0;
const vec3 HAZE = vec3(169.0, 200.0, 240.0) / 255.0;
const vec3 GRID = vec3(168.0, 220.0, 255.0) / 255.0;
const vec3 WARP = vec3(197.0, 139.0, 255.0) / 255.0;
const vec3 INVERTED = vec3(255.0, 138.0, 168.0) / 255.0;

// A law, as SubspaceGrid.code writes it: none, or the SpaceRuleChange it makes, plus one.
const int NONE = 0;
const int RAISE = 1;
const int LOWER = 2;
const int ZERO = 3;
const int FLIP = 4;
const int LOCK = 5;
const int SURGE = 6;
const int AIM = 7;

// The categories, in SpaceRuleCategory order.
const int GRAVITY = 0;
const int VELOCITY = 1;
const int ACCELERATION = 2;
const int AIR = 3;
const int PRESSURE = 4;
const int MASS = 5;
const int TIME = 6;
const int FIELD = 7;
const int ENTROPY = 8;
const int FRICTION = 9;
const int BOUNDARY = 10;
const int COLLISION = 11;

// What each law does to the grid, indexed by its code. Rates are in halves, so that every
// product of two of them, times the cycles in a wrap, is still a whole number.
const float FLOW_RATE[8] = float[8](2.0, 5.0, 1.0, 0.0, -2.0, 0.0, 9.0, 2.0);
const float TIME_RATE[8] = float[8](2.0, 4.0, 1.0, 0.0, -2.0, 0.0, 6.0, 2.0);
const float SAG[8] = float[8](0.0, 0.55, -0.4, 0.0, -0.75, 0.0, 0.9, 0.0);
const float TWIST[8] = float[8](0.35, 0.9, 0.12, 0.0, -0.55, 0.35, 1.5, 0.35);
const float DENSITY[8] = float[8](1.0, 1.5, 0.5, 1.0, 1.0, 1.0, 2.0, 1.0);
const float WELLS[8] = float[8](0.0, 0.55, -0.35, 0.0, -0.5, 0.0, 0.85, 0.4);
const float HAZE_AMOUNT[8] = float[8](1.0, 1.8, 0.5, 0.0, 1.0, 1.0, 2.4, 1.0);
const float JITTER[8] = float[8](0.0, 0.05, 0.0, 0.0, 0.025, 0.0, 0.12, 0.025);
const float WEIGHT[8] = float[8](1.0, 1.6, 0.7, 0.55, 1.0, 1.25, 2.1, 1.0);
const float PANE[8] = float[8](1.0, 2.5, 0.4, 0.0, 1.0, 1.6, 3.2, 1.0);
const float NODES[8] = float[8](1.0, 1.8, 0.6, 0.0, 1.0, 1.0, 2.6, 1.0);

// The laws this domain carries, off its own vertices; the mirror of SubspaceGrid.unpack.
int lawCode(int category) {
    ivec3 c = ivec3(floor(vertexColor.rgb * 255.0 + 0.5));
    int colour = c.b | (c.g << 8) | (c.r << 16);
    int phase = int(floor(magicB.x * 255.0 + 0.5));
    int low = int(floor(magicB.y * 63.0 + 0.5)) | (magicA.w << 6);
    if (category < 8) {
        return (colour >> (3 * category)) & 7;
    }
    if (category < 10) {
        return (phase >> (3 * (category - 8))) & 7;
    }
    return (low >> (3 * (category - 10))) & 7;
}

float footDepth() {
    int phase = int(floor(magicB.x * 255.0 + 0.5));
    int level = (((phase >> 6) & 3) << 2) | (magicA.w & 3);
    return float(level) * FOOT_DEEPEST / FOOT_STEPS;
}

// A point on the shell as a direction from its centre, rebuilt off the mesh own coordinates.
vec3 shellPoint(vec2 uv) {
    float phi = uv.x * MAGIC_TWO_PI;
    float ny = uv.y * 2.0 - 1.0;
    float s = sqrt(max(0.0, 1.0 - ny * ny));
    return vec3(sin(phi) * s, ny, -cos(phi) * s);
}

// A smooth vector field on the sphere for the entropy jitter, one frozen frame per seed.
vec3 jitterFrame(vec3 p, float seed) {
    vec3 a = vec3(3.1, 4.7, 2.3) + seed * vec3(1.37, 0.91, 1.73);
    vec3 b = vec3(5.3, 2.9, 4.1) + seed * vec3(0.53, 1.29, 0.77);
    return vec3(sin(p.y * a.x + p.z * b.x + seed * 2.1),
            sin(p.z * a.y + p.x * b.y + seed * 3.7),
            sin(p.x * a.z + p.y * b.z + seed * 5.3));
}

float cycles(float period, float rate) {
    return fract(SubspaceTime / period * rate);
}

// A line a fixed number of pixels wide, given the distance to it and the size of a pixel, both
// in the same units.
float lineMask(float d, float pixel, float pixels) {
    float g = max(pixel, MIN_GRAD);
    return 1.0 - smoothstep((pixels - 1.0) * 0.5 * g, (pixels + 1.0) * 0.5 * g, d);
}

float cellDistance(float g) {
    return abs(fract(g + 0.5) - 0.5);
}

// The grid, warped by every law in force: how much of the light core covers the fragment, how
// much of the dark outline, the colour the core is drawn in, and the light it carries.
struct Grid {
    float core;
    float outline;
    vec3 colour;
    float glow;
};

Grid warpedGrid(vec2 uv) {
    int gravity = lawCode(GRAVITY);
    int velocity = lawCode(VELOCITY);
    int acceleration = lawCode(ACCELERATION);
    int pressure = lawCode(PRESSURE);
    int mass = lawCode(MASS);
    int time = lawCode(TIME);
    int field = lawCode(FIELD);
    int entropy = lawCode(ENTROPY);
    int friction = lawCode(FRICTION);
    int collision = lawCode(COLLISION);

    vec3 rest = shellPoint(uv);
    vec3 p = rest;

    // Gravity aimed: the pole leans, so every parallel tilts toward the way down was set.
    if (gravity == AIM) {
        float c = cos(0.6);
        float s = sin(0.6);
        p = vec3(p.x, p.y * c - p.z * s, p.y * s + p.z * c);
    }

    // Mass: three wells round the wall that the grid is dragged into, or pushed out of.
    float timeRate = TIME_RATE[time] * 0.5;
    float wells = WELLS[mass];
    if (mass == SURGE) {
        wells *= 0.75 + 0.25 * sin(MAGIC_TWO_PI * cycles(PULSE_PERIOD, 1.0));
    }
    if (wells != 0.0) {
        vec3 pull = vec3(0.0);
        for (int i = 0; i < 3; i++) {
            float bearing = MAGIC_TWO_PI * (float(i) / 3.0 + 0.08);
            vec3 c = normalize(vec3(sin(bearing) * 0.94, 0.34, -cos(bearing) * 0.94));
            vec3 to = c - p;
            pull += to * exp(-dot(to, to) / 0.09);
        }
        p = normalize(p + wells * pull);
    }

    // Entropy: the grid shivers, two frozen frames cross-faded so it never steps, and frozen in
    // place by a law that stops time.
    float jitter = JITTER[entropy];
    if (jitter > 0.0) {
        float frames = (time == ZERO || time == LOCK) ? 0.0 : SubspaceTime / JITTER_PERIOD;
        float frame = floor(frames);
        float blend = smoothstep(0.0, 1.0, fract(frames));
        vec3 shake = mix(jitterFrame(rest, mod(frame, JITTER_FRAMES)), jitterFrame(rest, mod(frame + 1.0, JITTER_FRAMES)), blend);
        p = normalize(p + jitter * shake);
    }

    float lat = asin(clamp(p.y, -1.0, 1.0));
    float phi = atan(p.x, -p.z);
    float cosLat = max(cos(lat), 0.02);

    // Acceleration winds the grid: a meridian gains bearing as it climbs, so none of them is the
    // straight bar a meridian seen from the centre of its own sphere always is.
    phi += TWIST[acceleration] * lat;

    // Velocity, scaled by time flow: the grid flows round the wall by whole cells.
    float density = DENSITY[pressure];
    float meridians = MERIDIANS * density;
    float parallels = PARALLELS * density;
    float flow = cycles(FLOW_PERIOD, FLOW_RATE[velocity] * timeRate);
    phi -= MAGIC_TWO_PI / meridians * flow;

    // Gravity sags the parallels toward the floor, lifts them, or lets them drift.
    float u = sin(lat);
    float sag = SAG[gravity];
    if (gravity == SURGE) {
        sag *= 0.8 + 0.2 * sin(MAGIC_TWO_PI * cycles(PULSE_PERIOD, timeRate));
    }
    float bent = clamp(u - sag * (1.0 - u * u) * 0.5, -1.0, 1.0);
    float latWarped = asin(bent);
    if (gravity == ZERO) {
        latWarped += 0.06 * sin(phi * 3.0 + MAGIC_TWO_PI * cycles(FLOW_PERIOD, 2.0 * timeRate));
    }

    // How big a pixel is on the shell, from the warped point, which is continuous everywhere -
    // the bearing is not, and its derivative would draw the seam it jumps at.
    float pixel = max(length(fwidth(p)), MIN_GRAD);
    float gx = phi / MAGIC_TWO_PI * meridians;
    float gy = latWarped / MAGIC_PI * parallels;
    float wx = pixel * meridians / (MAGIC_TWO_PI * cosLat);
    float wy = pixel * parallels / MAGIC_PI * (1.0 + abs(sag));

    float dx = cellDistance(gx);
    float dy = cellDistance(gy);
    float dxMajor = cellDistance(gx / MAJOR_EVERY) * MAJOR_EVERY;
    float dyMajor = cellDistance(gy / MAJOR_EVERY) * MAJOR_EVERY;

    float weight = WEIGHT[friction];
    float minorX = lineMask(dx, wx, PX_LINE * weight);
    float minorY = lineMask(dy, wy, PX_LINE * weight);
    float majorX = lineMask(dxMajor, wx, PX_MAJOR * weight);
    float majorY = lineMask(dyMajor, wy, PX_MAJOR * weight);
    float edgeX = lineMask(dxMajor, wx, PX_MAJOR * weight + PX_OUTLINE);
    float edgeY = lineMask(dyMajor, wy, PX_MAJOR * weight + PX_OUTLINE);
    float edgeMinorX = lineMask(dx, wx, PX_LINE * weight + PX_OUTLINE);
    float edgeMinorY = lineMask(dy, wy, PX_LINE * weight + PX_OUTLINE);

    // The meridians all meet at the pole; they thin out before they become a smear, the minor
    // ones first.
    float poleMinor = smoothstep(POLE_FADE_COS, POLE_FADE_COS * 2.0, cosLat);
    float poleMajor = smoothstep(POLE_FADE_COS * 0.5, POLE_FADE_COS, cosLat);
    minorX *= poleMinor;
    edgeMinorX *= poleMinor;
    majorX *= poleMajor;
    edgeX *= poleMajor;

    // A vector field runs the meridians as dashes that stream the way it points.
    if (field != NONE) {
        float direction = field == LOWER || field == FLIP ? -1.0 : 1.0;
        float rate = (field == ZERO || field == LOCK) ? 0.0 : (field == SURGE ? 3.0 : 1.0) * direction * timeRate;
        float along = field == AIM ? gx : gy;
        float dash = step(0.45, fract(along * 2.0 - cycles(PULSE_PERIOD, rate)));
        if (field == AIM) {
            minorY *= dash;
            majorY *= dash;
        } else {
            minorX *= dash;
            majorX *= dash;
        }
    }

    // Collision taken away: the grid goes to dashes all over, a wall things pass through.
    if (collision == ZERO) {
        float ghost = step(0.5, fract((gx + gy) * 1.5));
        minorX *= ghost;
        minorY *= ghost;
        majorX *= ghost;
        majorY *= ghost;
    }

    float minor = max(minorX, minorY);
    float major = max(majorX, majorY);
    float core = max(minor * A_LINE, major * A_MAJOR);
    float outline = max(max(edgeX, edgeY), max(edgeMinorX * 0.6, edgeMinorY * 0.6)) * A_OUTLINE;

    // A node of light where two major lines cross.
    float nodeSize = 2.5 * NODES[collision];
    float node = 0.0;
    if (nodeSize > 0.0) {
        float across = length(vec2(dxMajor / max(wx, MIN_GRAD), dyMajor / max(wy, MIN_GRAD)));
        node = (1.0 - smoothstep(nodeSize - 1.0, nodeSize + 1.0, across)) * poleMajor;
    }

    // Pulses of light climb the grid at the pace time flows, and stand still where it does not.
    float pulse = fract(gy / MAJOR_EVERY - cycles(PULSE_PERIOD, timeRate));
    float surge = smoothstep(0.82, 1.0, pulse) * (time == NONE ? 0.5 : 1.0);

    // A line dragged out of place by the laws takes the warp colour, so the eye finds the bend.
    float moved = length(p - rest) + abs(latWarped - lat);
    vec3 colour = mix(GRID, WARP, smoothstep(0.0, WARP_TINT_AT, moved));
    if (gravity == FLIP) {
        colour = mix(colour, INVERTED, 0.65);
    }

    Grid grid;
    grid.core = clamp(max(core, node * A_MAJOR), 0.0, 1.0);
    grid.outline = clamp(outline, 0.0, 1.0);
    grid.colour = colour;
    grid.glow = (max(minor * 0.6, major) + node * 1.5) * LINE_GLOW * (1.0 + 1.5 * surge);
    return grid;
}

// A line for the ripples, a fixed number of pixels wide however far off the wall is.
float pixelLine(float d, float pixels) {
    float g = max(fwidth(d), MIN_GRAD);
    return 1.0 - smoothstep((pixels - 1.0) * 0.5 * g, (pixels + 1.0) * 0.5 * g, abs(d));
}

void main() {
    int kind = magicA.x;
    float sunLift = float(magicA.y) / 63.0;
    int param = magicA.z;
    float phase = clamp(magicB.x, 0.0, 1.0);

    vec3 material = BODY;
    vec3 glowColour = BURNISH;
    float glow = 0.0;
    float alpha = 0.0;
    float opacity = vertexColor.a;

    if (kind == KIND_MEMBRANE) {
        bool sealedWall = (param & 1) != 0;
        Grid grid = warpedGrid(texCoord0);
        float ny = texCoord0.y * 2.0 - 1.0;
        float open = 1.0 - step(APERTURE_SIN, abs(ny));
        float pane = A_PANE * PANE[lawCode(BOUNDARY)] + (sealedWall ? SEAL_LIFT : 0.0);
        float hazeAmount = HAZE_AMOUNT[lawCode(AIR)];

        if ((param & 2) != 0) {
            // From outside, and only from outside, the impact parameter genuinely sweeps the disc
            // and the limb genuinely is where a silhouette lives, so the Fresnel carries the
            // silhouette. A sight line crosses two walls, so each paints the root of the pair.
            float c = abs(dot(normalize(shellNormal), normalize(viewDir)));
            float rim = sealedWall ? A_LIMB_SEALED : A_LIMB;
            float k = sealedWall ? K_SEALED : K_LIMB;
            float delivered = pane + (rim - pane) * pow(max(0.0, 1.0 - c), k);
            pane = 1.0 - sqrt(max(0.0, 1.0 - delivered));
        }

        // --- membrane, from inside: no view-angle term ---
        // From the centre of a sphere every sight line runs along its normal, so nothing here may
        // depend on the angle between them. The wall is read by where on it a fragment is: the
        // pane, a skirt of haze where it stands on the world, and the warped grid over both.
        float above = max(0.0, ny + footDepth());
        float skirt = exp(-above * SKIRT_FALLOFF);
        float haze = A_SKIRT * skirt * hazeAmount;

        vec3 colour = BODY * pane;
        alpha = pane;
        colour = HAZE * haze + colour * (1.0 - haze);
        alpha = haze + alpha * (1.0 - haze);
        colour = BODY * grid.outline + colour * (1.0 - grid.outline);
        alpha = grid.outline + alpha * (1.0 - grid.outline);
        colour = grid.colour * grid.core + colour * (1.0 - grid.core);
        alpha = grid.core + alpha * (1.0 - grid.core);

        material = alpha > 1.0e-5 ? colour / alpha : BODY;
        glowColour = mix(grid.colour, HAZE, 0.3);
        glow = (grid.glow + SKIRT_GLOW * skirt * skirt * skirt * hazeAmount) * (0.35 + 0.65 * sunLift);
        alpha *= open;
        glow *= open;
        // --- end membrane, from inside ---
    } else {
        // A ripple: a ring cut as a chamfer, a lip that darkens toward BODY meeting a lip that
        // lightens toward GLAZE, so it reads over any background at all.
        float across = texCoord0.y - 0.5;
        float g = max(fwidth(across), MIN_GRAD);
        float band = pixelLine(across, PX_RIPPLE);
        float lit = smoothstep(-ARRIS_PIXELS * 0.5 * g, ARRIS_PIXELS * 0.5 * g, across);
        float showing = sin(phase * MAGIC_PI);
        vec3 accent = vertexColor.rgb;
        material = mix(BODY, accent, lit);
        alpha = band * showing * mix(A_SHADOW, A_HIGHLIGHT, lit);
        glowColour = mix(BURNISH, accent, GLOW_TINT);
        glow = band * showing * (1.0 - lit) * sunLift;
    }

    alpha *= opacity;
    glow *= opacity;

    // A soft knee under a hard ceiling. No stack of strokes along one sight line can reach white,
    // which is the way every additive effect in this mod has always failed over daylight.
    glow = GLOW_CEILING * (1.0 - exp(-max(glow, 0.0) * GLOW_KNEE));

    // A three percent pane across a gradient bands visibly at eight bits; half a bit of blue noise
    // costs one tap and removes every ring.
    alpha += (blueNoise(Sampler0, gl_FragCoord.xy / 64.0) - 0.5) / 255.0 * step(0.002, alpha);
    alpha = clamp(alpha, 0.0, 1.0);

    // Written out by hand rather than through additiveOut, which premultiplies for a ONE/ONE blend
    // where the alpha channel is discarded. Here alpha is how much of the world the fragment takes
    // away, so that helper would cut a hole in the frame wherever the wall was brightest.
    fragColor = vec4(material * alpha + glowColour * glow, alpha) * ColorModulator;
}
