#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

// How long ago the blade was here, 0 to 1, and how far up the blade it is.
out vec2 local;
// How far along the cut.
out float along;
// The sheet the blade swept, or the line its point drew.
out float line;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    local = UV0;
    along = Color.r;
    line = Color.g;
}
