#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

// The UV is the place on the face in blocks from its middle (right, up); for a shard it is two of its
// three barycentric coordinates. The colour is a shard's own: how it is tilted, and how much there is of it.
out vec2 local;
out vec4 tint;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    local = UV0;
    tint = Color;
}
