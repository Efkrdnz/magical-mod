#version 150

#moj_import <minecraft:fog.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;

// A block entity is drawn camera-relative on world axes, so Position is the ray from the eye to
// this point of the face: the fragment shader reads from it how square-on the face is seen and
// how far the player stands from it.
out vec3 rayPos;
out vec2 faceUv;
out float vertexDistance;
flat out vec3 faceNormal;
flat out int edgeMask;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    rayPos = Position;
    faceUv = UV0;
    vertexDistance = fog_distance(Position, FogShape);
    faceNormal = normalize(Color.rgb * 2.0 - 1.0);
    edgeMask = int(Color.a * 255.0 + 0.5);
}
