#version 150

// A decal is a box round the ground it marks, wound inward so only its far faces draw (one
// fragment a pixel from inside or out). The fragment shader finds the terrain behind each pixel
// from the depth copy and paints that point, so the mark lies on every face the ground has.
//
// UV0 is the decal's centre x, z relative to the camera; UV1 = (centre y * 16, kind); UV2 =
// (radius * 8, parameter * 32767); Color is the tint, its alpha the strength.

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV1;
in ivec2 UV2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

flat out vec3 centre;
flat out float kind;
flat out float radius;
flat out float param;
flat out vec4 tint;
flat out mat4 invProj;
flat out mat4 invView;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    centre = vec3(UV0.x, float(UV1.x) / 16.0, UV0.y);
    kind = float(UV1.y);
    radius = float(UV2.x) / 8.0;
    param = float(UV2.y) / 32767.0;
    tint = Color;
    invProj = inverse(ProjMat);
    invView = inverse(ModelViewMat);
}
