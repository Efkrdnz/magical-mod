#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

// Blocks along it, and how far off its middle, in halves of it.
out vec2 local;
// Tight, lit, nothing, and how much of it there is.
out vec4 told;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    local = UV0;
    told = Color;
}
