#version 150

#moj_import <magical:primordial.glsl>

// The Primordials' screen: every effect a strength from 0 to 1 that PrimordialScreen eases each
// frame, and the pass is not run at all while every one of them is zero. World optics (the lens
// round Doom's star, a wobble under the Deep) reach everyone; corruption (invert, tear, glitch,
// grain, the split) is only ever handed to a victim, never to the caster watching their own law.

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;
uniform vec2 OutSize;

uniform float Time;
uniform float Desaturate;
uniform float TintR;
uniform float TintG;
uniform float TintB;
uniform float TintAmount;
uniform float Vignette;
uniform float Chroma;
uniform float Invert;
uniform float Whiteout;
uniform float LensX;
uniform float LensY;
uniform float LensRadius;
uniform float LensStrength;
uniform float Grain;
uniform float Glitch;
uniform float Tear;
uniform float Wobble;
uniform float Darken;
uniform float FlareX;
uniform float FlareY;
uniform float FlareStrength;
uniform float EdgeBurn;
uniform float Haze;
uniform float EdgeRot;
uniform float Caustics;
uniform float StopX;
uniform float StopY;
uniform float StopZ;
uniform float StopUpX;
uniform float StopUpY;
uniform float StopUpZ;
uniform float StopR;
uniform float StopBelow;
uniform float StopStrength;
uniform float ProjX;
uniform float ProjY;
uniform float DepthNear;
uniform float DepthFar;

in vec2 texCoord;

out vec4 fragColor;

vec3 sampleSplit(vec2 uv, vec2 split) {
    return vec3(texture(InSampler, uv + split).r, texture(InSampler, uv).g, texture(InSampler, uv - split).b);
}

