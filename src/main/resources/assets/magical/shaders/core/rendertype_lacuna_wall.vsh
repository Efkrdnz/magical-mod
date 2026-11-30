#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 viewRay;
out vec3 shellNormal;
out vec4 vertexColor;
out vec2 ringUv;

const float TWO_PI = 6.2831853;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    // Position arrives camera-relative on world axes, so it is the ray from the eye to the wall:
    // a sky read off it alone has no parallax and lies at infinity, however near the wall is.
    viewRay = Position;
    float phi = UV0.x * TWO_PI;
    float ny = UV0.y * 2.0 - 1.0;
    float s = sqrt(max(0.0, 1.0 - ny * ny));
    shellNormal = vec3(sin(phi) * s, ny, -cos(phi) * s);
    vertexColor = Color;
    ringUv = UV0;
}
