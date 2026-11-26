#version 150

#moj_import <minecraft:fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;

// Everything is camera-relative on world axes, so Position is the ray from the eye. The colour carries
// strain, height (0 feet, 1 crown), how lately it was struck, and the alpha; UV1 and UV2 are the place in
// the soul's own space in 128ths of a block, and its age in eighths of a tick. A cord has no normal: its
// place is how far along it is, which side of it, and how long all of it is.
out vec3 ray;
out vec3 facing;
out vec2 skin;
out vec3 place;
out float age;
out vec4 told;
out float vertexDistance;
flat out int isCord;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    ray = Position;
    facing = Normal;
    skin = UV0;
    place = vec3(float(UV1.x), float(UV2.x), float(UV1.y)) / 128.0;
    age = float(UV2.y) / 8.0;
    told = Color;
    isCord = dot(Normal, Normal) < 0.01 ? 1 : 0;
    vertexDistance = fog_distance(Position, FogShape);
}