void main() {
    vec2 uv = texCoord;
    float aspect = OutSize.x / OutSize.y;
    vec2 px = 1.0 / OutSize;

    // Gravitational lensing toward a point on the screen: what is near the hole is seen pushed out
    // round it, an Einstein ring of the sky behind.
    if (LensStrength > 0.0) {
        vec2 c = vec2(LensX, LensY);
        vec2 d = (uv - c) * vec2(aspect, 1.0);
        float r = max(length(d), 1.0e-4);
        float R = max(LensRadius, 1.0e-4);
        // Only outside the disc: inside it the star is drawn already bent, and bending it again
        // would magnify the shadow over everything.
        float bend = LensStrength * R * R / max(r, R);
        float fade = smoothstep(R * 0.95, R * 1.3, r) * (1.0 - smoothstep(R * 2.5, R * 5.0, r));
        d -= (d / r) * bend * fade;
        uv = c + d / vec2(aspect, 1.0);
    }

    // Underwater wobble.
    if (Wobble > 0.0) {
        uv += vec2(sin(uv.y * 22.0 + Time * 0.11), cos(uv.x * 17.0 + Time * 0.09)) * 0.0035 * Wobble;
    }

    // Heat haze: the air over a burning ground shimmering upward.
    if (Haze > 0.0) {
        float rise = Time * 0.9;
        uv += vec2(sin(uv.y * 95.0 - rise + sin(uv.x * 13.0) * 2.0) * 0.0019,
                   sin(uv.x * 71.0 + uv.y * 30.0 - rise * 0.8) * 0.0013) * Haze;
    }

    // Tearing: thin bands of rows slide sideways.
    if (Tear > 0.0) {
        float beat = floor(Time / 2.0);
        float rows = floor(uv.y * OutSize.y / (6.0 + 22.0 * pHash12(vec2(beat, 3.0))));
        float pick = pHash12(vec2(rows, beat));
        if (pick < Tear * 0.28) {
            uv.x += (pHash12(vec2(rows, beat + 7.0)) - 0.5) * 0.12 * Tear;
        }
    }

    // Block glitch: square tiles show a piece of the screen from somewhere else.
    float glitched = 0.0;
    if (Glitch > 0.0) {
        float beat = floor(Time / 3.0);
        vec2 tile = floor(uv * OutSize / 28.0);
        if (pHash12(tile + beat * 1.31) < Glitch * 0.12) {
            vec2 jump = vec2(pHash12(tile + beat + 5.0), pHash12(tile + beat + 9.0)) - 0.5;
            uv += floor(jump * 6.0) * 28.0 * px;
            glitched = 1.0;
        }
    }

    vec2 split = (uv - 0.5) * (Chroma * 0.018 + glitched * 0.01);
    vec3 col = sampleSplit(clamp(uv, px, 1.0 - px), split);

    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(col, vec3(luma), clamp(Desaturate, 0.0, 1.0));
    // Before's dome: what lies inside it loses its colour, for every eye, inside or out, and the line
    // where the dome meets the world is lit. The depth is turned back into a point in view space and
    // asked whether it is in the hemisphere; the sky is never inside it.
    if (StopStrength > 0.0) {
        float depth = texture(DepthSampler, texCoord).r;
        if (depth < 1.0) {
            float z = depth * 2.0 - 1.0;
            float viewZ = 2.0 * DepthNear * DepthFar / ((DepthFar + DepthNear) - z * (DepthFar - DepthNear));
            vec3 p = vec3((texCoord.x * 2.0 - 1.0) * viewZ / ProjX, (texCoord.y * 2.0 - 1.0) * viewZ / ProjY, -viewZ);
            vec3 rel = p - vec3(StopX, StopY, StopZ);
            float h = dot(rel, vec3(StopUpX, StopUpY, StopUpZ));
            float d = length(rel);
            float under = smoothstep(-StopBelow - 1.0, -StopBelow, h);
            float inside = (1.0 - smoothstep(StopR - 0.4, StopR + 0.1, d)) * under;
            float seam = exp(-pow((d - StopR) / 0.35, 2.0)) * under;
            col = mix(col, vec3(luma) * vec3(1.03, 1.0, 0.95), clamp(inside * StopStrength, 0.0, 1.0));
            col += vec3(0.9, 0.89, 0.86) * seam * 0.35 * StopStrength;
            luma = dot(col, vec3(0.299, 0.587, 0.114));
        }
    }
    vec3 tint = vec3(TintR, TintG, TintB);
    col = mix(col, luma * tint * 1.35, clamp(TintAmount, 0.0, 1.0));
    col *= 1.0 - clamp(Darken, 0.0, 1.0);

    if (Grain > 0.0) {
        float n = pHash12(floor(uv * OutSize) + fract(Time * 0.137) * 911.0) - 0.5;
        col += n * Grain * 0.22;
    }

    // A lens flare off a sun on the screen: halo, a horizontal streak, a ring and ghosts strung
    // along the line through the middle of the screen.
    if (FlareStrength > 0.0) {
        vec2 c = vec2(FlareX, FlareY);
        vec2 d = (texCoord - c) * vec2(aspect, 1.0);
        float r = length(d);
        vec3 warm = vec3(1.0, 0.78, 0.45);
        float halo = exp(-r * 5.0) * 0.5 + exp(-r * 24.0) * 0.9;
        float streak = exp(-abs(d.y) * 150.0) * exp(-abs(d.x) * 1.4) * 0.5;
        float ring = exp(-pow((r - 0.34) / 0.018, 2.0)) * 0.04;
        vec3 flare = warm * (halo + streak) + vec3(0.6, 0.8, 1.0) * ring;
        vec2 axis = vec2(0.5) - c;
        for (int i = 0; i < 4; i++) {
            float s = 0.55 + float(i) * 0.6;
            float size = 0.035 + 0.03 * float((i * 7) % 4);
            vec2 g = c + axis * s;
            float gd = length((texCoord - g) * vec2(aspect, 1.0));
            vec3 hue = i == 1 ? vec3(0.5, 1.0, 0.6) : i == 2 ? vec3(0.6, 0.7, 1.0) : vec3(1.0, 0.6, 0.35);
            flare += hue * smoothstep(size, size * 0.6, gd) * 0.09;
        }
        col += flare * FlareStrength;
    }

    // The edge of the picture catching fire and creeping inward, ember-lit, charring at the rim.
    if (EdgeBurn > 0.0) {
        float vv = length((texCoord - 0.5) * vec2(aspect, 1.0));
        float n = pFbm2(texCoord * vec2(aspect, 1.0) * 5.0 + vec2(0.0, -Time * 0.05));
        float reach = 1.02 - clamp(EdgeBurn, 0.0, 1.0) * 0.42;
        float field = vv + (n - 0.5) * 0.35;
        float burn = smoothstep(reach - 0.1, reach + 0.12, field);
        float charred = smoothstep(reach + 0.08, reach + 0.3, field);
        vec3 ember = mix(vec3(1.0, 0.45, 0.08), vec3(1.0, 0.85, 0.5), n);
        float lip = burn * (1.0 - charred);
        col = mix(col, col * vec3(1.25, 0.82, 0.55), burn * 0.6);
        col += ember * lip * (0.75 + 0.25 * sin(Time * 0.6 + n * 9.0));
        col *= 1.0 - charred * 0.7;
    }

    // The edge of the picture rotting into its own negative and then to nothing, white veins
    // crawling along the line where it eats in.
    if (EdgeRot > 0.0) {
        float vv = length((texCoord - 0.5) * vec2(aspect, 1.0));
        float n = pFbm2(texCoord * vec2(aspect, 1.0) * 7.0 + vec2(Time * 0.03, 0.0));
        float reach = 1.02 - clamp(EdgeRot, 0.0, 1.0) * 0.5;
        float field = vv + (n - 0.5) * 0.4;
        float rot = smoothstep(reach - 0.08, reach + 0.1, field);
        float gone = smoothstep(reach + 0.1, reach + 0.32, field);
        col = mix(col, (1.0 - col) * vec3(0.82, 0.88, 1.0), rot * (1.0 - gone));
        col = mix(col, vec3(0.0), gone * 0.9);
        float veins = exp(-pow((field - reach) / 0.012, 2.0)) * (0.6 + 0.4 * sin(Time * 0.9 + n * 12.0));
        col += vec3(0.9, 0.95, 1.0) * veins * 0.7;
    }

    // Light through the water overhead, its bright net drifting over everything seen from under it.
    if (Caustics > 0.0) {
        vec2 q = texCoord * vec2(aspect, 1.0) * 2.2;
        float net = pCaustic(q + vec2(Time * 0.004, 0.0), Time) + 0.6 * pCaustic(q * 1.7 + 3.1, Time * 1.3);
        col += vec3(0.32, 0.62, 0.66) * net * Caustics * 0.22;
    }

    float v = length((texCoord - 0.5) * vec2(aspect, 1.0));
    col *= 1.0 - clamp(Vignette, 0.0, 1.0) * smoothstep(0.2, 0.95, v);

    col = mix(col, vec3(1.0), clamp(Whiteout, 0.0, 1.0));
    col = mix(col, 1.0 - col, clamp(Invert, 0.0, 1.0));
    fragColor = vec4(col, 1.0);
}
