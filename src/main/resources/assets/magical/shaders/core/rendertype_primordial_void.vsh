#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 worldRel;
out vec3 sphereNormal;
out vec4 vertexColor;
flat out mat4 invProj;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    worldRel = Position;
    sphereNormal = Normal;
    vertexColor = Color;
    invProj = inverse(ProjMat);
}
