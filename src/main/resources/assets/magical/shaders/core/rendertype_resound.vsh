#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

// Where it is from the camera, on the world's own axes.
out vec3 at;
// A front: the place on it in blocks from its middle. A ray: how far along in blocks, and across from -1 to 1. A ring: round from 0 to 1, and across.
out vec2 local;
out vec4 tint;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    at = Position;
    local = UV0;
    tint = Color;
}
