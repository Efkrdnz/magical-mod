#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 screen;

void main() {
    gl_Position = vec4(UV0 * 2.0 - 1.0, 0.0, 1.0);
    screen = UV0;
}
