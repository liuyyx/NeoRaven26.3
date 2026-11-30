#version 410 core

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;

layout(location = 0) out vec2 vUv;
layout(location = 1) out vec4 vParams;

void main() {
    vUv = Position.xy * 0.5 + 0.5;
    vParams = Color;
    gl_Position = vec4(Position.xy, Position.z, 1.0);
}
