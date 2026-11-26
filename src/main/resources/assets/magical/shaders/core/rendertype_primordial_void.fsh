#version 150

#moj_import <magical:primordial.glsl>

// Doom's erasure front: an opaque sphere of nothing that grows from the impact. What it shows is the
// deep void read off the screen (primordial.glsl), so it holds still while the sphere grows past it:
// a hole in the world, not a painted ball. Where it meets the ground a hot seam burns, found by
// comparing its depth with the terrain's (Sampler0, the terrain depth copied before entities draw).
// As the law ends it dissolves into burning flakes over the wound it has made.
//
// vertexColor: r = dissolve (0 whole, 1 gone), g = seam heat, b = 1 when Sampler0 is a real copy.

uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
uniform float GameTime;

in vec3 worldRel;
in vec3 sphereNormal;
in vec4 vertexColor;
flat in mat4 invProj;

out vec4 fragColor;

const vec3 TINT = vec3(0.78, 0.48, 1.0);
const vec3 SEAM = vec3(0.90, 0.62, 1.0);

void main() {
    float t = GameTime * 24000.0;
    vec3 n = normalize(sphereNormal);
    float dissolve = vertexColor.r;
    float grain = pFbm3(n * 7.0 + vec3(0.0, t * 0.003, 0.0));
    float cut = grain - (dissolve * 1.2 - 0.1);
    if (dissolve > 0.0 && cut < 0.0) {
        discard;
    }

    vec2 s = (gl_FragCoord.xy - 0.5 * ScreenSize) / ScreenSize.y;
    vec3 colour = pVoid(s, t, TINT);

    // The limb glows faintly, so the sphere reads as a body and not a cut-out.
    vec3 toEye = normalize(-worldRel);
    float limb = pow(1.0 - abs(dot(n, toEye)), 3.0);
    colour += TINT * limb * 0.55;

    // The seam where the void meets the ground still standing behind it.
    if (vertexColor.b > 0.5) {
        vec2 uv = gl_FragCoord.xy / ScreenSize;
        float depth = texture(Sampler0, uv).r;
        vec4 view = invProj * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
        float terrain = depth >= 1.0 ? 1.0e6 : length(view.xyz / view.w);
        float gap = terrain - length(worldRel);
        float seam = exp(-max(gap, 0.0) * 0.9) * step(-0.6, gap);
        float crackle = 0.7 + 0.6 * pNoise3(n * 40.0 + t * 0.05);
        // Only while the sphere grows: once it is whole, the wound it made lies just behind it all
        // over, and a seam there would light every step of the bowl.
        colour += mix(SEAM, vec3(1.0), seam * seam) * seam * crackle * vertexColor.g * 3.0;
    }

    // The edge of a dissolving flake burns before it goes.
    if (dissolve > 0.0) {
        float burn = 1.0 - smoothstep(0.0, 0.035, cut);
        colour += mix(TINT * 0.8, SEAM, burn * burn) * burn * 1.4;
    }
    fragColor = vec4(colour, 1.0);
}
