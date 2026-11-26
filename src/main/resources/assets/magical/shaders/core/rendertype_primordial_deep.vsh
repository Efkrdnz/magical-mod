#version 150

// The Deep's water and what swims in it. Position is camera-relative (the entity pose carries the
// translation, ModelViewMat only the turn), so it is also the ray from the eye to this point.
// UV0 is a pattern coordinate (the sea's own x, z, or along/across for a strip); UV1 = (kind,
// edge * 1000); UV2 = (crest * 1000, flags: 1 the depth copy is real, 2 a mirror, 4 an abyss); Color is the sky
// or the tint, its alpha the strength.

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV1;
in ivec2 UV2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 ray;
out vec2 coord;
out vec4 tint;
flat out float kind;
out float edge;
out float crest;
flat out float flags;
flat out mat4 invProj;
flat out mat4 invView;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    ray = Position;
    coord = UV0;
    tint = Color;
    kind = float(UV1.x);
    edge = float(UV1.y) / 1000.0;
    crest = float(UV2.x) / 1000.0;
    flags = float(UV2.y);
    invProj = inverse(ProjMat);
    invView = inverse(ModelViewMat);
}
