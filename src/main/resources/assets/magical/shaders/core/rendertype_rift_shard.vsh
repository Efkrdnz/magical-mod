#version 150

#moj_import <minecraft:fog.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;

// An entity is drawn camera-relative on world axes, so Position is the ray from the eye. The
// colour carries the facet's normal, its alpha 0 for the shard and 1 for a splinter, and the UV is
// the corner of the facet's triangle, from which the fragment shader measures its edges.
out vec3 rayPos;
out vec2 corner;
out float vertexDistance;
flat out vec3 facetNormal;
flat out float splinter;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    rayPos = Position;
    corner = UV0;
    vertexDistance = fog_distance(Position, FogShape);
    facetNormal = normalize(Color.rgb * 2.0 - 1.0);
    splinter = Color.a;
}
