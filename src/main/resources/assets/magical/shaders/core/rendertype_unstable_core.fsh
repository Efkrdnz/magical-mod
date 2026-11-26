#version 150

#moj_import <minecraft:fog.glsl>

// The Unstable Core's one fragment shader, for four kinds of quad told apart by where their UV
// starts (UnstableCoreRenderer): an edge ribbon (u 0..1 along, v 0..1 across), a tesseract face
// (u 2..3, v 0..1), a corner spark (u 4..5, v 0..1) and the band (u 6..7 round the loop, v 0..1
// across it). Drawn additively, so the colour is light and the alpha is how much of it.

uniform float GameTime;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;

in vec2 texCoord0;
in vec4 vertexColor;
in float vertexDistance;

out vec4 fragColor;

void main() {
    float t = GameTime * 24000.0;
    vec2 uv = texCoord0;
    vec3 tint = vertexColor.rgb;
    vec3 colour;
    float amount;
    if (uv.x < 2.0) {
        // An edge: a hot white thread down the middle of a coloured glow, with light crawling along it.
        float d = abs(uv.y - 0.5) * 2.0;
        float thread = exp(-d * d * 16.0);
        float glow = exp(-d * 3.5) * 0.45;
        float crawl = 0.7 + 0.3 * sin(uv.x * 31.4159 - t * 0.5);
        colour = tint * (glow + thread) * crawl + vec3(thread * thread * 0.6);
        amount = glow + thread;
    } else if (uv.x < 4.0) {
        // A tesseract face: faint, lit at its rim, with interference running across it.
        vec2 s = uv - vec2(2.0, 0.0);
        float edge = min(min(s.x, 1.0 - s.x), min(s.y, 1.0 - s.y));
        float rim = exp(-edge * 16.0);
        float bands = 0.5 + 0.5 * sin((s.x - s.y) * 25.0 + t * 0.21);
        colour = tint * (0.35 + rim * 1.2 + bands * 0.25);
        amount = 0.6 + rim;
    } else if (uv.x < 6.0) {
        // A corner spark: a round glow with a white point.
        vec2 s = (uv - vec2(4.5, 0.5)) * 2.0;
        float r2 = dot(s, s);
        if (r2 > 1.0) {
            discard;
        }
        float glow = exp(-r2 * 7.0);
        float point = exp(-r2 * 60.0);
        colour = tint * glow + vec3(point);
        amount = glow;
    } else {
        // The band: lit along its one edge, with light flowing round its one side.
        vec2 s = uv - vec2(6.0, 0.0);
        float edge = min(s.y, 1.0 - s.y);
        float rim = exp(-edge * 12.0);
        float flow = 0.5 + 0.5 * sin(s.x * 6.2831853 * 12.0 - t * 0.35);
        colour = tint * (0.25 + rim * 1.1 + flow * 0.35);
        amount = 0.55 + rim;
    }
    amount *= vertexColor.a * linear_fog_fade(vertexDistance, FogStart, FogEnd);
    fragColor = vec4(colour, clamp(amount, 0.0, 1.0)) * ColorModulator;
}
