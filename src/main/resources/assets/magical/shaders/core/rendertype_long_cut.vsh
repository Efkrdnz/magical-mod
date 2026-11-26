#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

// The way this corner of the screen looks, in the world.
out vec3 ray;

void main() {
    gl_Position = vec4(UV0 * 2.0 - 1.0, 0.0, 1.0);
    ray = Position;
}
